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
 * Canonical 6-Subject -> 84-Topic Rajasthan GK Book Syllabus Index.
 * Keeps Practice/Quiz, Notes, and Flashcards 100% aligned in exact book order
 * while preserving every existing Room question/note/flashcard primary key (`id`).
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
    val orderNumber: Int,
    val titleHi: String,
    val titleEn: String,
    val chapterIds: Set<String>,
    val sectionHi: String? = null,
    val sectionEn: String? = null,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleHi · $titleEn"
    }

    fun localizedSection(lang: StudyLanguage): String? {
        if (sectionHi == null && sectionEn == null) return null
        return when (lang) {
            StudyLanguage.HINDI -> sectionHi ?: sectionEn
            StudyLanguage.ENGLISH -> sectionEn ?: sectionHi
            StudyLanguage.BILINGUAL -> listOfNotNull(sectionHi, sectionEn).joinToString(" · ")
        }
    }
}

data class GroupedTopicBucket<T>(
    val topicId: String,
    val orderNumber: Int,
    val titleHi: String,
    val titleEn: String,
    val items: List<T>,
    val sectionHi: String? = null,
    val sectionEn: String? = null,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleHi · $titleEn"
    }

    fun numberedLabel(lang: StudyLanguage): String =
        "${orderNumber.toString().padStart(2, '0')}. ${localizedTitle(lang)}"

    fun localizedSection(lang: StudyLanguage): String? {
        if (sectionHi == null && sectionEn == null) return null
        return when (lang) {
            StudyLanguage.HINDI -> sectionHi ?: sectionEn
            StudyLanguage.ENGLISH -> sectionEn ?: sectionHi
            StudyLanguage.BILINGUAL -> listOfNotNull(sectionHi, sectionEn).joinToString(" · ")
        }
    }
}

object StudyCurriculumCatalog {

    val pillars: List<StudySubjectPillar> = listOf(
        // 1. राजस्थान का भूगोल (13 topics)
        StudySubjectPillar(
            id = "bhugol",
            titleHi = "राजस्थान का भूगोल",
            titleEn = "Rajasthan Geography",
            subtitle = "संभाग-जिले, भौतिक स्वरूप, जलवायु, नदियाँ, झीलें, वन एवं अभयारण्य",
            icon = Icons.Rounded.Terrain,
            defaultTopics = listOf(
                StudyTopicDef("ch-bhugol-01", 1, "राजस्थान : नये संभाग-जिले", "New Divisions & Districts", setOf("ch-bhugol-01")),
                StudyTopicDef("ch-bhugol-02", 2, "क्षेत्रफल : स्थिति-विस्तार", "Area, Location & Extent", setOf("ch-bhugol-02")),
                StudyTopicDef("ch-bhugol-03", 3, "प्राकृतिक एवं भौतिक स्वरूप", "Physical & Physiographic Divisions", setOf("ch-bhugol-03", "ch-physiography")),
                StudyTopicDef("ch-bhugol-04", 4, "पर्वत-पठार एवं दर्रा", "Mountains, Plateaus & Passes", setOf("ch-bhugol-04")),
                StudyTopicDef("ch-bhugol-05", 5, "जलवायु", "Climate & Seasons", setOf("ch-bhugol-05")),
                StudyTopicDef("ch-bhugol-06", 6, "मृदा एवं मृदा संरक्षण", "Soils & Soil Conservation", setOf("ch-bhugol-06")),
                StudyTopicDef("ch-bhugol-07", 7, "अपवाह तंत्र : नदियाँ", "Drainage System & Rivers", setOf("ch-bhugol-07", "ch-rivers-lakes")),
                StudyTopicDef("ch-bhugol-08", 8, "झीलें", "Lakes of Rajasthan", setOf("ch-bhugol-08")),
                StudyTopicDef("ch-bhugol-09", 9, "बाँध", "Major Dams & Barrages", setOf("ch-bhugol-09")),
                StudyTopicDef("ch-bhugol-10", 10, "जल संरक्षण तकनीकें", "Water Conservation Techniques", setOf("ch-bhugol-10")),
                StudyTopicDef("ch-bhugol-11", 11, "सिंचाई परियोजनाएँ", "Irrigation Projects", setOf("ch-bhugol-11")),
                StudyTopicDef("ch-bhugol-12", 12, "वन और वनस्पति", "Forests & Natural Vegetation", setOf("ch-bhugol-12")),
                StudyTopicDef("ch-bhugol-13", 13, "वन्यजीव अभयारण्य (एवं कन्जर्वेशन रिजर्व)", "Wildlife Sanctuaries & Conservation Reserves", setOf("ch-bhugol-13")),
            ),
        ),
        // 2. राजस्थान की अर्थव्यवस्था (15 topics)
        StudySubjectPillar(
            id = "arthvyavastha",
            titleHi = "राजस्थान की अर्थव्यवस्था",
            titleEn = "Rajasthan Economy",
            subtitle = "कृषि, पशुधन, खनिज, उद्योग, ऊर्जा, परिवहन, योजनाएँ व बजट 2026-27",
            icon = Icons.Rounded.CurrencyRupee,
            defaultTopics = listOf(
                StudyTopicDef("ch-arthvyavastha-01", 1, "कृषि : खाद्यान्न और वाणिज्य फसलें", "Agriculture: Food & Commercial Crops", setOf("ch-arthvyavastha-01")),
                StudyTopicDef("ch-arthvyavastha-02", 2, "पशुधन : डेयरी, मत्स्य", "Livestock, Dairy & Fisheries", setOf("ch-arthvyavastha-02")),
                StudyTopicDef("ch-arthvyavastha-03", 3, "खान एवं खनिज", "Mines & Minerals", setOf("ch-arthvyavastha-03")),
                StudyTopicDef("ch-arthvyavastha-04", 4, "उद्योग", "Industries & Industrial Zones", setOf("ch-arthvyavastha-04", "ch-physiography")),
                StudyTopicDef("ch-arthvyavastha-05", 5, "आर्थिक संगठन", "Economic Institutions & Corporations", setOf("ch-arthvyavastha-05")),
                StudyTopicDef("ch-arthvyavastha-06", 6, "सहकारिता", "Cooperative Sector", setOf("ch-arthvyavastha-06")),
                StudyTopicDef("ch-arthvyavastha-07", 7, "जनसंख्या", "Population & Demography", setOf("ch-arthvyavastha-07")),
                StudyTopicDef("ch-arthvyavastha-08", 8, "शिक्षा/साक्षरता", "Education & Literacy", setOf("ch-arthvyavastha-08")),
                StudyTopicDef("ch-arthvyavastha-09", 9, "निर्धनता एवं बेरोजगारी", "Poverty & Unemployment", setOf("ch-arthvyavastha-09")),
                StudyTopicDef("ch-arthvyavastha-10", 10, "सूखा एवं अकाल - बंजर भूमि", "Drought, Famine & Wasteland Development", setOf("ch-arthvyavastha-10")),
                StudyTopicDef("ch-arthvyavastha-11", 11, "ऊर्जा संसाधन", "Energy Resources & Renewable Power", setOf("ch-arthvyavastha-11")),
                StudyTopicDef("ch-arthvyavastha-12", 12, "परिवहन : सड़क, वायु, रेल", "Transport: Road, Air & Rail", setOf("ch-arthvyavastha-12")),
                StudyTopicDef("ch-arthvyavastha-13", 13, "पर्यटन", "Tourism & Hospitality", setOf("ch-arthvyavastha-13")),
                StudyTopicDef("ch-arthvyavastha-14", 14, "जन कल्याणकारी योजनाएँ", "Public Welfare Schemes", setOf("ch-arthvyavastha-14", "ch-raj-schemes")),
                StudyTopicDef("ch-arthvyavastha-15", 15, "प्रमुख सरकारी नीतियाँ (बजट 2026-27 • आर्थिक समीक्षा 2025-26)", "Major Policies, Budget 2026-27 & Economic Review 2025-26", setOf("ch-arthvyavastha-15")),
            ),
        ),
        // 3. राजनीतिक एवं प्रशासनिक व्यवस्था (12 topics)
        StudySubjectPillar(
            id = "rajvyavastha",
            titleHi = "राजनीतिक एवं प्रशासनिक व्यवस्था",
            titleEn = "Rajasthan Polity & Administration",
            subtitle = "राज्यपाल, मुख्यमंत्री, विधानसभा, उच्च न्यायालय, RPSC व पंचायती राज",
            icon = Icons.Rounded.AccountBalance,
            defaultTopics = listOf(
                StudyTopicDef("ch-rajvyavastha-01", 1, "राज्यपाल", "Governor of Rajasthan", setOf("ch-rajvyavastha-01", "ch-state-polity")),
                StudyTopicDef("ch-rajvyavastha-02", 2, "मुख्यमंत्री एवं मंत्रिपरिषद", "Chief Minister & Council of Ministers", setOf("ch-rajvyavastha-02")),
                StudyTopicDef("ch-rajvyavastha-03", 3, "विधानसभा-विधान परिषद", "State Legislature (Vidhan Sabha)", setOf("ch-rajvyavastha-03")),
                StudyTopicDef("ch-rajvyavastha-04", 4, "उच्च न्यायालय", "Rajasthan High Court & Judiciary", setOf("ch-rajvyavastha-04")),
                StudyTopicDef("ch-rajvyavastha-05", 5, "सचिवालय एवं मुख्य सचिव", "State Secretariat & Chief Secretary", setOf("ch-rajvyavastha-05")),
                StudyTopicDef("ch-rajvyavastha-06", 6, "जिला स्तरीय प्रशासन", "District Administration & Collector", setOf("ch-rajvyavastha-06")),
                StudyTopicDef("ch-rajvyavastha-07", 7, "स्थानीय प्रशासन", "Panchayati Raj & Rural Local Bodies", setOf("ch-rajvyavastha-07", "ch-panchayati-raj")),
                StudyTopicDef("ch-rajvyavastha-08", 8, "नगरीय प्रशासन", "Urban Local Self-Government", setOf("ch-rajvyavastha-08")),
                StudyTopicDef("ch-rajvyavastha-09", 9, "राज्य मानवाधिकार आयोग", "State Human Rights Commission (SHRC)", setOf("ch-rajvyavastha-09")),
                StudyTopicDef("ch-rajvyavastha-10", 10, "राजस्थान लोक सेवा आयोग", "Rajasthan Public Service Commission (RPSC)", setOf("ch-rajvyavastha-10")),
                StudyTopicDef("ch-rajvyavastha-11", 11, "आयोग एवं अधिनियम (निर्वाचन, वित्त, सूचना, महिला आयोग व लोक सेवा गारन्टी अधिनियम)", "State Commissions & Governance Acts", setOf("ch-rajvyavastha-11")),
                StudyTopicDef("ch-rajvyavastha-12", 12, "लोकायुक्त", "Lokayukta of Rajasthan", setOf("ch-rajvyavastha-12")),
            ),
        ),
        // 4. राजस्थान का इतिहास (13 topics)
        StudySubjectPillar(
            id = "itihas",
            titleHi = "राजस्थान का इतिहास",
            titleEn = "Rajasthan History",
            subtitle = "सभ्यताएँ, राजवंश, 1857 की क्रान्ति, प्रजामण्डल, किसान आंदोलन व एकीकरण",
            icon = Icons.Rounded.HistoryEdu,
            defaultTopics = listOf(
                StudyTopicDef("ch-itihas-01", 1, "पुरातात्त्विक स्थल/सभ्यताएँ", "Archaeological Sites & Civilizations", setOf("ch-itihas-01")),
                StudyTopicDef("ch-itihas-02", 2, "पुरातात्त्विक स्रोत", "Archaeological & Epigraphic Sources", setOf("ch-itihas-02")),
                StudyTopicDef("ch-itihas-03", 3, "जनपद एवं प्राचीन नाम", "Janapadas & Ancient Regional Names", setOf("ch-itihas-03")),
                StudyTopicDef("ch-itihas-04", 4, "मध्यकालीन इतिहास (राजवंश — गुर्जर-प्रतिहार, चौहान, मेवाड़, कछवाहा, राठौड़ व अन्य)", "Medieval Dynasties (Pratihara, Chauhan, Mewar, Kachhwaha, Rathore)", setOf("ch-itihas-04", "ch-mewar-marwar")),
                StudyTopicDef("ch-itihas-05", 5, "मध्यकालीन प्रशासनिक-राजस्व व्यवस्था", "Medieval Administrative & Revenue System", setOf("ch-itihas-05")),
                StudyTopicDef("ch-itihas-06", 6, "राज्य में ब्रिटिश आधिपत्य", "British Supremacy & Treaties (1817-18)", setOf("ch-itihas-06")),
                StudyTopicDef("ch-itihas-07", 7, "1857 की क्रान्ति", "Revolt of 1857 in Rajasthan", setOf("ch-itihas-07", "ch-1857-prajamandal")),
                StudyTopicDef("ch-itihas-08", 8, "राजनीतिक चेतना", "Political Awakening & Press", setOf("ch-itihas-08")),
                StudyTopicDef("ch-itihas-09", 9, "स्वतंत्रता सेनानी", "Freedom Fighters of Rajasthan", setOf("ch-itihas-09")),
                StudyTopicDef("ch-itihas-10", 10, "प्रजामण्डल आन्दोलन", "Prajamandal Movements", setOf("ch-itihas-10")),
                StudyTopicDef("ch-itihas-11", 11, "किसान आन्दोलन", "Peasant Movements (Bijolia, Begun, Shekhawati)", setOf("ch-itihas-11")),
                StudyTopicDef("ch-itihas-12", 12, "जनजाति आन्दोलन", "Tribal Movements (Bhagat & Eki)", setOf("ch-itihas-12")),
                StudyTopicDef("ch-itihas-13", 13, "राजनीतिक एकीकरण", "Integration of Rajasthan (1948-1956)", setOf("ch-itihas-13")),
            ),
        ),
        // 5. राजस्थान की कला एवं संस्कृति (25 topics across 3 subsections)
        StudySubjectPillar(
            id = "kala-sanskriti",
            titleHi = "राजस्थान की कला एवं संस्कृति",
            titleEn = "Art, Culture & Literature",
            subtitle = "कला (स्थापत्य-चित्रकला), संस्कृति (लोक नृत्य-देवता-मेले) व भाषा-साहित्य",
            icon = Icons.Rounded.Palette,
            defaultTopics = listOf(
                // कला (1-9)
                StudyTopicDef("ch-kala-01", 1, "दुर्ग", "Forts of Rajasthan", setOf("ch-kala-01", "ch-forts-culture"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-02", 2, "मंदिर", "Temples", setOf("ch-kala-02"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-03", 3, "मस्जिद", "Mosques & Dargahs", setOf("ch-kala-03"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-04", 4, "महल", "Palaces", setOf("ch-kala-04"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-05", 5, "छतरियाँ", "Cenotaphs (Chhatris)", setOf("ch-kala-05"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-06", 6, "हवेलियाँ", "Havelis", setOf("ch-kala-06"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-07", 7, "बावड़ियाँ", "Stepwells (Baoris)", setOf("ch-kala-07"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-08", 8, "चित्रकला", "Schools of Painting", setOf("ch-kala-08"), "कला", "Art & Architecture"),
                StudyTopicDef("ch-kala-09", 9, "हस्तशिल्प", "Handicrafts & Traditional Crafts", setOf("ch-kala-09"), "कला", "Art & Architecture"),
                // संस्कृति (10-23)
                StudyTopicDef("ch-kala-10", 10, "लोक संगीत/लोक गीत", "Folk Music & Folk Songs", setOf("ch-kala-10"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-11", 11, "लोक वाद्य : संगीत जीवी जातियाँ", "Folk Instruments & Musician Communities", setOf("ch-kala-11"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-12", 12, "लोक नृत्य", "Folk Dances", setOf("ch-kala-12"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-13", 13, "लोक नाट्य", "Folk Drama & Theatre", setOf("ch-kala-13"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-14", 14, "लोक संत एवं सम्प्रदाय", "Folk Saints & Sects", setOf("ch-kala-14"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-15", 15, "लोक देवता", "Folk Deities (Lok Devta)", setOf("ch-kala-15"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-16", 16, "लोक देवियाँ", "Folk Goddesses (Lok Devi)", setOf("ch-kala-16"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-17", 17, "मेले-महोत्सव-पशुमेले", "Fairs, Festivals & Cattle Fairs", setOf("ch-kala-17"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-18", 18, "त्योहार", "Festivals & Calendar Observances", setOf("ch-kala-18"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-19", 19, "वेशभूषा (वस्त्र-परिधान)", "Traditional Attire & Costumes", setOf("ch-kala-19"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-20", 20, "आभूषण", "Traditional Ornaments & Jewellery", setOf("ch-kala-20"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-21", 21, "अनुसूचित जाति एवं जनजाति", "Scheduled Castes & Tribes of Rajasthan", setOf("ch-kala-21"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-22", 22, "सांस्कृतिक रीति-रिवाज एवं कुरीतियाँ", "Cultural Customs, Rituals & Social Reforms", setOf("ch-kala-22"), "संस्कृति", "Folk Culture & Traditions"),
                StudyTopicDef("ch-kala-23", 23, "लोक जीवन", "Folk Life, Proverbs & Vocabulary", setOf("ch-kala-23"), "संस्कृति", "Folk Culture & Traditions"),
                // भाषा, बोलियाँ एवं साहित्य (24-25)
                StudyTopicDef("ch-kala-24", 24, "राजस्थानी भाषा एवं बोलियाँ", "Rajasthani Language & Dialects", setOf("ch-kala-24"), "भाषा, बोलियाँ एवं साहित्य", "Language, Dialects & Literature"),
                StudyTopicDef("ch-kala-25", 25, "साहित्य का विकास", "Development of Rajasthani Literature", setOf("ch-kala-25"), "भाषा, बोलियाँ एवं साहित्य", "Language, Dialects & Literature"),
            ),
        ),
        // 6. राजस्थान का सामान्य ज्ञान (6 topics)
        StudySubjectPillar(
            id = "samanya-gyan",
            titleHi = "राजस्थान का सामान्य ज्ञान",
            titleEn = "Rajasthan General Knowledge",
            subtitle = "अनुसंधान केन्द्र, जिले-धरोहर, संग्रहालय, व्यक्तित्व, प्रतीक चिह्न व 2026 ट्रेंड",
            icon = Icons.Rounded.AutoAwesome,
            defaultTopics = listOf(
                StudyTopicDef("ch-gk-01", 1, "अनुसंधान केन्द्र", "Research Centres & Institutes", setOf("ch-gk-01")),
                StudyTopicDef("ch-gk-02", 2, "जिले (विश्व धरोहर, पर्यटक स्थल एवं प्रसिद्ध नगर)", "Districts, UNESCO Heritage & Famous Cities", setOf("ch-gk-02")),
                StudyTopicDef("ch-gk-03", 3, "संग्रहालय/संस्थान", "Museums & Cultural Institutions", setOf("ch-gk-03")),
                StudyTopicDef("ch-gk-04", 4, "व्यक्तित्व (प्रमुख खिलाड़ी व प्रमुख व्यक्तित्व)", "Prominent Personalities & Achievers", setOf("ch-gk-04")),
                StudyTopicDef("ch-gk-05", 5, "राजस्थान : प्रतीक चिह्न", "State Symbols of Rajasthan", setOf("ch-gk-05")),
                StudyTopicDef("ch-gk-06", 6, "Exam Trend-2026", "Exam Trend-2026 & High-Yield GK", setOf("ch-gk-06", "ch-raj-schemes", "ch-everyday-science", "ch-mental-ability")),
            ),
        ),
    )

    fun pillarIdForQuestion(q: QuestionModel): String = when {
        q.chapterId.startsWith("ch-bhugol-") -> "bhugol"
        q.chapterId.startsWith("ch-arthvyavastha-") -> "arthvyavastha"
        q.chapterId.startsWith("ch-rajvyavastha-") -> "rajvyavastha"
        q.chapterId.startsWith("ch-itihas-") -> "itihas"
        q.chapterId.startsWith("ch-kala-") -> "kala-sanskriti"
        q.chapterId.startsWith("ch-gk-") -> "samanya-gyan"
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
        n.chapterId.startsWith("ch-bhugol-") -> "bhugol"
        n.chapterId.startsWith("ch-arthvyavastha-") -> "arthvyavastha"
        n.chapterId.startsWith("ch-rajvyavastha-") -> "rajvyavastha"
        n.chapterId.startsWith("ch-itihas-") -> "itihas"
        n.chapterId.startsWith("ch-kala-") -> "kala-sanskriti"
        n.chapterId.startsWith("ch-gk-") -> "samanya-gyan"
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
        fc.chapterId.startsWith("ch-bhugol-") -> "bhugol"
        fc.chapterId.startsWith("ch-arthvyavastha-") -> "arthvyavastha"
        fc.chapterId.startsWith("ch-rajvyavastha-") -> "rajvyavastha"
        fc.chapterId.startsWith("ch-itihas-") -> "itihas"
        fc.chapterId.startsWith("ch-kala-") -> "kala-sanskriti"
        fc.chapterId.startsWith("ch-gk-") -> "samanya-gyan"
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

    fun topicDefForChapterId(chapterId: String): StudyTopicDef? =
        pillars.asSequence().flatMap { it.defaultTopics.asSequence() }.firstOrNull { chapterId in it.chapterIds }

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
                    orderNumber = def.orderNumber,
                    titleHi = def.titleHi,
                    titleEn = def.titleEn,
                    items = matched.map { it.value },
                    sectionHi = def.sectionHi,
                    sectionEn = def.sectionEn,
                )
            }
        }

        // Preserve zero dropped items: fold any unrecognized chapterId into the pillar's last/first topic bucket
        val remaining = items.withIndex().filter { it.index !in assigned }.map { it.value }
        if (remaining.isNotEmpty()) {
            val fallback = pillar.defaultTopics.last()
            val existingIdx = buckets.indexOfFirst { it.topicId == fallback.id }
            if (existingIdx >= 0) {
                val existing = buckets[existingIdx]
                buckets[existingIdx] = existing.copy(items = existing.items + remaining)
            } else {
                buckets += GroupedTopicBucket(
                    topicId = fallback.id,
                    orderNumber = fallback.orderNumber,
                    titleHi = fallback.titleHi,
                    titleEn = fallback.titleEn,
                    items = remaining,
                    sectionHi = fallback.sectionHi,
                    sectionEn = fallback.sectionEn,
                )
            }
        }
        return buckets.sortedBy { it.orderNumber }
    }
}
