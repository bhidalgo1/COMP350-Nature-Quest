package com.example.naturequesthomescreen.nature

import android.net.Uri
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Public, read-only lookups. No API key or iNaturalist login is needed. */
object INaturalistRepository {
    private val mutex = Mutex()
    private val cache = object : LinkedHashMap<String, JSONObject>(40, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, JSONObject>?): Boolean = size > 40
    }
    private var nextRequestAt = 0L

    suspend fun searchAnimals(query: String): List<AnimalTaxon> {
        val clean = query.trim().take(100)
        if (clean.length < 2) return emptyList()
        val uri = Uri.parse("https://api.inaturalist.org/v1/taxa/autocomplete").buildUpon()
            .appendQueryParameter("q", clean.lowercase(Locale.ROOT))
            .appendQueryParameter("taxon_id", "1") // Animalia, including all animal groups
            .appendQueryParameter("is_active", "true")
            .appendQueryParameter("locale", "en")
            .appendQueryParameter("per_page", "20").build()
        val rows = request(uri.toString()).getJSONArray("results")
        return (0 until rows.length()).map { AnimalTaxon.fromJson(rows.getJSONObject(it)) }
    }

    suspend fun getAnimal(id: Long): AnimalTaxon {
        require(id > 0)
        val rows = request("https://api.inaturalist.org/v1/taxa/$id?locale=en").getJSONArray("results")
        if (rows.length() == 0) throw IOException("This animal is no longer available.")
        return AnimalTaxon.fromJson(rows.getJSONObject(0))
    }

    /** Only fetch the Wikipedia article linked by iNaturalist, avoiding ambiguous name searches. */
    suspend fun getDescription(taxon: AnimalTaxon): String {
        val article = Uri.parse(taxon.wikipediaUrl)
        if (article.host != "en.wikipedia.org" || !article.path.orEmpty().startsWith("/wiki/")) return ""
        val title = article.path.orEmpty().removePrefix("/wiki/")
        val url = Uri.parse("https://en.wikipedia.org/w/api.php").buildUpon()
            .appendQueryParameter("action", "query")
            .appendQueryParameter("format", "json")
            .appendQueryParameter("formatversion", "2")
            .appendQueryParameter("prop", "extracts")
            .appendQueryParameter("exintro", "1")
            .appendQueryParameter("explaintext", "1")
            .appendQueryParameter("redirects", "1")
            .appendQueryParameter("titles", title).build().toString()
        return request(url).optJSONObject("query")?.optJSONArray("pages")
            ?.optJSONObject(0)?.optString("extract", "").orEmpty()
    }

    // Shared throttle and bounded session cache for both search and the post picker.
    private suspend fun request(url: String): JSONObject = mutex.withLock {
        cache[url]?.let { return@withLock it }
        delay((nextRequestAt - SystemClock.elapsedRealtime()).coerceAtLeast(0))
        nextRequestAt = SystemClock.elapsedRealtime() + 1100
        try {
            val result = withContext(Dispatchers.IO) {
                val connection = URL(url).openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 12000
                    connection.readTimeout = 12000
                    connection.setRequestProperty("User-Agent", "NatureQuest/1.0 (Android; educational animal lookup)")
                    connection.setRequestProperty("Accept", "application/json")
                    val status = connection.responseCode
                    if (status == 429) {
                        val seconds = connection.getHeaderField("Retry-After")?.toLongOrNull() ?: 60L
                        nextRequestAt = SystemClock.elapsedRealtime() + seconds.coerceIn(1, 300) * 1000
                        throw IOException("Animal lookup is busy. Please wait a minute and try again.")
                    }
                    if (status !in 200..299) throw IOException("Animal lookup is unavailable. Please try again.")
                    connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
                } finally { connection.disconnect() }
            }
            currentCoroutineContext().ensureActive()
            cache[url] = result
            result
        } catch (error: IOException) {
            throw IOException(error.message ?: "Couldn't load animal data. Check your connection and try again.", error)
        }
    }
}
