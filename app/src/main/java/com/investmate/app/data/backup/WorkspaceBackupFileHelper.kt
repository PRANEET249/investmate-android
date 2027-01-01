package com.investmate.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WorkspaceBackupFileHelper {

    fun buildSuggestedFileName(workspaceName: String): String {
        val safeName = workspaceName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Workspace" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "InvestMate_${safeName}_${stamp}.json"
    }

    fun writeCacheBackupAndShare(context: Context, workspaceName: String, jsonContent: String): File {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, buildSuggestedFileName(workspaceName))
        file.writeText(jsonContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "InvestMate Workspace Backup ($workspaceName)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share InvestMate Backup JSON"))
        return file
    }

    fun writeToUri(context: Context, uri: Uri, jsonContent: String) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(jsonContent.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: throw IllegalStateException("Unable to open destination file for writing.")
    }

    fun readFromUri(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("Unable to read selected backup file.")
    }
}