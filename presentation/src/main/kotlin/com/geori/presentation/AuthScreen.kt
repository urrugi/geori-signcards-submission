package com.geori.presentation
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.*
import com.geori.application.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
internal val LocalAccountStatusKey=staticCompositionLocalOf{"local"}
internal val LocalAccountReset=staticCompositionLocalOf<()->Unit>{{}}
internal val LocalAccountActive=staticCompositionLocalOf{false}
internal val LocalOpenAuth=staticCompositionLocalOf<()->Unit>{{}}
internal val LocalAuthAvailable=staticCompositionLocalOf{false}
@Composable fun GeoriApp(title:String,vm:GeoriViewModel,auth:AuthViewModel?=null,google:GoogleCredentialPort?=null,browser:ExternalBrowserPort?=null,sync:ProgressSyncService?=null,staminaPurchase:StaminaPurchaseState?=null,buyStamina:()->Unit={},restoreStamina:()->Unit={}){
 val state by vm.ui.collectAsStateWithLifecycle()
 ReportDrawnWhen { !state.loading && (state.error!=null || (state.catalog!=null && state.preferences!=null && state.home!=null)) }
 val a=auth?.ui?.collectAsStateWithLifecycle()?.value
 val host=remember{SnackbarHostState()}
 val notice=sync?.notice?.collectAsStateWithLifecycle()?.value
 val matching=notice!=null && notice.owner==state.home?.store?.owner
 val message=notice?.let{stringResource(when(it.kind){SyncNoticeKind.CONFLICT->R.string.sync_conflict;SyncNoticeKind.RESET->R.string.sync_reset;SyncNoticeKind.CLOCK->R.string.sync_clock})}
 LaunchedEffect(notice?.id,matching){if(matching && notice!=null){try{host.showSnackbar(message!!)}finally{sync?.dismissNotice(notice.id)}}}
 val signedIn=auth?.accountSpace?.collectAsStateWithLifecycle()?.value ?: false
 val synced=auth?.synced?.collectAsStateWithLifecycle()?.value ?: false
 CompositionLocalProvider(LocalAuthAvailable provides (auth!=null),LocalStaminaPurchase provides staminaPurchase?.let{StaminaPurchaseActions(it,buyStamina,restoreStamina)},LocalOpenAuth provides {if(!state.saving)auth?.open()},LocalAccountReset provides {auth?.askAction(AccountActionKind.RESET)},LocalAccountStatusKey provides (if(!signedIn)"local" else if(a?.requiresReauth==true)"signIn" else if(synced)"synced" else "waiting"),LocalAccountActive provides signedIn){
  Box(Modifier.fillMaxSize()){
  if(a!=null && a.page!=AuthPage.CLOSED && state.catalog!=null)GeoriTheme{AuthScreen(state,a,auth,google,browser)}else GeoriAppBody(title,vm)
  GeoriTheme{SnackbarHost(host,Modifier.align(Alignment.BottomCenter).padding(horizontal=16.dp,vertical=82.dp))}
  }
 }
}
@Composable private fun AuthScreen(s:GeoriUiState,a:AuthUi,vm:AuthViewModel,google:GoogleCredentialPort?,browser:ExternalBrowserPort?){
 val t={key:String->s.catalog!!.text(s.language,key)}
 BackHandler{vm.close()}
 Surface(color=Paper,modifier=Modifier.fillMaxSize()){
 Column(Modifier.fillMaxSize().widthIn(max=480.dp).verticalScroll(rememberScrollState()).padding(20.dp).testTag("screen-auth"),verticalArrangement=Arrangement.spacedBy(16.dp)){
  TextButton(onClick=vm::close,enabled=!a.busy,modifier=Modifier.heightIn(min=48.dp).testTag("auth-close")){Text(t("back"))}
  Text(t(when(a.page){AuthPage.ACCOUNT->"account";AuthPage.VERIFIED->if(LocalAccountActive.current)"signIn" else "addProgress";else->"saveProgress"}),fontSize=28.sp)
  if(a.page!=AuthPage.ACCOUNT)Text(t("authSub"))
  if(a.busy)CircularProgressIndicator(Modifier.testTag("auth-busy"))
  if(a.failure!=null && a.failure!=AuthFailure.CANCELLED)Text(when(a.failure){AuthFailure.INVALID_EMAIL->t("invalidEmail");AuthFailure.INVALID_CODE->stringResource(R.string.auth_invalid_code);AuthFailure.NOT_CONFIGURED->stringResource(R.string.auth_not_configured);AuthFailure.NO_CREDENTIALS->stringResource(R.string.auth_no_credentials);AuthFailure.NETWORK->stringResource(R.string.auth_network);AuthFailure.RATE_LIMIT->stringResource(R.string.auth_rate);AuthFailure.EXPIRED->stringResource(R.string.auth_expired);AuthFailure.OWNER_CHANGED->stringResource(R.string.auth_same_account);else->stringResource(if(a.page==AuthPage.ACCOUNT)R.string.sync_failed else R.string.auth_failed)},color=MaterialTheme.colorScheme.error,modifier=Modifier.testTag("auth-error"))
  when(a.page){
   AuthPage.LOGIN->{PrimaryButton(t("google"),{google?.let(vm::google)},Modifier.fillMaxWidth().testTag("auth-google"),enabled=!a.busy && google!=null);OutlinedButton(onClick={browser?.let(vm::apple)},enabled=!a.busy && browser!=null,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(t("apple"))};OutlinedButton(onClick=vm::emailPage,enabled=!a.busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("auth-email")){Text(t("email"))};TextButton(onClick=vm::close){Text(t("guest"))}}
   AuthPage.EMAIL->{OutlinedTextField(value=a.email,onValueChange=vm::email,label={Text(t("emailAddress"))},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),singleLine=true,enabled=!a.busy,modifier=Modifier.fillMaxWidth().testTag("auth-email-input"));PrimaryButton(stringResource(R.string.auth_send_link),vm::sendLink,Modifier.fillMaxWidth().testTag("auth-send"),enabled=!a.busy)}
   AuthPage.LINK_SENT->{Text(t("checkEmail"),fontSize=22.sp);Text(stringResource(R.string.auth_link_sent));OutlinedButton(onClick=vm::sendLink,enabled=!a.busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(t("resend"))};TextButton(onClick=vm::emailPage,enabled=!a.busy){Text(t("changeEmail"))}}
   AuthPage.VERIFIED->{Text(stringResource(R.string.auth_verified));if(a.guestWords!=null && a.accountWords!=null){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
     for((count,label)in listOf(a.guestWords to R.string.auth_guest_progress,a.accountWords to R.string.auth_account_progress))Column(Modifier.weight(1f).border(1.dp,Ink).padding(12.dp)){
      Text(stringResource(label));Text(androidx.compose.ui.res.pluralStringResource(R.plurals.word_count,count,count),fontSize=22.sp)
     }
    }
   };if(LocalAccountActive.current)PrimaryButton(t("continue"),{vm.activate(false)},Modifier.fillMaxWidth(),enabled=!a.busy)else{PrimaryButton(t("merge"),{vm.activate(true)},Modifier.fillMaxWidth().testTag("auth-merge"),enabled=!a.busy);OutlinedButton(onClick={vm.activate(false)},enabled=!a.busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("auth-account-only")){Text(t("accountOnly"))}};TextButton(onClick=vm::close,enabled=!a.busy){Text(t("cancel"))}}
   AuthPage.ACCOUNT->{
    Text(a.label.ifBlank{t("account")},fontSize=22.sp)
    Text(accountStatusText(s),modifier=Modifier.testTag("account-sync-status"))
    if(a.pendingKind!=null){Text(stringResource(R.string.account_pending));if(!a.requiresReauth)PrimaryButton(t("retry"),vm::recover,Modifier.fillMaxWidth().testTag("account-retry"),enabled=!a.busy)}
    if(a.requiresReauth)PrimaryButton(t("signIn"),vm::loginPage,Modifier.fillMaxWidth().testTag("account-reauth"),enabled=!a.busy)
    if(a.pendingKind==null){
     PrimaryButton(stringResource(R.string.account_sync_now),vm::syncNow,Modifier.fillMaxWidth().testTag("account-sync"),enabled=!a.busy)
     OutlinedButton(onClick={vm.askAction(AccountActionKind.RESET)},enabled=!a.busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("account-reset")){Text(t("reset"))}
     OutlinedButton(onClick={vm.askAction(AccountActionKind.LOGOUT)},enabled=!a.busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("account-logout")){Text(t("logout"))}
     TextButton(onClick={vm.askAction(AccountActionKind.DELETE)},enabled=!a.busy,modifier=Modifier.heightIn(min=52.dp).testTag("account-delete")){Text(t("delete"),color=MaterialTheme.colorScheme.error)}
    }
   }
   AuthPage.CLOSED->Unit
  }
 }
 a.confirmation?.let{kind->AlertDialog(onDismissRequest=vm::cancelAction,modifier=Modifier.testTag("account-confirm-dialog"),
  title={Text(t(when(kind){AccountActionKind.RESET->"resetTitle";AccountActionKind.LOGOUT->"logoutTitle";AccountActionKind.DELETE->"deleteTitle"}))},
  text={Text(stringResource(when(kind){AccountActionKind.RESET->R.string.account_reset_body;AccountActionKind.LOGOUT->R.string.account_logout_body;AccountActionKind.DELETE->R.string.account_delete_body}))},
  confirmButton={TextButton(onClick=vm::confirmAction,enabled=!a.busy,modifier=Modifier.testTag("account-confirm")){Text(t(when(kind){AccountActionKind.RESET->"reset";AccountActionKind.LOGOUT->"logout";AccountActionKind.DELETE->"confirmDelete"}))}},
  dismissButton={TextButton(onClick=vm::cancelAction,modifier=Modifier.testTag("account-cancel")){Text(t("cancel"))}})}

 }
}

@Composable internal fun accountStatusText(s:GeoriUiState):String = if(LocalAccountStatusKey.current=="synced") stringResource(R.string.account_synced) else s.catalog!!.text(s.language,LocalAccountStatusKey.current)
