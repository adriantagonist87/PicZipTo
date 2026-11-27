package dev.piczipto.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import dev.piczipto.android.exportphoto.shareJpeg
import dev.piczipto.android.ui.Workspace

class MainActivity : ComponentActivity() {
    private val model: EditorModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receive(intent)
        setContent { Workspace(model) {
            model.result?.let { result ->
                try {
                    startActivity(Intent.createChooser(shareJpeg(this, result.file), null))
                    model.keepShared(result.file)
                }
                catch (_: android.content.ActivityNotFoundException) { model.message = "Kein Ziel zum Teilen verfügbar." }
            }
        } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }
    private fun receive(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) {
            val uri = try {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            } catch (_: android.os.BadParcelableException) { null }
            model.open(uri)
        }
    }
}
