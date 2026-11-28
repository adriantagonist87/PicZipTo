#include <android/bitmap.h>
#include <avif/avif.h>
#include <jni.h>
#include <jxl/cms.h>
#include <jxl/decode.h>
#include <jxl/encode.h>
#include <jxl/thread_parallel_runner.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <unistd.h>
#include <cstdio>
#include <cstring>
#include <memory>
#include <vector>

namespace {
template<class T, void (*freeObject)(T*)>
using Owner = std::unique_ptr<T, decltype(freeObject)>;
using Pool = Owner<void, JxlThreadParallelRunnerDestroy>;
constexpr size_t maxExif = 1024 * 1024;
constexpr unsigned workers = 2;

struct Pixels {
    JNIEnv* env;
    jobject bitmap;
    AndroidBitmapInfo info{};
    void* data = nullptr;
    Pixels(JNIEnv* e, jobject b) : env(e), bitmap(b) {
        if (AndroidBitmap_getInfo(env, bitmap, &info) == ANDROID_BITMAP_RESULT_SUCCESS &&
            info.format == ANDROID_BITMAP_FORMAT_RGBA_8888 && info.width && info.height)
            AndroidBitmap_lockPixels(env, bitmap, &data);
    }
    ~Pixels() { if (data) AndroidBitmap_unlockPixels(env, bitmap); }
};

struct Input {
    size_t size = 0;
    const uint8_t* bytes = nullptr;
    explicit Input(int fd) {
        struct stat st{};
        if (fstat(fd, &st) || st.st_size <= 0 || st.st_size > 256LL * 1024 * 1024) return;
        size = static_cast<size_t>(st.st_size);
        auto ptr = mmap(nullptr, size, PROT_READ, MAP_PRIVATE, fd, 0);
        if (ptr != MAP_FAILED) bytes = static_cast<const uint8_t*>(ptr);
    }
    ~Input() { if (bytes) munmap(const_cast<uint8_t*>(bytes), size); }
};

bool writeJxl(FILE* file, const Pixels& p, int quality, int effort, const std::vector<uint8_t>& tiff) {
    Pool pool(JxlThreadParallelRunnerCreate(nullptr, workers), JxlThreadParallelRunnerDestroy);
    Owner<JxlEncoder, JxlEncoderDestroy> encoder(JxlEncoderCreate(nullptr), JxlEncoderDestroy);
    auto enc = encoder.get();
    if (!pool || !enc || JxlEncoderSetParallelRunner(enc, JxlThreadParallelRunner, pool.get()) != JXL_ENC_SUCCESS) return false;
    JxlBasicInfo info;
    JxlEncoderInitBasicInfo(&info);
    info.xsize = p.info.width;
    info.ysize = p.info.height;
    info.bits_per_sample = 8;
    info.uses_original_profile = quality == 100;
    JxlColorEncoding color;
    JxlColorEncodingSetToSRGB(&color, JXL_FALSE);
    if (JxlEncoderSetBasicInfo(enc, &info) != JXL_ENC_SUCCESS ||
        JxlEncoderSetColorEncoding(enc, &color) != JXL_ENC_SUCCESS) return false;
    auto settings = JxlEncoderFrameSettingsCreate(enc, nullptr);
    if (!settings || JxlEncoderFrameSettingsSetOption(settings, JXL_ENC_FRAME_SETTING_EFFORT, effort) != JXL_ENC_SUCCESS ||
        JxlEncoderSetFrameDistance(settings, JxlEncoderDistanceFromQuality(quality)) != JXL_ENC_SUCCESS ||
        (quality == 100 && JxlEncoderSetFrameLossless(settings, JXL_TRUE) != JXL_ENC_SUCCESS)) return false;
    if (!tiff.empty()) {
        std::vector<uint8_t> box(4, 0); // TIFF header starts immediately after the JXL offset field.
        box.insert(box.end(), tiff.begin(), tiff.end());
        if (JxlEncoderUseBoxes(enc) != JXL_ENC_SUCCESS ||
            JxlEncoderAddBox(enc, "Exif", box.data(), box.size(), JXL_FALSE) != JXL_ENC_SUCCESS) return false;
    }
    // The renderer flattened alpha. libjxl accepts RGB for a three-channel codestream.
    const size_t row = static_cast<size_t>(p.info.width) * 3;
    std::vector<uint8_t> rgb(row * p.info.height);
    for (unsigned y = 0; y < p.info.height; ++y) {
        auto src = static_cast<const uint8_t*>(p.data) + static_cast<size_t>(y) * p.info.stride;
        auto dest = rgb.data() + y * row;
        for (unsigned x = 0; x < p.info.width; ++x) std::memcpy(dest + x * 3, src + x * 4, 3);
    }
    const JxlPixelFormat format{3, JXL_TYPE_UINT8, JXL_NATIVE_ENDIAN, 0};
    if (JxlEncoderAddImageFrame(settings, &format, rgb.data(), rgb.size()) != JXL_ENC_SUCCESS) return false;
    JxlEncoderCloseInput(enc);
    uint8_t buffer[65536];
    JxlEncoderStatus status;
    do {
        auto cursor = buffer;
        size_t remaining = sizeof(buffer);
        status = JxlEncoderProcessOutput(enc, &cursor, &remaining);
        size_t n = sizeof(buffer) - remaining;
        if (fwrite(buffer, 1, n, file) != n) return false;
    } while (status == JXL_ENC_NEED_MORE_OUTPUT);
    return status == JXL_ENC_SUCCESS;
}

bool writeAvif(FILE* file, const Pixels& p, int quality, int speed, bool fullChroma, const std::vector<uint8_t>& tiff) {
    Owner<avifImage, avifImageDestroy> img(avifImageCreate(p.info.width, p.info.height, 8,
        fullChroma ? AVIF_PIXEL_FORMAT_YUV444 : AVIF_PIXEL_FORMAT_YUV420), avifImageDestroy);
    Owner<avifEncoder, avifEncoderDestroy> enc(avifEncoderCreate(), avifEncoderDestroy);
    if (!img || !enc) return false;
    img->colorPrimaries = AVIF_COLOR_PRIMARIES_BT709;
    img->transferCharacteristics = AVIF_TRANSFER_CHARACTERISTICS_SRGB;
    img->matrixCoefficients = AVIF_MATRIX_COEFFICIENTS_BT709;
    img->yuvRange = AVIF_RANGE_FULL;
    if (!tiff.empty() && avifImageSetMetadataExif(img.get(), tiff.data(), tiff.size()) != AVIF_RESULT_OK) return false;
    avifRGBImage rgb;
    avifRGBImageSetDefaults(&rgb, img.get());
    rgb.format = AVIF_RGB_FORMAT_RGBA;
    rgb.ignoreAlpha = AVIF_TRUE;
    rgb.pixels = static_cast<uint8_t*>(p.data);
    rgb.rowBytes = p.info.stride;
    if (avifImageRGBToYUV(img.get(), &rgb) != AVIF_RESULT_OK) return false;
    enc->codecChoice = AVIF_CODEC_CHOICE_AOM;
    enc->quality = quality;
    enc->speed = speed;
    enc->maxThreads = workers;
    avifRWData output = AVIF_DATA_EMPTY;
    bool ok = avifEncoderWrite(enc.get(), img.get(), &output) == AVIF_RESULT_OK &&
        output.size && fwrite(output.data, 1, output.size, file) == output.size;
    avifRWDataFree(&output);
    return ok;
}

bool putExif(JNIEnv* env, jobjectArray target, const uint8_t* tiff, size_t length) {
    if (!target || !length) return true;
    if (length > maxExif) return false;
    auto array = env->NewByteArray(static_cast<jsize>(length));
    if (!array) return false;
    env->SetByteArrayRegion(array, 0, static_cast<jsize>(length), reinterpret_cast<const jbyte*>(tiff));
    env->SetObjectArrayElement(target, 0, array);
    return !env->ExceptionCheck();
}

// The first pass inspects dimensions before Kotlin allocates a bounded ARGB bitmap.
// The second pass decodes into it and optionally extracts Exif from the same file.
bool readJxl(JNIEnv* env, const Input& in, Pixels* out, jobjectArray metadata, uint32_t& w, uint32_t& h) {
    Pool pool(JxlThreadParallelRunnerCreate(nullptr, workers), JxlThreadParallelRunnerDestroy);
    Owner<JxlDecoder, JxlDecoderDestroy> decoder(JxlDecoderCreate(nullptr), JxlDecoderDestroy);
    auto dec = decoder.get();
    int events = JXL_DEC_BASIC_INFO;
    if (out) events |= JXL_DEC_COLOR_ENCODING | JXL_DEC_FULL_IMAGE;
    if (metadata) events |= JXL_DEC_BOX | JXL_DEC_BOX_COMPLETE;
    if (!pool || !dec || JxlDecoderSubscribeEvents(dec, events) != JXL_DEC_SUCCESS ||
        JxlDecoderSetParallelRunner(dec, JxlThreadParallelRunner, pool.get()) != JXL_DEC_SUCCESS ||
        JxlDecoderSetCms(dec, *JxlGetDefaultCms()) != JXL_DEC_SUCCESS ||
        JxlDecoderSetUnpremultiplyAlpha(dec, JXL_TRUE) != JXL_DEC_SUCCESS ||
        JxlDecoderSetDecompressBoxes(dec, JXL_TRUE) != JXL_DEC_SUCCESS ||
        JxlDecoderSetInput(dec, in.bytes, in.size) != JXL_DEC_SUCCESS) return false;
    JxlDecoderCloseInput(dec);
    std::vector<uint8_t> box;
    bool frame = false;
    for (;;) {
        switch (JxlDecoderProcessInput(dec)) {
            case JXL_DEC_BASIC_INFO: {
                JxlBasicInfo info{};
                if (JxlDecoderGetBasicInfo(dec, &info) != JXL_DEC_SUCCESS || info.have_animation) return false;
                w = info.xsize; h = info.ysize;
                if (!out) return true;
                if (w != out->info.width || h != out->info.height) return false;
                break;
            }
            case JXL_DEC_COLOR_ENCODING: {
                JxlColorEncoding srgb;
                JxlColorEncodingSetToSRGB(&srgb, JXL_FALSE);
                if (JxlDecoderSetOutputColorProfile(dec, &srgb, nullptr, 0) != JXL_DEC_SUCCESS) return false;
                break;
            }
            case JXL_DEC_NEED_IMAGE_OUT_BUFFER: {
                if (!out || out->info.stride != w * 4) return false;
                const JxlPixelFormat format{4, JXL_TYPE_UINT8, JXL_NATIVE_ENDIAN, 0};
                if (JxlDecoderSetImageOutBuffer(dec, &format, out->data, static_cast<size_t>(out->info.stride) * h) != JXL_DEC_SUCCESS) return false;
                break;
            }
            case JXL_DEC_FULL_IMAGE:
                frame = true;
                break;
            case JXL_DEC_BOX: {
                JxlBoxType type;
                if (JxlDecoderGetBoxType(dec, type, JXL_TRUE) != JXL_DEC_SUCCESS) return false;
                if (memcmp(type, "Exif", 4) == 0) {
                    box.resize(maxExif + 4);
                    if (JxlDecoderSetBoxBuffer(dec, box.data(), box.size()) != JXL_DEC_SUCCESS) return false;
                }
                break;
            }
            case JXL_DEC_BOX_COMPLETE:
                if (!box.empty()) {
                    size_t n = box.size() - JxlDecoderReleaseBoxBuffer(dec);
                    if (n < 4) return false;
                    uint32_t offset = uint32_t(box[0]) << 24 | uint32_t(box[1]) << 16 | uint32_t(box[2]) << 8 | box[3];
                    if (offset > n - 4 || !putExif(env, metadata, box.data() + 4 + offset, n - 4 - offset)) return false;
                    box.clear();
                }
                break;
            case JXL_DEC_SUCCESS: return frame;
            default: return false;
        }
    }
}

bool readAvif(JNIEnv* env, const Input& in, Pixels* out, jobjectArray metadata, uint32_t& w, uint32_t& h) {
    Owner<avifDecoder, avifDecoderDestroy> dec(avifDecoderCreate(), avifDecoderDestroy);
    if (!dec) return false;
    dec->maxThreads = workers;
    dec->ignoreXMP = AVIF_TRUE;
    if (avifDecoderSetIOMemory(dec.get(), in.bytes, in.size) != AVIF_RESULT_OK ||
        avifDecoderParse(dec.get()) != AVIF_RESULT_OK || dec->imageCount != 1) return false;
    auto img = dec->image;
    w = img->width; h = img->height;
    if (metadata && img->exif.size) {
        size_t offset;
        if (avifGetExifTiffHeaderOffset(img->exif.data, img->exif.size, &offset) != AVIF_RESULT_OK ||
            offset >= img->exif.size || !putExif(env, metadata, img->exif.data + offset, img->exif.size - offset)) return false;
    }
    if (!out) return true;
    // Prefer Android's color-managed decoder for external AVIF. This fallback handles SDR stills.
    if (img->transformFlags || img->icc.size || img->gainMap ||
        (img->colorPrimaries != AVIF_COLOR_PRIMARIES_BT709 && img->colorPrimaries != AVIF_COLOR_PRIMARIES_UNSPECIFIED) ||
        (img->transferCharacteristics != AVIF_TRANSFER_CHARACTERISTICS_SRGB && img->transferCharacteristics != AVIF_TRANSFER_CHARACTERISTICS_UNSPECIFIED) ||
        w != out->info.width || h != out->info.height || avifDecoderNextImage(dec.get()) != AVIF_RESULT_OK) return false;
    avifRGBImage rgb;
    avifRGBImageSetDefaults(&rgb, img);
    rgb.depth = 8;
    rgb.format = AVIF_RGB_FORMAT_RGBA;
    rgb.pixels = static_cast<uint8_t*>(out->data);
    rgb.rowBytes = out->info.stride;
    return avifImageYUVToRGB(img, &rgb) == AVIF_RESULT_OK;
}
}

extern "C" JNIEXPORT jboolean JNICALL Java_dev_piczipto_android_processing_codec_ModernCodecs_encodeNative(
    JNIEnv* env, jobject, jobject bitmap, jint fd, jboolean jxl, jint quality, jint effort, jboolean fullChroma, jbyteArray metadata) {
    try {
        Pixels pixels(env, bitmap);
        if (!pixels.data || quality < 1 || quality > 100 || effort < 1 || effort > 9) return false;
        std::vector<uint8_t> tiff;
        if (metadata) {
            tiff.resize(env->GetArrayLength(metadata));
            env->GetByteArrayRegion(metadata, 0, tiff.size(), reinterpret_cast<jbyte*>(tiff.data()));
            if (env->ExceptionCheck()) return false;
        }
        int duplicate = dup(fd);
        if (duplicate < 0) return false;
        std::unique_ptr<FILE, decltype(&fclose)> file(fdopen(duplicate, "wb"), fclose);
        if (!file) { close(duplicate); return false; }
        bool ok = jxl ? writeJxl(file.get(), pixels, quality, effort, tiff) :
            writeAvif(file.get(), pixels, quality, effort, fullChroma, tiff);
        return ok && fflush(file.get()) == 0 && !ferror(file.get());
    } catch (...) { return false; }
}

extern "C" JNIEXPORT jlong JNICALL Java_dev_piczipto_android_processing_codec_ModernCodecs_readNative(
    JNIEnv* env, jobject, jint fd, jboolean jxl, jobject bitmap, jobjectArray metadata) {
    try {
        Input input(fd);
        if (!input.bytes) return 0;
        std::unique_ptr<Pixels> pixels;
        if (bitmap) {
            pixels = std::make_unique<Pixels>(env, bitmap);
            if (!pixels->data) return 0;
        }
        uint32_t w = 0, h = 0;
        bool ok = jxl ? readJxl(env, input, pixels.get(), metadata, w, h) : readAvif(env, input, pixels.get(), metadata, w, h);
        if (!ok || !w || !h || w > 65500 || h > 65500) return 0;
        if (pixels) {
            // Android draws premultiplied pixels. Flatten straight alpha on white just as the renderer does.
            for (unsigned y = 0; y < h; ++y) {
                auto row = static_cast<uint8_t*>(pixels->data) + static_cast<size_t>(y) * pixels->info.stride;
                for (unsigned x = 0; x < w; ++x) {
                    auto p = row + 4*x;
                    if (p[3] == 255) continue;
                    for (int c = 0; c < 3; ++c) p[c] = (p[c] * p[3] + 127) / 255 + 255 - p[3];
                    p[3] = 255;
                }
            }
        }
        return (static_cast<jlong>(w) << 32) | h;
    } catch (...) { return 0; }
}
