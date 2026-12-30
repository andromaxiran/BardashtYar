package com.example.data

object FieldConstants {
    val projectTypes = listOf(
        "شبکه‌گذاری",
        "انشعاب",
        "اصلاح شبکه",
        "جابه‌جایی شبکه"
    )

    val pipeTypes = listOf("پلی‌اتیلن", "فولادی")

    val pipeDiameters = listOf(
        "25 mm", "32 mm", "63 mm", "90 mm", "110 mm", "125 mm", "160 mm", "200 mm", "250 mm",
        "2 اینچ", "4 اینچ", "6 اینچ", "8 اینچ", "10 اینچ", "12 اینچ"
    )

    val riserDiameters = listOf("25 mm", "32 mm", "63 mm", "3/4 اینچ", "1 اینچ", "2 اینچ")

    val networkPressures = listOf("60 PSI", "250 PSI", "کم‌فشار (1/4 PSI)", "تغذیه (IGP)")

    val pipeMaterials = listOf("PE80", "PE100", "API 5L Gr.B", "ASTM A53", "ASTM A106")

    val pipeStandards = listOf("IGS-M-PL-014", "EN 1555", "ISO 4437", "API 5L", "DIN 2440")

    val pipelineExecutionStatuses = listOf(
        "حفاری شده",
        "لوله‌گذاری شده",
        "تست شده",
        "خاک‌ریزی اولیه",
        "تکمیل شده",
        "ناقص"
    )

    val weldTypes = listOf(
        "الکتروفیوژن",
        "بات‌فیوژن",
        "قوس الکتریکی (SMAW)",
        "آرگون (TIG)",
        "CO2"
    )

    val jointTypes = listOf(
        "سر به سر",
        "بوشنی",
        "سه‌راهی",
        "زانویی",
        "تبدیل",
        "هات‌تپ",
        "انشعاب‌گیر"
    )

    val weldingMethods = listOf("الکتروفیوژن", "بات‌فیوژن", "دستی SMAW", "نیمه‌اتوماتیک")

    val weldStatuses = listOf(
        "انجام‌شده",
        "در انتظار بازرسی",
        "تأییدشده",
        "مردود",
        "نیازمند اصلاح"
    )

    val testResults = listOf(
        "در انتظار تست",
        "قبول (RT/UT)",
        "قبول (چشمی و فشار)",
        "مردود",
        "نیازمند بازبینی"
    )

    val fittingTypes = listOf(
        "سه‌راهی",
        "زانویی",
        "تبدیل",
        "بوشن",
        "کپ",
        "شیر",
        "فلنج",
        "اتصال الکتروفیوژن",
        "اتصال بات‌فیوژن",
        "انشعاب‌گیر",
        "سایر اتصالات"
    )

    val riserStatuses = listOf(
        "اجرا نشده",
        "اجراشده",
        "نصب‌شده",
        "هات‌تپ‌شده",
        "تست‌شده",
        "گازدار",
        "آماده نصب کنتور",
        "نصب کنتور",
        "مسدود",
        "ناقص",
        "دارای مغایرت",
        "نیازمند اصلاح"
    )

    val incompleteRiserStatuses = setOf(
        "اجرا نشده", "مسدود", "ناقص", "دارای مغایرت", "نیازمند اصلاح"
    )

    val propertyTypes = listOf("مسکونی", "تجاری", "اداری", "صنعتی", "آموزشی / عمومی")

    val discrepancyCategories = listOf("خط لوله", "علمک", "جوش", "اتصال", "شیر", "مسیر اجرا")

    val discrepancySeverities = listOf("بحرانی", "متوسط", "جزئی")

    val discrepancyStatuses = listOf("باز", "در حال پیگیری", "برطرف شده")

    val sketchScales = listOf("1:100", "1:200", "1:250", "1:500", "1:1000")

    val gpsPointTypes = listOf(
        "ابتدای خط",
        "انتهای خط",
        "محل جوش",
        "محل اتصال",
        "محل شیر",
        "محل علمک",
        "نقطه شکست مسیر",
        "تقاطع"
    )
}
