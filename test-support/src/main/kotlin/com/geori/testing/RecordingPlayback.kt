package com.geori.testing
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.flow.MutableStateFlow

class RecordingPlayback:PlaybackCommands {
    override val state=MutableStateFlow(PlaybackState())
    val requests=mutableListOf<Pair<WordId,ClipKind>>()
    private var sound=true
    override suspend fun play(wordId:WordId,kind:ClipKind){if(sound){requests+=wordId to kind;state.value=PlaybackState(state.value.request+1,wordId,kind,AudioStatus.PLAYING)}}
    override suspend fun stop(expectedRequest:Long?){if(expectedRequest==null || expectedRequest==state.value.request)state.value=PlaybackState(state.value.request+1)}
    override suspend fun setSound(enabled:Boolean){sound=enabled;if(!enabled)stop()}
}
