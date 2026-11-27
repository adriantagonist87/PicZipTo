#include <android/bitmap.h>
#include <jni.h>
#include <setjmp.h>
#include <unistd.h>
#include <cstdlib>
#include <cstdio>
#include "lib/jpegli/encode.h"

namespace {
struct ErrorState {
    jpeg_error_mgr api;
    jmp_buf jump;
};

void on_error(j_common_ptr info) {
    longjmp(reinterpret_cast<ErrorState*>(info->err)->jump, 1);
}

// All jump-sensitive writable state lives outside the stack frame containing setjmp.
bool write_jpeg(jpeg_compress_struct* info, ErrorState* error, FILE* stream,
                const AndroidBitmapInfo& image, const unsigned char* pixels,
                JSAMPLE* row, int quality) {
    info->err = jpegli_std_error(&error->api);
    error->api.error_exit = on_error;
    if (setjmp(error->jump)) {
        jpegli_destroy_compress(info);
        return false;
    }
    jpegli_create_compress(info);
    jpegli_stdio_dest(info, stream);
    info->image_width = image.width;
    info->image_height = image.height;
    info->input_components = 3;
    info->in_color_space = JCS_RGB;
    jpegli_set_defaults(info);
    jpegli_set_quality(info, quality, TRUE);
    jpegli_start_compress(info, TRUE);
    while (info->next_scanline < image.height) {
        const auto* rgba = pixels + static_cast<size_t>(info->next_scanline) * image.stride;
        for (unsigned x = 0; x < image.width; ++x) {
            row[3*x] = rgba[4*x];
            row[3*x+1] = rgba[4*x+1];
            row[3*x+2] = rgba[4*x+2];
        }
        jpegli_write_scanlines(info, &row, 1);
    }
    jpegli_finish_compress(info);
    jpegli_destroy_compress(info);
    return true;
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_piczipto_android_processing_codec_Jpegli_encodePixels(
        JNIEnv* env, jobject, jobject bitmap, jint quality, jint fd) {
    AndroidBitmapInfo image{};
    if (AndroidBitmap_getInfo(env, bitmap, &image) != ANDROID_BITMAP_RESULT_SUCCESS ||
        image.format != ANDROID_BITMAP_FORMAT_RGBA_8888 || !image.width || !image.height ||
        image.width > 65500 || image.height > 65500 || quality < 40 || quality > 100) return false;
    const int duplicate = dup(fd);
    if (duplicate < 0) return false;
    FILE* stream = fdopen(duplicate, "wb");
    if (!stream) { close(duplicate); return false; }
    auto* row = static_cast<JSAMPLE*>(malloc(3 * image.width));
    void* pixels = nullptr;
    bool ok = false;
    if (row && AndroidBitmap_lockPixels(env, bitmap, &pixels) == ANDROID_BITMAP_RESULT_SUCCESS) {
        jpeg_compress_struct info{};
        ErrorState err{};
        ok = write_jpeg(&info, &err, stream, image, static_cast<unsigned char*>(pixels), row, quality);
        AndroidBitmap_unlockPixels(env, bitmap);
    }
    free(row);
    return fclose(stream) == 0 && ok;
}
