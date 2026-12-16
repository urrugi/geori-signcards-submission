package com.geori.adapters.platform
import android.app.Activity
import androidx.credentials.*
import androidx.credentials.exceptions.*
import com.google.android.libraries.identity.googleid.*
import com.geori.application.*
import kotlinx.coroutines.CancellationException

/** Activity lifetime only; never retain this adapter in a ViewModel or singleton. */
class AndroidGoogleCredential(private val activity:Activity,private val serverClientId:String):GoogleCredentialPort {
 override suspend fun request(hashedNonce:String):GoogleCredentialResult {
  if(serverClientId.isBlank())return GoogleCredentialResult.NotConfigured
  return try {
   val option=GetSignInWithGoogleOption.Builder(serverClientId).setNonce(hashedNonce).build()
   val result=CredentialManager.create(activity).getCredential(activity,GetCredentialRequest.Builder().addCredentialOption(option).build()).credential
   if(result is CustomCredential && result.type==GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)GoogleCredentialResult.Token(GoogleIdTokenCredential.createFrom(result.data).idToken) else GoogleCredentialResult.Failed
  }catch(cancel:CancellationException){throw cancel}catch(_:GetCredentialCancellationException){GoogleCredentialResult.Cancelled}catch(_:NoCredentialException){GoogleCredentialResult.Unavailable}catch(_:GetCredentialException){GoogleCredentialResult.Failed}catch(_:GoogleIdTokenParsingException){GoogleCredentialResult.Failed}
 }
}
