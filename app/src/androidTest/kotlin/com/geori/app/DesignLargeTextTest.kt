package com.geori.app

import com.geori.domain.AppLanguage
import org.junit.Test

/** Priority design acceptance at a narrow width and the Android 200% text setting. */
class DesignLargeTextTest:ScreenCaptureFixture(){
 @Test fun englishAt320dpAnd200Percent()=capture(AppLanguage.EN,320,2f)
 @Test fun japaneseAt320dpAnd200Percent()=capture(AppLanguage.JA,320,2f)
}
