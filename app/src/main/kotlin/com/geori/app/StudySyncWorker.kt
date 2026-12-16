package com.geori.app
import android.content.Context
import androidx.work.*
import com.geori.application.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.concurrent.TimeUnit
class StudySyncWorker(context:Context,params:WorkerParameters,private val sync:ProgressSyncService,private val maintenance:AccountMaintenanceService?=null):CoroutineWorker(context,params){
 override suspend fun doWork():Result {
  val recovery=maintenance?.resume()
  if(recovery?.failure!=null)return when(recovery.failure){AuthFailure.NETWORK,AuthFailure.RATE_LIMIT,AuthFailure.SERVER,AuthFailure.STORAGE->Result.retry();else->Result.failure()}

  repeat(100){currentCoroutineContext().ensureActive();when(sync.step()){
   SyncStep.PROGRESSED->Unit
   SyncStep.IDLE->return when(sync.pull()){SyncStep.RETRY->Result.retry();SyncStep.NEEDS_AUTH,SyncStep.BLOCKED->Result.failure();else->Result.success()}
   SyncStep.RETRY->return Result.retry()
   SyncStep.NEEDS_AUTH,SyncStep.BLOCKED->return Result.failure()
  }}
  return Result.retry()
 }
}
class StudyWorkerFactory(private val sync:ProgressSyncService,private val maintenance:AccountMaintenanceService?=null):WorkerFactory(){
 override fun createWorker(appContext:Context,workerClassName:String,workerParameters:WorkerParameters):ListenableWorker?=if(workerClassName==StudySyncWorker::class.java.name)StudySyncWorker(appContext,workerParameters,sync,maintenance)else null
}
class SyncScheduler(private val manager:WorkManager,private val store:StudyUnitOfWork){
 @OptIn(FlowPreview::class)
 suspend fun observe(){store.changes.map{it.owner to (it.outbox.map{op->op.id}+listOfNotNull(it.accountAction?.id))}.distinctUntilChanged().debounce(150).collect{(owner,_)->if(owner.ownerId!="guest")enqueue()}}
 fun enqueue(){manager.enqueueUniqueWork("geori-progress-sync",ExistingWorkPolicy.APPEND_OR_REPLACE,OneTimeWorkRequestBuilder<StudySyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).addTag("geori-sync").build())}
}
