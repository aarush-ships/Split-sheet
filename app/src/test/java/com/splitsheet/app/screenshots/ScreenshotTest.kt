package com.splitsheet.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun waitForLedger() {
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText("Monthly Apartment Rent", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    /** Captures every window (app + any open sheet) and stacks them into one image. */
    private fun snap(name: String) {
        compose.waitForIdle()
        Thread.sleep(300)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        val roots = compose.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        val bitmaps = roots.indices.mapNotNull { i ->
            runCatching {
                compose.onAllNodes(isRoot(), useUnmergedTree = true)[i].captureToImage().asAndroidBitmap()
            }.getOrNull()
        }
        if (bitmaps.isEmpty()) return
        val w = bitmaps.maxOf { it.width }
        val h = bitmaps.maxOf { it.height }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        bitmaps.forEach { b -> canvas.drawBitmap(b, 0f, (h - b.height).toFloat(), null) }
        File(outDir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun a_ledger() {
        waitForLedger()
        snap("01-ledger")
    }

    @Test
    fun b_byPerson() {
        waitForLedger()
        compose.onNodeWithTag("tab_by_person").performClick()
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
