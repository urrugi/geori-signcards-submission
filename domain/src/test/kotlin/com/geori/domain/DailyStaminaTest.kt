package com.geori.domain
import java.time.LocalDate
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class DailyStaminaTest {
 @Test fun `daily balance is bounded and resets only on a different local date`() {
  val today=LocalDate.of(2026,10,26);var s=DailyStamina()
  assertEquals(3,StaminaPolicy.available(s,today));assertEquals(DailyStamina(),s.copy())
  for(left in 2 downTo 0){s=StaminaPolicy.spend(s,today)!!;assertEquals(left,s.remaining);assertEquals(today,s.date)}
  assertNull(StaminaPolicy.spend(s,today));assertEquals(3,StaminaPolicy.available(s,today.plusDays(1)))
  assertEquals(DailyStamina(today.plusDays(1),2),StaminaPolicy.spend(s,today.plusDays(1)))
  assertEquals(s,s.copy());assertNotEquals(s,DailyStamina(today,1));assertTrue(s.toString().contains("remaining=0"));assertEquals(s.hashCode(),s.copy().hashCode())
  for(n in listOf(-1,4))assertThrows(IllegalArgumentException::class.java){DailyStamina(today,n)}
  assertThrows(IllegalArgumentException::class.java){DailyStamina(remaining=2)}
 }
}
