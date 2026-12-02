package com.multimediadev.shared

/**
 * Dictionnaire trilingue embarqué (Français, Anglais, Arabe) sans dépendance réseau.
 */
object AppStrings {
    fun appTitle(): String = "Multimedia development"

    fun connectLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Connecter"
        AppLanguage.EN -> "Connect"
        AppLanguage.AR -> "اتصال"
    }

    fun safeTestModeLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Mode Test Sécurisé (Simulation)"
        AppLanguage.EN -> "Safe Test Mode (Dry Run)"
        AppLanguage.AR -> "وضع الاختبار الآمن"
    }

    fun openSettingsLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Ouvrir les paramètres"
        AppLanguage.EN -> "Open Settings"
        AppLanguage.AR -> "فتح الإعدادات"
    }

    fun openClimateLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Ouvrir l’écran climatisation"
        AppLanguage.EN -> "Open Climate Screen"
        AppLanguage.AR -> "فتح شاشة التكييف"
    }

    fun inspectScreenLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Lire l’écran courant"
        AppLanguage.EN -> "Read Current Screen"
        AppLanguage.AR -> "قراءة عناصر الشاشة"
    }

    fun openInMapsLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FR -> "Ouvrir dans Google Maps"
        AppLanguage.EN -> "Open in Google Maps"
        AppLanguage.AR -> "فتح في خرائط Google Maps"
    }
}
