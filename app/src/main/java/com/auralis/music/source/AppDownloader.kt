package com.auralis.music.source

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class AppDownloader : Downloader() {

    override fun execute(request: Request): Response {
        val url = URL(request.url())
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.requestMethod = request.httpMethod()
        
        request.headers().forEach { (key, values) ->
            if (key.equals("Host", ignoreCase = true)) return@forEach
            for (value in values) {
                connection.addRequestProperty(key, value)
            }
        }
        
        if (request.dataToSend() != null) {
            connection.doOutput = true
            connection.outputStream.write(request.dataToSend())
        }

        val responseCode = connection.responseCode
        val responseMessage = connection.responseMessage
        
        val headers = connection.headerFields.filterKeys { it != null }
            .mapValues { it.value.toList() }
            
        val inputStream: InputStream? = if (responseCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }
        
        val responseBody = inputStream?.use { it.readBytes() }?.let { String(it, Charsets.UTF_8) } ?: ""
        
        val targetUrl = connection.url.toString()
        
        return Response(
            responseCode,
            responseMessage,
            headers,
            responseBody,
            targetUrl
        )
    }
}
