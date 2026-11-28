package dev.piczipto.android.metadata

import androidx.exifinterface.media.ExifInterface
import androidx.exifinterface.media.ExifInterface.*
import java.io.File

// Capture facts survive resizing. Thumbnail offsets, maker notes, old geometry and
// pixel-dependent fields such as focus-point positions do not describe the rendered JPG.
private val captureTags = listOf(
    TAG_DATETIME_ORIGINAL, TAG_DATETIME_DIGITIZED, TAG_DATETIME,
    TAG_OFFSET_TIME_ORIGINAL, TAG_OFFSET_TIME_DIGITIZED, TAG_OFFSET_TIME,
    TAG_SUBSEC_TIME_ORIGINAL, TAG_SUBSEC_TIME_DIGITIZED, TAG_SUBSEC_TIME,
    TAG_GPS_DATESTAMP, TAG_GPS_TIMESTAMP,
    TAG_MAKE, TAG_MODEL, TAG_LENS_MAKE, TAG_LENS_MODEL, TAG_LENS_SPECIFICATION,
    TAG_FOCAL_LENGTH, TAG_FOCAL_LENGTH_IN_35MM_FILM, TAG_DIGITAL_ZOOM_RATIO,
    TAG_PHOTOGRAPHIC_SENSITIVITY, TAG_SENSITIVITY_TYPE, TAG_STANDARD_OUTPUT_SENSITIVITY,
    TAG_RECOMMENDED_EXPOSURE_INDEX, TAG_ISO_SPEED,
    TAG_EXPOSURE_TIME, TAG_F_NUMBER, TAG_EXPOSURE_BIAS_VALUE, TAG_EXPOSURE_PROGRAM,
    TAG_EXPOSURE_MODE, TAG_SHUTTER_SPEED_VALUE, TAG_APERTURE_VALUE, TAG_MAX_APERTURE_VALUE,
    TAG_METERING_MODE, TAG_FLASH, TAG_WHITE_BALANCE, TAG_LIGHT_SOURCE, TAG_BRIGHTNESS_VALUE,
    TAG_SUBJECT_DISTANCE, TAG_SCENE_CAPTURE_TYPE
)

private val positionTags = listOf(
    TAG_GPS_LATITUDE_REF, TAG_GPS_LATITUDE, TAG_GPS_LONGITUDE_REF, TAG_GPS_LONGITUDE,
    TAG_GPS_ALTITUDE_REF, TAG_GPS_ALTITUDE,
    TAG_GPS_MAP_DATUM, TAG_GPS_H_POSITIONING_ERROR, TAG_GPS_DOP, TAG_GPS_MEASURE_MODE,
    TAG_GPS_IMG_DIRECTION_REF, TAG_GPS_IMG_DIRECTION, TAG_GPS_TRACK_REF, TAG_GPS_TRACK,
    TAG_GPS_SPEED_REF, TAG_GPS_SPEED
)

internal fun ExifInterface.captureAttributes(hasPosition: Boolean): Map<String, String> = buildMap {
    for (tag in if (hasPosition) captureTags + positionTags else captureTags) {
        // ExifInterface synthesizes some compatibility defaults even for files without EXIF.
        if (tag == TAG_LIGHT_SOURCE || tag == TAG_DATETIME) {
            if ((getAttributeRange(tag)?.first() ?: -1L) < 0) continue
        }
        getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { put(tag, it) }
    }
}

internal fun writeCaptureExif(file: File, attributes: Map<String, String>, width: Int, height: Int) {
    if (attributes.isEmpty()) return
    ExifInterface(file).apply {
        setAttribute(TAG_LIGHT_SOURCE, null)
        attributes.forEach { (tag, value) -> setAttribute(tag, value) }
        // Both encoders receive upright SDR/sRGB pixels, including any added frame.
        setAttribute(TAG_ORIENTATION, ORIENTATION_NORMAL.toString())
        setAttribute(TAG_IMAGE_WIDTH, width.toString())
        setAttribute(TAG_IMAGE_LENGTH, height.toString())
        setAttribute(TAG_PIXEL_X_DIMENSION, width.toString())
        setAttribute(TAG_PIXEL_Y_DIMENSION, height.toString())
        setAttribute(TAG_COLOR_SPACE, "1")
        saveAttributes()
    }
}

// AndroidX serializes the selected tags into JPEG APP1. AVIF and JXL accept the
// same TIFF payload, each with its own container framing. Build it once per photo.
internal fun captureTiff(scratchDir: File, attributes: Map<String, String>, width: Int, height: Int): ByteArray? {
    if (attributes.isEmpty()) return null
    val file = File.createTempFile("exif-", ".jpg", scratchDir)
    try {
        val shell = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
        try { file.outputStream().use { check(shell.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it)) } }
        finally { shell.recycle() }
        writeCaptureExif(file, attributes, width, height)
        java.io.DataInputStream(file.inputStream().buffered()).use { input ->
            check(input.readUnsignedShort() == 0xffd8)
            while (true) {
                val marker = input.readUnsignedShort()
                check(marker in 0xffc0..0xfffe && marker != 0xffda && marker != 0xffd9) { "EXIF-Daten fehlen im Export." }
                val segment = ByteArray(input.readUnsignedShort() - 2)
                input.readFully(segment)
                if (marker == 0xffe1 && segment.size > 6 && String(segment, 0, 6, Charsets.US_ASCII) == "Exif\u0000\u0000")
                    return segment.copyOfRange(6, segment.size)
            }
        }
    } finally { file.delete() }
}
