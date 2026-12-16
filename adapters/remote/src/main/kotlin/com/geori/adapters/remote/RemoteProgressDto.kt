package com.geori.adapters.remote

import com.geori.domain.Rating
import com.geori.domain.WordId
import com.geori.domain.WordProgress
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

/** Untrusted server snapshot. Wire versions stay in the adapter, outside learning policy. */
class RemoteProgressDto(
 val ownerId:String,val wordId:String,val stage:Int,val lastStudiedAt:String,
 val dueDate:String,val rating:String,val serverRevision:Long,val progressEpoch:Long
) {
 fun toDomain():WordProgress {
  require(UUID.fromString(ownerId).toString()==ownerId.lowercase(Locale.ROOT)) { "Invalid owner UUID" }
  require(serverRevision>0 && progressEpoch>=0) { "Invalid server counters" }
  val id=WordId(wordId)
  val parsedRating=Rating.valueOf(rating)
  try {
   return WordProgress(id,stage,Instant.parse(lastStudiedAt),LocalDate.parse(dueDate),parsedRating)
  } catch(error:DateTimeException) {
   throw IllegalArgumentException("Invalid server date",error)
  }
 }
}
