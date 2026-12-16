package com.geori.application

import com.geori.domain.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

data class HomeSnapshot(val store:StudyStore,val total:Int,val learned:Int,val got:Int,val due:Int,val candidates:Map<StudyMode,Int>,val now:Instant=Instant.EPOCH,val zone:ZoneId=ZoneId.of("UTC"))
enum class WordStatus { ALL, UNSEEN, GOT, AGAIN }
data class WordbookEntry(val word:WordDefinition,val copy:LearningCopy,val progress:WordProgress?)
data class WordbookSnapshot(val owner:OwnerToken,val version:Long,val language:AppLanguage,val entries:List<WordbookEntry>) {
 init { require(version>=0);require(entries.all{it.copy.language==language && it.copy.conceptId==it.word.id && (it.progress==null || it.progress.wordId==it.word.id)}) }
}
interface StudyQueries { fun observeHome(category:Category?=null):Flow<HomeSnapshot> }
interface WordbookQueries {
    fun observe(language:AppLanguage,query:String="",category:Category?=null,status:WordStatus=WordStatus.ALL):Flow<WordbookSnapshot>
}
class StudyReadService(private val db:StudyUnitOfWork,private val catalog:ContentCatalogPort,private val copies:LearningCopyPort,
    private val clock:ClockPort,private val io:CoroutineDispatcher):StudyQueries,WordbookQueries {
    override fun observeHome(category:Category?):Flow<HomeSnapshot> = db.changes.combine(clock.changes) { state,_ ->
        val words=catalog.words().filter { it.active }.distinctBy { it.id }
        val active=words.map { it.id }.toSet()
        val progress=state.progress.filterKeys { it in active }
        val now=clock.instant();val zone=clock.zone();val today=now.atZone(zone).toLocalDate()
        HomeSnapshot(state,words.size,progress.size,progress.values.count { it.rating==Rating.GOT },progress.values.count { it.due<=today },
            StudyMode.entries.associateWith { CandidatePolicy.select(words,progress,today,it,category).count },now,zone)
    }.flowOn(io)
    override fun observe(language:AppLanguage,query:String,category:Category?,status:WordStatus):Flow<WordbookSnapshot> =
        db.changes.map { state ->
            val needle=query.trim()
            val entries=catalog.words().filter { it.active && (category==null || it.category==category) }
                .sortedWith(compareBy<WordDefinition> { it.order }.thenBy { it.id.value.toInt() })
                .map { WordbookEntry(it,copies.copy(it.id,language),state.progress[it.id]) }
                .filter { entry ->
                    (when(status) { WordStatus.ALL -> true; WordStatus.UNSEEN -> entry.progress==null
                        WordStatus.GOT -> entry.progress?.rating==Rating.GOT; WordStatus.AGAIN -> entry.progress?.rating==Rating.AGAIN }) &&
                    (needle.isEmpty() || listOf(entry.word.korean,entry.word.romanization,entry.copy.meaning).any { it.contains(needle,ignoreCase=true) })
                }
            WordbookSnapshot(state.owner,state.version,language,entries)
        }.flowOn(io)
}
object LastStudyText {
    fun format(progress:WordProgress?,now:Instant,zone:ZoneId,language:AppLanguage,labels:Map<String,String>):String {
        if(progress==null) return labels.getValue("notStudied")
        val date=progress.lastLearnedAt.atZone(zone).toLocalDate()
        val today=now.atZone(zone).toLocalDate()
        return when(date) {
            today -> labels.getValue("today")
            today.minusDays(1) -> labels.getValue("yesterday")
            else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(language.tag)))
        }
    }
}
