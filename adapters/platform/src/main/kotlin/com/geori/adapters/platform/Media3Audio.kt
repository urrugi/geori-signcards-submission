package com.geori.adapters.platform
import android.content.Context
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.geori.application.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class Media3Audio(private val context:Context,private val main:CoroutineDispatcher):AudioOutputPort {
    private val updates=MutableSharedFlow<AudioEvent>(extraBufferCapacity=32)
    override val events=updates.asSharedFlow()
    private var player:ExoPlayer?=null
    override suspend fun play(request:Long,asset:AudioAsset)=withContext(main) {
        require(asset.path.matches(Regex("content/audio/[0-9]{2,3}(-example)?\\.mp3")))
        release()
        // Release the previous instance before creating its successor. Listener IDs belong to this request only.
        val current=ExoPlayer.Builder(context.applicationContext).build()
        player=current
        current.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),true)
        current.setHandleAudioBecomingNoisy(true)
        current.addListener(object:Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady:Boolean,reason:Int) {
                if(!playWhenReady && reason in listOf(Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS,Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY))updates.tryEmit(AudioEvent(request,AudioStatus.IDLE))
            }
            override fun onPlaybackSuppressionReasonChanged(reason:Int) {
                if(reason==Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS)updates.tryEmit(AudioEvent(request,AudioStatus.IDLE))
            }
            override fun onIsPlayingChanged(isPlaying:Boolean) {if(isPlaying)updates.tryEmit(AudioEvent(request,AudioStatus.PLAYING))}
            override fun onPlaybackStateChanged(state:Int) {
                when(state){Player.STATE_BUFFERING->updates.tryEmit(AudioEvent(request,AudioStatus.BUFFERING));Player.STATE_ENDED->updates.tryEmit(AudioEvent(request,AudioStatus.IDLE))}
            }
            override fun onPlayerError(error:PlaybackException){updates.tryEmit(AudioEvent(request,AudioStatus.FAILED))}
        })
        current.setMediaItem(MediaItem.fromUri("asset:///${asset.path}"));current.prepare();current.play()
    }
    private fun release(){player?.let {it.release();player=null}}
    override suspend fun stop()=withContext(main){release()}
}
