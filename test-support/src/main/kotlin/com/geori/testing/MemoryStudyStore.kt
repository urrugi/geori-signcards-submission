package com.geori.testing

import com.geori.application.*
import com.geori.domain.OwnerToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MemoryStudyStore(initial: StudyStore = StudyStore()): StudyUnitOfWork {
    override val changes = MutableStateFlow(initial)
    private var archives=mapOf<String,StudyStore>()
    private val lock = Mutex()
    var failBeforeCommit = false
    var beforeCommit: suspend () -> Unit = {}
    override suspend fun <T> transact(block: suspend StudyTransaction.() -> T): T = lock.withLock {
        var pending = changes.value
        var saved=archives
        val transaction = object: StudyTransaction {
            override suspend fun deleteOwner(ownerId:String){saved=saved-ownerId;if(pending.owner.ownerId==ownerId)pending=StudyStore(owner=OwnerToken("guest",generation=pending.owner.generation),version=pending.version,stamina=pending.stamina)}
            override suspend fun archived(ownerId:String)=saved[ownerId]?.copy(stamina=pending.stamina)
            override suspend fun read() = pending
            override suspend fun write(state: StudyStore) {if(state.owner.ownerId!=pending.owner.ownerId)saved=saved+(pending.owner.ownerId to pending.copy(session=null,undo=null,recentCommands=emptyList(),accountAction=null)); pending = state }
        }
        val result = transaction.block()
        beforeCommit()
        currentCoroutineContext().ensureActive()
        check(!failBeforeCommit) { "injected rollback" }
        archives=saved
        changes.value = pending
        result
    }
}
