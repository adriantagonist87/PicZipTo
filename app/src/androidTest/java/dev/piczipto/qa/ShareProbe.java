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
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView status = new TextView(this);
        setContentView(status);
        Uri uri = getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
        if ("dev.piczipto.qa.SEND".equals(getIntent().getAction())) {
            Intent send = new Intent(Intent.ACTION_SEND).setType(getIntent().getType())
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(android.content.ClipData.newRawUri("fixture", uri));
            startActivity(Intent.createChooser(send, null));
            finish();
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
