package com.nagopy.android.foldlytics.update

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Each test uses the version that is on Google Play now and then installs the new one over it, like Google Play does.
 * What a person has recorded and set up must still be there.
 */
@RunWith(AndroidJUnit4::class)
class UpdateTest : UpdateDevice() {
    @Before
    fun installThePublishedVersion() {
        installPublished()
        shell("appops set $APP GET_USAGE_STATS allow")
    }

    @After
    fun closeTheDevice() = fold()

    /** The app can read the last days again from Android. So the permission is gone when it shows its own records. */
    @Test
    fun recordsStay() {
        openApp()
        recordUsageOnCover()
        unfold()
        useApp(4 * USE)
        fold()
        openApp()
        val openings = openings()
        assertTrue("Nothing was recorded on the inner display: $openings", openings.any { it > 0 })
        screenshot("before")

        // Without the access nothing new is recorded, so the times can be compared.
        shell("appops set $APP GET_USAGE_STATS default")
        openApp()
        find(By.text("Showing saved data. Usage access is required to sync new data."))
        val range = find(RECORDED_RANGE).text.substringBefore('–')
        val times = scrollTo(By.desc(USED_ON_COVER)).contentDescription

        update()
        openApp()
        find(By.text("Showing saved data. Usage access is required to sync new data."))
        assertEquals("The records start at another time", range, find(RECORDED_RANGE).text.substringBefore('–'))
        assertEquals("Other times on the displays", times, scrollTo(By.desc(USED_ON_COVER)).contentDescription)
        screenshot("after")
        openApp()
        assertEquals("Other uses of the inner display", openings, openings())
        screenshot("openings-after")
    }

    @Test
    fun widgetItsPeriodAndThePermissionStay() {
        openApp()
        recordUsageOnCover()
        placeWidget()
        tap(By.pkg(APP).descStartsWith("Period: 7 days"))
        find(By.text("Summary widget"))
        tap(By.pkg(APP).text("Today"))
        tap(By.text("Save"))
        goHome() // Android shows the app again when it was open before.
        find(By.pkg(APP).descStartsWith("Period: Today"))
        find(WIDGET_SHARE)
        screenshot("before")

        update()
        // Right after the update, the home screen can still show the picture that the old version drew.
        Thread.sleep(3 * SHORT)
        tap(By.pkg(APP).desc("Refresh"))
        device.waitForIdle()
        find(By.pkg(APP).descStartsWith("Period: Today"))
        find(WIDGET_SHARE)
        screenshot("after")
        tap(WIDGET_SHARE)
        find(By.pkg(APP).text("Analysis period"))
        find(By.desc(Pattern.compile("Today: cover .*")))
        screenshot("tapped")
    }

    @Test
    fun savedDisplaysStay() {
        openApp()
        openFoldDetection()
        scrollTo(By.text("Record inner"))
        tap(By.text("Record cover"))
        scrollTo(By.text("Saved"))
        unfold()
        scrollTo(By.text("Record inner")).click()
        scrollUpTo(By.text("Device-specific saved values"))
        fold()
        openApp()
        val saved = savedDisplays()
        assertNotEquals("Both displays are the same", saved.first(), saved.last())
        screenshot("before")

        goHome()
        update()
        openApp()
        assertEquals("Other displays are saved", saved, savedDisplays())
        screenshot("after")
        openApp()
        openFoldDetection()
        find(By.text("Device-specific saved values"))
    }

    /** The sizes of the cover and the inner display that the app has saved. */
    private fun savedDisplays(): List<String> {
        tap(By.desc("Open menu"))
        tap(By.text("Posture diagnostics"))
        return listOf("Cover calibration", "Inner calibration").map { label ->
            scrollTo(By.text(label))
            val texts = device.findObjects(By.pkg(APP).text(Pattern.compile(".+"))).map { it.text }
            val value = texts[texts.indexOf(label) + 1]
            assertTrue("$label is $value", "dp / orientation=" in value)
            value
        }
    }

    private fun openFoldDetection() {
        tap(By.desc("Open menu"))
        tap(By.text("Adjust fold detection"))
    }

    /** The complete uses and the detected openings on the details screen. */
    private fun openings(): List<Int> {
        scrollTo(By.text("Inner-display use per opening"))
        device.waitForIdle() // A tap while the list still moves only stops it.
        tap(By.text("Inner-display use per opening"))
        val text = find(By.textStartsWith("Inner-display uses summarized")).text
        return Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()
    }

    private fun useApp(time: Long) {
        shell("pm grant $OTHER_APP android.permission.POST_NOTIFICATIONS")
        val intent = instrumentation.context.packageManager.getLaunchIntentForPackage(OTHER_APP)
        assertNotNull("$OTHER_APP is not installed", intent)
        // Right after the display changed, Android sometimes does not show the other app.
        val opened = (1..3).any {
            instrumentation.context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
            device.wait(Until.hasObject(By.pkg(OTHER_APP)), TIMEOUT / 2)
        }
        assertTrue("$OTHER_APP did not open", opened)
        Thread.sleep(time)
    }

    /** Uses the app on the cover screen until its summary counts that time. */
    private fun recordUsageOnCover() {
        val end = System.currentTimeMillis() + 2 * TIMEOUT
        do {
            assertTrue("The usage was not recorded", System.currentTimeMillis() < end)
            Thread.sleep(USE)
            openApp() // The app reads the usage again when it opens.
        } while (!device.wait(Until.hasObject(By.desc(USED_ON_COVER)), SHORT))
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

    /** Finds it again when the list was redrawn between finding and pressing. */
    private fun longPressAppIcon() {
        repeat(3) {
            try {
                return appIcon().longClick()
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
        appIcon().longClick()
    }

    private fun placeWidget() {
        shell("pm clear $LAUNCHER")
        device.pressHome()
        longPressAppIcon()
        // The launcher sometimes misses the first one, like a press that was too short.
        if (!device.wait(Until.hasObject(By.text("Widgets")), SHORT)) longPressAppIcon()
        tap(By.text("Widgets"))
        tap(By.text(WIDGET))
        tap(By.desc("Add $WIDGET widget"))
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
            if (!device.wait(Until.hasObject(By.pkg(LAUNCHER).clickable(true)), TIMEOUT)) {
                // Once, the cleared launcher stayed empty.
                shell("am force-stop $LAUNCHER")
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

    private companion object {
        const val WIDGET = "Display usage summary"
        const val LAUNCHER = "com.google.android.apps.nexuslauncher"
        const val OTHER_APP = "com.google.android.contacts"
        const val USE = 3_000L
        val RECORDED_RANGE: BySelector = By.textStartsWith("Recorded range:")
        val USED_ON_COVER: Pattern = Pattern.compile("24 hours: cover (?!0s).*")
        val WIDGET_SHARE: BySelector = By.pkg(APP).text(Pattern.compile("\\d+%"))
    }
}
