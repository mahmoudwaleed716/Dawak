package com.example.config

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class EmergencyItem(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val number: String,
    val descEn: String,
    val descAr: String,
    val accentColor: Color,
    val iconVector: ImageVector
)

/**
 * Bundled static offline emergency hotlines so Emergency (طوارئ)
 * works instantaneously without internet connectivity.
 */
object EmergencyConfig {
    val EMERGENCY_NUMBERS: List<EmergencyItem> = listOf(
        EmergencyItem(
            id = "ambulance",
            titleEn = "Ambulance",
            titleAr = "الإسعاف",
            number = "123",
            descEn = "Immediate emergency medical response",
            descAr = "استجابة طبية طارئة وفورية",
            accentColor = Color(0xFFDC2626),
            iconVector = Icons.Filled.Emergency
        ),
        EmergencyItem(
            id = "moh",
            titleEn = "Ministry of Health hotline",
            titleAr = "الخط الساخن لوزارة الصحة",
            number = "105",
            descEn = "Health inquiries and official medical guidance",
            descAr = "الاستعلامات الصحية والتوجيه الطبي الرسمي",
            accentColor = Color(0xFF258BE8),
            iconVector = Icons.Filled.LocalHospital
        ),
        EmergencyItem(
            id = "fire",
            titleEn = "Fire and Civil Defense",
            titleAr = "المطافئ والحماية المدنية",
            number = "180",
            descEn = "Fire rescue and civil protection response",
            descAr = "إطفاء الحرائق وخدمات الحماية المدنية",
            accentColor = Color(0xFFEA580C),
            iconVector = Icons.Filled.LocalFireDepartment
        ),
        EmergencyItem(
            id = "critical_care",
            titleEn = "Critical and urgent care",
            titleAr = "خط الرعاية الحرجة والطوارئ",
            number = "16474",
            descEn = "16474 — For urgent critical care",
            descAr = "16474 — للحالات الحرجة والرعاية العاجلة",
            accentColor = Color(0xFF991B1B),
            iconVector = Icons.Filled.Favorite
        ),
        EmergencyItem(
            id = "child_helpline",
            titleEn = "Child helpline",
            titleAr = "نجدة الطفل",
            number = "16000",
            descEn = "Child protection and immediate family support",
            descAr = "حماية الطفل والدعم الفوري للأسرة",
            accentColor = Color(0xFF7C3AED),
            iconVector = Icons.Filled.ChildCare
        ),
        EmergencyItem(
            id = "police",
            titleEn = "Police",
            titleAr = "النجدة",
            number = "122",
            descEn = "Public security and emergency police dispatch",
            descAr = "الأمن العام وشرطة النجدة الفورية",
            accentColor = Color(0xFF1E40AF),
            iconVector = Icons.Filled.LocalPolice
        )
    )
}
