package dev.piczipto.qa;

import android.app.Activity;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import java.io.InputStream;
import java.security.MessageDigest;

/** Test APK only. Reads an actual temporary grant in a separate application UID. */
public class ShareProbe extends Activity {
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 1) finish();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView status = new TextView(this);
        setContentView(status);
        Uri uri = getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
        if ("dev.piczipto.qa.SEND".equals(getIntent().getAction())) {
            String secondName = getIntent().getStringExtra("qaSecondFilename");
            boolean multiple = secondName != null;
            Intent send = new Intent(multiple ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND)
                    .setType(getIntent().getType()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            android.content.ClipData clip = android.content.ClipData.newRawUri("fixture", uri);
            if (multiple) {
                Uri second;
                android.content.ContentValues values = new android.content.ContentValues();
                values.put("_display_name", secondName);
                values.put("mime_type", "image/jpeg");
                values.put("relative_path", "Pictures/PicZipTo-QA");
                second = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                try (InputStream in = getAssets().open("label.jpg");
                     java.io.OutputStream out = getContentResolver().openOutputStream(second)) {
                    byte[] buffer = new byte[8192];
                    for (int count; (count = in.read(buffer)) != -1; ) out.write(buffer, 0, count);
                } catch (java.io.IOException failure) {
                    getContentResolver().delete(second, null, null);
                    status.setText("QA fixture failed");
                    return;
                }
                send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new java.util.ArrayList<>(java.util.Arrays.asList(uri, second)));
                clip.addItem(new android.content.ClipData.Item(second));
            } else {
                send.putExtra(Intent.EXTRA_STREAM, uri);
            }
            send.setClipData(clip);
            Intent chooser = Intent.createChooser(send, null);
            chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new android.content.ComponentName[]{
                    new android.content.ComponentName("dev.piczipto.android.debug", "dev.piczipto.android.MainActivity")});
            startActivityForResult(chooser, 1);
            return;
        }
        new Thread(() -> {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    byte[] buf = new byte[8192];
                    int count;
                    while ((count = input.read(buf)) != -1) digest.update(buf, 0, count);
                }
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (BitmapFactory.decodeStream(input) == null) throw new IllegalStateException();
                }
                StringBuilder text = new StringBuilder("QA ");
                for (byte b : digest.digest()) text.append(String.format(java.util.Locale.ROOT, "%02x", b));
                runOnUiThread(() -> status.setText(text));
            } catch (Exception failure) { runOnUiThread(() -> status.setText("QA read failed")); }
        }).start();
    }
}
