package com.geori.application
import com.geori.domain.*
import kotlinx.coroutines.CancellationException
interface CatalogReconciliation { suspend fun reconcile():StudyOutcome }
class CatalogReconciliationService(private val store:StudyUnitOfWork,private val catalog:ContentCatalogPort):CatalogReconciliation {
 override suspend fun reconcile():StudyOutcome = try {
  val active=catalog.words().filter{it.active}.map{it.id}.toSet()
  store.transact {
   val current=read()
   val invalid=current.session?.business?.selectedIds?.any{it !in active}==true
   val invalidUndo=current.undo?.business?.selectedIds?.any{it !in active}==true
   val next=if(invalid || invalidUndo)current.copy(version=Math.addExact(current.version,1),session=if(invalid)null else current.session,undo=null)else current
   if(next!=current)write(next)
   StudyOutcome(state=next)
  }
 }catch(c:CancellationException){throw c}catch(_:Exception){StudyOutcome(failure=StudyFailure.STORAGE)}
}
