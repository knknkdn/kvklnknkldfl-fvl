package com.example.tiklive
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.transformer.*
import kotlinx.coroutines.*
import okhttp3.Request
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.coroutines.resume

object Recorder {
    /** يسجّل البث حتى ينتهي، ثم يحوّله إلى MP4 ويحفظه في المعرض. الفيديو خام فلا توجد تعليقات. */
    suspend fun record(ctx: Context, user: String, url: String) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val raw = File(ctx.cacheDir, "${user}_$stamp.flv")
        try {
            withContext(Dispatchers.IO) {
                val req = Request.Builder().url(url).header("User-Agent", TikTokApi.UA).build()
                TikTokApi.client.newBuilder().readTimeout(30, java.util.concurrent.TimeUnit.SECONDS).build()
                    .newCall(req).execute().use { r ->
                        val src = r.body?.byteStream() ?: return@use
                        raw.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            while (isActive) { val n = src.read(buf); if (n < 0) break; out.write(buf, 0, n) }
                        }
                    }
            }
        } catch (_: Exception) { /* انتهى البث أو انقطع الاتصال */ }
        if (raw.exists() && raw.length() > 100_000) {
            val mp4 = File(ctx.cacheDir, "${user}_$stamp.mp4")
            if (remux(ctx, raw, mp4)) Gallery.save(ctx, mp4, "${user}_$stamp.mp4", true, "TikTok")
            mp4.delete()
        }
        raw.delete()
    }

    private suspend fun remux(ctx: Context, src: File, dst: File): Boolean = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val t = Transformer.Builder(ctx).addListener(object : Transformer.Listener {
                override fun onCompleted(c: Composition, r: ExportResult) { if (cont.isActive) cont.resume(true) }
                override fun onError(c: Composition, r: ExportResult, e: ExportException) { if (cont.isActive) cont.resume(false) }
            }).build()
            t.start(MediaItem.fromUri(Uri.fromFile(src)), dst.absolutePath)
            cont.invokeOnCancellation { t.cancel() }
        }
    }

}
