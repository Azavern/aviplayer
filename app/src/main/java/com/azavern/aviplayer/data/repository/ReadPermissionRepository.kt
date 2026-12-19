package com.azavern.aviplayer.data.repository

import android.content.Context
import android.content.Intent
import android.database.SQLException
import android.net.Uri
import android.util.Log
import com.azavern.aviplayer.data.db.AppDatabase
import com.azavern.aviplayer.data.source.PreferenceDataSource
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** A soundtrack and subtitle may share the same SAF grant. Revoke only when both stop using it. */
@Singleton
class ReadPermissionRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val preferences: PreferenceDataSource,
    private val database: AppDatabase
) {
    private val resolver = context.contentResolver
    fun has(uri: Uri): Boolean = resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
    fun retain(uri: Uri) { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }

    suspend fun releaseIfUnused(uri: Uri) = withContext(Dispatchers.IO) {
        try {
            val key = uri.toString()
            val dao = database.subtitlePreferenceDao()
            if (preferences.getAudioConfig().first().source.uri == key ||
                dao.uses(key) || dao.folders().any { it.uri == key }) return@withContext
            if (has(uri)) resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            Log.w("ReadGrants", "Read grant already unavailable")
        } catch (_: IOException) {
            Log.w("ReadGrants", "Read grant retained until references can be checked")
        } catch (_: SQLException) {
            Log.w("ReadGrants", "Read grant retained until references can be checked")
        }
    }
}
