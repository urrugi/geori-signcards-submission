package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable internal fun WordDetailScreen(s:GeoriUiState,vm:GeoriViewModel) {
    val id=vm.detailWord() ?: return;val t={key:String->s.catalog!!.text(s.language,key)}
    Column(Modifier.fillMaxSize().testTag("screen-word-detail")) {
        TextButton(onClick=vm::back,modifier=Modifier.testTag("word-detail-back")){Text(t("back"))}
        val scroll=key(id){rememberScrollState()}
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text(t("details"),fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text(t("last")+": "+vm.lastDate(id),fontSize=12.sp,color=Muted)
            LearningDetails(s,vm,id)
            s.home?.store?.progress?.get(id)?.let { progress ->
                Text(t("nextReview")+": "+progress.due.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(s.language.tag))),fontSize=13.sp,color=Muted)
            }
        }
    }
}
