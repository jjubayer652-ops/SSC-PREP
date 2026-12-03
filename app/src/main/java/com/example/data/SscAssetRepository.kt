package com.example.data

import android.content.Context
import com.example.model.BookContent
import com.example.model.CqItem
import com.example.model.CqSubQuestion
import com.example.model.McqItem
import com.example.model.QuestionTable
import com.example.model.SqItem
import com.example.model.WrittenSuggestionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class SscAssetRepository(private val context: Context) {
    private val cache = ConcurrentHashMap<String, BookContent>()

    suspend fun loadBook(bookId: String): BookContent {
        cache[bookId]?.let { return it }
        return withContext(Dispatchers.IO) {
            cache[bookId]?.let { return@withContext it }
            val jsonText = context.assets.open("books/$bookId.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)

            val diagrams = loadDiagrams(bookId)
            val mcqs = parseMcqs(root.optJSONArray("mcqs"))
            val sqs = parseSqs(root.optJSONArray("sqs"))
            val cqs = parseCqs(root.optJSONArray("cqs"))
            val written = parseWritten(root.optJSONArray("writtenSuggestions"))

            BookContent(
                bookId = bookId,
                mcqs = mcqs,
                sqs = sqs,
                cqs = cqs,
                writtenSuggestions = written,
                diagrams = diagrams,
            ).also { cache[bookId] = it }
        }
    }

    private fun loadDiagrams(bookId: String): Map<String, String> {
        return try {
            val diagText = context.assets.open("diagrams/$bookId.json").bufferedReader().use { it.readText() }
            val obj = JSONObject(diagText)
            val map = HashMap<String, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val svg = obj.optString(key)
                if (svg.isNotBlank()) map[key] = svg
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    }

    private fun parseTable(obj: JSONObject?): QuestionTable? {
        if (obj == null) return null
        val headers = parseStringList(obj.optJSONArray("headers"))
        val rowsArr = obj.optJSONArray("rows") ?: return null
        val rows = List(rowsArr.length()) { r ->
            val rowArr = rowsArr.optJSONArray(r)
            if (rowArr == null) emptyList()
            else List(rowArr.length()) { c -> rowArr.optString(c) }
        }
        return if (headers.isEmpty() && rows.isEmpty()) null else QuestionTable(headers, rows)
    }

    private fun parseMcqs(arr: JSONArray?): List<McqItem> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            McqItem(
                id = o.optString("id", "mcq-$i"),
                chapterName = o.optString("chapterName", ""),
                importance = o.optInt("importance", 2),
                boards = parseStringList(o.optJSONArray("boards")),
                stemPrefix = o.optString("stemPrefix").takeIf { it.isNotBlank() && it != "null" },
                question = o.optString("question", ""),
                options = parseStringList(o.optJSONArray("options")),
                answerIndex = o.optInt("answerIndex", 0),
                explanation = o.optString("explanation", ""),
                diagramId = o.optString("diagramId").takeIf { it.isNotBlank() && it != "null" },
                table = parseTable(o.optJSONObject("table")),
            )
        }
    }

    private fun parseSqs(arr: JSONArray?): List<SqItem> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SqItem(
                id = o.optString("id", "sq-$i"),
                chapterName = o.optString("chapterName", ""),
                importance = o.optInt("importance", 2),
                boards = parseStringList(o.optJSONArray("boards")),
                question = o.optString("question", ""),
                answer = o.optString("answer", ""),
                diagramId = o.optString("diagramId").takeIf { it.isNotBlank() && it != "null" },
                table = parseTable(o.optJSONObject("table")),
            )
        }
    }

    private fun parseCqs(arr: JSONArray?): List<CqItem> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val subsArr = o.optJSONArray("subQuestions")
            val subs = if (subsArr == null) emptyList() else List(subsArr.length()) { s ->
                val so = subsArr.getJSONObject(s)
                CqSubQuestion(
                    label = so.optString("label", ""),
                    question = so.optString("question", ""),
                    answer = so.optString("answer", ""),
                )
            }
            CqItem(
                id = o.optString("id", "cq-$i"),
                chapterName = o.optString("chapterName", ""),
                importance = o.optInt("importance", 2),
                boards = parseStringList(o.optJSONArray("boards")),
                stem = o.optString("stem", ""),
                subQuestions = subs,
                diagramId = o.optString("diagramId").takeIf { it.isNotBlank() && it != "null" },
                table = parseTable(o.optJSONObject("table")),
            )
        }
    }

    private fun parseWritten(arr: JSONArray?): List<WrittenSuggestionItem> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WrittenSuggestionItem(
                id = o.optString("id", "ws-$i"),
                chapterName = o.optString("chapterName", ""),
                title = o.optString("title", ""),
                importance = o.optInt("importance", 2),
                boards = parseStringList(o.optJSONArray("boards")),
                content = o.optString("content", ""),
            )
        }
    }
}
