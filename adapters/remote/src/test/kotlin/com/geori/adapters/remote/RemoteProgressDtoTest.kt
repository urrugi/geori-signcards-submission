package com.geori.adapters.remote
import com.geori.domain.*
import org.junit.Assert.*
import org.junit.Test
class RemoteProgressDtoTest {
 private fun dto(owner:String="aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",word:String="0",stage:Int=1,rating:String="GOT",revision:Long=1,epoch:Long=0)=RemoteProgressDto(owner,word,stage,"2026-10-21T01:00:00Z","2026-10-22",rating,revision,epoch)
 @Test fun mapsWholeSnapshotWithoutLeakingWireModelsIntoCore(){val value=dto().toDomain();assertEquals(WordId("0"),value.wordId);assertEquals(Rating.GOT,value.rating);assertEquals(1,value.stage)}
 @Test fun rejectsMalformedIdentityAndVersions(){for(bad in listOf(dto(owner="guest"),dto(word="01"),dto(stage=5),dto(stage=0),dto(rating="again"),dto(revision=0),dto(epoch=-1)))assertThrows(IllegalArgumentException::class.java){bad.toDomain()}}
 @Test fun rejectsInvalidDates(){assertThrows(IllegalArgumentException::class.java){RemoteProgressDto("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa","0",1,"infinity","2026-02-30","GOT",1,0).toDomain()}}
}
