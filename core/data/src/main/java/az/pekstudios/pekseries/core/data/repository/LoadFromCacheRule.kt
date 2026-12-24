package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.network.CacheRule

internal fun LoadFrom.cacheRule() = when (this) {
    LoadFrom.Saved -> CacheRule.SAVED_ONLY
    LoadFrom.Server -> CacheRule.ASK_SERVER
}
