package com.example.tiklive
import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    /** platform: tiktok | snap | insta */
    fun users(c: Context, pf: String = "tiktok"): List<String> =
        p(c).getStringSet("users_$pf", emptySet())!!.toList().sorted()
    fun addUser(c: Context, u: String, pf: String) {
        p(c).edit().putStringSet("users_$pf", p(c).getStringSet("users_$pf", emptySet())!! + u).apply() }
    fun removeUser(c: Context, u: String, pf: String) {
        p(c).edit().putStringSet("users_$pf", p(c).getStringSet("users_$pf", emptySet())!! - u).apply() }
    /** جودة تسجيل تيك توك: origin | hd | sd | low */
    fun quality(c: Context) = p(c).getString("quality", "origin")!!
    fun setQuality(c: Context, q: String) { p(c).edit().putString("quality", q).apply() }
    fun intervalSec(c: Context) = p(c).getInt("interval", 60)
    fun setInterval(c: Context, s: Int) { p(c).edit().putInt("interval", s).apply() }
    fun session(c: Context) = p(c).getString("ig_session", "")!!
    fun setSession(c: Context, s: String) { p(c).edit().putString("ig_session", s).apply() }
    fun running(c: Context) = p(c).getBoolean("running", false)
    fun setRunning(c: Context, b: Boolean) { p(c).edit().putBoolean("running", b).apply() }
    fun isSeen(c: Context, id: String) = p(c).getStringSet("seen", emptySet())!!.contains(id)
    fun markSeen(c: Context, id: String) { p(c).edit().putStringSet("seen", p(c).getStringSet("seen", emptySet())!! + id).apply() }
}
