package com.geori.app
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.*
import com.geori.application.*
import com.geori.domain.*
import com.geori.presentation.*
import com.geori.testing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import java.io.ByteArrayOutputStream
import org.junit.*

class PhotoTransitionTest {
    @get:Rule val ui=createComposeRule()
    private val models=ViewModelStore()
    @After fun close(){ui.runOnIdle { models.clear() }}
    @Test fun newWordNeverShowsPreviousPhotoWhileLoading() {
        val gate=CompletableDeferred<Unit>()
        val bitmap=Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.RED)}
        val bytes=ByteArrayOutputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray() }
        bitmap.recycle()
        val queries=object:CatalogQueries {
            override suspend fun load()=CatalogSnapshot(emptyList(),emptyMap(),emptyMap())
            override suspend fun image(id:WordId,thumbnail:Boolean):ByteArray { if(id.value=="1")gate.await();return bytes }
        }
        val unused=object:StudyCommands,StudyQueries,IdGeneratorPort {
            override suspend fun execute(input:StudyInput,action:StudyAction)=StudyOutcome()
            override fun observeHome(category:Category?)=flowOf(HomeSnapshot(StudyStore(),0,0,0,0,emptyMap()))
            override fun next()="unused"
        }
        val vm=GeoriViewModel(queries,SettingsService(MemoryPreferences(),FakePlatformLocale()),SavedStateHandle(),unused,unused,unused,EmptyWordbookQueries,RecordingPlayback())
        models.put("vm",vm)
        fun word(id:String,korean:String)=WordDefinition(WordId(id),korean,"rom",Category.FOOD,0,"예문","yemun")
        val current=mutableStateOf(word("0","첫째"))
        ui.setContent { GeoriTheme { WordPhoto(current.value,vm,Modifier.size(200.dp)) } }
        ui.waitUntil(5000) { ui.onAllNodesWithContentDescription("첫째").fetchSemanticsNodes().isNotEmpty() }
        ui.runOnIdle { current.value=word("1","둘째") }
        ui.onNodeWithContentDescription("둘째").assertDoesNotExist()
        gate.complete(Unit)
    }
}
