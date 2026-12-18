package com.pronotes.app.assistant

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionDeniedException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.pronotes.app.MainActivity
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** System-authorized Android AppFunctions. No existing notebook contents are exposed. */
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "NotesAppFunctionService",
    appFunctionXmlFileName = "notes_app_function_service",
)
abstract class BaseNotesAppFunctionService : AppFunctionService() {
    private fun checkOptIn() {
        if (!SettingsStore.get(applicationContext).settings.value.connectedAssistantEnabled) {
            throw AppFunctionDeniedException("Enable connected assistant actions in Pro Notes settings first.")
        }
    }

    /**
     * Opens the Documents screen so the user can choose their own notebook.
     * @return An immutable action that opens the Documents screen.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openDocuments(): PendingIntent = withContext(Dispatchers.IO) {
        checkOptIn()
        PendingIntent.getActivity(
            applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java).setAction("open_library")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /**
     * Creates an empty notebook in Documents.
     * @param title The user's requested name for the new notebook.
     * @return Confirmation that the notebook was created.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun createNotebook(title: String): String = withContext(Dispatchers.IO) {
        checkOptIn()
        val name = title.trim()
        if (name.isEmpty() || name.length > 200) throw AppFunctionInvalidArgumentException("Enter a title between 1 and 200 characters.")
        val defaults = SettingsStore.get(applicationContext).settings.value
        Repository.get(applicationContext).createNotebook(name, null, 0xFFFFAC72.toInt(), defaults.defaultPaper)
        "Notebook created."
    }

    /**
     * Saves assistant-generated text as a new notebook. Never replaces existing notebooks.
     * @param title The name of the new notebook.
     * @param content The text the user has asked to save.
     * @return Confirmation that the text was saved.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun createTextNote(title: String, content: String): String = withContext(Dispatchers.IO) {
        checkOptIn()
        val name = title.trim()
        if (name.isEmpty() || name.length > 200 || content.isBlank() || content.length > 100_000) {
            throw AppFunctionInvalidArgumentException("Supply a title and text of at most 100,000 characters.")
        }
        Repository.get(applicationContext).importStructuredText(name, content, null)
        "Text note created."
    }
}
