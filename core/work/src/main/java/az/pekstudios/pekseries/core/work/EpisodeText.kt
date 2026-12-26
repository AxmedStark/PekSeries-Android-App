package az.pekstudios.pekseries.core.work

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

/**
 * The [body] of a push with the airing time on the clock of this phone, such as "S1 E1 - Pilot - 12:00".
 *
 * @param airTime null if TVMaze does not know it.
 */
internal fun episodeText(body: String, airTime: String?, zone: ZoneId = ZoneId.systemDefault()): String {
    val airsAt = airTime?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() } ?: return body

    return "$body - ${TIME_FORMATTER.format(airsAt.atZoneSameInstant(zone))}"
}
