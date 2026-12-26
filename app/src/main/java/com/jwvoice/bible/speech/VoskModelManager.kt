package com.jwvoice.bible.speech

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object VoskModelManager {
    private const val MODEL_DIR_NAME = "vosk-model-small-pt-0.3"
    private const val MODEL_ZIP_URL = "https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip"

    fun getModelDir(context: Context): File {
        return File(context.filesDir, MODEL_DIR_NAME)
    }

    fun isModelReady(context: Context): Boolean {
        val dir = getModelDir(context)
        return File(dir, "final.mdl").exists() || File(dir, "am/final.mdl").exists()
    }

    /** Removes a broken model so that the next download starts clean. */
    fun deleteModel(context: Context) {
        getModelDir(context).deleteRecursively()
    }

    /**
     * Downloads and extracts the lightweight 31 MB Portuguese Vosk model
     * (`vosk-model-small-pt-0.3`) into app internal storage for 100% offline use.
     */
    suspend fun ensureModelDownloaded(
        context: Context,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetDir = getModelDir(context)
        if (isModelReady(context)) {
            onProgress(1f)
            return@withContext Result.success(targetDir)
        }

        val tempZip = File(context.cacheDir, "$MODEL_DIR_NAME.zip")
        // Extract here first, then move the folder that actually holds the model
        val stagingDir = File(context.filesDir, "$MODEL_DIR_NAME.tmp")
        try {
            val connection = (URL(MODEL_ZIP_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            connection.connect()
            if (connection.responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Erro HTTP ${connection.responseCode} ao baixar modelo")
                )
            }

            val totalBytes = connection.contentLengthLong.coerceAtLeast(30_000_000L)
            var downloadedBytes = 0L

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(tempZip).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val downloadRatio = (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 0.85f)
                        onProgress(downloadRatio)
                    }
                }
            }

            stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val canonicalDest = stagingDir.canonicalPath + File.separator
            ZipInputStream(BufferedInputStream(tempZip.inputStream())).use { zis ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val entry = zis.nextEntry ?: break

                    val outFile = File(stagingDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                        throw SecurityException("Invalid zip entry: ${entry.name}")
                    }

                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val len = zis.read(buffer)
                                if (len == -1) break
                                fos.write(buffer, 0, len)
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            // Find final.mdl wherever it is: <root>/final.mdl or <root>/am/final.mdl
            val mdl = stagingDir.walkTopDown().firstOrNull { it.isFile && it.name == "final.mdl" }
            val modelRoot = mdl?.parentFile?.let { if (it.name == "am") it.parentFile else it }
            if (modelRoot == null) {
                val found = stagingDir.walkTopDown().filter { it.isFile }.take(10)
                    .joinToString { it.relativeTo(stagingDir).path }
                return@withContext Result.failure(
                    IllegalStateException("final.mdl não encontrado. Arquivos extraídos: $found")
                )
            }

            targetDir.deleteRecursively()
            if (!modelRoot.renameTo(targetDir)) {
                return@withContext Result.failure(
                    IllegalStateException("Não foi possível mover o modelo para ${targetDir.path}")
                )
            }
            onProgress(1f)
            Result.success(targetDir)
        } catch (e: Exception) {
            targetDir.deleteRecursively()
            Result.failure(e)
        } finally {
            tempZip.delete()
            stagingDir.deleteRecursively()
        }
    }
}
