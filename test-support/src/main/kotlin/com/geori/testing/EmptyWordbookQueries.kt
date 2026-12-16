package com.geori.testing
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.flow.flowOf

object EmptyWordbookQueries:WordbookQueries {
    override fun observe(language:AppLanguage,query:String,category:Category?,status:WordStatus)=flowOf(WordbookSnapshot(OwnerToken("guest"),0,language,emptyList()))
}
