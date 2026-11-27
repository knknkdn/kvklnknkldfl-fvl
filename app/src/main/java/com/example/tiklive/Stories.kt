package com.example.tiklive
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

/** جلب الستوريات العامة عند الطلب. طرق غير رسمية وقد تتغير. */
object Stories {
    data class Item(val id: String, val url: String, val video: Boolean)

    suspend fun run(ctx: Context, platform: String, user: String): String = withContext(Dispatchers.IO) {
        val items = try {
            if (platform == "snap") snap(user) else {
                val sid = Prefs.session(ctx)
                if (sid.isEmpty()) return@withContext "سجّل دخول إنستغرام من الإعدادات أولًا"
                insta(user, sid)
            }
        } catch (e: Exception) { return@withContext "@$user: فشل الجلب (${e.message})" }
        if (items.isEmpty()) return@withContext "@$user: لا توجد ستوريات حاليًا"
        val fresh = items.filter { !Prefs.isSeen(ctx, "$platform:${it.id}") }
        var ok = 0
        for (it in fresh) {
            if (try { download(ctx, platform, user, it) } catch (e: Exception) { false }) {
                Prefs.markSeen(ctx, "$platform:${it.id}"); ok++
            }
        }
        "@$user: نُزّل $ok جديد من ${items.size}"
    }

    private fun snap(user: String): List<Item> {
        val html = TikTokApi.get("https://www.snapchat.com/add/$user") ?: throw IOException("تعذر الاتصال")
        val m = Regex("<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL).find(html)
            ?: throw IOException("الحساب غير عام أو تغيّر الموقع")
        val out = LinkedHashMap<String, Item>()
        fun walk(o: Any?) {
            when (o) {
                is JSONObject -> {
                    if (o.has("snapUrls")) {
                        val u = o.optJSONObject("snapUrls")?.optString("mediaUrl").orEmpty()
                        if (u.isNotEmpty()) {
                            val t = o.opt("snapMediaType").toString()
                            val id = u.substringBefore('?').hashCode().toString()
                            out[id] = Item(id, u, t == "1" || t.contains("VIDEO", true))
                        }
                    }
                    o.keys().forEach { k -> walk(o.opt(k)) }
                }
                is JSONArray -> for (i in 0 until o.length()) walk(o.opt(i))
            }
        }
        walk(JSONObject(m.groupValues[1]))
        return out.values.toList()
    }

    private fun insta(user: String, sid: String): List<Item> {
        val h = mapOf("User-Agent" to "Instagram 300.0.0.29.110 Android", "X-IG-App-ID" to "936619743392459",
            "Cookie" to "sessionid=$sid")
        val prof = TikTokApi.get("https://i.instagram.com/api/v1/users/web_profile_info/?username=$user", h)
            ?: throw IOException("تعذر الجلب، قد تكون الجلسة منتهية")
        val uid = JSONObject(prof).getJSONObject("data").getJSONObject("user").getString("id")
        val reel = TikTokApi.get("https://i.instagram.com/api/v1/feed/reels_media/?reel_ids=$uid", h)
            ?: throw IOException("تعذر جلب الستوريات")
        val arr = JSONObject(reel).optJSONArray("reels_media") ?: return emptyList()
        val out = ArrayList<Item>()
        for (r in 0 until arr.length()) {
            val items = arr.getJSONObject(r).optJSONArray("items") ?: continue
            for (i in 0 until items.length()) {
                val it = items.getJSONObject(i)
                val id = it.optString("pk", it.optString("id"))
                if (it.optInt("media_type") == 2) {
                    val u = it.optJSONArray("video_versions")?.optJSONObject(0)?.optString("url").orEmpty()
                    if (u.isNotEmpty()) out += Item(id, u, true)
                } else {
                    val u = it.optJSONObject("image_versions2")?.optJSONArray("candidates")?.optJSONObject(0)?.optString("url").orEmpty()
                    if (u.isNotEmpty()) out += Item(id, u, false)
                }
            }
        }
        return out
    }

    private fun download(ctx: Context, platform: String, user: String, item: Item): Boolean {
        val req = Request.Builder().url(item.url).header("User-Agent", TikTokApi.UA).build()
        TikTokApi.client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return false
            val tmp = File.createTempFile("s", ".tmp", ctx.cacheDir)
            r.body!!.byteStream().use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            val ext = if (item.video) "mp4" else "jpg"
            Gallery.save(ctx, tmp, "${user}_${System.currentTimeMillis()}_${item.id.takeLast(6)}.$ext",
                item.video, if (platform == "snap") "Snapchat" else "Instagram")
            tmp.delete()
            return true
        }
    }
}
