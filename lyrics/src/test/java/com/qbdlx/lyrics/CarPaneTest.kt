package com.qbdlx.lyrics

import org.junit.Assert.*
import org.junit.Test

class CarPaneTest {
    private val lines = Lrc.parse("[00:10.00] Uno\n[00:20.00] Dos\n[00:30.00] Tres\n[00:40.00] Cuatro\n[00:50.00] Cinco\n")
    private val track = TrackInfo("T", "A", "B", 60_000, "p")

    @Test fun fourRowsAroundTheCurrentLine() {
        val p = CarView.pane(LyricsState(Status.SYNCED, track, lines, true), 31_000)
        assertEquals(listOf(listOf("Dos"), listOf("Tres"), listOf("Cuatro"), listOf("Cinco")), p)
    }

    @Test fun theSongTakesTheFirstRowWhenThereIsNoPreviousLine() {
        val p = CarView.pane(LyricsState(Status.SYNCED, track, lines, true), 0)
        assertEquals(listOf(listOf("T - A"), listOf("♪ …"), listOf("Uno"), listOf("Dos")), p)
    }

    @Test fun aTranslationGoesUnderTheCurrentLineAndTheEndLeavesRowsEmpty() {
        val p = CarView.pane(LyricsState(Status.SYNCED, track, lines, true), 55_000, mapOf(4 to "Five"))
        assertEquals(listOf(listOf("Cuatro"), listOf("Cinco", "↳ Five"), emptyList(), emptyList()), p)
    }

    @Test fun messagesKeepFourRowsAndFixedTitles() {
        val p = CarView.pane(LyricsState(Status.NO_ACCESS), 0)
        assertEquals(4, p.size)
        assertEquals(CarView.PANE_TITLES.size, p.size)
        assertEquals(listOf("Falta el acceso a notificaciones"), p[1])
        assertEquals(listOf("No hay letra para esta canción"), CarView.pane(LyricsState(Status.NOT_FOUND, track), 0)[1])
    }

    @Test fun plainLyricsFollowTheSongsProgress() {
        val p = CarView.pane(LyricsState(Status.PLAIN, track, lines, true), 30_000)
        assertEquals(listOf("Tres"), p[1])  // halfway through 5 lines
    }
}
