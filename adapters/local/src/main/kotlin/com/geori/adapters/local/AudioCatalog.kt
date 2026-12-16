package com.geori.adapters.local
import android.content.Context
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.*
import org.json.JSONObject

class AssetAudioCatalog(private val context:Context,private val io:CoroutineDispatcher):AudioCatalogPort {
    private val index by lazy {
        val json=context.assets.open("audio-manifest.json").bufferedReader().use { JSONObject(it.readText()) }
        val entries=json.getJSONArray("entries")
        (0 until entries.length()).map { entries.getJSONObject(it) }.associate { entry ->
            val id=WordId(entry.getString("id"));val kind=ClipKind.valueOf(entry.getString("kind").uppercase(java.util.Locale.ROOT))
            val file=entry.getString("file")
            require(file.matches(Regex("[0-9]{2,3}(-example)?\\.mp3")))
            (id to kind) to AudioAsset(id,kind,"content/audio/$file",entry.getString("sha256"))
        }.also { clips ->
            require(clips.size==entries.length()) { "Duplicate audio entry" }
            require(clips.isNotEmpty() && clips.keys.groupBy{it.first}.values.all { pairs -> pairs.map{it.second}.toSet()==ClipKind.entries.toSet() }) { "Incomplete audio pair" }
        }
    }
    override suspend fun clip(wordId:WordId,kind:ClipKind)=withContext(io) { index.getValue(wordId to kind) }
}
