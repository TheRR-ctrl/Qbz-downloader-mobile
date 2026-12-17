package com.qbdlx.lyrics

enum class Status { NO_ACCESS, NO_MEDIA, LOADING, SYNCED, PLAIN, NOT_FOUND, ERROR }

class TrackInfo(val title: String, val artist: String, val album: String, val durationMs: Long, val pkg: String) {
    val key get() = "$pkg|$title|$artist|$album|${durationMs / 1000}"
    /** Key of the saved lyrics: the song itself, not the app playing it, so lyrics fetched ahead (Prefetch) are found whichever app plays it. */
    val storeKey get() = Prefetch.storeKey(title, artist)
}

class LyricsState(
    val status: Status = Status.NO_ACCESS,
    val track: TrackInfo? = null,
    val lines: List<LyricLine> = emptyList(),
    val playing: Boolean = false,
    val source: String? = null,
)

/** What one row of the car's list shows. [current] marks the line being sung. */
class Row(val id: String, val title: String, val subtitle: String = "", val current: Boolean = false, val cover: Boolean = false)

object CarView {
    /** The rows for the car screen: the song, then the current lyric line with its neighbours (or a message). */
    fun rows(state: LyricsState, posMs: Long, tr: Map<Int, String> = emptyMap()): List<Row> {
        val head = state.track?.let { listOf(Row("track", it.title, it.artist, cover = true)) }.orEmpty()
        return head + when (state.status) {
            Status.NO_ACCESS -> listOf(Row("msg", "Falta el acceso a notificaciones", "Ábrelo en el teléfono: Q Lyrics"))
            Status.NO_MEDIA -> listOf(Row("msg", "Pon una canción para ver su letra"))
            Status.LOADING -> listOf(Row("msg", "Buscando la letra…"))
            Status.NOT_FOUND -> listOf(Row("msg", "No hay letra para esta canción"))
            Status.ERROR -> listOf(Row("msg", "No se pudo cargar la letra", "Revisa la conexión"))
            Status.SYNCED, Status.PLAIN -> window(state.lines, lineIndex(state, posMs), tr)
        }
    }

    /** The line being sung: from the timestamps, or for plain lyrics estimated from how far into the song the position is. */
    fun lineIndex(state: LyricsState, posMs: Long): Int {
        if (state.status == Status.SYNCED) return Lrc.indexAt(state.lines, posMs)
        val d = state.track?.durationMs ?: 0
        return if (d > 0 && state.lines.isNotEmpty()) ((posMs.toDouble() / d) * state.lines.size).toInt().coerceIn(0, state.lines.size - 1) else 0
    }

    /**
     * The four rows of the car's lyrics pane (the extra "Q Lyrics" screen beside the music list): the previous line, the one
     * being sung, and the next two; each entry is that row's small text lines. Android Auto counts a change of a row's big
     * title as a new screen and closes the app after a few, so the rows keep fixed titles ([PANE_TITLES]) and the lyrics go
     * here. With no previous line, the first row shows the song instead; a message (no access, loading...) takes the rows too.
     */
    fun pane(state: LyricsState, posMs: Long, tr: Map<Int, String> = emptyMap()): List<List<String>> {
        val song = state.track?.let { header(it.title, it.artist) }
        fun msg(title: String, sub: String = "") = listOf(listOfNotNull(song), listOf(title), listOfNotNull(sub.ifBlank { null }), emptyList())
        return when (state.status) {
            Status.NO_ACCESS -> msg("Falta el acceso a notificaciones", "Ábrelo en el teléfono: Q Lyrics")
            Status.NO_MEDIA -> msg("Pon una canción para ver su letra")
            Status.LOADING -> msg("Buscando la letra…")
            Status.NOT_FOUND -> msg("No hay letra para esta canción")
            Status.ERROR -> msg("No se pudo cargar la letra", "Revisa la conexión")
            Status.SYNCED, Status.PLAIN -> {
                val lines = state.lines
                if (lines.isEmpty()) return msg("♪")
                val idx = lineIndex(state, posMs)
                fun at(i: Int) = lines.getOrNull(i)?.text?.ifBlank { "♪" }
                val prev = at(idx - 1)?.let { listOf(it) } ?: listOfNotNull(song)
                val now = if (idx < 0) "♪ …" else at(idx) ?: "♪"
                val t = if (idx >= 0) tr[idx] else null
                listOf(prev, listOfNotNull(now, t?.let { "↳ $it" }), listOfNotNull(at(idx + 1)), listOfNotNull(at(idx + 2)))
            }
        }
    }

    /** The pane rows' fixed big titles: the second row is the line being sung. */
    val PANE_TITLES = listOf("♪", "▶", "♪", "♪")

    /** "Title - Artist(s)" on one row, so it takes less room than a title with a subtitle. */
    fun header(title: String, artist: String) = if (artist.isBlank()) title else "$title - $artist"

    /** Two lyric rows under the song's own row: the one being sung and the next (the previous one was dropped so everything fits the car screen); missing ones show "♪". */
    private fun window(lines: List<LyricLine>, idx: Int, tr: Map<Int, String> = emptyMap()): List<Row> {
        if (lines.isEmpty()) return listOf(Row("msg", "♪"))
        fun at(i: Int, id: String) = Row(id, lines.getOrNull(i)?.text?.ifBlank { "♪" } ?: "♪")
        val mid = if (idx < 0) "♪ …" else "▶ " + lines[idx].text.ifBlank { "♪" }
        // a line in another language: its Spanish translation takes the place of the next line
        val t = if (idx >= 0) tr[idx] else null
        return listOf(Row("l-now", mid, current = true), if (t != null) Row("l-tr", "↳ $t") else at(idx + 1, "l-next"))
    }
}
