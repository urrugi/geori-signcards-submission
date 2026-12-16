package com.geori.app

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class StaminaEntitlementCacheTest {
    @Test fun tamperedOrLegacyCacheCannotGrantUnlimitedStamina() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("play_stamina", Context.MODE_PRIVATE)
        val saved = preferences.all
        try {
            preferences.edit().clear().putBoolean("owned", true).commit()
            assertFalse(StaminaEntitlementCache(context).read())
            val cache = StaminaEntitlementCache(context)
            cache.write(true)
            assertTrue(StaminaEntitlementCache(context).read())
            preferences.edit().putString("verified_entitlement", "A".repeat(40)).commit()
            assertFalse(StaminaEntitlementCache(context).read())
            preferences.edit().putBoolean("verified_entitlement", true).commit()
            assertFalse(StaminaEntitlementCache(context).read())
            cache.write(true)
            assertTrue(cache.read())
            cache.write(false)
            assertFalse(StaminaEntitlementCache(context).read())
        } finally {
            val edit = preferences.edit().clear()
            for ((key, value) in saved) {
                when (value) {
                    is String -> edit.putString(key, value)
                    is Boolean -> edit.putBoolean(key, value)
                }
            }
            edit.commit()
        }
    }
}
