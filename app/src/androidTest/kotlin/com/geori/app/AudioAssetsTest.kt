package com.geori.app
import android.media.*
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.AssetAudioCatalog
import com.geori.domain.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.security.MessageDigest

class AudioAssetsTest {
    @Test fun all600HashesMetadataAndAndroidPcmDecode()=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val catalog=AssetAudioCatalog(context,Dispatchers.IO)
        val entries=context.assets.open("audio-manifest.json").bufferedReader().use {JSONObject(it.readText()).getJSONArray("entries")}
        assertEquals(600,entries.length())
        for(index in 0 until entries.length()) {
            val entry=entries.getJSONObject(index)
            val asset=catalog.clip(WordId(entry.getString("id")),ClipKind.valueOf(entry.getString("kind").uppercase(java.util.Locale.ROOT)))
            val bytes=context.assets.open(asset.path).use {it.readBytes()}
            assertEquals(entry.getString("file"),entry.getLong("bytes"),bytes.size.toLong())
            assertEquals(asset.path,asset.sha256,MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)})
            context.assets.openFd(asset.path).use {fd ->
                val extractor=MediaExtractor()
                try {
                    extractor.setDataSource(fd.fileDescriptor,fd.startOffset,fd.length)
                    val track=(0 until extractor.trackCount).first {extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/")}
                    extractor.selectTrack(track);val format=extractor.getTrackFormat(track)
                    assertTrue(asset.path,format.getLong(MediaFormat.KEY_DURATION)>0)
                    val decoder=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
                    try {
                        decoder.configure(format,null,null,0);decoder.start()
                        val info=MediaCodec.BufferInfo();var inputEnded=false;var outputEnded=false;var pcm=0L
                        val deadline=System.nanoTime()+15_000_000_000L
                        while(!outputEnded && System.nanoTime()<deadline) {
                            if(!inputEnded) {
                                val input=decoder.dequeueInputBuffer(10000)
                                if(input>=0) {
                                    val size=extractor.readSampleData(decoder.getInputBuffer(input)!!,0)
                                    if(size<0){decoder.queueInputBuffer(input,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputEnded=true}
                                    else {decoder.queueInputBuffer(input,0,size,extractor.sampleTime,0);extractor.advance()}
                                }
                            }
                            val output=decoder.dequeueOutputBuffer(info,10000)
                            if(output>=0){pcm+=info.size;outputEnded=info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0;decoder.releaseOutputBuffer(output,false)}
                        }
                        assertTrue("${asset.path}: missing PCM or EOS",outputEnded && pcm>0)
                        decoder.stop()
                    } finally {decoder.release()}
                } finally {extractor.release()}
            }
        }
    }
}
