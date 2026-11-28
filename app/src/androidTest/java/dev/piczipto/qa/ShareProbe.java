package dev.piczipto.qa;

import android.app.Activity;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.widget.TextView;

import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Independent sender/recipient UID for exercising grants through the Android chooser. */
public class ShareProbe extends Activity {
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 1) finish();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null && "dev.piczipto.qa.SEND".equals(getIntent().getAction())) return;
        TextView status = new TextView(this);
        setContentView(status);
        new Thread(() -> {
            try {
                if ("dev.piczipto.qa.SEND".equals(getIntent().getAction())) sendFixture();
                else {
                    ArrayList<String> names = new ArrayList<>();
                    String report = verifyReceived(names);
                    runOnUiThread(() -> {
                        status.setText(report);
                        status.setContentDescription(String.join(" | ", names));
                    });
                }
            } catch (Exception failure) { runOnUiThread(() -> status.setText("QA failed: " + failure.getClass().getSimpleName())); }
        }).start();
    }

    private void sendFixture() throws Exception {
        int count = getIntent().getIntExtra("qaCount", 1);
        boolean captureExif = getIntent().getBooleanExtra("qaCaptureExif", false);
        String type = getIntent().getStringExtra("qaOutputType");
        getPreferences(MODE_PRIVATE).edit().putBoolean("captureExif", captureExif)
                .putString("outputType", type == null ? "image/jpeg" : type).apply();
        ArrayList<Uri> streams = new ArrayList<>();
        Uri first = getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
        streams.add(first);
        for (int i = 1; i < count; i++) {
            ContentValues values = new ContentValues();
            values.put("_display_name", getIntent().getStringExtra("qaPrefix") + "-" + i + ".jpg");
            values.put("mime_type", "image/jpeg");
            values.put("relative_path", "Pictures/PicZipTo-QA");
            if (captureExif) values.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            Bitmap sample = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888);
            sample.eraseColor(fixtureColor(i));
            Canvas canvas = new Canvas(sample);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Color.WHITE);
            paint.setTextSize(36f);
            for (int y = 80; y < 1300; y += 64) {
                canvas.drawLine(32, y, 3400, y, paint);
                canvas.drawText("PicZipTo " + i, 40, y-5, paint);
            }
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (!sample.compress(Bitmap.CompressFormat.JPEG, 96, out)) throw new IllegalStateException();
            } finally { sample.recycle(); }
            if (captureExif) {
                try (ParcelFileDescriptor fd = getContentResolver().openFileDescriptor(uri, "rw")) {
                    ExifInterface exif = new ExifInterface(fd.getFileDescriptor());
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, fixtureTime(i));
                    exif.setAttribute(ExifInterface.TAG_MODEL, "QA-" + i);
                    exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "S");
                    exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, "1/1," + i + "/1,0/1");
                    exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E");
                    exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "2/1,0/1,0/1");
                    exif.saveAttributes();
                }
                ContentValues ready = new ContentValues();
                ready.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, ready, null, null);
            }
            streams.add(uri);
        }
        Intent send = new Intent(count > 1 ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND)
                .setType(getIntent().getType()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (count > 1) send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams);
        else send.putExtra(Intent.EXTRA_STREAM, first);
        ClipData clip = ClipData.newRawUri("fixtures", first);
        for (int i = 1; i < count; i++) clip.addItem(new ClipData.Item(streams.get(i)));
        send.setClipData(clip);
        Intent chooser = Intent.createChooser(send, null);
        chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new ComponentName[]{
                new ComponentName("dev.piczipto.android.debug", "dev.piczipto.android.MainActivity")});
        runOnUiThread(() -> startActivityForResult(chooser, 1));
    }

    private static int fixtureColor(int index) {
        return Color.rgb(48 + index % 5 * 32, 48 + index / 5 % 8 * 20, 140);
    }

    private static String fixtureTime(int index) {
        return String.format(Locale.ROOT, "2001:02:03 04:05:%02d", index);
    }

    private void checkCaptureExif(Uri uri, int index) throws Exception {
        try (InputStream stream = getContentResolver().openInputStream(uri)) {
            ExifInterface exif = new ExifInterface(stream);
            float[] coords = new float[2];
            double latitude = index == 0 ? 1.2 : -(1 + index / 60.0);
            double longitude = index == 0 ? -2.5 : 2.0;
            if (!exif.getLatLong(coords) || Math.abs(coords[0] - latitude) > 0.00001
                    || Math.abs(coords[1] - longitude) > 0.00001) throw new IllegalStateException("GPS " + index);
            String timestamp = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
            if (index == 0 ? timestamp != null : !fixtureTime(index).equals(timestamp)
                    || !("QA-" + index).equals(exif.getAttribute(ExifInterface.TAG_MODEL))) {
                throw new IllegalStateException("capture " + index);
            }
        }
    }

    private String verifyReceived(List<String> names) throws Exception {
        Intent intent = getIntent();
        boolean multi = Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction());
        List<Uri> uris = multi ? intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                : Collections.singletonList(intent.getParcelableExtra(Intent.EXTRA_STREAM));
        ClipData clip = intent.getClipData();
        String mime = getPreferences(MODE_PRIVATE).getString("outputType", "image/jpeg");
        String extension = mime.equals("image/jpeg") ? "jpg" : mime.substring(6);
        boolean capture = getPreferences(MODE_PRIVATE).getBoolean("captureExif", false);
        if (!mime.equals(intent.getType()) || clip == null || !clip.getDescription().hasMimeType(mime) || uris == null || clip.getItemCount() != uris.size()
                || new HashSet<>(uris).size() != uris.size()) throw new IllegalStateException("attachments");
        String firstHash = "";
        for (int i = 0; i < uris.size(); i++) {
            Uri uri = uris.get(i);
            if (!mime.equals(getContentResolver().getType(uri))) throw new IllegalStateException("MIME");
            if (capture && mime.equals("image/jpeg")) checkCaptureExif(uri, i);
            if (capture && !mime.equals("image/jpeg")) {
                // Host-side ExifTool reads these synthetic attachments across the actual URI grant.
                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(new File(getCacheDir(), "qa-received-" + i + "." + extension))) {
                    byte[] buffer = new byte[65536];
                    for (int n; (n = in.read(buffer)) != -1;) out.write(buffer, 0, n);
                }
            }
            if (!uri.equals(clip.getItemAt(i).getUri()) || !"dev.piczipto.android.exports".equals(uri.getAuthority()))
                throw new IllegalStateException("grant");
            try (Cursor row = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (row == null || !row.moveToFirst()) throw new IllegalStateException("display name");
                String name = row.getString(0);
                if (!name.endsWith("." + extension) || !name.equals(uri.getLastPathSegment()) || names.contains(name)) throw new IllegalStateException("attachment name");
                names.add(name);
            }
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (mime.equals("image/jxl") && !android.graphics.ImageDecoder.isMimeTypeSupported(mime)) {
                    byte[] header = new byte[12];
                    new java.io.DataInputStream(in).readFully(header);
                    boolean raw = header[0] == (byte) 0xff && header[1] == 0x0a;
                    if (!raw && !(header[4] == 'J' && header[5] == 'X' && header[6] == 'L' && header[7] == ' '))
                        throw new IllegalStateException("JXL signature");
                } else {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    Bitmap image = BitmapFactory.decodeStream(in, null, options);
                    if (image == null || !mime.equals(options.outMimeType)) throw new IllegalStateException("JPG");
                    if (i > 0) {
                        int actual = image.getPixel(image.getWidth()/2, image.getHeight()/2);
                        int expected = fixtureColor(i);
                        if (Math.abs(Color.red(actual)-Color.red(expected)) > 8 || Math.abs(Color.green(actual)-Color.green(expected)) > 8)
                            throw new IllegalStateException("order");
                    }
                    image.recycle();
                }
            }
            if (i == 0) {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    byte[] buf = new byte[8192];
                    for (int n; (n = in.read(buf)) != -1;) digest.update(buf, 0, n);
                }
                StringBuilder hash = new StringBuilder();
                for (byte b : digest.digest()) hash.append(String.format(Locale.ROOT, "%02x", b));
                firstHash = hash.toString();
            }
        }
        return multi ? "QA " + uris.size() + " " + extension.toUpperCase(Locale.ROOT) + " " + firstHash : "QA " + firstHash;
    }
}
