package com.jose.localagents.local.model

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ModelManager(
    private val context: Context,
    private val modelsDirName: String = "models"
) {

    private val modelsDir: File
        get() = File(context.filesDir, modelsDirName).apply {
            if (!exists()) mkdirs()
        }

    fun getModelFile(modelFileName: String): File {
        return File(modelsDir, modelFileName)
    }

    fun getModelPath(modelFileName: String): String? {
        val file = getModelFile(modelFileName)
        return if (file.exists()) file.absolutePath else null
    }

    fun modelExists(modelFileName: String): Boolean {
        return getModelFile(modelFileName).exists()
    }

    private companion object {
        const val MAX_REDIRECTS = 5
        val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    }

    private fun openConnection(
        url: String,
        bearerToken: String
    ): HttpURLConnection {
        var currentUrl = url
        var redirectCount = 0

        while (true) {
            val parsedUrl = URL(currentUrl)
            val connection = (parsedUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "*/*")
                doInput = true
            }

            val isOriginalHost = URL(url).host == parsedUrl.host
            if (isOriginalHost) {
                connection.setRequestProperty("Authorization", "Bearer $bearerToken")
            }

            connection.connect()
            val responseCode = connection.responseCode

            if (responseCode in REDIRECT_CODES) {
                connection.disconnect()
                val location = connection.getHeaderField("Location")
                    ?: throw IOException("Redirect $responseCode but no Location header")

                currentUrl = if (location.startsWith("http")) {
                    location
                } else {
                    URL(parsedUrl, location).toString()
                }

                redirectCount++
                if (redirectCount > MAX_REDIRECTS) {
                    throw IOException("Too many redirects ($redirectCount)")
                }
                continue
            }

            if (responseCode !in 200..299) {
                connection.disconnect()
                throw IOException("Download failed. HTTP $responseCode")
            }

            return connection
        }
    }

    suspend fun downloadModel(
        url: String,
        bearerToken: String,
        modelFileName: String,
        onProgress: ((Float) -> Unit)? = null
    ): String = withContext(Dispatchers.IO) {
        val destinationFile = getModelFile(modelFileName)
        val tempFile = File(destinationFile.absolutePath + ".tmp")

        var connection: HttpURLConnection? = null

        try {
            connection = openConnection(url, bearerToken)

            val contentLength = connection.contentLengthLong

            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var bytesRead: Int
                    var downloadedBytes = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        if (contentLength > 0) {
                            val progress = downloadedBytes.toFloat() / contentLength.toFloat()
                            onProgress?.invoke(progress.coerceIn(0f, 1f))
                        }
                    }

                    output.flush()
                }
            }

            if (destinationFile.exists()) {
                destinationFile.delete()
            }

            val renamed = tempFile.renameTo(destinationFile)
            if (!renamed) {
                throw IOException("Could not move temp file to final destination")
            }

            destinationFile.absolutePath
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    fun deleteModel(modelFileName: String): Boolean {
        val file = getModelFile(modelFileName)
        return !file.exists() || file.delete()
    }
}