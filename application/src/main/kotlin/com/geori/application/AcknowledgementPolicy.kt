package com.geori.application
import com.geori.domain.*

object AcknowledgementPolicy {
    fun apply(state:StudyStore, owner:OwnerToken, operationId:String, wordId:WordId, localVersion:Long, serverRevision:Long):StudyStore {
        require(serverRevision > 0)
        if(state.owner != owner) return state
        val operation=state.outbox.singleOrNull { it.id==operationId && it.wordId==wordId && it.localVersion==localVersion && it.inFlight } ?: return state
        val fence=state.fences[wordId] ?: return state
        if(operation.localVersion > fence.localVersion) return state
        return state.copy(fences=state.fences+(wordId to fence.copy(serverRevision=maxOf(fence.serverRevision,serverRevision))),
            outbox=state.outbox.filterNot { it.id==operationId }.map {
                if(it.dependsOn==operationId) it.copy(dependsOn=null,expectedServerRevision=if(it.kind==OperationKind.UNDO)serverRevision else null) else it
            })
    }
}
