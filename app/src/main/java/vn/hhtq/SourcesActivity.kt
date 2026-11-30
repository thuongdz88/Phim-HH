package vn.hhtq

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

fun fixUrl(u: String) = u.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }

fun saveSource(ctx: Context, name: String, url: String) {
    val p = ctx.getSharedPreferences("src", Context.MODE_PRIVATE)
    val arr = JSONArray(p.getString("list", "[]"))
    arr.put(JSONObject().put("n", name).put("u", url))
    p.edit().putString("list", arr.toString()).apply()
}

class SourcesActivity : Activity() {
    private val names = mutableListOf<String>()
    private val urls = mutableListOf<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var boostBtn: Button
    private val prefs by lazy { getSharedPreferences("src", MODE_PRIVATE) }

    private fun big(b: Button) { b.textSize = 22f; b.setPadding(32, 24, 32, 24) }

    private fun boostLevel() = prefs.getInt("boost", 2).coerceIn(0, BOOST_DB.size - 1)

    private fun updateBoost() { boostBtn.text = "Âm lượng thêm: +${BOOST_DB[boostLevel()]} dB (bấm để đổi)" }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(64, 40, 64, 40) }
        val title = TextView(this).apply { text = "Nguồn của tôi"; textSize = 32f }
        val hint = TextView(this).apply { text = "Phím lên/xuống chọn • OK mở • Giữ OK để xóa"; textSize = 18f }
        val add = Button(this).apply { text = "Thêm nguồn"; setOnClickListener { addDialog() } }
        val sched = Button(this).apply {
            text = "Lịch phim hoạt hình TQ mới"
            setOnClickListener { startActivity(Intent(this@SourcesActivity, MainActivity::class.java)) }
        }
        boostBtn = Button(this).apply {
            setOnClickListener {
                prefs.edit().putInt("boost", (boostLevel() + 1) % BOOST_DB.size).apply()
                updateBoost()
            }
        }
        listOf(add, sched, boostBtn).forEach { big(it) }
        updateBoost()
        adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, mutableListOf<String>()) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.textSize = 22f
                v.setPadding(24, 24, 24, 24)
                return v
            }
        }
        val list = ListView(this).apply {
            this.adapter = this@SourcesActivity.adapter
            selector = ColorDrawable(0x663B82F6)
            setOnItemClickListener { _, _, i, _ -> open(urls[i]) }
            setOnItemLongClickListener { _, _, i, _ -> confirmDelete(i); true }
        }
        listOf(title, hint, add, sched, boostBtn, list).forEach { root.addView(it) }
        setContentView(root)
        load()
    }

    override fun onResume() { super.onResume(); if (::adapter.isInitialized) load() }

    private fun load() {
        names.clear(); urls.clear()
        val arr = JSONArray(prefs.getString("list", "[]"))
        for (i in 0 until arr.length()) { names.add(arr.getJSONObject(i).getString("n")); urls.add(arr.getJSONObject(i).getString("u")) }
        refresh()
    }

    private fun refresh() {
        adapter.clear(); adapter.addAll(names.indices.map { "${names[it]}\n${urls[it]}" })
        val arr = JSONArray()
        names.indices.forEach { arr.put(JSONObject().put("n", names[it]).put("u", urls[it])) }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    private fun addDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 16, 48, 0) }
        val n = EditText(this).apply { hint = "Tên nguồn"; setSingleLine() }
        val u = EditText(this).apply { hint = "Địa chỉ web hoặc link video (.mp4/.m3u8)"; inputType = InputType.TYPE_TEXT_VARIATION_URI; setSingleLine() }
        val paste = Button(this).apply {
            text = "Dán link đã sao chép"
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val t = cm.primaryClip?.getItemAt(0)?.text?.toString()
                if (!t.isNullOrBlank()) u.setText(t)
            }
        }
        box.addView(n); box.addView(u); box.addView(paste)
        AlertDialog.Builder(this).setTitle("Thêm nguồn").setView(box)
            .setPositiveButton("Lưu") { _, _ ->
                val url = u.text.toString().trim()
                if (url.isNotEmpty()) {
                    val fixed = fixUrl(url)
                    names.add(n.text.toString().trim().ifEmpty { fixed.substringAfter("//").substringBefore("/") })
                    urls.add(fixed); refresh()
                }
            }.setNegativeButton("Hủy", null).show()
    }

    private fun confirmDelete(i: Int) {
        AlertDialog.Builder(this).setMessage("Xóa nguồn \"${names[i]}\"?")
            .setPositiveButton("Xóa") { _, _ -> names.removeAt(i); urls.removeAt(i); refresh() }
            .setNegativeButton("Hủy", null).show()
    }

    private fun open(url: String) {
        val path = url.substringBefore("?").lowercase()
        val direct = listOf(".mp4", ".m3u8", ".mkv", ".mpd", ".webm", ".mov").any { path.endsWith(it) }
        val target = if (direct) PlayerActivity::class.java else BrowserActivity::class.java
        startActivity(Intent(this, target).putExtra("url", url))
    }
}
