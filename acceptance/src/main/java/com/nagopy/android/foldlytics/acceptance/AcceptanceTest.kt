package com.nagopy.android.foldlytics.acceptance

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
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
import kotlin.math.abs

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
            // Without a screenshot, the rest still says what went wrong.
            runCatching { screenshot("failed") }
            device.dumpWindowHierarchy(output("screen.xml"))
            output("log.txt").writeText(
                device.executeShellCommand("logcat -d -s AgeSignal ActivityManager ActivityTaskManager AndroidRuntime"),
            )
        }
    }

    /** A fresh install without usage access, on a narrow (cover) screen. */
    @Before
    fun startFresh() {
        device.wakeUp()
        device.executeShellCommand("logcat -c")
        device.executeShellCommand("pm clear $APP")
        // With the widget on the home screen, Android starts the cleared app again at once. Opening it
        // during that start once ended in Android killing the process.
        device.executeShellCommand("am force-stop $APP")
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
        tap(By.text("Review details"))
        find(By.text("How usage data is handled"))
        screenshot("disclosure")
        tap(By.text("Agree and continue"))
        find(By.pkg(SETTINGS).text("Permit access to app usage data"))
        find(By.pkg(SETTINGS).text("Foldlytics"))
        screenshot("settings")
    }

    @Test
    fun showsUsageOnTheCoverAndInnerScreens() {
        allowUsageAccess()
        openApp()
        find(ON_COVER)
        scrollTo("Usage summary")
        recordUsageOnCover()
        screenshot("cover")
        switchToInnerScreen()
        find(By.desc(USED_ON_COVER))
        screenshot("inner")
    }

    @Test
    fun periodCanBeChanged() {
        allowUsageAccess()
        openApp()
        tap(By.text("24 hours"))
        tap(By.text("7 days"))
        find(By.textStartsWith("Analyzed range (7 days)"))
        screenshot("7-days")
    }

    @Test
    fun summaryCanBeShared() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover() // There is nothing to share before that.
        switchToInnerScreen()
        tap(By.descStartsWith("Share usage summary"))
        find(By.text("Share image"))
        screenshot("preview")
        tap(By.text("Share image"))
        assertTrue("The share sheet did not open", device.wait(Until.hasObject(By.pkg(SHARE_SHEET)), TIMEOUT))
        screenshot("share-sheet")
    }

    @Test
    fun widgetShowsUsageAndOpensTheApp() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        device.pressHome()
        appIcon().longClick()
        tap(By.text("Widgets"))
        tap(By.text(WIDGET))
        screenshot("picker")
        tap(By.text("Add"))
        device.pressHome()
        val widget = By.pkg(APP).text(Pattern.compile("\\d+%"))
        val shown = percent(find(widget).text)
        screenshot("placed")
        // The launcher shows a frame for resizing a little later. The first tap would only close it.
        device.pressHome()
        device.waitForIdle()
        tap(widget)
        find(By.pkg(APP).text("Analysis period"))
        // Android keeps the usage of the other tests, so the share is not always 0%. It also
        // moves a little while the app is open.
        val inApp = percent(find(By.desc(Pattern.compile("7 days: cover .*%"))).contentDescription)
        assertTrue("The widget showed $shown%, the app $inApp%", abs(shown - inApp) <= 10)
        screenshot("tapped")
    }

    /** The number before the last percent sign. */
    private fun percent(text: String) = text.substringBeforeLast('%').takeLastWhile { it.isDigit() || it == '.' }.toFloat()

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
        catchLinks()
        openMenu("Privacy policy")
        assertOpensAddress(PRIVACY_POLICY)
        screenshot("privacy-policy")
        device.pressBack()
        openMenu("Save all-time CSV")
        find(By.pkg(FILE_PICKER).text(Pattern.compile("Foldlytics-.*\\.csv")))
        find(By.pkg(FILE_PICKER).text(Pattern.compile("save", Pattern.CASE_INSENSITIVE)))
        screenshot("save-csv")
    }

    /** Uses the app on the cover screen until its summary counts that time. */
    private fun recordUsageOnCover() {
        find(ON_COVER)
        val end = System.currentTimeMillis() + 2 * TIMEOUT
        do {
            assertTrue("The usage was not recorded", System.currentTimeMillis() < end)
            Thread.sleep(USE)
            openApp() // The app reads the usage again when it opens.
        } while (!device.wait(Until.hasObject(By.desc(USED_ON_COVER)), SHORT))
    }

    /** A foldable's inner screen: over 600 dp wide. */
    private fun switchToInnerScreen() {
        device.executeShellCommand("wm size 1840x2208")
        device.executeShellCommand("wm density 420")
        openApp()
        find(ON_INNER)
    }

    private fun openMenu(item: String) {
        tap(By.desc("Open menu"))
        tap(By.text(item))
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

    /** Makes [LinkActivity] the browser. Call it before tapping a link. */
    private fun catchLinks() = device.executeShellCommand(
        "cmd role add-role-holder android.app.role.BROWSER ${instrumentation.context.packageName}",
    )

    private fun assertOpensAddress(address: String) {
        find(By.pkg(instrumentation.context.packageName).text(address))
    }

    /** Finds it again when the screen was redrawn between finding and tapping. */
    private fun tap(selector: BySelector) {
        repeat(3) {
            try {
                return find(selector).click()
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
        find(selector).click()
    }

    private fun find(selector: BySelector): UiObject2 {
        val found = device.wait(Until.findObject(selector), TIMEOUT)
        assertNotNull("Not on the screen: $selector", found)
        return found
    }

    private fun screenshot(step: String) {
        device.waitForIdle()
        Thread.sleep(SETTLE) // Rotation, switches and tiles are drawn a little later.
        val file = output("%02d-%s.png".format(++shots, step))
        assertTrue("No screenshot: $step", device.takeScreenshot(file, 0.5f, 90) && file.length() > 0)
    }

    /** Gradle copies this directory to acceptance/build/outputs. */
    private fun output(name: String): File {
        @Suppress("DEPRECATION")
        val dir = File(instrumentation.context.externalMediaDirs.first(), "additional_test_output")
        dir.mkdirs()
        return File(dir, "${testName.methodName}-$name")
    }

    private companion object {
        const val PRIVACY_POLICY = "https://www.nagopy.com/privacy-policy/"
        const val APP = "com.nagopy.android.foldlytics"
        const val WIDGET = "Display usage summary"
        const val SHARE_SHEET = "com.android.intentresolver"
        const val SETTINGS = "com.android.settings"
        // The state card. The words "Cover" and "Inner" alone are in the summary as well.
        val ON_COVER: BySelector = By.descStartsWith("Current device state: Using the cover display")
        val ON_INNER: BySelector = By.descStartsWith("Current device state: Using the inner display")
        const val FILE_PICKER = "com.google.android.documentsui"
        val USED_ON_COVER: Pattern = Pattern.compile("24 hours: cover (?!0s).*")
        const val USE = 3_000L
        const val SETTLE = 1_500L
        const val SHORT = 3_000L
        const val TIMEOUT = 20_000L
    }
}
