package com.geori.application
import com.geori.domain.*
enum class CopyStatus { DRAFT, LINGUISTIC_REVIEWED, KOREAN_SEMANTICS_APPROVED, PUBLISHED }
data class LearningCopy(val conceptId: WordId,val language: AppLanguage,val meaning: String,val context: String,val exampleMeaning: String,val readingTip: String,val conceptVersion: Int=1,val revision: Int=1,val status: CopyStatus=CopyStatus.DRAFT)
interface LearningCopyPort { fun copy(wordId: WordId, language: AppLanguage): LearningCopy }
interface UiCopyPort { fun labels(language: AppLanguage): Map<String,String> }
