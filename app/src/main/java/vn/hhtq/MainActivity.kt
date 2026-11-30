package vn.hhtq

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    data class Item(val title: String, val info: String, val link: String?)

    private val items = mutableListOf<Item>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var status: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 32, 48, 32) }
        status = TextView(this).apply { textSize = 18f; text = "Đang tải lịch phát..." }
        val urlBox = EditText(this).apply {
            hint = "Link video của bạn (.mp4 / .m3u8)"
            inputType = InputType.TYPE_TEXT_VARIATION_URI; setSingleLine()
        }
        val play = Button(this).apply {
            text = "Phát link"
            setOnClickListener {
                val u = urlBox.text.toString().trim()
                if (u.isNotEmpty()) startActivity(Intent(this@MainActivity, PlayerActivity::class.java).putExtra("url", u))
            }
        }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        val list = ListView(this).apply {
            this.adapter = this@MainActivity.adapter
            setOnItemClickListener { _, _, i, _ ->
                val l = items[i].link
                if (l != null) startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l)))
                else Toast.makeText(this@MainActivity, "Chưa có link xem hợp pháp cho bộ này", Toast.LENGTH_SHORT).show()
            }
        }
        listOf(status, urlBox, play, list).forEach { root.addView(it) }
        setContentView(root)
        load()
    }

    private fun s(o: JSONObject, k: String) = if (o.isNull(k)) "" else o.getString(k)

    private fun load() = thread {
        try {
            val q = "{Page(perPage:50){media(type:ANIME,countryOfOrigin:CN,status:RELEASING,sort:POPULARITY_DESC)" +
                "{title{romaji native english} nextAiringEpisode{episode airingAt} externalLinks{url type}}}}"
            val c = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Accept", "application/json")
            c.outputStream.use { it.write(JSONObject().put("query", q).toString().toByteArray()) }
            val arr = JSONObject(c.inputStream.bufferedReader().readText())
                .getJSONObject("data").getJSONObject("Page").getJSONArray("media")
            val fmt = SimpleDateFormat("EEE dd/MM HH:mm", Locale("vi"))
            val out = mutableListOf<Pair<Long, Item>>()
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i); val t = m.getJSONObject("title")
                val name = listOf("native", "english", "romaji").map { s(t, it) }.firstOrNull { it.isNotEmpty() } ?: "?"
                val n = m.optJSONObject("nextAiringEpisode")
                val at = n?.getLong("airingAt") ?: Long.MAX_VALUE
                val info = if (n != null) "Tập ${n.getInt("episode")} • ${fmt.format(Date(at * 1000))}" else "Chưa có lịch"
                var link: String? = null
                val ls = m.getJSONArray("externalLinks")
                for (j in 0 until ls.length()) {
                    val l = ls.getJSONObject(j)
                    if (s(l, "type") == "STREAMING") { link = s(l, "url"); break }
                }
                out.add(at to Item(name, info, link))
            }
            out.sortBy { it.first }
            runOnUiThread {
                items.clear(); items.addAll(out.map { it.second })
                adapter.clear(); adapter.addAll(items.map { "${it.title}\n${it.info}" })
                status.text = "Phim hoạt hình TQ đang chiếu (cập nhật mỗi lần mở app)"
            }
        } catch (e: Exception) {
            runOnUiThread { status.text = "Không tải được lịch phát: ${e.message}" }
        }
    }
}
