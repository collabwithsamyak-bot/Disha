package com.disha.app.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Clean 6-pillar Rajasthan Exam Subject hierarchy matching Disha's live content packs
 * and bundled starter corpus, preventing raw flat dumps of thousands of items.
 */
data class StudySubjectPillar(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val subtitle: String,
    val icon: ImageVector,
    val defaultTopics: List<StudyTopicDef>,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleHi · $titleEn"
    }
}

data class StudyTopicDef(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val chapterIds: Set<String>,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleHi · $titleEn"
    }
}

data class GroupedTopicBucket<T>(
    val topicId: String,
    val titleHi: String,
    val titleEn: String,
    val items: List<T>,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleHi · $titleEn"
    }
}

object StudyCurriculumCatalog {

    val pillars: List<StudySubjectPillar> = listOf(
        StudySubjectPillar(
            id = "bhugol",
            titleHi = "भूगोल",
            titleEn = "Rajasthan Geography",
            subtitle = "Physiography, Aravalli, rivers, lakes, climate & minerals",
            icon = Icons.Rounded.Terrain,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "bhugol-physiography",
                    titleHi = "भौतिक प्रदेश, अरावली एवं खनिज",
                    titleEn = "Physiography, Aravalli & Minerals",
                    chapterIds = setOf("ch-physiography"),
                ),
                StudyTopicDef(
                    id = "bhugol-rivers-lakes",
                    titleHi = "नदियाँ, झीलें, जलवायु एवं सिंचाई",
                    titleEn = "Rivers, Lakes, Climate & Irrigation",
                    chapterIds = setOf("ch-rivers-lakes"),
                ),
            ),
        ),
        StudySubjectPillar(
            id = "itihas",
            titleHi = "इतिहास",
            titleEn = "Rajasthan History",
            subtitle = "Civilizations, Mewar-Marwar dynasties, 1857, Prajamandal & integration",
            icon = Icons.Rounded.HistoryEdu,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "itihas-dynasties",
                    titleHi = "सभ्यताएँ एवं प्रमुख राजवंश",
                    titleEn = "Civilizations & Rajput Dynasties",
                    chapterIds = setOf("ch-mewar-marwar"),
                ),
                StudyTopicDef(
                    id = "itihas-modern",
                    titleHi = "1857 की क्रांति, किसान आंदोलन एवं एकीकरण",
                    titleEn = "1857 Revolt, Movements & Integration",
                    chapterIds = setOf("ch-1857-prajamandal"),
                ),
            ),
        ),
        StudySubjectPillar(
            id = "kala-sanskriti",
            titleHi = "कला एवं संस्कृति",
            titleEn = "Art & Culture",
            subtitle = "UNESCO forts, painting schools, folk deities, dances & literature",
            icon = Icons.Rounded.Palette,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "kala-forts-culture",
                    titleHi = "दुर्ग, स्थापत्य, चित्रकला एवं लोक संस्कृति",
                    titleEn = "Forts, Paintings, Folk Culture & Literature",
                    chapterIds = setOf("ch-forts-culture"),
                ),
            ),
        ),
        StudySubjectPillar(
            id = "rajvyavastha",
            titleHi = "राजव्यवस्था",
            titleEn = "Rajasthan Polity",
            subtitle = "Governor, Chief Minister, High Court, RPSC & Panchayati Raj",
            icon = Icons.Rounded.AccountBalance,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "polity-state",
                    titleHi = "राज्यपाल, मुख्यमंत्री, उच्च न्यायालय एवं RPSC",
                    titleEn = "Governor, CM, High Court & RPSC",
                    chapterIds = setOf("ch-state-polity"),
                ),
                StudyTopicDef(
                    id = "polity-panchayati",
                    titleHi = "पंचायती राज एवं स्थानीय स्वशासन",
                    titleEn = "Panchayati Raj & Local Self-Government",
                    chapterIds = setOf("ch-panchayati-raj"),
                ),
            ),
        ),
        StudySubjectPillar(
            id = "arthvyavastha",
            titleHi = "अर्थव्यवस्था",
            titleEn = "Rajasthan Economy",
            subtitle = "Industries, RIICO, agriculture, energy & Economic Review",
            icon = Icons.Rounded.CurrencyRupee,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "economy-core",
                    titleHi = "उद्योग, कृषि, ऊर्जा एवं आर्थिक समीक्षा",
                    titleEn = "Industry, Agriculture, Energy & Budget",
                    chapterIds = setOf("ch-physiography", "ch-raj-schemes"),
                ),
            ),
        ),
        StudySubjectPillar(
            id = "samanya-gyan",
            titleHi = "सामान्य ज्ञान",
            titleEn = "General GK & Science",
            subtitle = "Heritage, flagship schemes, everyday science & reasoning",
            icon = Icons.Rounded.AutoAwesome,
            defaultTopics = listOf(
                StudyTopicDef(
                    id = "gk-schemes",
                    titleHi = "समसामयिकी, विरासत एवं जनकल्याणकारी योजनाएँ",
                    titleEn = "Current GK, Heritage & Welfare Schemes",
                    chapterIds = setOf("ch-raj-schemes"),
                ),
                StudyTopicDef(
                    id = "gk-science-reasoning",
                    titleHi = "सामान्य विज्ञान एवं मानसिक योग्यता",
                    titleEn = "Everyday Science & Reasoning",
                    chapterIds = setOf("ch-everyday-science", "ch-mental-ability"),
                ),
            ),
        ),
    )

    fun pillarIdForQuestion(q: QuestionModel): String = when {
        q.packId == "raj-bhugol-v1" -> "bhugol"
        q.packId == "raj-arthvyavastha-v1" -> "arthvyavastha"
        q.packId == "raj-rajvyavastha-v1" -> "rajvyavastha"
        q.packId == "raj-itihas-v1" -> "itihas"
        q.packId == "raj-kala-sanskriti-v1" -> "kala-sanskriti"
        q.packId == "raj-samanya-gyan-v1" -> "samanya-gyan"
        q.topic.contains("अर्थव्यवस्था") || q.topic.contains("Economy", ignoreCase = true) -> "arthvyavastha"
        q.subjectId == "raj-geography" -> "bhugol"
        q.subjectId == "raj-history" && q.chapterId == "ch-forts-culture" -> "kala-sanskriti"
        q.subjectId == "raj-history" -> "itihas"
        q.subjectId == "polity" -> "rajvyavastha"
        else -> "samanya-gyan"
    }

    fun pillarIdForNote(n: StudyNoteModel): String = when {
        n.id.startsWith("note-bhugol-") -> "bhugol"
        n.id.startsWith("note-arthvyavastha-") -> "arthvyavastha"
        n.id.startsWith("note-rajvyavastha-") -> "rajvyavastha"
        n.id.startsWith("note-itihas-") -> "itihas"
        n.id.startsWith("note-kala_sanskriti-") -> "kala-sanskriti"
        n.id.startsWith("note-samanya_gyan-") -> "samanya-gyan"
        n.topic.contains("अर्थव्यवस्था") || n.topic.contains("Economy", ignoreCase = true) -> "arthvyavastha"
        n.subjectId == "raj-geography" -> "bhugol"
        n.subjectId == "raj-history" && n.chapterId == "ch-forts-culture" -> "kala-sanskriti"
        n.subjectId == "raj-history" -> "itihas"
        n.subjectId == "polity" -> "rajvyavastha"
        else -> "samanya-gyan"
    }

    fun pillarIdForFlashcard(fc: FlashcardModel): String = when {
        fc.id.startsWith("fc-bhugol-") -> "bhugol"
        fc.id.startsWith("fc-arthvyavastha-") -> "arthvyavastha"
        fc.id.startsWith("fc-rajvyavastha-") -> "rajvyavastha"
        fc.id.startsWith("fc-itihas-") -> "itihas"
        fc.id.startsWith("fc-kala_sanskriti-") -> "kala-sanskriti"
        fc.id.startsWith("fc-samanya_gyan-") -> "samanya-gyan"
        fc.subjectId == "raj-geography" -> "bhugol"
        fc.subjectId == "raj-history" && fc.chapterId == "ch-forts-culture" -> "kala-sanskriti"
        fc.subjectId == "raj-history" -> "itihas"
        fc.subjectId == "polity" -> "rajvyavastha"
        else -> "samanya-gyan"
    }

    fun <T> groupIntoTopics(
        pillar: StudySubjectPillar,
        items: List<T>,
        chapterIdOf: (T) -> String,
    ): List<GroupedTopicBucket<T>> {
        if (items.isEmpty()) return emptyList()
        val buckets = mutableListOf<GroupedTopicBucket<T>>()
        val assigned = mutableSetOf<Int>()

        pillar.defaultTopics.forEach { def ->
            val matched = items.withIndex().filter { (idx, item) ->
                idx !in assigned && chapterIdOf(item) in def.chapterIds
            }
            if (matched.isNotEmpty()) {
                matched.forEach { assigned += it.index }
                buckets += GroupedTopicBucket(
                    topicId = def.id,
                    titleHi = def.titleHi,
                    titleEn = def.titleEn,
                    items = matched.map { it.value },
                )
            }
        }

        val remaining = items.withIndex().filter { it.index !in assigned }.map { it.value }
        if (remaining.isNotEmpty()) {
            val first = pillar.defaultTopics.first()
            if (buckets.isNotEmpty() && buckets.first().topicId == first.id) {
                val merged = buckets.first().copy(items = buckets.first().items + remaining)
                buckets[0] = merged
            } else {
                buckets += GroupedTopicBucket(
                    topicId = "${pillar.id}-misc",
                    titleHi = pillar.titleHi,
                    titleEn = pillar.titleEn,
                    items = remaining,
                )
            }
        }
        return buckets
    }
}
