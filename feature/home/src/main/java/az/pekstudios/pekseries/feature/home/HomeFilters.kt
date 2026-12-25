package az.pekstudios.pekseries.feature.home

import androidx.annotation.StringRes

/** What the list on Home is: a ready-made one or what the filters find, never both. */
sealed interface HomeSelection

/** The ready-made lists at the top of Home. */
enum class HomeCategory(@param:StringRes val label: Int) : HomeSelection {
    AiringToday(R.string.home_airing_now),
    Popular(R.string.home_popular),
    Upcoming(R.string.home_upcoming),
}

/** What the shows on Home are narrowed to. `null` means any. */
data class HomeFilters(val genre: Genre? = null, val type: ShowType? = null, val year: Int? = null) : HomeSelection

/** @property id the number TMDB has for it. */
enum class Genre(val id: String, @param:StringRes val label: Int) {
    Action("10759", R.string.genre_action),
    Animation("16", R.string.genre_animation),
    Comedy("35", R.string.genre_comedy),
    Crime("80", R.string.genre_crime),
    Documentary("99", R.string.genre_documentary),
    Drama("18", R.string.genre_drama),
    Family("10751", R.string.genre_family),
    SciFi("10765", R.string.genre_sci_fi),
    Mystery("9648", R.string.genre_mystery),
    Reality("10764", R.string.genre_reality),
    Talk("10767", R.string.genre_talk),
    Western("10770", R.string.genre_western),
}

/** @property id the number TMDB has for it. */
enum class ShowType(val id: String, @param:StringRes val label: Int) {
    Scripted("4", R.string.type_scripted),
    Miniseries("2", R.string.type_miniseries),
    Documentary("0", R.string.type_documentary),
    Reality("3", R.string.type_reality),
    TalkShow("5", R.string.type_talk_show),
    News("1", R.string.type_news),
}

internal fun yearOptions(currentYear: Int): List<Int> = (currentYear downTo FIRST_YEAR).toList()

private const val FIRST_YEAR = 1990
