package com.example.tiklive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** طرق غير رسمية: قد تتغير وتحتاج تحديثًا من وقت لآخر. */
object TikTokApi {
    const val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    fun get(url: String, headers: Map<String, String> = emptyMap()): String? = try {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        headers.forEach { (k, v) -> b.header(k, v) }
        client.newCall(b.build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
    } catch (e: Exception) { null }

    fun roomId(user: String): String? {
        val html = get("https://www.tiktok.com/@$user/live") ?: return null
        val id = Regex("\"roomId\":\"(\\d+)\"").find(html)?.groupValues?.get(1)
        return if (id == null || id == "0") null else id
    }

    fun isAlive(roomId: String): Boolean {
        val j = get("https://webcast.tiktok.com/webcast/room/check_alive/?aid=1988&room_ids=$roomId") ?: return false
        return try { JSONObject(j).getJSONArray("data").getJSONObject(0).optBoolean("alive") } catch (e: Exception) { false }
    }

    fun streamUrl(roomId: String, quality: String): String? {
        val j = get("https://webcast.tiktok.com/webcast/room/info/?aid=1988&room_id=$roomId") ?: return null
        return try {
            val flv = JSONObject(j).getJSONObject("data").getJSONObject("stream_url").getJSONObject("flv_pull_url")
            val order = when (quality) {
                "origin" -> listOf("FULL_HD1", "HD1", "SD2", "SD1")
                "hd" -> listOf("HD1", "SD2", "SD1", "FULL_HD1")
                "sd" -> listOf("SD2", "SD1", "HD1", "FULL_HD1")
                else -> listOf("SD1", "SD2", "HD1", "FULL_HD1")
            }
            order.firstOrNull { flv.has(it) }?.let { flv.getString(it) }
        } catch (e: Exception) { null }
    }
}
