package com.geori.app

import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.*
import com.geori.application.*
import com.geori.domain.*
import java.time.Instant
import java.time.ZoneId
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class StudyAtomicTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val sequence=AtomicInteger()
    private val catalog=object:ContentCatalogPort {
        override fun words()=listOf(WordDefinition(WordId("0"),"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo"))
    }
    private fun service(port:StudyUnitOfWork)=StudyService(port,catalog,object:ClockPort {
        override fun instant()=Instant.parse("2026-10-21T00:00:00Z")
        override fun zone()=ZoneId.of("Asia/Seoul")
    },object:IdGeneratorPort { override fun next()="id-${sequence.incrementAndGet()}" })
    private fun input(state:StudyStore,id:String="cmd-${sequence.incrementAndGet()}")=
        StudyInput(id,state.owner,state.version,state.session?.id,state.session?.business?.queue?.firstOrNull())
    private suspend fun setup(port:StudyUnitOfWork):StudyStore {
        val service=service(port)
        assertNull(service.execute(input(port.transact { read() }),StudyAction.Start(StudyMode.LEARN)).failure)
        assertNull(service.execute(input(port.transact { read() }),StudyAction.Reveal).failure)
        return port.transact { read() }
    }
    private fun assertRated(state:StudyStore,before:StudyStore) {
        assertEquals(before.version+1,state.version)
        assertEquals(1,state.progress.size)
        assertEquals(1L,state.fences.getValue(WordId("0")).localVersion)
        assertEquals(before.session!!.business,state.undo!!.business)
        assertNull(state.undo!!.progress)
        assertEquals(1,state.outbox.size)
        assertEquals(state.progress[WordId("0")],state.outbox.single().progress)
        assertEquals(1L,state.outbox.single().localVersion)
    }
    @Test fun duplicateAndDistinctParallelWritersCommitOneRating()=runBlocking {
        for (duplicate in listOf(true,false)) LocalStudyFactory.open(context,null).use { handle ->
            val before=setup(handle.port); val command=input(before)
            val gate=CompletableDeferred<Unit>(); val ready=AtomicInteger()
            val jobs=(0..1).map { index -> async(Dispatchers.Default) {
                ready.incrementAndGet(); gate.await()
                service(handle.port).execute(if(index==0 || duplicate) command else input(before),StudyAction.Rate(Rating.GOT))
            } }
            withTimeout(5000) { while(ready.get()<2) yield() }; gate.complete(Unit)
            val outcomes=jobs.awaitAll()
            assertEquals(1,outcomes.count { it.failure==null })
            assertEquals(if(duplicate) StudyFailure.DUPLICATE else StudyFailure.STALE_INPUT,outcomes.single { it.failure!=null }.failure)
            assertRated(handle.port.transact { read() },before)
        }
    }
    @Test fun failuresAtEveryWriteBoundaryRollBackAllTables()=runBlocking {
        var failAt:String?=null
        LocalStudyFactory.open(context,null,StorageCheckpoint { if(it==failAt) throw IOException("injected") }).use { handle ->
            val before=setup(handle.port)
            for (point in listOf("progress","session","undo","outbox","commit")) {
                failAt=point
                assertEquals(StudyFailure.STORAGE,service(handle.port).execute(input(before),StudyAction.Rate(Rating.GOT)).failure)
                failAt=null
                assertEquals(before,handle.port.transact { read() })
            }
        }
    }
    @Test fun lostCommitResponseRetriesWithoutSecondRating()=runBlocking {
        LocalStudyFactory.open(context,null).use { handle ->
            val before=setup(handle.port); val command=input(before)
            val losing=object:StudyUnitOfWork {
                override val changes=handle.port.changes
                override suspend fun <T> transact(block:suspend StudyTransaction.()->T):T {
                    handle.port.transact(block)
                    throw IOException("response lost after commit")
                }
            }
            assertEquals(StudyFailure.STORAGE,service(losing).execute(command,StudyAction.Rate(Rating.GOT)).failure)
            assertEquals(StudyFailure.DUPLICATE,service(handle.port).execute(command,StudyAction.Rate(Rating.GOT)).failure)
            assertRated(handle.port.transact { read() },before)
        }
    }
    @Test fun undoRollsBackOnDiskFailureAndKeepsMonotonicFence()=runBlocking {
        var fail=false
        LocalStudyFactory.open(context,null,StorageCheckpoint { if(fail && it=="outbox") throw IOException("undo failure") }).use { handle ->
            val before=setup(handle.port)
            assertNull(service(handle.port).execute(input(before),StudyAction.Rate(Rating.GOT)).failure)
            val rated=handle.port.transact { read() }
            fail=true
            assertEquals(StudyFailure.STORAGE,service(handle.port).execute(input(rated),StudyAction.Undo).failure)
            fail=false
            assertEquals(rated,handle.port.transact { read() })
            assertNull(service(handle.port).execute(input(rated),StudyAction.Undo).failure)
            val undone=handle.port.transact { read() }
            assertEquals(before.session,undone.session)
            assertTrue(undone.progress.isEmpty())
            assertNull(undone.undo)
            assertEquals(rated.version+1,undone.version)
            assertEquals(2L,undone.fences[WordId("0")]?.localVersion)
        }
    }
}
