package com.geori.application
import com.geori.domain.*
import java.time.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class AcknowledgementBoundaryTest {
 private val a=WordId("0");private val b=WordId("1")
 private val p=WordProgress(a,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)
 private val op=PendingOperation("op",a,2,OperationKind.UPSERT,p,inFlight=true)
 private val state=StudyStore(fences=mapOf(a to RevisionFence(2,7)),outbox=listOf(op))
 @Test fun acknowledgementRequiresExactOperationIdentityAndACommittedLocalFence(){
  for(s in listOf(state.copy(outbox=listOf(op.copy(wordId=b,progress=p.copy(wordId=b)))),state.copy(outbox=listOf(op.copy(localVersion=1))),state.copy(outbox=listOf(op.copy(inFlight=false))),state.copy(fences=emptyMap()),state.copy(fences=mapOf(a to RevisionFence(1))))){
   assertSame(s,AcknowledgementPolicy.apply(s,s.owner,"op",a,2,8))
  }
  assertThrows(IllegalArgumentException::class.java){AcknowledgementPolicy.apply(state,state.owner,"op",a,2,0)}
 }
 @Test fun dependentUpsertDoesNotInheritUndoCasAndUnrelatedOperationsStayUnchanged(){
  val next=PendingOperation("next",a,3,OperationKind.UPSERT,p,dependsOn="op")
  val unrelated=PendingOperation("other",b,1,OperationKind.UPSERT,p.copy(wordId=b))
  val s=state.copy(outbox=listOf(op,next,unrelated))
  val result=AcknowledgementPolicy.apply(s,s.owner,"op",a,2,3)
  assertEquals(7,result.fences.getValue(a).serverRevision)
  assertNull(result.outbox.first().dependsOn);assertNull(result.outbox.first().expectedServerRevision)
  assertEquals(unrelated,result.outbox.last());assertTrue(result.progress.isEmpty())
 }
}
