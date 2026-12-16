package com.geori.domain
/** Stable IDs and word membership; presentation labels live in localized UI copy. */
enum class LessonTopic { FOOD, TRANSPORT, SHOPPING, STAY, TOURISM, SAFETY }
data class LessonDefinition(val id:String,val topic:LessonTopic,val wordIds:List<WordId>,val order:Int) {
 init { require(id.matches(Regex("[a-z][a-z0-9-]{1,63}")));require(wordIds.size in 8..10 && wordIds.distinct().size==wordIds.size);require(order>=0) }
 val titleKey:String get()="lesson.$id"
}
