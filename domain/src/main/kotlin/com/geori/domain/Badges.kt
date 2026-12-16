package com.geori.domain

data class BadgeProgress(val id:String,val learned:Int,val target:Int,val topic:LessonTopic?=null) {
 val earned:Boolean get()=target>0 && learned>=target
 val titleKey:String get()="badge.$id"
}
object BadgePolicy {
 fun evaluate(words:List<WordDefinition>,lessons:List<LessonDefinition>,studied:Set<WordId>):List<BadgeProgress> {
  val active=words.filter{it.active}.map{it.id}.toSet();val learned=studied.intersect(active)
  val milestones=listOf(1,10,50,100).map{BadgeProgress("words-$it",learned.size,it)}+BadgeProgress("words-all",learned.size,active.size)
  return milestones+LessonTopic.entries.map{topic->
   val members=lessons.filter{it.topic==topic}.flatMap{it.wordIds}.toSet().intersect(active)
   BadgeProgress("topic-${topic.name.lowercase()}",learned.intersect(members).size,members.size,topic)
  }
 }
}
