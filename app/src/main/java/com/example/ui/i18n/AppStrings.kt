package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("EN", "English"),
    HINDI("HI", "हिन्दी")
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

data class LocalizedCopy(
    val pgName: String,
    val tagline: String,
    val studentLogin: String,
    val adminLogin: String,
    val newStudentRegister: String,
    val studentPortal: String,
    val adminPanel: String,
    val tabHome: String,
    val tabFees: String,
    val tabComplaints: String,
    val tabNotices: String,
    val tabProfile: String,
    val todaysMenu: String,
    val breakfast: String,
    val lunch: String,
    val snacks: String,
    val dinner: String,
    val payOnlineUpi: String,
    val downloadReceipt: String,
    val submitComplaint: String,
    val requestLeave: String,
    val pgRulesContact: String,
    val adminDashboard: String,
    val adminStudents: String,
    val adminFees: String,
    val adminComplaints: String,
    val adminMore: String,
    val sendReminder: String,
    val exportPdf: String,
    val exportExcel: String
)

object AppCopy {
    private val en = LocalizedCopy(
        pgName = "Divyanshi Girls PG",
        tagline = "Your Home Away From Home",
        studentLogin = "Student Login",
        adminLogin = "Admin Login",
        newStudentRegister = "New Student? Register Here",
        studentPortal = "Student Portal",
        adminPanel = "Admin Panel",
        tabHome = "Home",
        tabFees = "Fees",
        tabComplaints = "Complaints",
        tabNotices = "Alerts",
        tabProfile = "Profile",
        todaysMenu = "Today's Food Menu",
        breakfast = "Breakfast",
        lunch = "Lunch",
        snacks = "Evening Snacks",
        dinner = "Dinner",
        payOnlineUpi = "Pay via UPI / Online",
        downloadReceipt = "Receipt PDF",
        submitComplaint = "New Complaint",
        requestLeave = "Leave / Outing Request",
        pgRulesContact = "PG Rules & Warden Contact",
        adminDashboard = "Dashboard",
        adminStudents = "Students",
        adminFees = "Fees",
        adminComplaints = "Complaints",
        adminMore = "PG Hub",
        sendReminder = "Send Reminder",
        exportPdf = "Export PDF",
        exportExcel = "Export Excel"
    )

    private val hi = LocalizedCopy(
        pgName = "दिव्यांशी गर्ल्स पीजी",
        tagline = "घर से दूर आपका अपना घर",
        studentLogin = "स्टूडेंट लॉगिन",
        adminLogin = "एडमिन लॉगिन",
        newStudentRegister = "नई छात्रा? यहाँ रजिस्टर करें",
        studentPortal = "स्टूडेंट पोर्टल",
        adminPanel = "एडमिन पैनल",
        tabHome = "होम",
        tabFees = "फीस",
        tabComplaints = "शिकायत",
        tabNotices = "सूचना",
        tabProfile = "प्रोफ़ाइल",
        todaysMenu = "आज का खाना मेनू",
        breakfast = "नाश्ता",
        lunch = "दोपहर का खाना",
        snacks = "शाम का नाश्ता",
        dinner = "रात का खाना",
        payOnlineUpi = "ऑनलाइन / UPI भुगतान",
        downloadReceipt = "रसीद PDF",
        submitComplaint = "नई शिकायत दर्ज करें",
        requestLeave = "छुट्टी / आउटिंग अनुरोध",
        pgRulesContact = "पीजी नियम व संपर्क",
        adminDashboard = "डैशबोर्ड",
        adminStudents = "छात्राएं",
        adminFees = "फीस",
        adminComplaints = "शिकायतें",
        adminMore = "पीजी हब",
        sendReminder = "रिमाइंडर भेजें",
        exportPdf = "PDF रिपोर्ट",
        exportExcel = "Excel रिपोर्ट"
    )

    fun get(language: AppLanguage): LocalizedCopy =
        if (language == AppLanguage.HINDI) hi else en
}
