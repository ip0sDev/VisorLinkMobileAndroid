package org.visorlink.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.visorlink.app.data.model.SyncState
import org.visorlink.app.data.model.flags.AppFlags
import org.visorlink.app.ui.components.chatlist.chatBoardExpression
import org.visorlink.app.ui.components.chatlist.chatBoardSegments
import org.visorlink.app.ui.components.chatlist.holidayGreeting
import org.visorlink.app.ui.components.led.VlLedExpression
import java.util.Calendar

class WinterThemeTest {

    @Test
    fun `winterTheme flag respects server and debug override`() {
        assertTrue(AppFlags.WINTER_THEME in AppFlags.KNOWN_FLAGS)
        assertFalse(AppFlags().winterTheme)
        assertTrue(AppFlags(serverClaims = mapOf(AppFlags.WINTER_THEME to true)).isEnabled(AppFlags.WINTER_THEME))
        assertTrue(AppFlags(localOverrides = mapOf(AppFlags.WINTER_THEME to true), isDebug = true).isEnabled(AppFlags.WINTER_THEME))
        assertEquals(
            AppFlags.WINTER_THEME_SEASON_ACTIVE,
            AppFlags(serverClaims = mapOf(AppFlags.WINTER_THEME to true)).winterTheme,
        )
        assertEquals(
            AppFlags.WINTER_THEME_SEASON_ACTIVE,
            AppFlags(localOverrides = mapOf(AppFlags.WINTER_THEME to true), isDebug = true).winterTheme,
        )
    }

    @Test
    fun `holidayGreeting detects Catholic Christmas, New Year and Orthodox Christmas`() {
        assertEquals("С РОЖДЕСТВОМ!", holidayGreeting(Calendar.DECEMBER, 25, "ru")?.text)
        assertEquals("MERRY CHRISTMAS!", holidayGreeting(Calendar.DECEMBER, 25, "en")?.text)

        assertEquals("С НОВЫМ ГОДОМ!", holidayGreeting(Calendar.DECEMBER, 31, "ru")?.text)
        assertEquals("HAPPY NEW YEAR!", holidayGreeting(Calendar.JANUARY, 1, "en")?.text)

        assertEquals("С РОЖДЕСТВОМ!", holidayGreeting(Calendar.JANUARY, 7, "ru")?.text)
        assertEquals("MERRY CHRISTMAS!", holidayGreeting(Calendar.JANUARY, 7, "en")?.text)

        assertNull(holidayGreeting(Calendar.DECEMBER, 24, "ru"))
        assertNull(holidayGreeting(Calendar.JANUARY, 2, "ru"))
    }

    @Test
    fun `chatBoardExpression and segments reflect holiday and winter theme`() {
        val ny = holidayGreeting(Calendar.DECEMBER, 31, "ru")
        assertEquals(VlLedExpression.PARTY, chatBoardExpression(online = true, sync = SyncState.SYNCED, holiday = ny))
        assertEquals("С НОВЫМ ГОДОМ!", chatBoardSegments(unread = 0, online = true, sync = SyncState.SYNCED, holiday = ny).first())

        assertEquals(
            VlLedExpression.FROST,
            chatBoardExpression(online = true, sync = SyncState.SYNCED, holiday = null, winterTheme = true),
        )
        assertEquals(
            VlLedExpression.SLEEPY,
            chatBoardExpression(online = false, sync = SyncState.SYNCED, holiday = ny, winterTheme = true),
        )
    }

    @Test
    fun `VlLedExpression parses frost and party`() {
        assertEquals(VlLedExpression.FROST, VlLedExpression.fromUrl("led:frost"))
        assertEquals(VlLedExpression.PARTY, VlLedExpression.fromUrl("led:party"))
    }

    @Test
    fun `wrapped flag respects season freeze and server override`() {
        assertTrue(AppFlags.WRAPPED in AppFlags.KNOWN_FLAGS)
        assertFalse(AppFlags().wrapped)
        assertTrue(AppFlags(serverClaims = mapOf(AppFlags.WRAPPED to true)).isEnabled(AppFlags.WRAPPED))
        assertTrue(AppFlags(localOverrides = mapOf(AppFlags.WRAPPED to true), isDebug = true).isEnabled(AppFlags.WRAPPED))
        assertEquals(
            AppFlags.WRAPPED_SEASON_ACTIVE,
            AppFlags(serverClaims = mapOf(AppFlags.WRAPPED to true)).wrapped,
        )
        assertEquals(
            AppFlags.WRAPPED_SEASON_ACTIVE,
            AppFlags(localOverrides = mapOf(AppFlags.WRAPPED to true), isDebug = true).wrapped,
        )
    }
}
