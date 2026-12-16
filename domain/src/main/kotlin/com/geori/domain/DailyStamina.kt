package com.geori.domain
import java.time.LocalDate

/** Local assignment/demo budget, shared across accounts on this installation. */
data class DailyStamina(val date:LocalDate?=null,val remaining:Int=3) {
 init { require(remaining in 0..3);require(date!=null || remaining==3) }
}
object StaminaPolicy {
 const val CAPACITY=3
 fun available(state:DailyStamina,today:LocalDate):Int = if(state.date==today)state.remaining else CAPACITY
 fun spend(state:DailyStamina,today:LocalDate):DailyStamina? {
  val balance=available(state,today)
  return if(balance==0)null else DailyStamina(today,balance-1)
 }
}
