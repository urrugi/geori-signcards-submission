package com.geori.app
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.geori.domain.AppIdentity
import com.geori.application.*
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.CreationExtras
import com.geori.presentation.GeoriViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geori.presentation.GeoriApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
@AndroidEntryPoint class MainActivity : AppCompatActivity() {
 @Inject lateinit var identity: AppIdentity
 @Inject lateinit var queries: CatalogQueries
 @Inject lateinit var preferences: PreferencesCommands
 @Inject lateinit var studies: StudyCommands
 @Inject lateinit var reconciliation:CatalogReconciliation
 @Inject lateinit var studyQueries: StudyQueries
 @Inject lateinit var ids: IdGeneratorPort
 @Inject lateinit var wordbookQueries: WordbookQueries
 @Inject lateinit var playback: PlaybackCommands
 @Inject lateinit var billing:StaminaBilling
 @Inject lateinit var studyStore:StudyUnitOfWork
 override fun onResume(){super.onResume();billing.refresh()}
 override fun onStop(){super.onStop();val request=playback.state.value.request;lifecycleScope.launch{playback.stop(request)}}
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
 setContent {
  var ready by remember { mutableStateOf(false) }
  var failed by remember { mutableStateOf(false) }
  var attempt by remember { mutableIntStateOf(0) }
  LaunchedEffect(attempt) {
   failed = false
   try {
    LocalProgressMigration(studyStore).run()
    ready = true
   } catch (cancelled: CancellationException) {
    throw cancelled
   } catch (_: Exception) {
    failed = true
   }
  }
  if (ready) {
   val purchase by billing.state.collectAsStateWithLifecycle()
   GeoriApp(
    identity.title,
    viewModel(factory=object:ViewModelProvider.Factory {
     override fun <T:ViewModel> create(modelClass:Class<T>,extras:CreationExtras):T {
      @Suppress("UNCHECKED_CAST")
      return GeoriViewModel(queries,preferences,extras.createSavedStateHandle(),studies,studyQueries,ids,wordbookQueries,playback,reconciliation) as T
     }
    }),
    staminaPurchase=purchase,
    buyStamina={billing.buy(this)},
    restoreStamina={billing.refresh(restore=true)},
   )
  } else if (failed) {
   AlertDialog(
    onDismissRequest={},
    title={Text(stringResource(com.geori.presentation.R.string.save_error))},
    confirmButton={TextButton(onClick={attempt++}){Text(stringResource(com.geori.presentation.R.string.retry_label))}},
   )
  } else {
   CircularProgressIndicator()
  }
 } }
}
