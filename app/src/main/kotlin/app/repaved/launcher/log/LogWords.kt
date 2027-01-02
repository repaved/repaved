package app.repaved.launcher.log

import android.content.res.Resources
import app.repaved.launcher.R
import app.repaved.launcher.look.UnitFormat

/**
 * One event as "What happened" lists it: a title, a second line if
 * there is more to say, and whether something went wrong.
 */
data class LogWords(
    val title: String,
    val detail: String? = null,
    val alert: Boolean = false,
)

private fun tookOf(
    event: LogEvent,
    format: UnitFormat,
): String {
    val millis = event.facts[Fact.TOOK]?.toLongOrNull() ?: 0

    return format.duration(millis)
}

private fun startWords(
    event: LogEvent,
    words: Resources,
): LogWords {
    val version = event.facts[Fact.VERSION].orEmpty()

    return LogWords(
        title = words.getString(R.string.log_start),
        detail = words.getString(R.string.log_start_detail, version),
    )
}

private fun firstGpsWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): LogWords {
    val title = words.getString(R.string.log_first_gps, tookOf(event, format))

    val accuracy =
        event.facts[Fact.ACCURACY]?.toDoubleOrNull()
            ?: return LogWords(title)

    return LogWords(
        title = title,
        detail =
            words.getString(
                R.string.log_accuracy,
                format.distance(accuracy),
            ),
    )
}

// How long a connection took: since the start, or since it dropped.
private fun sinceWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): String {
    val first = event.facts[Fact.FIRST] != null

    val since =
        if (first) R.string.log_after_start else R.string.log_after_drop

    return words.getString(since, tookOf(event, format))
}

private fun linkTitle(link: String?): Int {
    if (link == LINK_WIFI) {
        return R.string.log_wifi_up
    }

    if (link == LINK_MOBILE) {
        return R.string.log_mobile_up
    }

    if (link == LINK_CABLE) {
        return R.string.log_cable_up
    }

    return R.string.log_other_up
}

private fun internetUpWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): LogWords =
    LogWords(
        title = words.getString(linkTitle(event.facts[Fact.LINK])),
        detail = sinceWords(event, words, format),
    )

private fun piecesWords(
    event: LogEvent,
    words: Resources,
): String {
    val internet = event.facts[Fact.FROM_INTERNET]?.toIntOrNull() ?: 0
    val saved = event.facts[Fact.FROM_SAVED]?.toIntOrNull() ?: 0
    val failed = event.facts[Fact.FAILED]?.toIntOrNull() ?: 0

    // Pieces that did not load matter more than where the rest came
    // from. A map can call itself complete without them.
    if (failed > 0) {
        return words.getQuantityString(
            R.plurals.log_pieces_failed,
            failed,
            failed,
        )
    }

    if (internet > 0 && saved > 0) {
        return words.getString(R.string.log_pieces_both, internet, saved)
    }

    if (internet > 0) {
        return words.getQuantityString(
            R.plurals.log_pieces_internet,
            internet,
            internet,
        )
    }

    if (saved > 0) {
        return words.getQuantityString(
            R.plurals.log_pieces_saved,
            saved,
            saved,
        )
    }

    return words.getString(R.string.log_pieces_none)
}

private fun areaFilledWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): LogWords {
    val first = event.facts[Fact.FIRST] != null

    val title =
        if (first) R.string.log_first_full_map else R.string.log_slow_fill

    return LogWords(
        title = words.getString(title, tookOf(event, format)),
        detail = piecesWords(event, words),
    )
}

private fun errorWords(
    event: LogEvent,
    words: Resources,
): LogWords {
    // What failed is in the file in English, for the report. The
    // screen shows only the reason as the system gave it.
    return LogWords(
        title = words.getString(R.string.log_error),
        detail = event.facts[Fact.WHY],
        alert = true,
    )
}

private fun mapErrorWords(
    event: LogEvent,
    words: Resources,
): LogWords {
    val title = words.getString(R.string.log_map_error)
    val what = event.facts[Fact.WHAT]

    if (what == RENDER_FAILED) {
        return LogWords(
            title = title,
            detail = words.getString(R.string.log_render_failed),
            alert = true,
        )
    }

    return LogWords(title, what, alert = true)
}

private fun crashWords(
    event: LogEvent,
    words: Resources,
): LogWords {
    val title = words.getString(R.string.log_crash)
    val what = event.facts[Fact.WHAT].orEmpty()

    val where =
        event.facts[Fact.WHERE]
            ?: return LogWords(title, what, alert = true)

    return LogWords(
        title = title,
        detail =
            words.getString(
                R.string.log_crash_detail,
                what,
                where,
                event.facts[Fact.LINE].orEmpty(),
            ),
        alert = true,
    )
}

private fun memoryLowWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): LogWords {
    val title = words.getString(R.string.log_memory_low)

    val held =
        event.facts[Fact.HELD]?.toLongOrNull()
            ?: return LogWords(title, alert = true)

    return LogWords(
        title = title,
        detail =
            words.getString(
                R.string.log_memory_low_detail,
                format.megabytes(held),
            ),
        alert = true,
    )
}

private fun reportSavedWords(
    event: LogEvent,
    words: Resources,
): LogWords {
    val file = event.facts[Fact.FILE].orEmpty()
    val title = words.getString(R.string.log_report_saved)

    if (event.facts[Fact.PLACE] == PLACE_DOWNLOADS) {
        return LogWords(
            title = title,
            detail = words.getString(R.string.log_report_in_downloads, file),
        )
    }

    return LogWords(title, file)
}

/**
 * The words for one event. Every word comes from the string file,
 * and every number with a unit goes through the formatter. The one
 * thing shown as it came is what the map engine or Android said about
 * an error, because nobody can translate that ahead of time.
 */
fun logWords(
    event: LogEvent,
    words: Resources,
    format: UnitFormat,
): LogWords =
    when (event.kind) {
        LogKind.START -> {
            startWords(event, words)
        }

        LogKind.FIRST_PICTURE -> {
            LogWords(
                title = words.getString(R.string.log_first_picture),
                detail =
                    words.getString(
                        R.string.log_after_start,
                        tookOf(event, format),
                    ),
            )
        }

        LogKind.FIRST_GPS -> {
            firstGpsWords(event, words, format)
        }

        LogKind.INTERNET_UP -> {
            internetUpWords(event, words, format)
        }

        LogKind.INTERNET_WORKS -> {
            LogWords(
                title = words.getString(R.string.log_internet_works),
                detail = sinceWords(event, words, format),
            )
        }

        LogKind.INTERNET_DOWN -> {
            LogWords(words.getString(R.string.log_internet_down))
        }

        LogKind.AREA_FILLED -> {
            areaFilledWords(event, words, format)
        }

        LogKind.MAP_ERROR -> {
            mapErrorWords(event, words)
        }

        LogKind.ERROR -> {
            errorWords(event, words)
        }

        LogKind.MARK -> {
            LogWords(
                title = words.getString(R.string.log_mark),
                detail = words.getString(R.string.log_mark_detail),
            )
        }

        LogKind.CRASH -> {
            crashWords(event, words)
        }

        LogKind.ENDED -> {
            LogWords(
                title = words.getString(R.string.log_ended),
                detail = words.getString(R.string.log_ended_detail),
            )
        }

        LogKind.MEMORY_LOW -> {
            memoryLowWords(event, words, format)
        }

        LogKind.REPORT_SAVED -> {
            reportSavedWords(event, words)
        }

        LogKind.REPORT_FAILED -> {
            LogWords(
                title = words.getString(R.string.log_report_failed),
                detail = event.facts[Fact.WHY],
                alert = true,
            )
        }

        // The numbers are not listed. They are in the report.
        LogKind.COLORS, LogKind.FRAMES, LogKind.FILLS, LogKind.MEMORY -> {
            LogWords(event.kind.code)
        }
    }
