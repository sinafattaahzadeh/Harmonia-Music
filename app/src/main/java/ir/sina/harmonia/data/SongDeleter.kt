package ir.sina.harmonia.data

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DeleteOutcome {
    data object Deleted : DeleteOutcome

    /** The system must ask the person first. [retry] is true on Android 10, where the delete is repeated after approval. */
    class Confirm(val sender: IntentSender, val retry: Boolean) : DeleteOutcome

    data object Failed : DeleteOutcome
}

/** Deletes audio files from the device through the proper MediaStore flow for each Android version. */
class SongDeleter(private val context: Context) {
    suspend fun delete(song: Song): DeleteOutcome = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext try {
                DeleteOutcome.Confirm(MediaStore.createDeleteRequest(resolver, listOf(song.uri)).intentSender, false)
            } catch (_: Exception) {
                DeleteOutcome.Failed
            }
        }
        try {
            if (resolver.delete(song.uri, null, null) > 0) DeleteOutcome.Deleted else DeleteOutcome.Failed
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                DeleteOutcome.Confirm(e.userAction.actionIntent.intentSender, true)
            } else {
                DeleteOutcome.Failed
            }
        }
    }
}
