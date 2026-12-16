package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

@Composable internal fun SettingsScreen(s:GeoriUiState,vm:GeoriViewModel) {
    val openAuth=LocalOpenAuth.current;val inAccount=LocalAccountActive.current;val accountReset=LocalAccountReset.current
    val purchase=LocalStaminaPurchase.current
    val t={key:String->s.catalog!!.text(s.language,key)}
    val h=s.home;val stamina=h?.let{com.geori.domain.StaminaPolicy.available(it.store.stamina,it.now.atZone(it.zone).toLocalDate())} ?: 3
    var staminaInfo by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp).testTag("screen-settings"),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        if(LocalAuthAvailable.current)Surface(onClick=openAuth,color=Blue,shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){
            Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Surface(shape=androidx.compose.foundation.shape.CircleShape,color=Yellow){Box(Modifier.size(44.dp),contentAlignment=Alignment.Center){AccountMark()}}
                Column(Modifier.weight(1f)){Text(stringResource(R.string.your_journey),color=androidx.compose.ui.graphics.Color.White,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold);Text(accountStatusText(s),color=androidx.compose.ui.graphics.Color.White.copy(alpha=.8f),fontSize=12.sp)}
                UiMark("chevron",androidx.compose.ui.graphics.Color.White,Modifier.size(16.dp))
            }
        }
        val staminaLabel=if(purchase?.state?.owned==true)"∞" else "$stamina / 3"
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
            for((value,label) in listOf("${h?.learned ?: 0}" to t("learned"),staminaLabel to t("stamina"),"${vm.badges().count{it.earned}} / 11" to t("badges"))){Column(horizontalAlignment=Alignment.CenterHorizontally){Text(value,fontSize=21.sp,color=Blue,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold);Text(label,fontSize=11.sp,color=Muted)}}
        }
        if(purchase!=null)StaminaPurchaseCard(purchase)
        SettingsGroup(stringResource(R.string.learning_settings)){
            Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                UiMark("list",Blue);Text(t("sound"),Modifier.weight(1f));Switch(checked=s.preferences?.value?.sound!=false,onCheckedChange=vm::setSound,enabled=!s.saving,modifier=Modifier.testTag("sound-toggle").semantics{contentDescription=t("sound")})
            }
            SettingsRow(t("language"),s.language.nativeName,"book","settings-language",vm::openLanguage)
        }
        SettingsGroup(stringResource(R.string.help_about)){
            SettingsRow(t("guide"),"","list","settings-guide",vm::showGuide)
            SettingsRow(stringResource(R.string.daily_stamina),staminaLabel,"repeat","settings-stamina",{staminaInfo=true})
            SettingsRow(t("sources"),"","book","settings-sources",{vm.navigate(Route.SOURCES)})
        }
        DetailDisclosure(t("privacy"),"settings-privacy",s.language.tag){Text(stringResource(R.string.local_privacy),fontSize=13.sp,color=Muted)}
        OutlinedButton(onClick={if(inAccount)accountReset()else vm.askReset()},enabled=!s.saving,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("settings-reset")){Text(t("reset"),fontSize=13.sp)}
        Column(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("거리 · GEORI",color=Blue,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold)}
    }
    if(staminaInfo)AlertDialog(onDismissRequest={staminaInfo=false},title={Text(t("stamina"))},text={Text(if(purchase?.state?.owned==true)stringResource(R.string.stamina_owned) else t("staminaDaily"))},confirmButton={TextButton(onClick={staminaInfo=false}){Text(t("close"))}})
    if(s.resetDialog)AlertDialog(onDismissRequest=vm::cancelReset,modifier=Modifier.testTag("reset-dialog"),title={Text(t("resetTitle"))},text={Text(t("resetSub"))},
        confirmButton={TextButton(onClick=vm::resetProgress,enabled=!s.saving,modifier=Modifier.testTag("reset-confirm")){Text(t("reset"))}},
        dismissButton={TextButton(onClick=vm::cancelReset,modifier=Modifier.testTag("reset-cancel")){Text(t("cancel"))}})
}
@Composable internal fun SourcesScreen(s:GeoriUiState,vm:GeoriViewModel) {
    val t={key:String->s.catalog!!.text(s.language,key)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).testTag("screen-sources"),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        TextButton(onClick=vm::back,modifier=Modifier.testTag("sources-back")){Text(t("back"))}
        Text(t("sources"),fontSize=24.sp)
        Text(stringResource(R.string.synthetic_photos))
        Text(t("voiceAttribution"))
        Text("https://typecast.ai\nhttps://typecast.ai/guideline/")
        Text(stringResource(R.string.audio_usage))
    }
}

@Composable private fun SettingsGroup(title:String,content:@Composable ColumnScope.()->Unit){
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text(title,fontSize=12.sp,color=Muted)
  Surface(color=androidx.compose.ui.graphics.Color.White,shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){Column(content=content)}
 }
}
@Composable private fun SettingsRow(title:String,value:String,icon:String,tag:String,click:()->Unit){
 TextButton(onClick=click,modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).testTag(tag),contentPadding=PaddingValues(horizontal=12.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(0.dp)){
  UiMark(icon,Blue,Modifier.size(22.dp));Spacer(Modifier.width(12.dp));Text(title,Modifier.weight(1f),color=Ink);Text(value,color=Muted,fontSize=12.sp);Spacer(Modifier.width(8.dp));UiMark("chevron",Muted,Modifier.size(14.dp))
 }
}
