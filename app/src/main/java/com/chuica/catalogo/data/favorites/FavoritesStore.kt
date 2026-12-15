package com.chuica.catalogo.data.favorites

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

/**
 * Favoritos locales. Persisten en el dispositivo sin necesidad de cuenta.
 * Más adelante se respaldarán en Room cuando llegue el catálogo sincronizado.
 */
class FavoritesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _ids = mutableStateOf(
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    )

    val ids: State<Set<String>> = _ids

    fun toggle(productId: String) {
        val current = _ids.value
        val updated = if (productId in current) current - productId else current + productId
        _ids.value = updated
        prefs.edit().putStringSet(KEY_FAVORITES, updated).commit()
    }

    fun clear() {
        _ids.value = emptySet()
        prefs.edit().remove(KEY_FAVORITES).apply()
    }

    private companion object {
        const val PREFS_NAME = "chuica_catalog"
        const val KEY_FAVORITES = "favorites"
    }
}
