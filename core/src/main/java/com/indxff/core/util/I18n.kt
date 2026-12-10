package com.indxff.core.util

/**
 * Core localized strings matching the 6 HTML languages (en, bn, hi, ta, te, mr).
 */
object I18n {
    private val translations: Map<String, Map<String, String>> = mapOf(
        "home" to mapOf(
            "en" to "Home",
            "bn" to "হোম",
            "hi" to "होम",
            "ta" to "முகப்பு",
            "te" to "హోమ్",
            "mr" to "मुख्यपृष्ठ",
        ),
        "play" to mapOf(
            "en" to "Play",
            "bn" to "খেলুন",
            "hi" to "खेलें",
            "ta" to "விளையாடு",
            "te" to "ఆడండి",
            "mr" to "खेळा",
        ),
        "my_matches" to mapOf(
            "en" to "My Matches",
            "bn" to "আমার ম্যাচসমূহ",
            "hi" to "मेरे मैच",
            "ta" to "என் போட்டிகள்",
            "te" to "నా మ్యాచ్‌లు",
            "mr" to "माझे सामने",
        ),
        "leaderboard" to mapOf(
            "en" to "Leaderboard",
            "bn" to "লিডারবোর্ড",
            "hi" to "लीडरबोर्ड",
            "ta" to "லீடர்போர்டு",
            "te" to "లీడర్‌బోర్డ్",
            "mr" to "लीडरबोर्ड",
        ),
        "wallet" to mapOf(
            "en" to "Virtual Wallet",
            "bn" to "ভার্চুয়াল ওয়ালেট",
            "hi" to "वर्चुअल वॉलेट",
            "ta" to "மெய்நிகர் வாலட்",
            "te" to "వర్చువల్ వాలెట్",
            "mr" to "व्हर्च्युअल वॉलेट",
        ),
        "gift_card" to mapOf(
            "en" to "Gift Card",
            "bn" to "গিফট কার্ড",
            "hi" to "गिफ्ट कार्ड",
            "ta" to "கிஃப்ட் கார்டு",
            "te" to "గిఫ్ట్ కార్డ్",
            "mr" to "गिफ्ट कार्ड",
        ),
        "daily_tasks" to mapOf(
            "en" to "Daily Tasks",
            "bn" to "দৈনিক টাস্ক",
            "hi" to "दैनिक टास्क",
            "ta" to "தினசரி பணிகள்",
            "te" to "రోజువారీ పనులు",
            "mr" to "दैनिक कार्ये",
        ),
        "chat" to mapOf(
            "en" to "Chat",
            "bn" to "চ্যাট",
            "hi" to "चैट",
            "ta" to "அரட்டை",
            "te" to "చాట్",
            "mr" to "चॅट",
        ),
        "profile" to mapOf(
            "en" to "Profile",
            "bn" to "প্রোফাইল",
            "hi" to "प्रोफ़ाइल",
            "ta" to "சுயவிவரம்",
            "te" to "ప్రొఫైల్",
            "mr" to "प्रोफाइल",
        ),
        "settings" to mapOf(
            "en" to "Settings",
            "bn" to "সেটিংস",
            "hi" to "सेटिंग्स",
            "ta" to "அமைப்புகள்",
            "te" to "సెట్టింగ్‌లు",
            "mr" to "सेटिंग्ज",
        ),
        "logout" to mapOf(
            "en" to "Logout",
            "bn" to "লগআউট",
            "hi" to "लॉगआउट",
            "ta" to "வெளியேறு",
            "te" to "లాగౌట్",
            "mr" to "लॉगआउट",
        ),
        "join_match" to mapOf(
            "en" to "Join Match",
            "bn" to "ম্যাচে যোগ দিন",
            "hi" to "मैच में शामिल हों",
            "ta" to "போட்டியில் சேரவும்",
            "te" to "మ్యాచ్‌లో చేరండి",
            "mr" to "सामन्यात सामील व्हा",
        ),
    )

    fun text(key: String, langCode: String, fallback: String = key): String {
        val row = translations[key] ?: return fallback
        return row[langCode] ?: row["en"] ?: fallback
    }
}
