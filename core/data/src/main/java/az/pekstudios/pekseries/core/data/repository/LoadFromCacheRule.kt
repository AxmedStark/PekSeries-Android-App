package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.network.CacheRule

internal fun LoadFrom.cacheRule() = when (this) {
    LoadFrom.Saved -> CacheRule.SAVED_ONLY
    LoadFrom.Server -> CacheRule.ASK_SERVER
}

/** Without a rule an earlier answer is reused for as long as the server allows. */
internal fun savedOnlyRule(savedOnly: Boolean) = if (savedOnly) CacheRule.SAVED_ONLY else null
