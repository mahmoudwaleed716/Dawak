package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class FirstAidTopic(
    val id: Int,
    val title: String,
    val emoji: String?,
    val fallbackIcon: ImageVector?,
    val accent: Color,
    val bullets: List<String>
)

val FIRST_AID_TOPICS: List<FirstAidTopic> = listOf(
    FirstAidTopic(
        id = 1,
        title = "السخونية",
        emoji = "🌡️",
        fallbackIcon = null,
        accent = Color(0xFFFB923C),
        bullets = listOf(
            "سوائل كتير وراحة وهدوم خفيفة.",
            "كمادات مية فاترة (مش ساقعة ولا تلج).",
            "روح للدكتور لو فوق 39.5 أو أكتر من 3 أيام أو معاها تشنج أو خمول شديد."
        )
    ),
    FirstAidTopic(
        id = 2,
        title = "البرد والفيروسات",
        emoji = "🤧",
        fallbackIcon = null,
        accent = Color(0xFF38BDF8),
        bullets = listOf(
            "راحة وسوائل دافية كتير (مية، ينسون، شوربة).",
            "عسل مع ليمون دافي للكحة (مش للأطفال تحت سنة).",
            "غرغرة مية دافية وملح للزور.",
            "بخار أو غسيل الأنف بمحلول ملحي للانسداد.",
            "ما تاخدش مضاد حيوي من نفسك، البرد فيروس.",
            "روح للدكتور لو الحرارة فوق 3 أيام أو صعوبة تنفس أو ألم صدر."
        )
    ),
    FirstAidTopic(
        id = 3,
        title = "الجروح والخدوش",
        emoji = "🩹",
        fallbackIcon = null,
        accent = Color(0xFF2DD4BF),
        bullets = listOf(
            "اغسل إيديك الأول.",
            "اغسل الجرح بمية جارية وصابون خفيف.",
            "لو بينزف اضغط عليه بشاش نضيف 10 دقايق.",
            "حط مطهر خفيف وغطيه بلاصق أو شاش وغيره كل يوم.",
            "روح للدكتور لو الجرح عميق أو النزيف مبيقفش أو ظهر صديد أو احمرار بيزيد."
        )
    ),
    FirstAidTopic(
        id = 4,
        title = "الحروق البسيطة",
        emoji = "🔥",
        fallbackIcon = null,
        accent = Color(0xFFF97316),
        bullets = listOf(
            "حط مكان الحرق تحت مية جارية عادية 10 إلى 20 دقيقة.",
            "شيل الخواتم والساعة قبل ما ينتفخ.",
            "غطيه بشاش نضيف خفيف.",
            "ما تحطش تلج ولا معجون أسنان ولا زبدة، وما تفقعش الفقاعات.",
            "روح للدكتور لو الحرق كبير أو في الوش أو اليد أو الفقاعات كتير."
        )
    ),
    FirstAidTopic(
        id = 5,
        title = "ارتفاع ضغط الدم",
        emoji = "🩸",
        fallbackIcon = null,
        accent = Color(0xFFFB7185),
        bullets = listOf(
            "اقعد واهدى وخد نفس عميق وبطيء 5 دقايق.",
            "قيس الضغط تاني بعد 15 دقيقة.",
            "قلل الملح والمنبهات (شاي، قهوة).",
            "ما توقفش دوا الضغط من نفسك.",
            "روح الطوارئ فوراً لو الضغط عالي جداً ومعاه صداع شديد أو ألم صدر أو تشوش رؤية أو ضعف في طرف."
        )
    ),
    FirstAidTopic(
        id = 6,
        title = "الكدمات والتعوير",
        emoji = "🟣",
        fallbackIcon = null,
        accent = Color(0xFFA78BFA),
        bullets = listOf(
            "راحة للمكان ورفعه لو ينفع.",
            "كمادات تلج ملفوفة في فوطة 15 دقيقة كل ساعتين في أول يوم.",
            "بعد يومين كمادات دافية.",
            "روح للدكتور لو في ورم كبير أو مش قادر تحرك المكان."
        )
    ),
    FirstAidTopic(
        id = 7,
        title = "ارتفاع السكر",
        emoji = null,
        fallbackIcon = Icons.Filled.TrendingUp,
        accent = Color(0xFFF59E0B),
        bullets = listOf(
            "اشرب مية كتير.",
            "قيس السكر وخد دواك في ميعاده كالمعتاد.",
            "ما تاخدش جرعة إنسولين زيادة من نفسك.",
            "روح الطوارئ لو في قيء أو نفس برائحة فاكهة أو نعاس شديد أو ألم بطن."
        )
    ),
    FirstAidTopic(
        id = 8,
        title = "انخفاض ضغط الدم",
        emoji = null,
        fallbackIcon = Icons.Filled.TrendingDown,
        accent = Color(0xFF60A5FA),
        bullets = listOf(
            "اقعد أو نام وارفع رجليك.",
            "اشرب مية وسوائل وشوية ملح لو مفيش منع من الدكتور.",
            "قوم ببطء من النوم أو القعاد.",
            "روح للدكتور لو بيتكرر أو معاه إغماء أو ألم صدر."
        )
    ),
    FirstAidTopic(
        id = 9,
        title = "الإغماء",
        emoji = "😵",
        fallbackIcon = null,
        accent = Color(0xFF818CF8),
        bullets = listOf(
            "نيمه على ضهره وارفع رجليه حوالي 30 سم.",
            "فك الملابس الضيقة وافتح تهوية.",
            "لو فاق، سيبه يرتاح ويشرب مية.",
            "لو ما فاقش خلال دقيقة أو بيتكرر أو بعد إصابة: اتصل بالإسعاف 123."
        )
    ),
    FirstAidTopic(
        id = 10,
        title = "هبوط السكر",
        emoji = "🍬",
        fallbackIcon = null,
        accent = Color(0xFFFBBF24),
        bullets = listOf(
            "العلامات: رعشة، عرق، جوع، دوخة، خفقان.",
            "لو واعي: خد 15 جرام سكر سريع (نص كوباية عصير أو معلقتين سكر في مية) وقيس بعد 15 دقيقة، وكرر لو لسه واطي.",
            "بعدها كُل حاجة فيها نشا.",
            "لو فاقد الوعي: ما تحطيش حاجة في بقه، اتصل بالإسعاف 123."
        )
    ),
    FirstAidTopic(
        id = 11,
        title = "نزيف الأنف",
        emoji = "👃",
        fallbackIcon = null,
        accent = Color(0xFF10B981),
        bullets = listOf(
            "اقعد وميل راسك لقدام (مش لورا).",
            " اضغط الجزء اللين من الأنف 10 دقايق من غير ما تسيب.",
            "تنفس من بقك، وممكن كمادة ساقعة على الأنف.",
            "روح للدكتور لو النزيف فوق 20 دقيقة أو بعد ضربة على الراس."
        )
    )
)

const val FIRST_AID_FIXED_NOTICE = "إرشاد عام ومش بديل للدكتور"
