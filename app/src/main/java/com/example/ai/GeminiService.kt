package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiService {
    private val TAG = "GeminiService"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Retrieve active API key safely from BuildConfig
    private fun getApiKey(): String {
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            if (key == "MY_GEMINI_API_KEY" || key.isBlank()) "" else key
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun generateDJIntro(oldSong: String, oldArtist: String, newSong: String, newArtist: String): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return@withContext "*(Ambient Synths Rise)* Hey listeners! That was '$oldSong' by $oldArtist. Buckle up, because we're entering hyperspace with our next orbital jam, '$newSong' by $newArtist! Stream on!"
        }

        val prompt = "Act as a futuristic, energetic Aero Cyber AI DJ. Provide a 1-sentence, quick, engaging radio announcer transition into the next song. Do NOT use emojis. Transition FROM '$oldSong' by $oldArtist TO '$newSong' by $newArtist. Keep it under 25 words."
        
        try {
            val result = queryGemini(prompt, apiKey)
            if (result.isNotBlank()) result else "Transitioning directly to the premium beats of '$newSong' by $newArtist!"
        } catch (e: Exception) {
            Log.e(TAG, "DJ Intro failed", e)
            "Next up in the queue, let's roll right into '$newSong' by $newArtist!"
        }
    }

    suspend fun generateLyrics(songTitle: String, artist: String, genre: String, translateTo: String? = null): List<String> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        val suffix = if (translateTo != null) " Translate each line's lyrics into $translateTo in parentheses." else ""
        if (apiKey.isBlank()) {
            // Creative preloaded local synced karaoke lines fallback!
            return@withContext when (songTitle) {
                "Nebula Drift" -> listOf(
                    "[00:00] (Instrumental opening: heavy synthesizers kick to life)",
                    "[00:08] Riding the starlight wave, neon in my soul$suffix",
                    "[00:16] Scanning the galactic grid, taking full control$suffix",
                    "[00:24] Infinite engines humming, frequencies ascend$suffix",
                    "[00:32] We drift through nebula fields where solar currents bend$suffix",
                    "[00:40] (Instrumental synthesizer solo: Bass Boost engaged)",
                    "[00:52] Cyber cities calling from across the dark screen$suffix",
                    "[01:05] Driving down the binary path, a digital machine$suffix"
                )
                "Rainy Lofi Cafe" -> listOf(
                    "[00:00] (Rain sounds crackle against glass panels)",
                    "[00:10] Warm espresso rising, steam upon the windowpane$suffix",
                    "[00:22] Chilled chords playing, brushing off the daily stress and strain$suffix",
                    "[00:35] Dust inside the grooves, a vinyl symphony of old$suffix",
                    "[00:48] Cozy blankets wrapped around, while autumn stories fold$suffix",
                    "[01:00] (Instrumental relax: Lofi filters sweeping lows)",
                    "[01:15] Cup is half full, drifting in a hazy stream of gold$suffix"
                )
                "Zen Ocean" -> listOf(
                    "[00:00] (Ocean tide rolling over smooth pebbles, singing bowls chime)",
                    "[00:15] Breathe with the tide that comes and goes$suffix",
                    "[00:40] Silent peace that the deep blue ocean knows$suffix",
                    "[01:05] Mind like water quiet, clear, and absolute$suffix",
                    "[01:30] Resonance of the earth wash away the acute$suffix",
                    "[01:55] Under the waves, absolute silence glow$suffix"
                )
                else -> listOf(
                    "[00:00] (Melodious procedural chords swelling)",
                    "[00:10] Listening to the digital pulse of Aero Music play$suffix",
                    "[00:20] Perfect interactive frequency driving night and day$suffix",
                    "[00:30] Equalizer sliders pulsing, visualizer spikes are clean$suffix",
                    "[00:40] The most futuristic audio player you have ever seen$suffix"
                )
            }
        }

        val prompt = """
            Generate beautifully poetic, futuristic song lyrics with timestamps for a song titled '$songTitle' by '$artist' in the '$genre' genre.
            Format STRICTLY with 8 lines starting with time codes, e.g. '[00:10] Line lyrics here'.
            Keep time codes under 01:20.$suffix
        """.trimIndent()

        try {
            val responseText = queryGemini(prompt, apiKey)
            if (responseText.isNotBlank()) {
                val lines = responseText.split("\n")
                    .map { it.trim() }
                    .filter { it.contains(Regex("\\[\\d{2}:\\d{2}\\]")) }
                if (lines.isNotEmpty()) return@withContext lines
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lyrics generation failed", e)
        }

        // Return generic fallback
        listOf(
            "[00:00] (AI-Generated Ambient Prelude)",
            "[00:10] Pulsing synthwaves echo in the deep dark cloud",
            "[00:20] Turning up the volume slider, audio gets loud",
            "[00:30] Aero Music player takes us to the stars tonight",
            "[00:45] Equalizer bars are dancing in the neon light"
        )
    }

    suspend fun getMoodRecommendations(mood: String): List<Recommendation> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return@withContext when (mood) {
                "Cyberpunk Energy" -> listOf(
                    Recommendation("Hyperdrive Grid", "Synthwave Syndicate", "Pop Electro", "Ultra heavy arppegiator loops designed for high performance neon racing."),
                    Recommendation("Laser Grid", "Midnight Glide", "Electro", "Pulsing drum lines that will activate your focus core completely.")
                )
                "Rainy Cozy Chill" -> listOf(
                    Recommendation("Coffee & Records", "Lofi Sunset", "Lofi Jazz", "Analog dust overlaying sub-frequency jazz basslines perfect for warm cafes."),
                    Recommendation("Distant Whistle", "Vapour Tape", "Ambient", "Slow reverbed bells with dynamic echo loops to clear active stress.")
                )
                else -> listOf(
                    Recommendation("Inner Horizon", "Karma Sphere", "Ambient", "Ethereal crystal bowl resonance tuned specifically to delta healing brainwaves."),
                    Recommendation("Deep Breath", "Mountain Flute", "Zen Yoga", "Slow cinematic wind synthesizer patterns that soothe respiratory rhythm.")
                )
            }
        }

        val prompt = """
            Provide exactly 3 custom premium music recommendations matching a user whose mood is '$mood'.
            Format response strictly as a JSON array of objects, where each object has parameters:
            - title: String (song name)
            - artist: String (maker artist)
            - genre: String (music genre classification)
            - description: String (1 sentence description of why it fits the mood)
            Do NOT return markdown blocks, only raw JSON.
        """.trimIndent()

        try {
            val responseText = queryGemini(prompt, apiKey, isJson = true)
            val jsonArray = JSONArray(responseText)
            val list = mutableListOf<Recommendation>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Recommendation(
                        title = obj.getString("title"),
                        artist = obj.getString("artist"),
                        genre = obj.getString("genre"),
                        description = obj.getString("description")
                    )
                )
            }
            if (list.isNotEmpty()) return@withContext list
        } catch (e: Exception) {
            Log.e(TAG, "Mood recommendation failed", e)
        }

        // Basic default recommendation list
        listOf(Recommendation("Cosmic Sleep", "Star Voyager", "Meditation", "Soothing low-frequecy soundwaves."))
    }

    private fun queryGemini(prompt: String, apiKey: String, isJson: Boolean = false): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        
        val contentObj = JSONObject().apply {
            put("parts", JSONArray().put(JSONObject().apply {
                put("text", prompt)
            }))
        }
        val requestBodyJson = JSONObject().apply {
            put("contents", JSONArray().put(contentObj))
            if (isJson) {
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                })
            }
        }

        val body = requestBodyJson.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return ""
            val bodyString = response.body?.string() ?: return ""
            
            val jsonResponse = JSONObject(bodyString)
            val candidates = jsonResponse.getJSONArray("candidates")
            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            return parts.getJSONObject(0).getString("text").trim()
        }
    }
}

data class Recommendation(
    val title: String,
    val artist: String,
    val genre: String,
    val description: String
)
