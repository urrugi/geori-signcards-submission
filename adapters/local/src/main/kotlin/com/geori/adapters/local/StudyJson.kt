package com.geori.adapters.local

import com.geori.domain.*
import com.geori.application.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

internal object StudyJson {
    fun ids(values: List<WordId>) = JSONArray(values.map { it.value })
    fun ids(values: JSONArray) = (0 until values.length()).map { WordId(values.getString(it)) }
    private fun <T> map(values: Map<WordId,T>) = JSONObject().apply { values.forEach { (id,value) -> put(id.value,value.toString()) } }
    private fun <T> map(value: JSONObject, convert:(String)->T): Map<WordId,T> = value.keys().asSequence().associate { WordId(it) to convert(value.getString(it)) }
    fun strings(values: List<String>) = JSONArray(values).toString()
    fun strings(value: String): List<String> = JSONArray(value).let { json -> (0 until json.length()).map { json.getString(it) } }
    fun progress(value: WordProgress) = JSONObject().put("word",value.wordId.value).put("stage",value.stage)
        .put("last",value.lastLearnedAt.toString()).put("due",value.due.toString()).put("rating",value.rating.name)
    fun progress(value: JSONObject) = WordProgress(WordId(value.getString("word")),strictInt(value,"stage"),
        Instant.parse(value.getString("last")),LocalDate.parse(value.getString("due")),Rating.valueOf(value.getString("rating")))
    private fun strictInt(value: JSONObject,key: String) = (value.get(key) as? Int) ?: error("Invalid integer")
    fun business(value: StudyBusinessState) = JSONObject().put("selected",ids(value.selectedIds)).put("queue",ids(value.queue))
        .put("mode",value.mode.name).put("category",value.category?.name ?: JSONObject.NULL)
        .put("stages",map(value.stagesAtStart)).put("appearances",map(value.appearances)).put("again",ids(value.hadAgain.toList()))
        .put("latest",map(value.latest)).put("phase",value.phase.name).put("revealed",value.revealed)
        .put("detail",value.detailId?.value ?: JSONObject.NULL).put("paused",value.paused).put("lessonId",value.lessonId ?: JSONObject.NULL)
    fun business(value: JSONObject) = StudyBusinessState(ids(value.getJSONArray("selected")),ids(value.getJSONArray("queue")),
        StudyMode.valueOf(value.getString("mode")),if(value.isNull("category")) null else Category.valueOf(value.getString("category")),
        map(value.getJSONObject("stages"),String::toInt),map(value.getJSONObject("appearances"),String::toInt),
        ids(value.getJSONArray("again")).toSet(),map(value.getJSONObject("latest"),Rating::valueOf),
        StudyPhase.valueOf(value.getString("phase")),value.getBoolean("revealed"),
        if(value.isNull("detail")) null else WordId(value.getString("detail")),value.getBoolean("paused"),if(value.isNull("lessonId"))null else value.getString("lessonId"))
    fun session(value: StudySession?) = value?.let { JSONObject().put("id",it.id).put("business",business(it.business)).put("spentLastFreeStamina",it.spentLastFreeStamina).put("recordedLessonCompletion",it.recordedLessonCompletion).toString() }
    fun session(value: String?) = value?.let { JSONObject(it).let { json -> StudySession(json.getString("id"),business(json.getJSONObject("business")),json.optBoolean("spentLastFreeStamina"),json.optBoolean("recordedLessonCompletion")) } }
    fun undo(value: UndoBusinessSnapshot) = JSONObject().put("session",value.sessionId).put("business",business(value.business))
        .put("word",value.wordId.value).put("progress",value.progress?.let(::progress) ?: JSONObject.NULL).toString()
    fun undo(value: String) = JSONObject(value).let { UndoBusinessSnapshot(it.getString("session"),business(it.getJSONObject("business")),
        WordId(it.getString("word")),if(it.isNull("progress")) null else progress(it.getJSONObject("progress"))) }
}
