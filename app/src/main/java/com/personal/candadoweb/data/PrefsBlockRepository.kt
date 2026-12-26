package com.personal.candadoweb.data

import android.content.Context
import com.personal.candadoweb.domain.BlockRepository
import com.personal.candadoweb.domain.BlockedUrl

class PrefsBlockRepository(context: Context) : BlockRepository {
    private val prefs = context.getSharedPreferences("blocklist", Context.MODE_PRIVATE)

    private fun stored(): Set<String> = prefs.getStringSet("urls", emptySet()).orEmpty()

    override fun getAll() = stored().map(::BlockedUrl).toSet()

    override fun add(url: BlockedUrl) {
        // Copia obligatoria: el Set devuelto por SharedPreferences no se debe mutar.
        prefs.edit().putStringSet("urls", HashSet(stored()).apply { add(url.pattern) }).apply()
    }
}
