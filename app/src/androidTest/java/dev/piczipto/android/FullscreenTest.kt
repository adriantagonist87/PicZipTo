package dev.piczipto.android

import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.piczipto.android.profile.ProfileStore
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FullscreenTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ui = inst.uiAutomation

    private fun node(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 12_000
        do {
            val nodes = ArrayDeque<AccessibilityNodeInfo>()
            ui.rootInActiveWindow?.let(nodes::add)
            while (nodes.isNotEmpty()) {
                val item = nodes.removeFirst()
                if (item.packageName?.toString() in setOf("android", "com.android.systemui") &&
                    (item.viewIdResourceName?.endsWith(":id/ok") == true || item.text?.toString() in setOf("Got it", "Verstanden"))) {
                    val r = Rect().also(item::getBoundsInScreen)
                    val now = SystemClock.uptimeMillis()
                    touch(now, MotionEvent.ACTION_DOWN, now, r.exactCenterY(), r.exactCenterX())
                    touch(now, MotionEvent.ACTION_UP, SystemClock.uptimeMillis(), r.exactCenterY(), r.exactCenterX())
                    break
                }
                if (item.isVisibleToUser && ((label !in listOf("Original", "JPG") && item.text?.toString() == label) || item.contentDescription?.toString() == label)) return item
                for (i in 0 until item.childCount) item.getChild(i)?.let(nodes::add)
            }
            SystemClock.sleep(70)
        } while (SystemClock.uptimeMillis() < deadline)
        error("Missing visible control: $label")
    }

    private fun touch(down: Long, action: Int, time: Long, y: Float, vararg xs: Float) {
        val ids = Array(xs.size) { i -> MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        val coords = Array(xs.size) { i -> MotionEvent.PointerCoords().apply { x = xs[i]; this.y = y; pressure = 1f; size = .1f } }
        val event = MotionEvent.obtain(down, time, action, xs.size, ids, coords, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
        try { assertTrue(ui.injectInputEvent(event, true)) } finally { event.recycle() }
    }

    private fun bounds(label: String) = Rect().also { node(label).getBoundsInScreen(it) }

    private fun tap(label: String) {
        val rect = bounds(label)
        val now = SystemClock.uptimeMillis()
        touch(now, MotionEvent.ACTION_DOWN, now, rect.exactCenterY(), rect.exactCenterX())
        touch(now, MotionEvent.ACTION_UP, SystemClock.uptimeMillis(), rect.exactCenterY(), rect.exactCenterX())
    }

    private fun pinch(rect: Rect) {
        val now = SystemClock.uptimeMillis()
        val x = rect.exactCenterX()
        val y = rect.exactCenterY()
        val step = rect.width() / 64f
        touch(now, MotionEvent.ACTION_DOWN, now, y, x - 2*step)
        touch(now, MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            SystemClock.uptimeMillis(), y, x - 2*step, x + 2*step)
        for (span in 3..12) {
            SystemClock.sleep(15)
            touch(now, MotionEvent.ACTION_MOVE, SystemClock.uptimeMillis(), y, x - span*step, x + span*step)
        }
        touch(now, MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            SystemClock.uptimeMillis(), y, x - 12*step, x + 12*step)
        touch(now, MotionEvent.ACTION_UP, SystemClock.uptimeMillis(), y, x - 12*step)
    }

    @Test fun compactSettingsShowEverySectionWithoutScrolling() {
        val app = inst.targetContext
        val store = ProfileStore(app)
        val profile = store.active()
        try {
            store.save(dev.piczipto.android.profile.Profile(name = profile.name))
            ActivityScenario.launch(MainActivity::class.java).use {
                tap("Einstellungen")
                val screen = ui.takeScreenshot()
                val height = screen.height
                screen.recycle()
                for ((tab, last) in listOf("Bild" to "Verfahren", "Stempel" to "PNG-Logo auswählen",
                    "Layout" to "Deckkraft (%)", "Export" to "Dateinamen-Präfix")) {
                    tap(tab)
                    val lastRow = bounds(last)
                    val apply = bounds("Übernehmen")
                    assertTrue(lastRow.bottom <= apply.top)
                    assertTrue(apply.bottom <= height)
                    android.util.Log.i("PicZipToQA", "Settings $tab: apply ends at ${apply.bottom} of $height px")
                }
            }
        } finally { store.save(profile) }
    }

    @Test fun tapPinchAndCloseFromAllThreePictures() {
        val app = inst.targetContext
        val store = ProfileStore(app)
        val previous = store.automaticSharing
        val profile = store.active()
        val file = File.createTempFile("fullscreen-", ".jpg", File(app.cacheDir, "exports").apply { mkdirs() })
        try {
            store.automaticSharing = false
            store.save(dev.piczipto.android.profile.Profile(name = profile.name))
            inst.context.assets.open("label.jpg").use { input -> file.outputStream().use(input::copyTo) }
            val uri = FileProvider.getUriForFile(app, app.packageName + ".exports", file)
            val intent = Intent(app, MainActivity::class.java).setAction(Intent.ACTION_SEND).setType("image/jpeg")
                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ActivityScenario.launch<MainActivity>(intent).use {
                val screen = ui.takeScreenshot()
                val screenBounds = Rect(0, 0, screen.width, screen.height)
                screen.recycle()
                for ((entry, full) in listOf("Fertiges JPG" to "JPG im Vollbild", "Original" to "Original im Vollbild", "JPG" to "JPG im Vollbild")) {
                    if (entry == "Original") tap("Vergleichen")
                    tap(entry)
                    val rect = bounds(full)
                    assertEquals(screenBounds, rect)
                    SystemClock.sleep(if (entry == "Fertiges JPG") 1500 else 300)
                    node(full)
                    val before = ui.takeScreenshot()
                    pinch(rect)
                    SystemClock.sleep(350)
                    val zoomed = node(full)
                    if (android.os.Build.VERSION.SDK_INT >= 30) assertNotEquals("Zoom 100 %", zoomed.stateDescription?.toString())
                    val after = ui.takeScreenshot()
                    try { assertFalse("Pinch must change the actual picture", before.sameAs(after)) }
                    finally { before.recycle(); after.recycle() }
                    tap(full)
                    node("JPG-Vorschau")
                }
            }
        } finally { store.automaticSharing = previous; store.save(profile); file.delete() }
    }
}
