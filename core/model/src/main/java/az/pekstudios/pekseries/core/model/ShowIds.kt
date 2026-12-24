package az.pekstudios.pekseries.core.model

/**
 * Marks a show id as a TVMaze one. Ids without it are read as TMDB ids, so every
 * place that passes a TVMaze id between screens has to add it.
 */
const val TVMAZE_ID_PREFIX = "tvmaze_"
