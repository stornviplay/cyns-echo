package com.example.cynsnano

import android.content.Context
import android.net.Uri

class MusicFolderStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveFolderUri(uri: Uri) {
        prefs.edit().putString(KEY_MUSIC_FOLDER_URI, uri.toString()).apply()
    }

    fun getSavedFolderUri(): Uri? {
        val raw = prefs.getString(KEY_MUSIC_FOLDER_URI, null) ?: return null
        return Uri.parse(raw)
    }

    fun clearSavedFolderUri() {
        prefs.edit().remove(KEY_MUSIC_FOLDER_URI).apply()
    }

    fun hasPersistedReadPermission(context: Context, treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == treeUri && permission.isReadPermission
        }
    }

    companion object {
        private const val PREFS_NAME = "cyns_nano_prefs"
        private const val KEY_MUSIC_FOLDER_URI = "music_folder_uri"
    }
}
