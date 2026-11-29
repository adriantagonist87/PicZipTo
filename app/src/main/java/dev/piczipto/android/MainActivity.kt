package dev.piczipto.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.withResumed
import dev.piczipto.android.exportphoto.shareImages
import dev.piczipto.android.ui.Workspace

class MainActivity : ComponentActivity() {
    private val model: EditorModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receive(intent)
        setContent {
            Workspace(model)
            val page = model.updatePage
            LaunchedEffect(page) {
                if (page != null) lifecycle.withResumed {
                    if (model.updatePage == page) {
                        model.updatePage = null
                        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(page))) }
                        catch (_: android.content.ActivityNotFoundException) { model.message = "Kein Browser zum Öffnen des Releases verfügbar." }
                    }
                }
            }
            val files = model.pendingShare
            LaunchedEffect(files) {
                if (files != null) lifecycle.withResumed {
                    if (model.pendingShare !== files) return@withResumed
                    try {
                        val automatic = model.automaticSession
                        val chooser = Intent.createChooser(shareImages(this@MainActivity, files), null)
                        if (automatic) chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(componentName))
                        startActivity(chooser)
                        model.finishShare(true)
                        if (automatic) {
                            model.clearPhoto()
                            finish()
                        }
                    } catch (_: Exception) {
                        model.finishShare(false)
                        model.message = "Das Android-Teilen-Menü konnte nicht geöffnet werden. Bitte erneut teilen."
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.checkUpdate(false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }
    private fun receive(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE) {
            model.openShared(sharedImages(intent))
        }
    }
}

internal fun sharedImages(intent: Intent): List<Uri> {
    val streams = linkedSetOf<Uri>()
    try {
        if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.filterIsInstance<Uri>()?.let(streams::addAll)
        } else {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(streams::add)
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let(streams::add)
        }
        if (streams.isEmpty()) intent.data?.let(streams::add)
    } catch (_: android.os.BadParcelableException) {
        return emptyList()
    }
    return streams.filter { it.scheme == "content" && !it.authority.isNullOrBlank() }
}
