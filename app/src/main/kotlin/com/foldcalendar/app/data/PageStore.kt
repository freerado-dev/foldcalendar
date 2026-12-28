package com.foldcalendar.app.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.foldcalendar.app.model.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A pen stroke; points are x, y pairs: x is a fraction of the page width, y of the page height (of the width on day pages), [width] is a fraction of the page width. */
class Stroke(val color: Int, val width: Float, val marker: Boolean, val points: FloatArray)

/** What the owner wrote on one page of the calendar. */
class PageData(val key: String, text: String = "", strokes: List<Stroke> = emptyList()) {
    var text by mutableStateOf(text)
    var strokes by mutableStateOf(strokes)
    val isEmpty get() = text.isBlank() && strokes.isEmpty()
}

/** Notes and drawings, one small file per page. */
class PageStore(ctx: Context) {
    private val dir = File(ctx.filesDir, "pages").apply { mkdirs() }
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val loaded = HashMap<String, PageData>()
    /** Pages with something on them, for the pencil marks in the month table. */
    private val written = mutableStateMapOf<String, Boolean>().apply { dir.list()?.forEach { if (it.endsWith(".json")) put(it.removeSuffix(".json"), true) } }

    fun key(v: View, page: Int) = "${v.name[0]}$page"
    fun has(v: View, page: Int) = written.containsKey(key(v, page))

    fun get(v: View, page: Int): PageData = byKey(key(v, page))
    private var edition by mutableIntStateOf(0) // grows when a backup was read, so pages on screen are looked up again
    fun byKey(k: String): PageData = edition.let { loaded.getOrPut(k) { if (File(dir, "$k.json").exists()) read(k) else PageData(k) } }

    val count get() = written.size

    suspend fun export(): JSONObject = withContext(io.coroutineContext) {
        JSONObject().apply { dir.list().orEmpty().filter { it.endsWith(".json") }.forEach { n -> runCatching { put(n.removeSuffix(".json"), JSONObject(file(n.removeSuffix(".json")).readFully().decodeToString())) } } }
    }

    /** Adds pages of a backup; a page that is in both comes from the backup. Returns their number. */
    suspend fun import(o: JSONObject): Int {
        val keys = o.keys().asSequence().filter { it.matches(Regex("[DWMY][0-9]{1,7}(all)?")) && o.optJSONObject(it) != null }.toList()
        withContext(io.coroutineContext) { keys.forEach { k -> write(k, o.getJSONObject(k).toString()) } }
        loaded.clear(); keys.forEach { written[it] = true }; edition++
        return keys.size
    }

    private fun write(k: String, s: String) {
        val f = file(k); val out = f.startWrite()
        try { out.write(s.toByteArray()); f.finishWrite(out) } catch (e: Exception) { f.failWrite(out); throw e }
    }

    fun setText(p: PageData, text: String) { p.text = text; save(p) }
    fun setStrokes(p: PageData, strokes: List<Stroke>) { p.strokes = strokes; save(p) }

    private fun file(k: String) = AtomicFile(File(dir, "$k.json"))

    private fun read(k: String): PageData = runCatching {
        val o = JSONObject(file(k).readFully().decodeToString())
        val a = o.optJSONArray("ink") ?: JSONArray()
        // Day pages got a lower header in version 2; older drawings below it move up together with the text.
        val up = if (k.startsWith("D") && o.optInt("v") < 2) 0.1f else 0f
        PageData(k, o.optString("text"), (0 until a.length()).map { i ->
            val s = a.getJSONObject(i)
            Stroke(s.getInt("c"), s.getDouble("w").toFloat(), s.optBoolean("m"), s.getString("p").split(' ').map { it.toFloat() / 10000f }.toFloatArray().also { p -> if (up > 0f && (1 until p.size step 2).all { p[it] > 0.33f }) for (y in 1 until p.size step 2) p[y] -= up })
        })
    }.getOrElse { Log.w("FoldCalendar", "page $k", it); PageData(k) }

    private fun save(p: PageData) {
        val text = p.text; val ink = p.strokes; val empty = p.isEmpty
        if (empty) written.remove(p.key) else written[p.key] = true
        io.launch {
            runCatching {
                val f = file(p.key)
                if (empty) { f.delete(); return@runCatching }
                val o = JSONObject().put("v", 2).put("text", text).put("ink", JSONArray().apply {
                    ink.forEach { s -> put(JSONObject().put("c", s.color).put("w", s.width.toDouble()).put("m", s.marker).put("p", s.points.joinToString(" ") { Math.round(it * 10000).toString() })) }
                })
                write(p.key, o.toString())
            }.onFailure { Log.w("FoldCalendar", "save", it) }
        }
    }
}
