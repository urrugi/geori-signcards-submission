package com.geori.presentation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geori.application.AudioStatus
import com.geori.domain.*

@Composable internal fun AudioControls(s:GeoriUiState,vm:GeoriViewModel,id:WordId,kind:ClipKind,compact:Boolean=false) {
    val audio by vm.audio.collectAsStateWithLifecycle()
    val t={key:String->s.catalog!!.text(s.language,key)}
    val matching=audio.wordId==id && audio.kind==kind
    Column(if(compact)Modifier.widthIn(max=120.dp)else Modifier) {
        if(compact)FilledIconButton(onClick={vm.play(id,kind)},enabled=s.preferences?.value?.sound!=false,
            colors=IconButtonDefaults.filledIconButtonColors(containerColor=Blue,contentColor=Yellow),
            modifier=Modifier.size(48.dp).testTag("listen-${kind.name}").semantics{contentDescription=t(if(kind==ClipKind.WORD)"listen" else "listenExample")}){
            if(matching && audio.status==AudioStatus.BUFFERING)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp,color=Yellow)else Text("▶")
        }else OutlinedButton(onClick={vm.play(id,kind)},enabled=s.preferences?.value?.sound!=false,
            modifier=Modifier.heightIn(min=48.dp).testTag("listen-${kind.name}").semantics{contentDescription=t(if(kind==ClipKind.WORD)"listen" else "listenExample")} ) {
            Text(if(compact)"▶" else "▶ "+t(if(kind==ClipKind.WORD)"listen" else "listenExample"))
            if(matching && audio.status==AudioStatus.BUFFERING)CircularProgressIndicator(Modifier.padding(start=8.dp).size(16.dp),strokeWidth=2.dp)
        }
        if(matching && audio.status==AudioStatus.FAILED) {
            Text(t("audioError"),modifier=Modifier.testTag("audio-error"))
            TextButton(onClick={vm.play(id,kind)}){Text(t("retry"))}
        }
    }
}
@Composable internal fun VoiceAttribution(s:GeoriUiState){Text(s.catalog!!.text(s.language,"voiceAttribution"),fontSize=12.sp,color=Muted)}
