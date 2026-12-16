package com.geori.presentation
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.geori.application.*
import com.geori.domain.*

@Composable internal fun WordbookScreen(s:GeoriUiState,vm:GeoriViewModel) {
    val c=s.catalog!!;val t={key:String->c.text(s.language,key)};val filter=s.bookFilter
    val rows=s.book?.takeIf { s.bookLanguage==s.language && s.bookOwner==s.home?.store?.owner && s.bookVersion==s.home?.store?.version }
    val list=key(filter){rememberLazyListState(vm.bookIndex(),vm.bookOffset())}
    var filtersOpen by rememberSaveable{mutableStateOf(false)}
    val keyboard=LocalSoftwareKeyboardController.current
    LaunchedEffect(list) { snapshotFlow { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }.collect { (index,offset)->vm.saveBookScroll(index,offset) } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=12.dp).testTag("screen-wordbook"),state=list,contentPadding=PaddingValues(top=12.dp,bottom=12.dp)) {
        item(key="controls") {
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(filter.query,{vm.bookFilter(filter.copy(query=it))},Modifier.fillMaxWidth().testTag("book-search"),label={Text(stringResource(R.string.search_label),maxLines=1,modifier=Modifier.testTag("book-search-label"))},placeholder={Text(t("search"),maxLines=1,overflow=TextOverflow.Ellipsis)},singleLine=true,
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={keyboard?.hide()}))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    val statusKey=when(filter.status){WordStatus.ALL->"all";WordStatus.UNSEEN->"notStudied";WordStatus.GOT->"got";WordStatus.AGAIN->"again"}
                    val summary=listOfNotNull(filter.category?.let{t(it.name.lowercase())},if(filter.status!=WordStatus.ALL)t(statusKey)else null).joinToString(" · ").ifEmpty{t("all")}
                    Column(Modifier.weight(1f).padding(end=8.dp).background(Yellow,androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(10.dp)){
                     Text(summary,fontSize=11.sp,color=Ink,modifier=Modifier.testTag("book-filter-summary"))
                     Text(pluralStringResource(R.plurals.word_count,rows?.size ?: 0,rows?.size ?: 0),fontWeight=FontWeight.Bold,modifier=Modifier.testTag("book-count"))
                    }
                    OutlinedButton(onClick={keyboard?.hide();filtersOpen=true},modifier=Modifier.heightIn(min=48.dp).testTag("book-filter-open")){Text(stringResource(R.string.book_filter))}
                }
            }
        }
        if(rows==null)item {CircularProgressIndicator(Modifier.padding(20.dp))}
        else if(rows.isEmpty())item {
            Column(Modifier.fillMaxWidth().padding(20.dp).testTag("book-empty")) {
                Text(t("noResults"));TextButton(onClick={keyboard?.hide();vm.bookFilter(BookFilter())},modifier=Modifier.testTag("book-clear")){Text(t("clear"))}
            }
        }
        else items(rows,key={it.word.id.value}) { entry ->
            Column(Modifier.fillMaxWidth().background(Color.White).border(1.dp,Color(0xFFDBDEDF)).clickable{vm.openWord(entry.word.id)}.padding(16.dp).testTag("word-row-${entry.word.id.value}"),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                WordbookHeading(entry.word.korean,entry.word.romanization)
                Text(t("last")+": "+vm.lastDate(entry.word.id),fontSize=12.sp,color=Muted,modifier=Modifier.testTag("last-${entry.word.id.value}"))
                Text(entry.copy.meaning,color=Muted)
                entry.progress?.let {Text(if(it.rating==Rating.GOT)"✓ "+t("got")else "↻ "+t("again"),fontSize=12.sp,color=if(it.rating==Rating.GOT)Color(0xFF006744)else Color(0xFF773000))}
            }
        }
    }
    if(filtersOpen)AlertDialog(onDismissRequest={filtersOpen=false},title={Text(stringResource(R.string.book_filter))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            CategoryChips(filter.category,t){vm.bookFilter(filter.copy(category=it))}
            for((status,key) in listOf(WordStatus.ALL to "all",WordStatus.UNSEEN to "notStudied",WordStatus.GOT to "got",WordStatus.AGAIN to "again"))
                FilterChip(filter.status==status,onClick={vm.bookFilter(filter.copy(status=status))},label={Text(t(key))},modifier=Modifier.fillMaxWidth().testTag("book-status-${status.name}"))
        }
    },confirmButton={TextButton(onClick={filtersOpen=false},modifier=Modifier.testTag("book-filter-close")){Text(t("close"))}},dismissButton={
        TextButton(onClick={vm.bookFilter(filter.copy(category=null,status=WordStatus.ALL))},modifier=Modifier.testTag("book-filter-reset")){Text(stringResource(R.string.reset_filters))}
    })
}

/** Keep pronunciation readable as a phrase when the word or accessibility text needs more room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun WordbookHeading(korean:String,reading:String){
 BoxWithConstraints(Modifier.fillMaxWidth()){
  if(maxWidth<300.dp || LocalDensity.current.fontScale>1.3f)Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
   Text(korean,fontSize=32.sp,fontWeight=FontWeight.ExtraBold)
   Text(reading,Modifier.fillMaxWidth(),color=Muted,fontSize=13.sp)
  }else FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   Text(korean,fontSize=32.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.alignByBaseline())
   Text(reading,color=Muted,fontSize=13.sp,modifier=Modifier.alignByBaseline())
  }
 }
}
