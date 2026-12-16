package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackTest {
    private class Output:AudioOutputPort {
        override val events=MutableSharedFlow<AudioEvent>(extraBufferCapacity=16)
        val played=mutableListOf<Pair<Long,AudioAsset>>();var stops=0;var failStop=false
        override suspend fun play(request:Long,asset:AudioAsset){played+=request to asset}
        override suspend fun stop(){stops++;if(failStop){failStop=false;error("release failed")}}
    }
    private val catalog=object:AudioCatalogPort { override suspend fun clip(wordId:WordId,kind:ClipKind)=AudioAsset(wordId,kind,"content/audio/${wordId.value}-${kind.name}.mp3","hash") }
    @Test fun `release failure does not kill event observer or escape stop command`()=runTest {
        val output=Output();val player=PlaybackCoordinator(catalog,output,backgroundScope);runCurrent()
        player.play(WordId("0"),ClipKind.WORD)
        output.failStop=true;output.events.emit(AudioEvent(player.state.value.request,AudioStatus.IDLE));runCurrent()
        assertEquals(AudioStatus.FAILED,player.state.value.status)
        player.play(WordId("1"),ClipKind.WORD)
        output.events.emit(AudioEvent(player.state.value.request,AudioStatus.PLAYING));runCurrent()
        assertEquals(AudioStatus.PLAYING,player.state.value.status)
        output.failStop=true;player.stop()
        assertEquals(AudioStatus.FAILED,player.state.value.status)
    }
    @Test fun `AUD01 AUD02 only latest request can update state`()=runTest {
        val output=Output();val player=PlaybackCoordinator(catalog,output,backgroundScope);runCurrent()
        player.play(WordId("0"),ClipKind.WORD);val first=player.state.value.request
        player.play(WordId("1"),ClipKind.EXAMPLE);val latest=player.state.value.request
        assertTrue(latest>first);assertEquals(ClipKind.EXAMPLE,output.played.last().second.kind)
        output.events.emit(AudioEvent(first,AudioStatus.FAILED));runCurrent()
        assertEquals(WordId("1"),player.state.value.wordId)
        assertEquals(AudioStatus.BUFFERING,player.state.value.status)
        output.events.emit(AudioEvent(latest,AudioStatus.PLAYING));runCurrent()
        assertEquals(AudioStatus.PLAYING,player.state.value.status)
    }
    @Test fun `AUD08 stop and mute invalidate delayed ready events and stale stop`()=runTest {
        val output=Output();val player=PlaybackCoordinator(catalog,output,backgroundScope);runCurrent()
        player.play(WordId("0"),ClipKind.WORD);val old=player.state.value.request
        player.stop();output.events.emit(AudioEvent(old,AudioStatus.PLAYING));runCurrent()
        assertEquals(AudioStatus.IDLE,player.state.value.status)
        player.play(WordId("1"),ClipKind.WORD);player.stop(old)
        assertEquals(AudioStatus.BUFFERING,player.state.value.status)
        player.setSound(false);val count=output.played.size;player.play(WordId("2"),ClipKind.WORD)
        assertEquals(count,output.played.size);assertEquals(AudioStatus.IDLE,player.state.value.status)
    }
    @Test fun `AUD06 missing clip produces typed failure and can retry`()=runTest {
        var fail=true;val output=Output()
        val source=object:AudioCatalogPort {override suspend fun clip(wordId:WordId,kind:ClipKind):AudioAsset {check(!fail);return catalog.clip(wordId,kind)} }
        val player=PlaybackCoordinator(source,output,backgroundScope);runCurrent()
        player.play(WordId("0"),ClipKind.WORD);assertEquals(AudioStatus.FAILED,player.state.value.status)
        fail=false;player.play(WordId("0"),ClipKind.WORD);assertEquals(AudioStatus.BUFFERING,player.state.value.status)
    }
}
