package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AudioAsset(val wordId:WordId,val kind:ClipKind,val path:String,val sha256:String)
interface AudioCatalogPort { suspend fun clip(wordId:WordId,kind:ClipKind):AudioAsset }
enum class AudioStatus { IDLE, BUFFERING, PLAYING, FAILED }
data class PlaybackState(val request:Long=0,val wordId:WordId?=null,val kind:ClipKind?=null,val status:AudioStatus=AudioStatus.IDLE)
data class AudioEvent(val request:Long,val status:AudioStatus)
interface AudioOutputPort {
    val events:Flow<AudioEvent>
    suspend fun play(request:Long,asset:AudioAsset)
    suspend fun stop()
}
interface PlaybackCommands {
    val state:StateFlow<PlaybackState>
    suspend fun play(wordId:WordId,kind:ClipKind)
    suspend fun stop(expectedRequest:Long?=null)
    suspend fun setSound(enabled:Boolean)
}
class PlaybackCoordinator(private val catalog:AudioCatalogPort,private val output:AudioOutputPort,private val scope:CoroutineScope):PlaybackCommands {
    private val current=MutableStateFlow(PlaybackState())
    override val state=current.asStateFlow()
    private val lock=Mutex()
    private var enabled=true
    init { scope.launch { output.events.collect { event -> lock.withLock {
        val value=current.value
        if(event.request==value.request && value.status in listOf(AudioStatus.BUFFERING,AudioStatus.PLAYING)) {
            val stopped=if(event.status in listOf(AudioStatus.FAILED,AudioStatus.IDLE))stopOutput()else true
            current.value=value.copy(status=if(stopped)event.status else AudioStatus.FAILED)
        }
    } } } }
    override suspend fun play(wordId:WordId,kind:ClipKind) = lock.withLock {
        if(!enabled)return@withLock
        val request=Math.addExact(current.value.request,1)
        current.value=PlaybackState(request,wordId,kind,AudioStatus.BUFFERING)
        try { output.stop();output.play(request,catalog.clip(wordId,kind)) }
        catch(cancel:CancellationException) {
            withContext(NonCancellable){runCatching{output.stop()};current.value=PlaybackState(Math.addExact(request,1))};throw cancel
        } catch(_:Exception) {stopOutput();current.value=current.value.copy(status=AudioStatus.FAILED)}
    }
    override suspend fun stop(expectedRequest:Long?) = lock.withLock {
        if(expectedRequest!=null && expectedRequest!=current.value.request)return@withLock
        current.value=PlaybackState(Math.addExact(current.value.request,1))
        if(!stopOutput())current.value=current.value.copy(status=AudioStatus.FAILED)
    }
    override suspend fun setSound(enabled:Boolean) = lock.withLock {
        this.enabled=enabled
        if(!enabled){current.value=PlaybackState(Math.addExact(current.value.request,1));if(!stopOutput())current.value=current.value.copy(status=AudioStatus.FAILED)}
    }
    private suspend fun stopOutput():Boolean=try {output.stop();true}catch(cancel:CancellationException){throw cancel}catch(_:Exception){false}
}
