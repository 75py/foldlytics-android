package com.nagopy.android.foldlytics.acceptance

import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.net.Socket
import java.time.LocalDate
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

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

    /** A fresh install without usage access, on the closed device. */
    @Before
    fun startFresh() {
        fold()
        device.executeShellCommand("logcat -c")
        device.executeShellCommand("pm clear $APP")
        // With the widget on the home screen, Android starts the cleared app again at once. Opening it
        // during that start once ended in Android killing the process.
        device.executeShellCommand("am force-stop $APP")
        device.executeShellCommand("appops set $APP GET_USAGE_STATS default")
        goHome()
        // One second after clearing, Android kills what is left of the app, even if it was opened again.
        Thread.sleep(2_000)
    }

    @After
    fun cleanUp() {
        setLanguage("en-US")
        device.setOrientationNatural()
        device.unfreezeRotation()
        fold()
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0")
    }

    @OldestAndroid
    @Test
    fun explainsDataUseBeforeOpeningUsageAccessSettings() {
        openApp()
        find(By.text("Usage access is required"))
        tap(By.text("Review details"))
        find(By.text("How usage data is handled"))
        screenshot("disclosure")
        tap(By.text("Agree and continue"))
        find(By.pkg(SETTINGS).text(Pattern.compile("Permit access to app usage data|Permit usage access")))
        find(By.pkg(SETTINGS).text("Foldlytics"))
        screenshot("settings")
    }

    @Test
    fun showsUsageOnTheCoverAndInnerScreens() {
        allowUsageAccess()
        openApp()
        find(ON_COVER)
        scrollTo(By.text("Usage summary"))
        recordUsageOnCover()
        screenshot("cover")
        switchToInnerScreen()
        find(By.desc(USED_ON_COVER))
        screenshot("inner")
    }

    @Test
    fun openingIsCountedWithTheAppsUsed() {
        allowUsageAccess()
        openApp()
        openFromHome("Inner-display use per opening")
        val before = sessionCounts()

        useAppOnInnerScreen()
        openApp()
        openFromHome("Inner-display use per opening")
        val after = sessionCounts()
        assertEquals("Uses and openings, before: $before", before.map { it + 1 }, after)
        screenshot("overview")
        scrollTo(By.desc(Pattern.compile("Started .*$INNER_APP, .*")))
        screenshot("longest-uses")
    }

    @Test
    fun appsAreListedByTheDisplayTheyWereUsedOn() {
        allowUsageAccess()
        openApp()
        useApp(COVER_APP_PACKAGE)
        useAppOnInnerScreen()
        openApp()
        openFromHome("Most-used apps")
        scrollTo(appCard(COVER_APP))
        scrollTo(appCard(INNER_APP))
        screenshot("total")

        scrollUpTo(By.desc("Filter apps by their most-used display")).click()
        tap(By.descStartsWith("Apps used longer on the inner display"))
        scrollTo(appCard(INNER_APP))
        assertFalse("$COVER_APP was used on the cover only", device.hasObject(appCard(COVER_APP)))
        screenshot("mostly-inner")

        scrollUpTo(By.descStartsWith("Apps used longer on the cover display")).click()
        scrollTo(appCard(COVER_APP))
        assertFalse("$INNER_APP was used inside only", device.hasObject(appCard(INNER_APP)))
        screenshot("mostly-cover")
    }

    @OldestAndroid
    @Test
    fun periodAndTrendsCanBeChanged() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        choosePeriod("7 days")
        find(By.textStartsWith("Analyzed range (7 days)"))
        // Android 10 itself records an event in 1970.
        val recorded = find(By.textStartsWith("Recorded range:")).text
        assertFalse("The records start too early: $recorded", "1970" in recorded)
        screenshot("7-days")
        scrollTo(By.text("Full-history change (first 30 vs latest 30)"))
        screenshot("inner-share-trend")
        tap(By.desc("Show opens over time"))
        scrollTo(By.text("Opens per observed day"))
        screenshot("opens-trend")

        openApp()
        choosePeriod("Custom")
        find(By.text("Select analysis period"))
        screenshot("custom-dialog")
        tap(By.text("Apply"))
        find(By.textStartsWith("Analyzed range (Custom)"))
        screenshot("custom")
    }

    @Test
    fun foldDetectionCanBeAdjusted() {
        allowUsageAccess()
        openApp()
        openMenu("Adjust fold detection")
        find(By.text("Automatic detection"))
        scrollTo(By.text("Record inner"))
        tap(By.text("Record cover"))
        scrollTo(By.text("Saved"))
        // The device is still closed, so this cannot be the inner display.
        tap(By.text("Record inner"))
        scrollTo(By.textStartsWith("The cover and inner measurements are too similar"))
        screenshot("too-similar")

        unfold()
        scrollTo(By.text("Record inner")).click()
        scrollUpTo(By.text("Device-specific saved values"))
        screenshot("saved")
        scrollTo(By.text("Clear saved values")).click()
        scrollUpTo(By.text("Automatic detection"))
        screenshot("cleared")
    }

    @OldestAndroid
    @Test
    fun recordsStayWhenUsageAccessIsTakenAway() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        device.executeShellCommand("appops set $APP GET_USAGE_STATS default")
        device.executeShellCommand("am force-stop $APP")
        openApp()
        find(By.text("Showing saved data. Usage access is required to sync new data."))
        scrollTo(By.desc(USED_ON_COVER))
        screenshot("saved-data")
    }

    @Test
    fun japaneseIsShown() {
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0 --locales ja-JP")
        allowUsageAccess()
        openApp()
        find(By.text("対象期間"))
        useAppOnInnerScreen()
        openApp()
        find(By.text("対象期間"))
        screenshot("home")
        for (detail in listOf("よく使ったアプリ", "開閉ごとの内側画面利用")) {
            openFromHome(detail)
            screenshot(if (detail.startsWith("よ")) "app-usage" else "inner-use")
            device.pressBack()
        }
        tap(By.desc("メニューを開く"))
        screenshot("menu")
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

    @OldestAndroid
    @Test
    fun widgetShowsUsageAndOpensTheApp() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        placeWidget()
        val shown = percent(find(WIDGET_SHARE).text)
        screenshot("placed")
        tap(WIDGET_SHARE)
        find(By.pkg(APP).text("Analysis period"))
        // Android keeps the usage of the other tests, so the share is not always 0%. It also
        // moves a little while the app is open.
        val inApp = percent(find(By.desc(Pattern.compile("7 days: cover .*%"))).contentDescription)
        assertTrue("The widget showed $shown%, the app $inApp%", abs(shown - inApp) <= 10)
        screenshot("tapped")
    }

    @Test
    fun widgetCanBeRefreshedAndChanged() {
        // Placed before the app may read the usage.
        placeWidget()
        find(By.pkg(APP).text("Usage access required"))
        screenshot("no-access")
        allowUsageAccess()
        // Without a screen lock, Android records no unlocking. So time counts from the first reading on.
        tap(By.pkg(APP).desc("Refresh"))
        assertTrue("Nothing was read", device.wait(Until.gone(By.pkg(APP).text("Usage access required")), TIMEOUT))
        useApp(COVER_APP_PACKAGE)
        goHome()
        tap(By.pkg(APP).desc("Refresh"))
        find(WIDGET_SHARE)
        screenshot("refreshed")

        tap(By.pkg(APP).descStartsWith("Period: 7 days"))
        find(By.text("Summary widget"))
        tap(By.pkg(APP).text("Today"))
        screenshot("configuration")
        tap(By.text("Save"))
        find(By.pkg(APP).descStartsWith("Period: Today"))
        screenshot("today")
    }

    /** Each of these changes makes Android draw the app again. The person stays on the same screen. */
    @Test
    fun screenStaysWhenTheDeviceChanges() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        choosePeriod("7 days")
        openFromHome("Most-used apps")
        val changes = listOf<Pair<String, () -> Unit>>(
            "unfolded" to { unfold() },
            "unfolded-landscape" to { device.setOrientationLandscape() },
            "folded" to {
                device.setOrientationNatural()
                fold()
            },
            // Wide like the inner display, but not even half as high.
            "folded-landscape" to {
                device.setOrientationLandscape()
                waitForLandscape()
            },
            "japanese" to {
                device.setOrientationNatural()
                setLanguage("ja-JP")
            },
        )
        for ((name, change) in changes) {
            change()
            val japanese = name == "japanese"
            find(By.text(if (japanese) "よく使ったアプリ" else "Most-used apps"))
            find(By.textContains(if (japanese) "7日" else "7 days"))
            screenshot(name)
        }
    }

    /** The home key works a little later and could then close the app that a test has just opened. */
    private fun goHome() {
        device.executeShellCommand("cmd statusbar collapse")
        device.executeShellCommand("am start -W -a android.intent.action.MAIN -c android.intent.category.HOME")
    }

    /** The number before the last percent sign. */
    private fun percent(text: String) = text.substringBeforeLast('%').takeLastWhile { it.isDigit() || it == '.' }.toFloat()

    private fun placeWidget() {
        // Without the widget of another test.
        device.executeShellCommand("pm clear com.google.android.apps.nexuslauncher")
        device.pressHome()
        appIcon().longClick()
        if (!device.wait(Until.hasObject(By.text("Widgets")), SHORT)) {
            // The launcher sometimes misses the first one, like a press that was too short.
            appIcon().longClick()
        }
        tap(By.text("Widgets"))
        tap(By.text(WIDGET))
        screenshot("picker")
        if (Build.VERSION.SDK_INT >= 31) {
            // The button shows "Add", but since Android 17 it only has this description.
            tap(By.desc("Add $WIDGET widget"))
        } else {
            val from = find(By.text(WIDGET)).visibleCenter
            device.executeShellCommand("input draganddrop ${from.x} ${from.y} ${device.displayWidth / 2} ${device.displayHeight / 2} 2000")
            // Android 11 and older always open the settings of a new widget.
            tap(By.pkg(APP).text("Save"))
            Thread.sleep(SHORT) // Adding it takes a moment.
        }
        device.pressHome()
        find(By.pkg(APP).desc("Refresh"))
        // The launcher shows a frame for resizing a little later. The first tap would only close it.
        device.waitForIdle()
        device.pressHome()
        device.waitForIdle()
    }

    /** The app's icon in the launcher's app list. */
    private fun appIcon(): UiObject2 {
        val icon = By.text("Foldlytics").clickable(true)
        // Right after it was cleared, the launcher may ignore the first swipe.
        repeat(3) {
            device.pressHome()
            if (!device.wait(Until.hasObject(By.pkg("com.google.android.apps.nexuslauncher").clickable(true)), TIMEOUT)) {
                // Once, the cleared launcher stayed empty.
                device.executeShellCommand("am force-stop com.google.android.apps.nexuslauncher")
                return@repeat
            }
            device.waitForIdle()
            device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4, device.displayWidth / 2, device.displayHeight / 8, 20)
            if (device.wait(Until.hasObject(icon), SHORT)) return find(icon)
            device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.hasObject(icon))
            if (device.hasObject(icon)) return find(icon)
        }
        return find(icon)
    }

    @OldestAndroid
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
    }

    @Test
    fun csvIsSavedAndTheReportCanBeShared() {
        allowUsageAccess()
        openApp()
        recordUsageOnCover()
        val today = LocalDate.now()
        val file = "/sdcard/Download/Foldlytics-all-daily-$today.csv"
        device.executeShellCommand("rm -f $file")
        openMenu("Save all-time CSV")
        find(By.pkg(FILE_PICKER).text("Foldlytics-all-daily-$today.csv"))
        screenshot("save-csv")
        tap(By.pkg(FILE_PICKER).text(Pattern.compile("save", Pattern.CASE_INSENSITIVE)))
        find(By.pkg(APP).text("Foldlytics"))
        val csv = waitForFile(file)
        output("saved.csv.txt").writeText(csv)
        val header = csv.lines().first().split(",")
        val row = csv.lines().single { it.startsWith("\"$today\"") }.split(",")
        assertTrue("No time on the cover: $row", row[header.indexOf("cover_millis")].toLong() > 0)

        openMenu("Share diagnostic report")
        find(By.pkg(SHARE_SHEET).textContains("Foldlytics diagnostic report"))
        screenshot("share-report")
    }

    private fun waitForFile(path: String): String {
        val end = System.currentTimeMillis() + TIMEOUT
        do {
            val content = device.executeShellCommand("cat $path")
            if (content.lines().size > 1) return content
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("Not saved: $path")
    }

    /** The complete uses and the detected openings on the details screen. */
    private fun sessionCounts(): List<Int> {
        val text = find(By.textStartsWith("Inner-display uses summarized")).text
        return Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()
    }

    private fun appCard(name: String): BySelector = By.desc(Pattern.compile("#\\d+, $name\\. .*"))

    private fun choosePeriod(name: String) {
        tap(By.descStartsWith("Select analysis period"))
        tap(By.text(name))
    }

    private fun openFromHome(title: String) {
        scrollTo(By.text(title))
        device.waitForIdle() // A tap while the list still moves only stops it.
        tap(By.text(title))
        assertTrue("The details did not open: $title", device.wait(Until.gone(By.text("Foldlytics")), TIMEOUT))
    }

    /** Longer than any use in the other tests, because the app lists only the three longest. */
    private fun useAppOnInnerScreen() {
        unfold()
        useApp(INNER_APP_PACKAGE, 4 * USE)
        fold()
    }

    private fun useApp(name: String, time: Long = 2 * USE) {
        device.executeShellCommand("pm grant $name android.permission.POST_NOTIFICATIONS")
        val context = instrumentation.context
        val intent = context.packageManager.getLaunchIntentForPackage(name)
        assertNotNull("$name is not installed", intent)
        intent!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        // Right after the display changed, Android sometimes does not show the other app.
        val opened = (1..3).any {
            context.startActivity(intent)
            device.wait(Until.hasObject(By.pkg(name)), TIMEOUT / 2)
        }
        assertTrue("$name did not open", opened)
        Thread.sleep(time)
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

    /** Closes the device with its hinge, so Android switches to the cover display. */
    private fun fold() = moveHinge("fold") { it < INNER_WIDTH_DP }

    private fun unfold() = moveHinge("unfold") { it >= INNER_WIDTH_DP }

    private fun moveHinge(command: String, expected: (Int) -> Boolean) {
        if (Build.VERSION.SDK_INT < 36) return // The emulator with the oldest Android is no foldable.
        val answer = Socket("10.0.2.2", CONSOLE_PORT).use { console ->
            console.soTimeout = TIMEOUT.toInt()
            val token = device.executeShellCommand("cat /data/local/tmp/console-token").trim()
            console.outputStream.write("auth $token\n$command\nquit\n".toByteArray())
            console.inputStream.bufferedReader().readText()
        }
        assertFalse("The emulator did not $command: $answer", "KO" in answer)
        val end = System.currentTimeMillis() + TIMEOUT
        while (!expected(device.displaySizeDp.run { minOf(x, y) })) {
            assertTrue(
                "The display did not change after $command: ${device.displaySizeDp}, " +
                    device.executeShellCommand("cmd device_state state"),
                System.currentTimeMillis() < end,
            )
            Thread.sleep(POLL)
        }
        // Closing can turn the screen off, sometimes a moment after the display has changed.
        var awakeSince = System.currentTimeMillis()
        while (System.currentTimeMillis() - awakeSince < SETTLE) {
            if (!device.isScreenOn) {
                assertTrue("The screen stays off after $command", System.currentTimeMillis() < end)
                device.wakeUp()
                awakeSince = System.currentTimeMillis()
            }
            Thread.sleep(POLL)
        }
        device.executeShellCommand("wm dismiss-keyguard")
        device.waitForIdle()
    }

    private fun switchToInnerScreen() {
        unfold()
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

    private fun scrollTo(selector: BySelector) = scroll(selector, Direction.DOWN)

    private fun scrollUpTo(selector: BySelector) = scroll(selector, Direction.UP)

    private fun scroll(selector: BySelector, direction: Direction): UiObject2 {
        if (!device.wait(Until.hasObject(selector), SHORT)) {
            // Nothing scrolls when everything fits on the screen.
            device.findObject(By.pkg(APP).scrollable(true))?.scrollUntil(direction, Until.hasObject(selector))
        }
        return find(selector)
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

    /** Changes the language of the whole device, like a person does in the settings. */
    private fun setLanguage(tag: String) {
        if (instrumentation.context.resources.configuration.locales.toLanguageTags() == tag) return
        val automation = instrumentation.uiAutomation
        device.executeShellCommand("appops set ${instrumentation.context.packageName} WRITE_SETTINGS allow")
        automation.adoptShellPermissionIdentity("android.permission.CHANGE_CONFIGURATION", "android.permission.WRITE_SETTINGS")
        try {
            Class.forName("com.android.internal.app.LocalePicker")
                .getMethod("updateLocales", LocaleList::class.java)
                .invoke(null, LocaleList.forLanguageTags(tag))
        } finally {
            automation.dropShellPermissionIdentity()
        }
        device.waitForIdle()
    }

    /**
     * On a busy machine, Android can ask whether to close the home app, and this covers every other screen.
     * Only for the home app: when the tested app does not respond, the test must fail.
     */
    private fun letTheHomeAppContinue() {
        if (!device.hasObject(By.text("Pixel Launcher isn't responding"))) return
        device.findObject(By.text("Wait"))?.click()
        device.waitForIdle()
    }

    private fun waitForLandscape() {
        val end = System.currentTimeMillis() + TIMEOUT
        while (System.currentTimeMillis() < end) {
            try {
                if (find(By.pkg(APP).depth(0)).visibleBounds.run { width() > height() }) return
            } catch (_: StaleObjectException) {
                // The app is being drawn again for the new orientation.
            }
            Thread.sleep(POLL)
        }
        throw AssertionError("The app did not turn to landscape")
    }

    private fun find(selector: BySelector): UiObject2 {
        val end = System.currentTimeMillis() + TIMEOUT
        var found: UiObject2?
        do {
            letTheHomeAppContinue() // Android can ask at any moment.
            found = device.wait(Until.findObject(selector), SHORT)
        } while (found == null && System.currentTimeMillis() < end)
        assertNotNull("Not on the screen: $selector", found)
        return found!!
    }

    private fun screenshot(step: String) {
        // The same status bar each time, so that the screenshots of two runs can be compared.
        for (demo in STATUS_BAR) device.executeShellCommand("am broadcast -a com.android.systemui.demo -e command $demo")
        device.waitForIdle()
        Thread.sleep(SETTLE) // Rotation, switches and tiles are drawn a little later.
        val file = output("%02d-%s.png".format(++shots, step))
        assertTrue("No screenshot: $step", device.takeScreenshot(file, 0.5f, 90) && file.length() > 0)
    }

    /** Gradle copies this directory to acceptance/build/outputs. */
    private fun output(name: String): File {
        val dir = File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")!!)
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
        // Apps of the emulator image that no other test opens, so each one is used on one display only.
        const val COVER_APP = "Clock"
        const val COVER_APP_PACKAGE = "com.google.android.deskclock"
        const val INNER_APP = "Contacts"
        const val INNER_APP_PACKAGE = "com.google.android.contacts"
        val WIDGET_SHARE: BySelector = By.pkg(APP).text(Pattern.compile("\\d+%"))
        const val USE = 3_000L
        const val POLL = 500L
        const val INNER_WIDTH_DP = 600
        const val CONSOLE_PORT = 5554
        val STATUS_BAR = listOf(
            "enter",
            "clock -e hhmm 1200",
            "network -e wifi show -e level 4 -e fully true -e mobile hide",
            "battery -e level 100 -e plugged false",
            "notifications -e visible false",
        )
        const val SETTLE = 1_500L
        const val SHORT = 3_000L
        const val TIMEOUT = 20_000L
    }
}

/** The test also runs on the oldest Android that the emulator can start. The others run on Android 17 only. */
annotation class OldestAndroid
