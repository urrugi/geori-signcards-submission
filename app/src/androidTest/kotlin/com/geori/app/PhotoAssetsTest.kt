package com.geori.app
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
class PhotoAssetsTest {
 @Test fun all300ImagesAndThumbnailsDecodeOnAndroid() {
  val assets=InstrumentationRegistry.getInstrumentation().targetContext.assets
  for(folder in listOf("content/images","content/thumbs")) {
   val files=assets.list(folder)!!.toList();assertEquals(300,files.size)
   for(file in files) assets.open("$folder/$file").use { input ->
    val bitmap=BitmapFactory.decodeStream(input);assertNotNull(file,bitmap);assertTrue(bitmap.width>0);assertTrue(bitmap.height>0);bitmap.recycle()
   }
  }
 }
}