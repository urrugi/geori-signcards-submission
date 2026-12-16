package com.geori.app
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import com.geori.testing.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import org.junit.After
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
class PhotoErrorTest {
 @get:Rule val ui=createComposeRule()
 private val viewModels=ViewModelStore()
 @After fun clear(){ui.runOnIdle{viewModels.clear()}}
 @Test fun missingPhotoShowsRecoverableError() {
  val queries=object:CatalogQueries {
   override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap())
   override suspend fun image(id:WordId,thumbnail:Boolean):ByteArray=throw IOException("missing asset")
  }
  val unused=object:StudyCommands,StudyQueries,IdGeneratorPort {
   override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome(failure=StudyFailure.STALE_INPUT)
   override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),0,0,0,0,emptyMap()))
   override fun next()="unused"
  }
  val vm=GeoriViewModel(queries,SettingsService(MemoryPreferences(),FakePlatformLocale()),SavedStateHandle(),unused,unused,unused,EmptyWordbookQueries,RecordingPlayback());viewModels.put("photo",vm)
  val word=WordDefinition(WordId("0"),"분식","bunsik",Category.FOOD,0,"분식을 먹어요.","Bunsigeul meogeoyo.")
  ui.setContent { GeoriTheme { WordPhoto(word,vm,Modifier.size(200.dp)) } }
  ui.waitUntil(3000){ui.onAllNodesWithTag("photo-error").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("photo-retry").assertHasClickAction()
 }
}
