package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.model.SavedCollection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "HistoryStore"
private const val HISTORY_DIR = "history_portraits"
private const val INDEX_FILE = "collections.json"

class HistoryStore(private val context: Context) {

    private fun rootDir(): File = File(context.filesDir, HISTORY_DIR).apply { mkdirs() }
    private fun indexFile(): File = File(rootDir(), INDEX_FILE)

    suspend fun loadCollections(): List<SavedCollection> = withContext(Dispatchers.IO) {
        try {
            val file = indexFile()
            if (!file.exists()) return@withContext emptyList()
            val array = JSONArray(file.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val titlesJson = obj.optJSONArray("professionTitles") ?: continue
                    val pathsJson = obj.optJSONArray("imagePaths") ?: continue
                    val titles = (0 until titlesJson.length()).map { titlesJson.getString(it) }
                    val paths = (0 until pathsJson.length()).map { pathsJson.getString(it) }
                    val existingPaths = paths.filter { File(it).exists() }
                    if (existingPaths.isEmpty()) continue
                    val originalPath = obj.optString("originalPath").takeIf { it.isNotBlank() && File(it).exists() }
                    add(
                        SavedCollection(
                            id = obj.getString("id"),
                            createdAtMillis = obj.getLong("createdAtMillis"),
                            title = obj.optString("title", "Five Lives"),
                            professionTitles = titles.take(existingPaths.size),
                            imagePaths = existingPaths,
                            originalPath = originalPath
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMillis }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load saved collections", e)
            emptyList()
        }
    }

    suspend fun saveCollection(
        title: String,
        originalBitmap: Bitmap?,
        portraits: List<Pair<String, Bitmap>>,
    ): SavedCollection? = withContext(Dispatchers.IO) {
        if (portraits.isEmpty()) return@withContext null
        try {
            val id = UUID.randomUUID().toString().take(8)
            val folder = File(rootDir(), id).apply { mkdirs() }

            val originalPath = originalBitmap?.let { bmp ->
                val f = File(folder, "original.jpg")
                FileOutputStream(f).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                f.absolutePath
            }

            val titles = mutableListOf<String>()
            val paths = mutableListOf<String>()
            portraits.forEachIndexed { idx, (professionTitle, bmp) ->
                val f = File(folder, "role_$idx.jpg")
                FileOutputStream(f).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                titles.add(professionTitle)
                paths.add(f.absolutePath)
            }

            val entry = SavedCollection(
                id = id,
                createdAtMillis = System.currentTimeMillis(),
                title = title,
                professionTitles = titles,
                imagePaths = paths,
                originalPath = originalPath
            )

            val updated = listOf(entry) + loadCollections().filterNot { it.id == id }
            writeIndex(updated)
            entry
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving collection", e)
            null
        }
    }

    suspend fun deleteCollection(id: String) = withContext(Dispatchers.IO) {
        try {
            val folder = File(rootDir(), id)
            if (folder.exists()) folder.deleteRecursively()
            val updated = loadCollections().filterNot { it.id == id }
            writeIndex(updated)
        } catch (e: Exception) {
            Log.e(TAG, "Failed deleting collection $id", e)
        }
    }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            BitmapFactory.decodeFile(path)
        } catch (e: Exception) {
            Log.e(TAG, "Failed decoding file $path", e)
            null
        }
    }

    private fun writeIndex(items: List<SavedCollection>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("createdAtMillis", item.createdAtMillis)
                put("title", item.title)
                put("professionTitles", JSONArray(item.professionTitles))
                put("imagePaths", JSONArray(item.imagePaths))
                put("originalPath", item.originalPath ?: "")
            }
            array.put(obj)
        }
        indexFile().writeText(array.toString())
    }
}
