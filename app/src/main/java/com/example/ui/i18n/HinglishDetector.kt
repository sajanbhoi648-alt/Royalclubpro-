package com.example.ui.i18n

/**
 * Tells Hinglish (Hindi written in Latin letters) apart from English.
 * The check is strict on purpose: an English notice must never go through the
 * Hindi path, else the engine only spells it in the target script.
 */
object HinglishDetector {
    // Hindi words that are not normal English words.
    private val hinglishWords = setOf(
        "hai", "hain", "nahi", "nahin", "aap", "aapka", "aapke", "aapko", "aapki",
        "kabhi", "bhi", "jald", "raha", "rahi", "rahe", "rahega", "rahegi", "rahenge",
        "karein", "karo", "karna", "karni", "kare", "apna", "apne", "apni", "aaj",
        "naya", "nayi", "naye", "paisa", "paise", "lagane", "lagao", "hoga", "hogi",
        "gaya", "gayi", "diya", "liya", "sakte", "sakta", "sakti", "wala", "wali",
        "kripya", "dhyan", "suchna", "jankari", "kholo", "milega", "milegi", "dena",
        "lena", "jama", "nikasi", "khata", "khate", "samay", "waqt", "abhi", "turant",
        "zaroor", "jaroor", "hua", "hui", "hue", "tha", "thi", "chalu", "bandh",
        "bhejo", "dekho", "rakhein", "rakho", "lijiye", "dijiye", "surakshit", "bharosa",
        "khabar", "batao", "bataen", "suno", "samjho", "chahiye", "padhein", "likhein"
    )

    // Common English function words. Their presence means the line is English.
    private val englishWords = setOf(
        "the", "is", "are", "you", "your", "please", "will", "for", "and", "this",
        "that", "not", "with", "from", "have", "has", "was", "were", "can", "our",
        "to", "of", "in", "on", "at", "by", "we", "they", "it", "be", "as", "or"
    )

    private val wordRegex = Regex("[A-Za-z]+")

    fun looksLikeHinglish(text: String): Boolean {
        val words = wordRegex.findAll(text.lowercase()).map { it.value }.toList()
        if (words.isEmpty()) return false
        val hinglish = words.filter { it in hinglishWords }.toSet()
        if (hinglish.size >= 3) return true
        if (hinglish.size >= 2) return words.none { it in englishWords }
        if (hinglish.size == 1) {
            // One Hindi word is enough only for a short line with no English function word.
            return words.size <= 8 && words.none { it in englishWords }
        }
        return false
    }
}
