package com.splitsheet.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.splitsheet.app.MainActivity
import com.splitsheet.app.data.SplitSheetDatabase
import java.io.File
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real app UI (seeded with the built-in demo ledger) and writes PNGs to
 * app/build/screenshots. Run with: ./gradlew :app:testDebugUnitTest --tests "*ScreenshotTest*"
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ScreenshotTest {

    // Runs before the activity launches: each Robolectric test gets a fresh app sandbox,
    // so drop any database handle cached by a previous test.
    @get:Rule(order = 0)
    val resetDatabase = object : ExternalResource() {
        override fun before() {
            runCatching {
                SplitSheetDatabase::class.java.getDeclaredField("instance")
                    .apply { isAccessible = true }
                    .set(null, null)
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val outDir = File(System.getProperty("screenshot.dir") ?: "build/screenshots").apply { mkdirs() }

    private fun waitForLedger() {
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText("Monthly Apartment Rent", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    /** Draws every attached window (the app plus any open sheet or dialog) into one image. */
    private fun snap(name: String) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        var saved = false
        compose.runOnUiThread {
            val roots = attachedRootViews().filter { it.isShown && it.width > 0 && it.height > 0 }
                .ifEmpty { listOf(compose.activity.window.decorView) }
            val w = roots.maxOf { it.width }
            val h = roots.maxOf { it.height }
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            roots.forEach { v ->
                val loc = IntArray(2).also { v.getLocationOnScreen(it) }
                canvas.save()
                canvas.translate(loc[0].toFloat(), loc[1].toFloat())
                v.draw(canvas)
                canvas.restore()
            }
            File(outDir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            saved = true
        }
        println("Screenshot $name saved=$saved -> ${File(outDir, "$name.png").absolutePath}")
    }

    @Suppress("UNCHECKED_CAST")
    private fun attachedRootViews(): List<View> = runCatching {
        val wmgClass = Class.forName("android.view.WindowManagerGlobal")
        val wmg = wmgClass.getMethod("getInstance").invoke(null)
        val field = wmgClass.getDeclaredField("mViews").apply { isAccessible = true }
        (field.get(wmg) as List<View>).toList()
    }.getOrElse {
        println("Could not list windows: $it")
        emptyList()
    }

    @Test
    fun a_ledger() {
        waitForLedger()
        snap("01-ledger")
    }

    @Test
    fun b_byPerson() {
        waitForLedger()
        compose.onNodeWithTag("tab_by_person").performScrollTo().performClick()
        // The selected tab is persisted to DataStore on a background thread; give it time to land.
        repeat(10) {
            Thread.sleep(300)
            compose.waitForIdle()
        }
        snap("02-by-person")
    }

    @Test
    fun c_settleUp() {
        waitForLedger()
        compose.onNodeWithText("Settle up").performClick()
        snap("03-settle-up")
    }

    @Test
    fun d_expenseDetail() {
        waitForLedger()
        compose.onAllNodesWithText("Monthly Apartment Rent", substring = true)[0].performClick()
        snap("04-expense-detail")
    }

    @Test
    @Config(qualifiers = "+night")
    fun e_ledgerDark() {
        waitForLedger()
        snap("05-ledger-dark")
    }
}
