package com.example.model

import androidx.compose.ui.graphics.Color

enum class SubjectAnimationStyle {
    MATH,
    PHYSICS,
    CHEMISTRY,
    BIOLOGY,
    HUMANITIES,
}

data class SscBookMeta(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val subtitle: String,
    val accentColor: Color,
    val containerColor: Color,
    val animStyle: SubjectAnimationStyle,
    val hasDiagrams: Boolean = false,
    val hasWrittenSuggestions: Boolean = false,
)

data class QuestionTable(
    val headers: List<String>,
    val rows: List<List<String>>,
)

data class McqItem(
    val id: String,
    val chapterName: String,
    val importance: Int,
    val boards: List<String>,
    val stemPrefix: String?,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val diagramId: String?,
    val table: QuestionTable?,
)

data class SqItem(
    val id: String,
    val chapterName: String,
    val importance: Int,
    val boards: List<String>,
    val question: String,
    val answer: String,
    val diagramId: String?,
    val table: QuestionTable?,
)

data class CqSubQuestion(
    val label: String,
    val question: String,
    val answer: String,
)

data class CqItem(
    val id: String,
    val chapterName: String,
    val importance: Int,
    val boards: List<String>,
    val stem: String,
    val subQuestions: List<CqSubQuestion>,
    val diagramId: String?,
    val table: QuestionTable?,
)

data class WrittenSuggestionItem(
    val id: String,
    val chapterName: String,
    val title: String,
    val importance: Int,
    val boards: List<String>,
    val content: String,
)

data class BookContent(
    val bookId: String,
    val mcqs: List<McqItem>,
    val sqs: List<SqItem>,
    val cqs: List<CqItem>,
    val writtenSuggestions: List<WrittenSuggestionItem>,
    val diagrams: Map<String, String>,
)

object SscCatalog {
    // Dark-mode emerald/green-harmonized subject accents & deep tinted containers
    val allBooks: List<SscBookMeta> = listOf(
        SscBookMeta(
            id = "general_math",
            titleBn = "সাধারণ গণিত",
            titleEn = "General Math",
            subtitle = "Exam & Suggestions · 722 MCQ · 352 CQ",
            accentColor = Color(0xFF2DD4BF),
            containerColor = Color(0xFF132D2E),
            animStyle = SubjectAnimationStyle.MATH,
            hasDiagrams = true,
        ),
        SscBookMeta(
            id = "higher_math",
            titleBn = "উচ্চতর গণিত",
            titleEn = "Higher Math",
            subtitle = "Exam & Suggestions · 587 MCQ · 216 CQ",
            accentColor = Color(0xFF34D399),
            containerColor = Color(0xFF132C24),
            animStyle = SubjectAnimationStyle.MATH,
            hasDiagrams = true,
        ),
        SscBookMeta(
            id = "physics",
            titleBn = "পদার্থবিজ্ঞান",
            titleEn = "Physics",
            subtitle = "Exam & Suggestions · 316 MCQ · 110 CQ",
            accentColor = Color(0xFF38BDF8),
            containerColor = Color(0xFF122838),
            animStyle = SubjectAnimationStyle.PHYSICS,
            hasDiagrams = true,
        ),
        SscBookMeta(
            id = "chemistry",
            titleBn = "রসায়ন",
            titleEn = "Chemistry",
            subtitle = "Exam & Suggestions · 500 MCQ · 148 CQ",
            accentColor = Color(0xFFFB923C),
            containerColor = Color(0xFF312116),
            animStyle = SubjectAnimationStyle.CHEMISTRY,
            hasDiagrams = true,
        ),
        SscBookMeta(
            id = "biology",
            titleBn = "জীববিজ্ঞান",
            titleEn = "Biology",
            subtitle = "Exam & Suggestions · 653 MCQ · 159 CQ",
            accentColor = Color(0xFF4ADE80),
            containerColor = Color(0xFF142E1F),
            animStyle = SubjectAnimationStyle.BIOLOGY,
            hasDiagrams = true,
        ),
        SscBookMeta(
            id = "english",
            titleBn = "ইংরেজি",
            titleEn = "English 1st & 2nd",
            subtitle = "Grammar & NCTB Vocab · 1078 MCQ · 137 Drills",
            accentColor = Color(0xFF2DD4BF),
            containerColor = Color(0xFF122C2A),
            animStyle = SubjectAnimationStyle.HUMANITIES,
            hasWrittenSuggestions = true,
        ),
        SscBookMeta(
            id = "bangla_1st",
            titleBn = "বাংলা ১ম পত্র",
            titleEn = "Bangla 1st Paper",
            subtitle = "Exam & Suggestions · 745 MCQ · 90 CQ",
            accentColor = Color(0xFFF87171),
            containerColor = Color(0xFF311B1E),
            animStyle = SubjectAnimationStyle.HUMANITIES,
        ),
        SscBookMeta(
            id = "bangla_2nd",
            titleBn = "বাংলা ২য় পত্র",
            titleEn = "Bangla 2nd Paper",
            subtitle = "Exam & Suggestions · 660 MCQ · 92 Written",
            accentColor = Color(0xFFFB7185),
            containerColor = Color(0xFF321A24),
            animStyle = SubjectAnimationStyle.HUMANITIES,
            hasWrittenSuggestions = true,
        ),
        SscBookMeta(
            id = "ict",
            titleBn = "তথ্য ও যোগাযোগ প্রযুক্তি",
            titleEn = "ICT",
            subtitle = "Exam & Suggestions · 288 Board MCQ",
            accentColor = Color(0xFF60A5FA),
            containerColor = Color(0xFF15243A),
            animStyle = SubjectAnimationStyle.PHYSICS,
        ),
        SscBookMeta(
            id = "general_science",
            titleBn = "সাধারণ বিজ্ঞান",
            titleEn = "General Science",
            subtitle = "Exam & Suggestions · 457 MCQ · 119 CQ",
            accentColor = Color(0xFF10B981),
            containerColor = Color(0xFF112C23),
            animStyle = SubjectAnimationStyle.BIOLOGY,
        ),
        SscBookMeta(
            id = "bgs",
            titleBn = "বাংলাদেশ ও বিশ্বপরিচয়",
            titleEn = "BGS",
            subtitle = "Exam & Suggestions · 524 MCQ · 98 CQ",
            accentColor = Color(0xFFFBBF24),
            containerColor = Color(0xFF2F2614),
            animStyle = SubjectAnimationStyle.HUMANITIES,
            hasDiagrams = true,
        ),
    )

    fun findById(id: String): SscBookMeta =
        allBooks.firstOrNull { it.id == id } ?: allBooks.first()

    fun computeGpaLabel(percentage: Int): String = when {
        percentage >= 80 -> "A+"
        percentage >= 70 -> "A"
        percentage >= 60 -> "A-"
        percentage >= 50 -> "B"
        percentage >= 40 -> "C"
        percentage >= 33 -> "D"
        else -> "F"
    }
}
