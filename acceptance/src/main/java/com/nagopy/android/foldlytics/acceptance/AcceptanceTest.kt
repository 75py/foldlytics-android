package com.nagopy.android.foldlytics.acceptance

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** One test per thing a person can do with the app. Every step leaves a screenshot. */
@RunWith(AndroidJUnit4::class)
class AcceptanceTest {
    @get:Rule
    val testName = TestName()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private var shots = 0

    /** On a failure, keep what was on the screen and what the app logged. */
    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) {
            screenshot("failed")
            device.dumpWindowHierarchy(output("screen.xml"))
            output("log.txt").writeText(
                device.executeShellCommand("logcat -d -s AgeSignal ActivityTaskManager AndroidRuntime"),
            )
        }
    }

    /** A fresh install without usage access, on a narrow (cover) screen. */
    @Before
    fun startFresh() {
        device.wakeUp()
        device.executeShellCommand("logcat -c")
        device.executeShellCommand("pm clear $APP")
        device.executeShellCommand("appops set $APP GET_USAGE_STATS default")
        device.pressHome()
    }

    @After
    fun cleanUp() {
        device.executeShellCommand("wm size reset")
        device.executeShellCommand("wm density reset")
    }

    @Test
    fun explainsDataUseBeforeOpeningUsageAccessSettings() {
        openApp()
        find(By.text("Usage access is required"))
        find(By.text("Review details")).click()
        find(By.text("How usage data is handled"))
        screenshot("disclosure")
        find(By.text("Agree and continue")).click()
        assertTrue("Settings did not open", device.wait(Until.hasObject(By.pkg(SETTINGS).depth(0)), TIMEOUT))
        screenshot("settings")
    }

    @Test
    fun showsUsageOnTheCoverAndInnerScreens() {
        allowUsageAccess()
        openApp()
        find(By.text("Cover"))
        scrollTo("Usage summary")
        screenshot("cover")
        switchToInnerScreen()
        screenshot("inner")
        // The seconds spent on the cover screen above are counted.
        find(By.desc(USED_ON_COVER))
    }

    @Test
    fun periodCanBeChanged() {
        allowUsageAccess()
        openApp()
        find(By.text("24 hours")).click()
        find(By.text("7 days")).click()
        find(By.textStartsWith("Analyzed range (7 days)"))
        screenshot("7-days")
    }

    @Test
    fun summaryCanBeShared() {
        allowUsageAccess()
        openApp()
        // There is nothing to share until some usage is recorded.
        Thread.sleep(USE)
        switchToInnerScreen()
        find(By.desc(USED_ON_COVER))
        find(By.descStartsWith("Share usage summary")).click()
        find(By.text("Share image"))
        screenshot("preview")
        find(By.text("Share image")).click()
        assertTrue("The share sheet did not open", device.wait(Until.hasObject(By.pkg(SHARE_SHEET)), TIMEOUT))
        screenshot("share-sheet")
    }

    @Test
    fun widgetShowsUsageAndOpensTheApp() {
        allowUsageAccess()
        openApp()
        Thread.sleep(USE)
        openApp() // Reads the seconds above.
        device.pressHome()
        appIcon().longClick()
        find(By.text("Widgets")).click()
        find(By.text(WIDGET)).click()
        screenshot("picker")
        find(By.text("Add")).click()
        device.pressHome()
        // All usage so far was on the cover screen.
        val widget = By.pkg(APP).text(Pattern.compile("0(\\.0)?%"))
        find(widget)
        screenshot("placed")
        find(widget).click()
        find(By.pkg(APP).text("Analysis period"))
        screenshot("tapped")
    }

    /** The app's icon in the launcher's app list. */
    private fun appIcon(): UiObject2 {
        device.waitForIdle()
        device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4, device.displayWidth / 2, device.displayHeight / 8, 20)
        val icon = By.text("Foldlytics").clickable(true)
        if (!device.wait(Until.hasObject(icon), SHORT)) {
            device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.hasObject(icon))
        }
        return find(icon)
    }

    @Test
    fun menuScreensOpen() {
        allowUsageAccess()
        openApp()
        for (item in listOf("Posture diagnostics", "Adjust fold detection")) {
            openMenu(item)
            find(By.desc("Open menu"))
            find(By.text(item))
            screenshot(item.replace(' ', '-'))
        }
        openMenu("Open source licenses")
        find(By.textContains("Activity"))
        screenshot("licenses")
        device.pressBack()
        openMenu("Save all-time CSV")
        assertTrue("The file picker did not open", device.wait(Until.gone(By.pkg(APP).depth(0)), TIMEOUT))
        screenshot("save-csv")
    }

    /** A foldable's inner screen: over 600 dp wide. */
    private fun switchToInnerScreen() {
        device.executeShellCommand("wm size 1840x2208")
        device.executeShellCommand("wm density 420")
        openApp()
        find(By.text("Inner"))
    }

    private fun openMenu(item: String) {
        find(By.desc("Open menu")).click()
        find(By.text(item)).click()
    }

    private fun allowUsageAccess() = device.executeShellCommand("appops set $APP GET_USAGE_STATS allow")

    private fun openApp() {
        val intent = instrumentation.context.packageManager.getLaunchIntentForPackage(APP)
        assertNotNull("$APP has no launcher icon", intent)
        instrumentation.context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
        find(By.pkg(APP).text("Foldlytics"))
    }

    private fun scrollTo(text: String): UiObject2 {
        if (!device.hasObject(By.text(text))) {
            // Nothing scrolls when everything fits on the screen.
            device.wait(Until.findObject(By.pkg(APP).scrollable(true)), SHORT)
                ?.scrollUntil(Direction.DOWN, Until.hasObject(By.text(text)))
        }
        return find(By.text(text))
    }

    private fun find(selector: BySelector): UiObject2 {
        val found = device.wait(Until.findObject(selector), TIMEOUT)
        assertNotNull("Not on the screen: $selector", found)
        return found
    }

    private fun screenshot(step: String) {
        device.waitForIdle()
        Thread.sleep(SETTLE) // Rotation, switches and tiles are drawn a little later.
        device.takeScreenshot(output("%02d-%s.png".format(++shots, step)), 0.5f, 90)
    }

    /** Gradle copies this directory to acceptance/build/outputs. */
    private fun output(name: String): File {
        @Suppress("DEPRECATION")
        val dir = File(instrumentation.context.externalMediaDirs.first(), "additional_test_output")
        dir.mkdirs()
        return File(dir, "${testName.methodName}-$name")
    }

    private companion object {
        const val APP = "com.nagopy.android.foldlytics"
        const val WIDGET = "Display usage summary"
        const val SHARE_SHEET = "com.android.intentresolver"
        const val SETTINGS = "com.android.settings"
        val USED_ON_COVER: Pattern = Pattern.compile("24 hours: cover (?!0s).*")
        const val USE = 3_000L
        const val SETTLE = 1_500L
        const val SHORT = 3_000L
        const val TIMEOUT = 20_000L
    }
}
