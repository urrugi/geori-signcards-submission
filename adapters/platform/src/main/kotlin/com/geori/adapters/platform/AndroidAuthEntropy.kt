package com.geori.adapters.platform
import android.util.Base64
import java.security.SecureRandom
import com.geori.application.AuthEntropyPort
class AndroidAuthEntropy:AuthEntropyPort {
 private val random=SecureRandom()
 override fun next():String=Base64.encodeToString(ByteArray(32).also(random::nextBytes),Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}
