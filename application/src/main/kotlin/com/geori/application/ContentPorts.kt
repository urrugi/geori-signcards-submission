package com.geori.application
import com.geori.domain.WordDefinition
interface ContentCatalogPort { fun words(): List<WordDefinition>
 fun lessons():List<com.geori.domain.LessonDefinition> = emptyList()
 fun concepts()=words().map { com.geori.domain.ConceptDefinition(it.id,it.korean,it.category) } }
