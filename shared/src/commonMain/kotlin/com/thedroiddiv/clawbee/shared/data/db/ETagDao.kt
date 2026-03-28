package com.thedroiddiv.clawbee.shared.data.db

import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase

class ETagDao(private val db: ClawbeeDatabase) {

    fun getETag(url: String): String? =
        db.eTagCacheQueries.getETag(url).executeAsOneOrNull()

    fun upsertETag(url: String, etag: String) {
        db.eTagCacheQueries.upsertETag(url, etag)
    }

    fun deleteETag(url: String) {
        db.eTagCacheQueries.deleteETag(url)
    }
}
