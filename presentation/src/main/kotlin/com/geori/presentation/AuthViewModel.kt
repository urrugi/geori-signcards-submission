package com.geori.presentation
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geori.application.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
enum class AuthPage { CLOSED,LOGIN,EMAIL,LINK_SENT,VERIFIED,ACCOUNT }
data class AuthUi(val page:AuthPage=AuthPage.CLOSED,val busy:Boolean=false,val email:String="",val failure:AuthFailure?=null,val label:String="",val pendingKind:AccountActionKind?=null,val confirmation:AccountActionKind?=null,val requiresReauth:Boolean=false,val guestWords:Int?=null,val accountWords:Int?=null){override fun toString()="AuthUi(page=$page, busy=$busy, failure=$failure, email=REDACTED)"}
class AuthViewModel(private val google:GoogleSignInService,private val browser:BrowserAuthService,private val accounts:AccountSwitchService?=null,private val sessions:SessionService?=null,private val studies:StudyUnitOfWork?=null,private val maintenance:AccountMaintenanceService?=null,private val sync:ProgressSyncService?=null):ViewModel() {
 private val space=MutableStateFlow(false);val accountSpace=space.asStateFlow()
 private val syncedMutable=MutableStateFlow(false);val synced=syncedMutable.asStateFlow()
 private var current:StudyStore?=null;private var recoveryId:String?=null
 private val active=MutableStateFlow(false);val accountActive=active.asStateFlow()
 private val mutable=MutableStateFlow(AuthUi());val ui=mutable.asStateFlow()
 private var job:Job?=null;private var sequence=0L
 private var pending:AuthSession?=null;private var browserAttempt:String?=null
 init {
  if(studies!=null)viewModelScope.launch {
   try{combine(studies.changes,sync?.status ?: MutableStateFlow(SyncObservation())){store,status->store to status}.collect{(store,status)->
    val previous=current;current=store;space.value=store.owner.ownerId!="guest"
    if(!space.value)active.value=false
    syncedMutable.value=space.value && store.accountAction==null && store.outbox.isEmpty() && status.owner==store.owner && status.verified
    mutable.update{it.copy(pendingKind=store.accountAction?.kind,requiresReauth=if(status.owner==store.owner && status.step==SyncStep.NEEDS_AUTH)true else it.requiresReauth)}
    if(previous?.owner?.ownerId!="guest" && store.owner.ownerId=="guest" && mutable.value.page==AuthPage.ACCOUNT)mutable.value=AuthUi()
    val action=store.accountAction
    if(action!=null && mutable.value.page !in setOf(AuthPage.LOGIN,AuthPage.EMAIL,AuthPage.LINK_SENT,AuthPage.VERIFIED)){
     mutable.update{it.copy(page=AuthPage.ACCOUNT)}
     if(maintenance!=null && recoveryId!=action.id && job?.isActive!=true){recoveryId=action.id;recover()}
    }
   }}catch(c:CancellationException){throw c}catch(_:Exception){mutable.update{it.copy(failure=AuthFailure.STORAGE)}}
  }
  if(sessions!=null && studies!=null)viewModelScope.launch {
   try{val startingOwner=studies.transact{read().owner};val result=sessions.grant();val session=result.value;val latestOwner=studies.transact{read().owner};if(latestOwner!=startingOwner || sequence!=0L)return@launch;val owner=latestOwner.ownerId
    if(session!=null && owner==session.ownerId){active.value=true;mutable.update{it.copy(label=mask(session.email))}}
    else if(session!=null && mutable.value.page==AuthPage.CLOSED && sequence==0L){val preview=accounts?.preview(session);if(sequence!=0L || studies.transact{read().owner}!=startingOwner)return@launch;pending=session;mutable.value=AuthUi(AuthPage.VERIFIED,guestWords=preview?.value?.guestWords,accountWords=preview?.value?.accountWords,failure=preview?.failure)}
    else if(owner!="guest")mutable.update{it.copy(requiresReauth=true)}
   }catch(c:CancellationException){throw c}catch(_:Exception){mutable.update{it.copy(failure=AuthFailure.STORAGE)}}
  }
 }
 private fun mask(email:String):String {val parts=email.split('@',limit=2);return if(parts.size==2)parts[0].take(1)+"•••@"+parts[1] else "•••"}
 fun activate(mergeGuest:Boolean){
  val session=pending ?: return;if(mutable.value.busy)return
  val revision=++sequence;mutable.update{it.copy(busy=true,failure=null)}
  job=viewModelScope.launch {
   try{
    val action=studies?.transact{read().accountAction}
    val failure=if(action!=null){maintenance?.reauthenticate(session)?.failure ?: if(maintenance==null)AuthFailure.NOT_CONFIGURED else null}
     else {accounts?.activate(session,mergeGuest)?.failure ?: if(accounts==null)AuthFailure.NOT_CONFIGURED else null}
    if(revision==sequence){if(failure==null){current=studies?.transact{read()};space.value=current?.owner?.ownerId!="guest";active.value=space.value;mutable.update{it.copy(label=mask(session.email),requiresReauth=false)};close()}else mutable.update{it.copy(busy=false,failure=failure)}}
   }catch(c:CancellationException){throw c}catch(_:Exception){if(revision==sequence)mutable.update{it.copy(busy=false,failure=AuthFailure.STORAGE)}}
  }
 }
 fun open(){pending=null;mutable.value=mutable.value.copy(page=if(space.value)AuthPage.ACCOUNT else AuthPage.LOGIN,busy=false,email="",failure=null,confirmation=null)}
 fun loginPage(){pending=null;mutable.update{it.copy(page=AuthPage.LOGIN,failure=null,confirmation=null)}}
 fun askAction(kind:AccountActionKind){if(mutable.value.busy || current?.accountAction!=null)return;mutable.update{it.copy(page=AuthPage.ACCOUNT,confirmation=kind,failure=null)}}
 fun cancelAction(){mutable.update{it.copy(confirmation=null)}}
 fun confirmAction(){val kind=mutable.value.confirmation ?: return;runMaintenance(kind)}
 fun recover(){runMaintenance(null)}
 private fun runMaintenance(kind:AccountActionKind?){
  val service=maintenance ?: return;if(mutable.value.busy)return
  mutable.update{it.copy(page=AuthPage.ACCOUNT,busy=true,confirmation=null,failure=null)}
  job=viewModelScope.launch {
   try{val result=if(kind==null)service.resume()else service.begin(kind);val store=studies?.transact{read()};current=store;recoveryId=store?.accountAction?.id ?: recoveryId
    if(store?.owner?.ownerId=="guest"){space.value=false;active.value=false;pending=null;mutable.value=AuthUi()}
    else mutable.update{it.copy(busy=false,pendingKind=store?.accountAction?.kind,failure=result.failure,requiresReauth=result.failure in setOf(AuthFailure.INVALID_CREDENTIAL,AuthFailure.EXPIRED))}
   }catch(c:CancellationException){throw c}catch(_:Exception){mutable.update{it.copy(busy=false,failure=AuthFailure.STORAGE)}}
  }
 }
 fun syncNow(){
  val service=sync ?: return;if(mutable.value.busy || current?.accountAction!=null)return
  mutable.update{it.copy(busy=true,failure=null)}
  job=viewModelScope.launch {
   try{var result=SyncStep.PROGRESSED;var count=0
    while(result==SyncStep.PROGRESSED && count++<100)result=service.step()
    if(result==SyncStep.IDLE)result=service.pull()
    mutable.update{it.copy(busy=false,requiresReauth=result==SyncStep.NEEDS_AUTH,failure=when(result){SyncStep.RETRY->AuthFailure.NETWORK;SyncStep.NEEDS_AUTH->AuthFailure.INVALID_CREDENTIAL;SyncStep.BLOCKED->AuthFailure.SERVER;else->null})}
   }catch(c:CancellationException){throw c}catch(_:Exception){mutable.update{it.copy(busy=false,failure=AuthFailure.SERVER)}}
  }
 }
 fun emailPage(){mutable.value=mutable.value.copy(page=AuthPage.EMAIL,failure=null)}
 fun email(value:String){if(!mutable.value.busy)mutable.value=mutable.value.copy(email=value.take(254),failure=null)}
 fun close(){sequence++;job?.cancel();job=null;pending=null;mutable.value=if(current?.accountAction!=null)AuthUi(page=AuthPage.ACCOUNT,pendingKind=current?.accountAction?.kind,label=mutable.value.label,requiresReauth=mutable.value.requiresReauth)else AuthUi(label=mutable.value.label,requiresReauth=mutable.value.requiresReauth);browserAttempt?.let {id->viewModelScope.launch{browser.cancel(id)}};browserAttempt=null}
 private fun launch(block:suspend()->AuthResult<AuthSession>){if(mutable.value.busy)return;val revision=++sequence;mutable.value=mutable.value.copy(busy=true,failure=null);job=viewModelScope.launch {
  try{val result=block();val verified=result.value;val preview=if(verified!=null && !space.value)accounts?.preview(verified)else null;if(revision==sequence){pending=result.value;mutable.value=mutable.value.copy(busy=false,page=if(pending!=null)AuthPage.VERIFIED else mutable.value.page,failure=result.failure ?: preview?.failure,guestWords=preview?.value?.guestWords,accountWords=preview?.value?.accountWords)}}
  catch(c:CancellationException){throw c}catch(_:Exception){if(revision==sequence)mutable.value=mutable.value.copy(busy=false,failure=AuthFailure.SERVER)}
 }}
 fun google(port:GoogleCredentialPort)=launch {
  val start=google.start();val challenge=start.value ?: return@launch AuthResult(failure=start.failure!!)
  try{when(val credential=port.request(challenge.hashedNonce)){
   is GoogleCredentialResult.Token->google.complete(challenge.attemptId,credential.value)
   GoogleCredentialResult.Cancelled->{google.cancel(challenge.attemptId);AuthResult(failure=AuthFailure.CANCELLED)}
   GoogleCredentialResult.Unavailable->{google.cancel(challenge.attemptId);AuthResult(failure=AuthFailure.NO_CREDENTIALS)}
   GoogleCredentialResult.NotConfigured->{google.cancel(challenge.attemptId);AuthResult(failure=AuthFailure.NOT_CONFIGURED)}
   GoogleCredentialResult.Failed->{google.cancel(challenge.attemptId);AuthResult(failure=AuthFailure.SERVER)}
  }}finally{withContext(NonCancellable){google.cancel(challenge.attemptId)}}
 }
 fun apple(port:ExternalBrowserPort){
  if(mutable.value.busy)return
  val revision=++sequence;mutable.value=mutable.value.copy(busy=true,failure=null)
  job=viewModelScope.launch {
   var request:BrowserAuthRequest?=null
   try{
    val result=browser.startApple();request=result.value
    if(revision!=sequence){request?.let{browser.cancel(it.attemptId)};return@launch}
    browserAttempt=request?.attemptId
    val opened=request?.let{port.open(it.launchUrl!!)} ?: false
    if(request!=null && !opened){browser.cancel(request.attemptId);browserAttempt=null}
    mutable.value=mutable.value.copy(busy=false,failure=if(request!=null && !opened)AuthFailure.NOT_CONFIGURED else result.failure)
   }catch(c:CancellationException){withContext(NonCancellable){request?.let{browser.cancel(it.attemptId)}};throw c}
   catch(_:Exception){request?.let{browser.cancel(it.attemptId)};if(revision==sequence){browserAttempt=null;mutable.value=mutable.value.copy(busy=false,failure=AuthFailure.NOT_CONFIGURED)}}
  }
 }
 fun sendLink(){if(mutable.value.busy)return;val email=mutable.value.email;val revision=++sequence;mutable.value=mutable.value.copy(busy=true,failure=null);job=viewModelScope.launch{
  try{val result=browser.emailLink(email);if(revision==sequence){browserAttempt=result.value?.attemptId;mutable.value=mutable.value.copy(busy=false,page=if(result.value!=null)AuthPage.LINK_SENT else AuthPage.EMAIL,failure=result.failure)}}catch(c:CancellationException){throw c}catch(_:Exception){if(revision==sequence)mutable.value=mutable.value.copy(busy=false,failure=AuthFailure.NETWORK)}
 }}
 fun callback(uri:String){if(mutable.value.page==AuthPage.CLOSED)mutable.value=AuthUi(AuthPage.LOGIN);launch{browser.complete(uri)}}
 fun pendingSession():AuthSession?=pending
}
