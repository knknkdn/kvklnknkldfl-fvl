package com.example.tiklive
import android.app.Activity
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class LoginActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.loadUrl("https://www.instagram.com/accounts/login/")
        val btn = Button(this).apply {
            text = "تم تسجيل الدخول — حفظ الجلسة"
            setOnClickListener {
                val ck = CookieManager.getInstance().getCookie("https://www.instagram.com").orEmpty()
                val sid = Regex("sessionid=([^;]+)").find(ck)?.groupValues?.get(1)
                if (sid != null) { Prefs.setSession(this@LoginActivity, sid); finish() }
                else Toast.makeText(this@LoginActivity, "أكمل تسجيل الدخول أولًا", Toast.LENGTH_SHORT).show()
            }
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(btn)
        root.addView(wv, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }
}
