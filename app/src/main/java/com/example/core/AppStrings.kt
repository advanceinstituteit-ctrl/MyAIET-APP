package com.example.core

/**
 * Bilingual English / Hindi copy helper so toggling language in Settings updates UI labels immediately.
 */
object AppStrings {
    fun t(lang: String, en: String, hi: String): String = if (lang == "hi") hi else en

    fun navHome(lang: String) = t(lang, "Home", "होम")
    fun navCatalog(lang: String) = t(lang, "Courses", "कोर्स")
    fun navLearning(lang: String) = t(lang, "Learning", "अध्ययन")
    fun navAiTutor(lang: String) = t(lang, "AI Tutor", "एआई गुरु")
    fun navProfile(lang: String) = t(lang, "Profile", "प्रोफ़ाइल")
    fun navStudio(lang: String) = t(lang, "Studio", "स्टूडियो")
    fun navAdmin(lang: String) = t(lang, "Admin", "एडमिन")

    fun welcomeBack(lang: String) = t(lang, "Welcome back,", "वापस स्वागत है,")
    fun searchCourses(lang: String) = t(lang, "Search courses, Python, Linux, CCNA...", "कोर्स खोजें — Python, Linux, CCNA...")
    fun continueLearning(lang: String) = t(lang, "Continue Learning", "अध्ययन जारी रखें")
    fun courseCategories(lang: String) = t(lang, "Course Categories", "कोर्स श्रेणियाँ")
    fun featuredCourses(lang: String) = t(lang, "Featured Courses", "प्रमुख कोर्स")
    fun popularCourses(lang: String) = t(lang, "Popular Courses", "लोकप्रिय कोर्स")
    fun recentlyAdded(lang: String) = t(lang, "Recently Added", "नवीनतम कोर्स")
    fun recommendedForYou(lang: String) = t(lang, "Recommended For You", "आपके लिए अनुशंसित")
    fun announcements(lang: String) = t(lang, "Institute Announcements", "संस्थान घोषणाएँ")
    fun enrollNow(lang: String) = t(lang, "Enroll Now", "अभी नामांकन करें")
    fun studyMaterials(lang: String) = t(lang, "Study Materials", "अध्ययन सामग्री")
    fun onlineExams(lang: String) = t(lang, "Online Exams", "ऑनलाइन परीक्षा")
    fun assignments(lang: String) = t(lang, "Assignments", "असाइनमेंट")
    fun certificates(lang: String) = t(lang, "Certificates", "प्रमाणपत्र")
    fun notifications(lang: String) = t(lang, "Notifications", "सूचनाएँ")
    fun settings(lang: String) = t(lang, "Settings", "सेटिंग्स")
    fun signOut(lang: String) = t(lang, "Sign Out", "लॉग आउट")
}
