package com.example.notifications

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

data class HealthTip(
    val id: Int,
    val ar: String,
    val en: String
)

data class WaterReminderMessage(
    val ar: String,
    val en: String
)

data class TipRotationStep(
    val tipIndex: Int,
    val nextOrder: List<Int>,
    val nextPointer: Int
)

/**
 * Built-in library of 60 general, safe, non-diagnostic, non-dosing health tips (each <= 120 chars)
 * plus rotating friendly hydration messages and pure scheduling/rotation utilities.
 */
object HealthTipLibrary {
    const val MAX_TIP_LENGTH = 120
    const val DEFAULT_TIP_HOUR = 10
    const val DEFAULT_TIP_MINUTE = 0
    const val DEFAULT_WATER_START_HOUR = 8
    const val DEFAULT_WATER_END_HOUR = 22
    const val WATER_INTERVAL_HOURS = 6

    val tips: List<HealthTip> = listOf(
        HealthTip(0, "اشرب الماء بانتظام طوال اليوم لدعم نشاطك وتركيزك وترطيب جسمك.", "Sip water regularly throughout the day to support energy, focus, and hydration."),
        HealthTip(1, "احفظ أدويتك في مكان بارد وجاف بعيداً عن الشمس والرطوبة ومتناول الأطفال.", "Store medicines in a cool, dry place away from sunlight, humidity, and children."),
        HealthTip(2, "تحقق دائماً من تاريخ صلاحية الدواء قبل استخدامه وتخلص من المنتهي بأمان.", "Always check the expiry date before using any medicine and discard expired ones safely."),
        HealthTip(3, "اغسل يديك بالماء والصابون لمدة ٢٠ ثانية قبل الأكل وبعد العودة للمنزل.", "Wash your hands with soap and water for 20 seconds before meals and after coming home."),
        HealthTip(4, "أكمل دورة المضاد الحيوي كما وصفها الطبيب ولا تتوقف مبكراً عند تحسنك.", "Finish your prescribed antibiotic course as directed and do not stop early when feeling better."),
        HealthTip(5, "لا تشارك الأدوية الموصوفة لك مع الآخرين؛ كل وصفة مخصصة لحالة صاحبها فقط.", "Never share prescription medicines with others; each prescription is tailored to one person."),
        HealthTip(6, "النوم المنتظم ليلاً يساعد جهازك المناعي ويحسن مزاجك وتركيزك اليومي.", "Consistent nightly sleep supports your immune system, mood, and daily focus."),
        HealthTip(7, "المشي الخفيف يومياً يعزز صحة القلب ويخفف التوتر ويحسن الدورة الدموية.", "A light daily walk supports heart health, eases stress, and boosts circulation."),
        HealthTip(8, "استخدم واقي الشمس عند الخروج نهاراً لحماية بشرتك من الأشعة فوق البنفسجية.", "Apply sunscreen before going outdoors during the day to protect your skin from UV rays."),
        HealthTip(9, "اجعل طبقك متوازناً بالخضروات والفواكه والبروتين والحبوب الكاملة يومياً.", "Keep meals balanced with vegetables, fruits, protein, and whole grains each day."),
        HealthTip(10, "احتفظ بقائمة محدثة بأسماء أدويتك وحساسياتك لعرضها على الطبيب أو الصيدلي.", "Keep an updated list of your medicines and allergies to share with your doctor or pharmacist."),
        HealthTip(11, "اسأل الصيدلي دائماً عن التداخلات الدوائية قبل تناول أي مكمل أو دواء جديد.", "Always ask your pharmacist about interactions before starting any new medicine or supplement."),
        HealthTip(12, "لا تترك الأدوية داخل السيارة؛ فالحرارة العالية قد تؤثر على جودتها وفعاليتها.", "Never leave medicines inside a parked car; high heat can reduce their quality."),
        HealthTip(13, "احرص على تهوية غرف المنزل يومياً لتجديد الهواء وتحسين جودة التنفس.", "Ventilate your rooms daily to refresh indoor air and support comfortable breathing."),
        HealthTip(14, "أرح عينيك كل ٢٠ دقيقة بالنظر لنقطة بعيدة لبضع ثوانٍ عند استخدام الشاشات.", "Rest your eyes every 20 minutes by looking at a distant object during screen time."),
        HealthTip(15, "نظّف أسنانك بالفرشاة مرتين يومياً واستخدم الخيط الطبي لصحة اللثة.", "Brush your teeth twice daily and floss regularly to keep your gums healthy."),
        HealthTip(16, "ابدأ صباحك بكوب ماء لتعويض السوائل وتنشيط جسمك بعد ساعات النوم.", "Start your morning with a glass of water to rehydrate after sleep."),
        HealthTip(17, "اغسل الفواكه والخضروات جيداً بالماء الجاري قبل تناولها أو طهيها.", "Rinse fruits and vegetables thoroughly under running water before eating or cooking."),
        HealthTip(18, "تقليل السكريات المضافة والمشروبات الغازية يحافظ على نشاطك وصحة أسنانك.", "Cutting back on added sugars and sodas supports steady energy and dental health."),
        HealthTip(19, "حافظ على استقامة ظهرك أثناء الجلوس وتجنب الانحناء الطويل نحو الهاتف.", "Keep your back straight while sitting and avoid hunching over your phone."),
        HealthTip(20, "تجنب تخزين الأدوية في خزانة الحمام؛ فالبخار والرطوبة قد يفسدانها.", "Avoid storing medicines in the bathroom cabinet; steam and humidity can damage them."),
        HealthTip(21, "اقرأ النشرة المرفقة مع الدواء واسأل الصيدلي عن أي ملاحظة غير واضحة.", "Read the leaflet included with your medicine and ask the pharmacist if anything is unclear."),
        HealthTip(22, "تجنب الأطعمة عالية الملح واستبدل جزءاً منها بالأعشاب والتوابل الطبيعية.", "Limit high-salt foods and flavor meals with natural herbs and spices instead."),
        HealthTip(23, "خصّص دقائق للتنفس العميق والهادئ يومياً لتخفيف ضغوط العمل والحياة.", "Take a few minutes for slow, deep breathing each day to ease everyday stress."),
        HealthTip(24, "غطِّ فمك وأنفك بمنديل أو بمرفقك عند السعال أو العطس لحماية من حولك.", "Cover your mouth and nose with a tissue or elbow when coughing or sneezing."),
        HealthTip(25, "افحص حقيبة الإسعافات الأولية في المنزل دورياً وتأكد من اكتمال مستلزماتها.", "Check your home first-aid kit periodically to ensure supplies are complete and valid."),
        HealthTip(26, "تجنب الشاشات الساطعة قبل النوم بساعة ليسهل عليك النوم العميق والمريح.", "Step away from bright screens an hour before bed for deeper, more restful sleep."),
        HealthTip(27, "احمل زجاجة ماء قابلة لإعادة الاستخدام معك خارج المنزل لتتذكر الشرب.", "Carry a reusable water bottle when going out to make staying hydrated effortless."),
        HealthTip(28, "تحرك وتمدد لبضع دقائق كل ساعة إذا كان عملك يتطلب الجلوس لفترات طويلة.", "Stand up and stretch for a few minutes each hour if your work keeps you seated."),
        HealthTip(29, "احتفظ بالأدوية في عبواتها الأصلية ليبقى الاسم وتاريخ الصلاحية واضحين دائماً.", "Keep medicines in their original packaging so names and expiry dates stay clear."),
        HealthTip(30, "تجنب تناول المنبهات كالقهوة في وقت متأخر من المساء لنوم أكثر هدوءاً.", "Avoid caffeine late in the evening to enjoy calmer, better-quality sleep."),
        HealthTip(31, "ارتدِ نظارة شمسية تحمي من الأشعة فوق البنفسجية عند التعرض للشمس القوية.", "Wear UV-protective sunglasses when outdoors in bright sunlight."),
        HealthTip(32, "تذكر أن وجبة الإفطار المتوازنة تمنحك طاقة ثابتة وتركيزاً أفضل في الصباح.", "A balanced breakfast helps provide steady energy and focus through the morning."),
        HealthTip(33, "حافظ على ترطيب بشرتك بكريم مناسب خاصة بعد الاستحمام وفي الأجواء الجافة.", "Moisturize your skin regularly, especially after bathing and in dry weather."),
        HealthTip(34, "استخدم الملعقة أو الأداة المدرّجة المرفقة مع الشراب بدلاً من ملاعق المطبخ.", "Use the measuring cup or spoon supplied with liquid medicines instead of kitchen spoons."),
        HealthTip(35, "تجنب المشي حافياً في الأماكن العامة الرطبة كالمسابح لحماية صحة قدميك.", "Wear footwear in damp public areas like pools to keep your feet protected."),
        HealthTip(36, "عند حمل أشياء ثقيلة اثنِ ركبتيك وحافظ على استقامة ظهرك لحماية عمودك الفقري.", "Bend your knees and keep your back straight when lifting heavy items."),
        HealthTip(37, "استبدل فرشاة أسنانك كل ثلاثة أشهر أو عند تآكل شعيراتها لتنظيف أفضل.", "Replace your toothbrush every three months or when bristles wear down."),
        HealthTip(38, "حافظ على وجباتك بانتظام ولا تتخطَّ الوجبات الرئيسية لتفادي الإرهاق المفاجئ.", "Eat meals at regular times and avoid skipping main meals to prevent sudden fatigue."),
        HealthTip(39, "اغسل يديك جيداً قبل وبعد وضع قطرات العين أو الكريمات الطبية.", "Wash your hands thoroughly before and after applying eye drops or medicated creams."),
        HealthTip(40, "أضف المكسرات النيئة أو الفاكهة الطازجة كوجبة خفيفة صحية بين الوجبات.", "Choose raw nuts or fresh fruit as a nutritious snack between meals."),
        HealthTip(41, "التعرض المعتدل لضوء الصباح الطبيعي يساعد على تنظيم ساعتك البيولوجية.", "Gentle morning daylight exposure helps keep your daily sleep-wake rhythm balanced."),
        HealthTip(42, "احرص على شرب المزيد من الماء في الأيام الحارة أو بعد ممارسة الرياضة.", "Drink extra water on hot days or after physical activity to replace lost fluids."),
        HealthTip(43, "ارتدِ حذاءً مريحاً ومناسباً عند المشي لمسافات طويلة لدعم قدميك ومفاصلك.", "Wear supportive, comfortable shoes for long walks to protect your feet and joints."),
        HealthTip(44, "تجنب استخدام قطرات العين بعد انتهاء المدة المحددة لفتحها المذكورة على العبوة.", "Do not use eye drops past the open-bottle period listed on the package."),
        HealthTip(45, "امضغ الطعام جيداً وببطء لتحسين الهضم والشعور بالشبع بطريقة مريحة.", "Chew food slowly and thoroughly to support comfortable digestion."),
        HealthTip(46, "احتفظ بأرقام الطوارئ في مكان واضح وسهل الوصول لجميع أفراد الأسرة.", "Keep emergency phone numbers in an easy-to-find place for everyone at home."),
        HealthTip(47, "الأطعمة الغنية بالألياف كالشوفان والبقوليات والخضروات تدعم صحة الجهاز الهضمي.", "Fiber-rich foods like oats, legumes, and vegetables support digestive health."),
        HealthTip(48, "عند السفر ضع أدويتك الضرورية في حقيبة اليد مع وصفتها الطبية.", "When traveling, pack essential medicines in your carry-on bag with your prescription."),
        HealthTip(49, "احرص على إجراء الفحوصات الدورية الوقائية مع طبيبك للاطمئنان على صحتك.", "Schedule routine preventive checkups with your doctor to stay informed about your health."),
        HealthTip(50, "لا تعتمد على وصفات الإنترنت أو تجارب الآخرين؛ استشر الطبيب أو الصيدلي دائماً.", "Avoid relying on online advice or others' prescriptions; always ask a doctor or pharmacist."),
        HealthTip(51, "اختر طرق طهي صحية كالشوي أو السلق أو البخار بدلاً من القلي العميق.", "Choose baking, steaming, or grilling more often instead of deep frying."),
        HealthTip(52, "تجنب لمس عينيك وأنفك وفمك قبل غسل يديك لتقليل انتقال الجراثيم.", "Avoid touching your eyes, nose, and mouth with unwashed hands to reduce germ spread."),
        HealthTip(53, "خصّص وقتاً يومياً للهوايات أو التواصل مع الأحبة لدعم صحتك النفسية.", "Make time for hobbies or connecting with loved ones to support mental well-being."),
        HealthTip(54, "حافظ على برودة الأدوية التي تتطلب الثلاجة وتجنب تجميدها أبداً.", "Keep refrigerated medicines cool as directed and never let them freeze."),
        HealthTip(55, "ارتداء ملابس قطنية خفيفة وفاتحة في الصيف يساعد جسمك على التبريد الطبيعي.", "Light, breathable cotton clothing helps your body stay cool during summer heat."),
        HealthTip(56, "أطفئ الإضاءة القوية ليلاً واجعل غرفة نومك هادئة ومظلمة لنوم أفضل.", "Keep your bedroom quiet, dim, and comfortable at night for restorative sleep."),
        HealthTip(57, "تأكد من إغلاق عبوات الأدوية بإحكام بعد كل استخدام للحفاظ على سلامتها.", "Close medicine bottles tightly after each use to keep them clean and protected."),
        HealthTip(58, "حافظ على نظافة زجاجة المياه القابلة لإعادة الاستخدام بغسلها يومياً.", "Wash your reusable water bottle daily to keep it fresh and hygienic."),
        HealthTip(59, "إذا نسيت كيفية استخدام دوائك لا تتردد في سؤال الصيدلي لتوضيح الطريقة الصحيحة.", "If you ever forget how to use a medicine, ask your pharmacist for clear guidance.")
    )

    val waterMessages: List<WaterReminderMessage> = listOf(
        WaterReminderMessage("حان وقت كوب ماء 💧", "Time for a glass of water 💧"),
        WaterReminderMessage("لا تنسَ شرب كوب ماء الآن 💧", "Don't forget a refreshing glass of water 💧"),
        WaterReminderMessage("رطّب جسمك بكوب ماء منعش 💧", "Stay hydrated with a fresh glass of water 💧"),
        WaterReminderMessage("وقفة سريعة لشرب الماء وتجديد نشاطك 💧", "Quick hydration break to refresh your energy 💧"),
        WaterReminderMessage("جسمك يشكرك على كل كوب ماء تشربه 💧", "Your body thanks you for every glass of water 💧"),
        WaterReminderMessage("تذكير لطيف: اشرب كوب ماء الآن 💧", "Friendly reminder: drink a glass of water now 💧"),
        WaterReminderMessage("حافظ على ترطيبك اليومي بكوب ماء 💧", "Keep up your daily hydration with a glass of water 💧"),
        WaterReminderMessage("كوب ماء الآن يمنحك انتعاشاً وتركيزاً أفضل 💧", "A glass of water now helps keep you refreshed 💧")
    )

    fun sanitizeWaterWindow(startHour: Int, endHour: Int): Pair<Int, Int> {
        val safeStart = startHour.coerceIn(5, 17)
        val safeEnd = endHour.coerceIn((safeStart + 1).coerceAtMost(23), 23)
        return safeStart to safeEnd
    }

    /**
     * Computes 6-hour interval slots strictly inside [startHour, endHour].
     * Default 08:00..22:00 yields [8, 14, 20] (never overnight like 03:00).
     */
    fun computeWaterReminderSlots(startHour: Int, endHour: Int): List<Int> {
        val (safeStart, safeEnd) = sanitizeWaterWindow(startHour, endHour)
        val slots = mutableListOf<Int>()
        var hour = safeStart
        while (hour <= safeEnd) {
            slots.add(hour)
            hour += WATER_INTERVAL_HOURS
        }
        return slots
    }

    fun computeNextDailyTipTriggerMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Require at least 15 seconds buffer so a firing receiver always rolls to tomorrow
        if (cal.timeInMillis <= nowMillis + 15_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun computeNextWaterTriggerMillis(
        nowMillis: Long,
        startHour: Int,
        endHour: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val slots = computeWaterReminderSlots(startHour, endHour)
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        for (slotHour in slots) {
            val candidate = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, slotHour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis > nowMillis + 15_000L) {
                return candidate.timeInMillis
            }
        }
        // All slots for today have passed -> schedule first slot tomorrow
        val firstSlot = slots.first()
        val tomorrow = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, firstSlot)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return tomorrow.timeInMillis
    }

    /**
     * Rotates through all [totalCount] tips without repeating until every tip has been shown once.
     */
    fun nextTipRotationStep(
        currentOrder: List<Int>,
        currentPointer: Int,
        totalCount: Int = tips.size,
        random: Random = Random.Default
    ): TipRotationStep {
        val validOrder = if (
            currentOrder.size == totalCount &&
            currentOrder.toSet().size == totalCount &&
            currentOrder.all { it in 0 until totalCount }
        ) {
            currentOrder
        } else {
            (0 until totalCount).shuffled(random)
        }

        val safePointer = currentPointer.coerceIn(0, totalCount - 1)
        val selectedIndex = validOrder[safePointer]
        val nextPointer = safePointer + 1
        return if (nextPointer >= totalCount) {
            var reshuffled = (0 until totalCount).shuffled(random)
            if (totalCount > 1 && reshuffled.first() == selectedIndex) {
                reshuffled = reshuffled.drop(1) + reshuffled.first()
            }
            TipRotationStep(
                tipIndex = selectedIndex,
                nextOrder = reshuffled,
                nextPointer = 0
            )
        } else {
            TipRotationStep(
                tipIndex = selectedIndex,
                nextOrder = validOrder,
                nextPointer = nextPointer
            )
        }
    }

    fun formatHourMinuteWestern(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
