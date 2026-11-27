package com.example.tiklive
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlinx.coroutines.*

class MainActivity : Activity() {
    private val ui = MainScope()
    private lateinit var content: FrameLayout
    private lateinit var pages: List<View>
    private lateinit var igStatus: TextView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        content = FrameLayout(this)
        pages = listOf(page("tiktok"), page("snap"), page("insta"), settingsPage())
        listOf("تيك توك", "سناب", "إنستا", "الإعدادات").forEachIndexed { i, t ->
            tabs.addView(Button(this).apply { text = t; textSize = 12f; setOnClickListener { show(i) } },
                LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(tabs)
        root.addView(ScrollView(this).apply { addView(content) })
        setContentView(root)
        show(0)
    }

    override fun onResume() { super.onResume(); updateIg() }
    override fun onDestroy() { ui.cancel(); super.onDestroy() }
    private fun show(i: Int) { content.removeAllViews(); content.addView(pages[i]) }
    private fun updateIg() { if (::igStatus.isInitialized)
        igStatus.text = if (Prefs.session(this).isEmpty()) "إنستغرام: غير مسجّل" else "إنستغرام: مسجّل الدخول" }

    private fun vbox() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
    private fun label(t: String) = TextView(this).apply { text = t; textSize = 16f; setPadding(0, 24, 0, 8) }

    private fun page(pf: String): View {
        val a = this
        val col = vbox()
        val input = EditText(a).apply { hint = "username"; isSingleLine = true }
        val add = Button(a).apply { text = "إضافة حساب" }
        val list = vbox().apply { setPadding(0, 0, 0, 0) }
        val log = TextView(a).apply { setPadding(0, 24, 0, 0) }
        fun refresh() {
            list.removeAllViews()
            Prefs.users(a, pf).forEach { u ->
                val row = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                row.addView(TextView(a).apply { text = "@$u"; textSize = 16f }, LinearLayout.LayoutParams(0, -2, 1f))
                if (pf != "tiktok") row.addView(Button(a).apply { text = "تحقق"
                    setOnClickListener { log.text = "جارٍ فحص @$u ..."; ui.launch { log.text = Stories.run(a, pf, u) } } })
                row.addView(Button(a).apply { text = "حذف"; setOnClickListener { Prefs.removeUser(a, u, pf); refresh() } })
                list.addView(row)
            }
        }
        add.setOnClickListener {
            val u = input.text.toString().trim().removePrefix("@").lowercase()
            if (u.isNotEmpty()) { Prefs.addUser(a, u, pf); input.text.clear(); refresh() }
        }
        col.addView(label(when (pf) { "tiktok" -> "حسابات تيك توك (تسجيل تلقائي للبث)"
            "snap" -> "حسابات سناب شات" else -> "حسابات إنستغرام" }))
        col.addView(input); col.addView(add); col.addView(list)
        if (pf == "tiktok") {
            val sw = Switch(a).apply { text = "تشغيل المراقبة"; isChecked = Prefs.running(a) }
            sw.setOnCheckedChangeListener { _, on ->
                Prefs.setRunning(a, on)
                val i = Intent(a, LiveWatcherService::class.java)
                if (on) startForegroundService(i) else stopService(i)
            }
            col.addView(sw)
            col.addView(TextView(a).apply { text = "\nالجودة وفترة الفحص من تبويب الإعدادات.\nتُحفظ في المعرض: Movies/TikLive/TikTok" })
        } else {
            col.addView(Button(a).apply { text = "تحقق من كل الحسابات"; setOnClickListener {
                ui.launch {
                    val sb = StringBuilder()
                    for (u in Prefs.users(a, pf)) {
                        log.text = sb.toString() + "جارٍ فحص @$u ..."
                        sb.appendLine(Stories.run(a, pf, u)); log.text = sb.toString(); delay(1500)
                    }
                    if (sb.isEmpty()) log.text = "لا توجد حسابات"
                } } })
            col.addView(log)
        }
        refresh()
        return col
    }

    private fun radios(opts: List<Pair<String, String>>, cur: String, pick: (String) -> Unit): RadioGroup {
        val rg = RadioGroup(this)
        opts.forEach { (k, l) -> rg.addView(RadioButton(this).apply { text = l; tag = k; id = View.generateViewId(); isChecked = (k == cur) }) }
        rg.setOnCheckedChangeListener { g, id -> pick(g.findViewById<View>(id).tag as String) }
        return rg
    }

    private fun settingsPage(): View {
        val a = this
        val col = vbox()
        col.addView(label("جودة تسجيل بث تيك توك"))
        col.addView(radios(listOf("origin" to "أعلى جودة (أصلية)", "hd" to "HD", "sd" to "SD", "low" to "منخفضة (توفير بيانات)"),
            Prefs.quality(a)) { Prefs.setQuality(a, it) })
        col.addView(label("فترة فحص البثوث"))
        col.addView(radios(listOf("30" to "30 ثانية", "60" to "دقيقة", "120" to "دقيقتان"),
            Prefs.intervalSec(a).toString()) { Prefs.setInterval(a, it.toInt()) })
        col.addView(TextView(a).apply { text = "التغيير يسري على البثوث الجديدة، وفترة الفحص بعد الدورة الحالية." })
        col.addView(label("إنستغرام"))
        igStatus = TextView(a); col.addView(igStatus)
        col.addView(Button(a).apply { text = "تسجيل الدخول"; setOnClickListener { startActivity(Intent(a, LoginActivity::class.java)) } })
        col.addView(Button(a).apply { text = "تسجيل الخروج"; setOnClickListener { Prefs.setSession(a, ""); updateIg() } })
        col.addView(TextView(a).apply { text = "\nيُنصح باستخدام حساب إنستغرام ثانوي، فالطريقة غير رسمية وقد تعرّض الحساب للتقييد." })
        updateIg()
        return col
    }
}
