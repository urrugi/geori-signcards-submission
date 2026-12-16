package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.platform.AndroidSessionVault
import com.geori.application.AuthSession
import java.io.File
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
class SessionVaultTest {
 @Test fun encryptedRoundTripTamperAndClear()=runBlocking {
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val file=File(context.noBackupFilesDir,"auth-session.v1")
  val vault=AndroidSessionVault(context);vault.write(null)
  try {
   val original=AuthSession("a","fixture@example.com","secret-access-fixture","secret-refresh-fixture",Instant.parse("2027-01-01T00:00:00Z"))
   vault.write(original);val first=file.readBytes();assertFalse(String(first,Charsets.ISO_8859_1).contains("secret"));assertFalse(String(first,Charsets.ISO_8859_1).contains("fixture@example.com"))
   assertEquals(original.accessToken,AndroidSessionVault(context).read()!!.accessToken)
   vault.write(original);assertFalse(first.contentEquals(file.readBytes()))
   val tampered=file.readBytes();tampered[tampered.lastIndex]=(tampered.last().toInt() xor 1).toByte();file.writeBytes(tampered)
   assertNull(AndroidSessionVault(context).read());assertFalse(file.exists())
   vault.write(original);vault.write(null);assertNull(vault.read());assertFalse(file.exists())
  } finally {vault.write(null)}
 }
}
