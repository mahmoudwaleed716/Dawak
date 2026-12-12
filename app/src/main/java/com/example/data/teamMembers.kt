package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppLanguage
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Single source of truth for the "Behind Dawak | وراء دواك" team members.
 *
 * To add, remove, or edit a member:
 * 1. Edit [TEAM_MEMBERS] below.
 * 2. Place any new photo in `app/src/main/assets/team/` and set [TeamMember.photo] to its filename.
 * 3. Provide [faceX], [faceY], [faceW] (defaults: 0.5 / 0.4 / 0.3) and optional [roleShortAr] / [roleShortEn].
 * 4. No UI code changes are required — the capsule grid and profile sheet render directly from this list.
 */
data class TeamMember(
    val id: String,
    val fullNameAr: String,
    val fullNameEn: String,
    val roleAr: String,
    val roleEn: String,
    val roleShortAr: String? = null,
    val roleShortEn: String? = null,
    val bioAr: String,
    val bioEn: String,
    val photo: String,
    val gender: String,
    val faceX: Float = DEFAULT_FACE_X,
    val faceY: Float = DEFAULT_FACE_Y,
    val faceW: Float = DEFAULT_FACE_W,
    val safeMinX: Float = 0f,
    val safeMaxX: Float = 1f,
    val safeCircleRadius: Float? = null,
    val accent: String = "#258BE8",
    val linkedin: String? = null,
    val facebook: String? = null
) {
    fun fullName(language: AppLanguage): String =
        if (language == AppLanguage.AR) fullNameAr else fullNameEn

    fun firstName(language: AppLanguage): String =
        fullName(language).trim().substringBefore(' ')

    fun role(language: AppLanguage): String =
        if (language == AppLanguage.AR) roleAr else roleEn

    fun roleShort(language: AppLanguage): String {
        val short = if (language == AppLanguage.AR) roleShortAr else roleShortEn
        return short?.takeIf { it.isNotBlank() } ?: role(language)
    }

    fun bio(language: AppLanguage): String =
        if (language == AppLanguage.AR) bioAr else bioEn

    fun assetUri(): String = "file:///android_asset/team/$photo"

    companion object {
        const val DEFAULT_FACE_X = 0.5f
        const val DEFAULT_FACE_Y = 0.4f
        const val DEFAULT_FACE_W = 0.3f
    }
}

val TEAM_MEMBERS: List<TeamMember> = listOf(
    TeamMember(
        id = "mahmoud-waleed",
        fullNameAr = "محمود وليد حجر",
        fullNameEn = "Mahmoud Waleed Hagar",
        roleAr = "مصمم التطبيق",
        roleEn = "App Designer",
        roleShortAr = "مصمم التطبيق",
        roleShortEn = "App Designer",
        bioAr = "المسؤول عن التصميم البصري والهوية الإبداعية لتطبيق دواك، مع التركيز على تقديم تجربة استخدام عصرية وسهلة ومميزة.",
        bioEn = "Responsible for Dawak's visual design and creative identity, focusing on delivering a modern, intuitive, and distinctive user experience.",
        photo = "mahmoud_waleed.jpg",
        gender = "male",
        faceX = 0.475f,
        faceY = 0.435f,
        faceW = 0.160f,
        accent = "#38D5F5",
        linkedin = "https://www.linkedin.com/in/mahmoud-waleed716",
        facebook = "https://www.facebook.com/share/1DcCWxh5qU/"
    ),
    TeamMember(
        id = "ali-yousef",
        fullNameAr = "علي يوسف النقيب",
        fullNameEn = "Ali Yousef El Nakeep",
        roleAr = "مراجع تجربة المستخدم وواجهات المستخدم",
        roleEn = "UX/UI Reviewer",
        roleShortAr = "مراجع UX/UI",
        roleShortEn = "UX/UI Reviewer",
        bioAr = "يساهم في مراجعة تجربة المستخدم وتصميم الواجهات، لضمان سهولة الاستخدام وتناسق التصميم وتقديم تجربة سلسة ومريحة.",
        bioEn = "Contributes to reviewing user experience and interface design, ensuring usability, visual consistency, and a smooth user journey.",
        photo = "ali_yousef.jpeg",
        gender = "male",
        faceX = 0.490f,
        faceY = 0.485f,
        faceW = 0.125f,
        accent = "#20C9B0",
        linkedin = "https://www.linkedin.com/in/ali-yousef-01b13a361",
        facebook = "https://www.facebook.com/share/1Fff2Ew2Y5/"
    ),
    TeamMember(
        id = "mona-maher",
        fullNameAr = "منى ماهر العشماوي",
        fullNameEn = "Mona Maher Elashmawy",
        roleAr = "مسؤولة جمع البيانات وتنظيمها ومراجعتها",
        roleEn = "Data Collection & Organization Specialist",
        roleShortAr = "جمع وتنظيم البيانات",
        roleShortEn = "Data Specialist",
        bioAr = "مسؤولة عن جمع بيانات التطبيق وتنظيمها ومراجعتها، لضمان دقتها وتناسقها وسهولة الوصول إليها.",
        bioEn = "Responsible for collecting, organizing, and reviewing app data to ensure accuracy, consistency, and accessibility.",
        photo = "mona_maher.jpeg",
        gender = "female",
        faceX = 0.540f,
        faceY = 0.515f,
        faceW = 0.295f,
        accent = "#258BE8",
        linkedin = "https://www.linkedin.com/in/mona-maher-elashmawy/",
        facebook = "https://www.facebook.com/share/1HgoLAgeb7/"
    ),
    TeamMember(
        id = "mohamed-waleed",
        fullNameAr = "محمد وليد حجاج",
        fullNameEn = "Mohamed Waleed Hagag",
        roleAr = "الصيدلي",
        roleEn = "Pharmacist",
        roleShortAr = "الصيدلي",
        roleShortEn = "Pharmacist",
        bioAr = "يساهم بالخبرة الصيدلانية في دعم محتوى التطبيق، ومراجعة المعلومات المتعلقة بالأدوية لضمان تقديم تجربة موثوقة للمستخدمين.",
        bioEn = "Contributes pharmaceutical expertise to app content and medication information reviews, helping provide users with a reliable experience.",
        photo = "mohamed_waleed.jpeg",
        gender = "male",
        faceX = 0.455f,
        faceY = 0.418f,
        faceW = 0.095f,
        accent = "#38D5F5",
        linkedin = null,
        facebook = "https://www.facebook.com/share/1A3qubw5TL/"
    ),
    TeamMember(
        id = "yara-hesham",
        fullNameAr = "يارا هشام شبل",
        fullNameEn = "Yara Hesham Shebl",
        roleAr = "الدعاية والتسويق",
        roleEn = "Marketing & Promotion Specialist",
        roleShortAr = "الدعاية والتسويق",
        roleShortEn = "Marketing",
        bioAr = "مسؤولة عن الدعاية والتسويق للتطبيق، والمساهمة في بناء هويته والتعريف بخدماته والوصول إلى الجمهور المستهدف.",
        bioEn = "Responsible for Dawak's marketing and promotion, helping build its brand identity, showcase its services, and reach its target audience.",
        photo = "yara_hesham.jpeg",
        gender = "female",
        faceX = 0.370f,
        faceY = 0.520f,
        faceW = 0.115f,
        safeMinX = 0.128f,
        safeMaxX = 0.872f,
        accent = "#20C9B0",
        linkedin = null,
        facebook = "https://www.facebook.com/share/19AMv3wRZk/"
    ),
    TeamMember(
        id = "aliaa-ibrahim",
        fullNameAr = "علياء إبراهيم الطوخي",
        fullNameEn = "Aliaa Ibrahim El-Toukhy",
        roleAr = "الدعاية والتسويق",
        roleEn = "Marketing & Promotion Specialist",
        roleShortAr = "الدعاية والتسويق",
        roleShortEn = "Marketing",
        bioAr = "تساهم في الترويج لتطبيق دواك والتعريف بخدماته، والمشاركة في تقديمه للجمهور بصورة جذابة تعكس هويته وأهدافه.",
        bioEn = "Contributes to promoting Dawak and introducing its services to the audience through engaging communication that reflects its identity and goals.",
        photo = "aliaa_ibrahim.jpeg",
        gender = "female",
        faceX = 0.470f,
        faceY = 0.395f,
        faceW = 0.200f,
        safeCircleRadius = 0.454f,
        accent = "#258BE8",
        linkedin = null,
        facebook = "https://www.facebook.com/share/1CNgDnSqyS/"
    )
)

/**
 * Result of computing a face-focused portrait crop transform inside an overflow-clipped frame.
 * [renderWidthPx] and [renderHeightPx] preserve the image's exact aspect ratio and are always
 * `>= frameWidthPx` and `>= frameHeightPx`.
 * [offsetXPx] and [offsetYPx] are clamped to `[frame - render, 0]` so no empty space can ever show.
 */
data class FaceCropTransform(
    val renderWidthPx: Float,
    val renderHeightPx: Float,
    val offsetXPx: Float,
    val offsetYPx: Float
)

private const val TARGET_FACE_CENTER_X = 0.50f
private const val TARGET_FACE_CENTER_Y = 0.33f
private const val TARGET_FACE_WIDTH_FRACTION = 0.30f

/**
 * Shared face-focused portrait crop helper used by both the grid capsules and the profile sheet.
 *
 * Positions the face horizontally centered (`50%`) and at `33%` from the top of the frame,
 * sized so the face width is ~`30%` of the frame width (showing head, shoulders, and upper chest),
 * while clamping strictly to image / real-picture edges so the frame never shows empty areas,
 * blurred sidebars, or black circular corners.
 */
fun computeFaceCropTransform(
    frameWidthPx: Float,
    frameHeightPx: Float,
    imageWidthPx: Float,
    imageHeightPx: Float,
    faceX: Float = TeamMember.DEFAULT_FACE_X,
    faceY: Float = TeamMember.DEFAULT_FACE_Y,
    faceW: Float = TeamMember.DEFAULT_FACE_W,
    safeMinX: Float = 0f,
    safeMaxX: Float = 1f,
    safeCircleRadius: Float? = null
): FaceCropTransform {
    val safeFrameW = frameWidthPx.coerceAtLeast(1f)
    val safeFrameH = frameHeightPx.coerceAtLeast(1f)
    val safeImgW = imageWidthPx.coerceAtLeast(1f)
    val safeImgH = imageHeightPx.coerceAtLeast(1f)

    val safeFaceX = faceX.coerceIn(0f, 1f)
    val safeFaceY = faceY.coerceIn(0f, 1f)
    val safeFaceW = faceW.coerceIn(0.04f, 1f)

    val minU = safeMinX.coerceIn(0f, 0.45f)
    val maxU = safeMaxX.coerceIn(minU + 0.1f, 1f)
    val safeSpanU = (maxU - minU).coerceAtLeast(0.1f)

    val minCoverScale = max(safeFrameW / (safeImgW * safeSpanU), safeFrameH / safeImgH)
    val targetFaceScale = (TARGET_FACE_WIDTH_FRACTION * safeFrameW) / (safeFaceW * safeImgW)
    var scale = max(minCoverScale, targetFaceScale).coerceAtMost(minCoverScale * 8f)

    fun evaluate(sc: Float): FaceCropTransform {
        val renderW = safeImgW * sc
        val renderH = safeImgH * sc
        val desiredOffsetX = (TARGET_FACE_CENTER_X * safeFrameW) - (safeFaceX * renderW)
        val desiredOffsetY = (TARGET_FACE_CENTER_Y * safeFrameH) - (safeFaceY * renderH)

        val minOffsetX = safeFrameW - (maxU * renderW)
        val maxOffsetX = -(minU * renderW)
        val minOffsetY = (safeFrameH - renderH).coerceAtMost(0f)

        return FaceCropTransform(
            renderWidthPx = renderW,
            renderHeightPx = renderH,
            offsetXPx = desiredOffsetX.coerceIn(min(minOffsetX, maxOffsetX), max(minOffsetX, maxOffsetX)),
            offsetYPx = desiredOffsetY.coerceIn(minOffsetY, 0f)
        )
    }

    if (safeCircleRadius != null && safeCircleRadius > 0.1f) {
        val imgAspect = safeImgW / safeImgH

        fun maxPillDistanceFromCenter(sc: Float): Double {
            val c = evaluate(sc)
            val u0 = (-c.offsetXPx / c.renderWidthPx).toDouble()
            val u1 = ((safeFrameW - c.offsetXPx) / c.renderWidthPx).toDouble()
            val v0 = (-c.offsetYPx / c.renderHeightPx).toDouble()
            val v1 = ((safeFrameH - c.offsetYPx) / c.renderHeightPx).toDouble()

            val cx = 0.5 * (u0 + u1)
            val du = 0.5 * (u1 - u0)
            val dv = 0.5 * (v1 - v0)
            val capRy = min(dv, du * imgAspect)
            val rCap = max(du, capRy)
            val topDist = hypot(cx - 0.5, (v0 + capRy) - 0.5) + rCap
            val botDist = hypot(cx - 0.5, (v1 - capRy) - 0.5) + rCap
            return max(topDist, botDist)
        }

        val maxAllowed = safeCircleRadius.toDouble()
        if (maxPillDistanceFromCenter(scale) > maxAllowed) {
            var lo = scale
            var hi = scale * 4f
            repeat(28) {
                val mid = 0.5f * (lo + hi)
                if (maxPillDistanceFromCenter(mid) <= maxAllowed) {
                    hi = mid
                } else {
                    lo = mid
                }
            }
            scale = hi
        }
    }

    return evaluate(scale)
}

/**
 * Parses a `#RRGGBB` or `#AARRGGBB` hex accent color safely, falling back to Royal Blue `#258BE8`.
 */
fun parseTeamAccentColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return Color(0xFF258BE8)
    return when (clean.length) {
        6 -> Color((0xFF000000L or parsed).toInt())
        8 -> Color(parsed.toInt())
        else -> Color(0xFF258BE8)
    }
}

/**
 * Strict URL validation: only non-blank `https://` URLs with a host are permitted.
 */
fun isValidHttpsTeamUrl(url: String?): Boolean {
    val trimmed = url?.trim() ?: return false
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    val afterScheme = trimmed.substring(8)
    return afterScheme.isNotBlank() && !afterScheme.startsWith("/") && !afterScheme.contains(" ")
}

/**
 * Obfuscated seed specification for the 5 Behind Dawak team member accounts.
 * - Passwords exist ONLY as irreversible salted SHA-256 hex digests via [com.example.util.SecurityUtils.hashPassword].
 * - Phone identifiers are bit-masked so no raw phone numbers or plain-text passwords exist in source code.
 * - Full names (Arabic & English) and face-cropped portrait photos are resolved directly from [TEAM_MEMBERS]
 *   by [memberId] (single source of truth).
 */
data class TeamMemberAccountSeed(
    val memberId: String,
    val maskedIdentifier: Long,
    val identifierHash: String,
    val initialPasswordHash: String
) {
    fun resolveIdentifier(): String =
        java.lang.String.format(java.util.Locale.US, "%011d", maskedIdentifier xor IDENTIFIER_XOR_MASK)

    companion object {
        private const val IDENTIFIER_XOR_MASK = 0x5A3C9E71D2B4F863L
    }
}

val TEAM_MEMBER_ACCOUNT_SEEDS: List<TeamMemberAccountSeed> = listOf(
    TeamMemberAccountSeed(
        memberId = "mahmoud-waleed",
        maskedIdentifier = 6502246172660165373L,
        identifierHash = "5f1e3a5f1c22df5bd681a600ce3f1c915c89b6284436719aae41c532761e3584",
        initialPasswordHash = "f4896bcd0bd3c46a7d781cfa72b12a7b1cdf07741ccacea5c58f6060502b82cc"
    ),
    TeamMemberAccountSeed(
        memberId = "ali-yousef",
        maskedIdentifier = 6502246172772630538L,
        identifierHash = "daa9fb8f872d9159c3991e2eacb49f6aaa45c4ae1e784b4f33f41bd8571bb6cd",
        initialPasswordHash = "99ef0a230a7d869bc5809b508ffcf8540b77154840ff53bd585bf239d7e25279"
    ),
    TeamMemberAccountSeed(
        memberId = "mona-maher",
        maskedIdentifier = 6502246172685122255L,
        identifierHash = "4374e366bbd39aae5fbd4d2528c43d77f3b4eaf3268f70322df37922f2a4be37",
        initialPasswordHash = "bc43a802d5a12fff6657e36abcbc59e03a2c2407fde34459f984ba7e07f22914"
    ),
    TeamMemberAccountSeed(
        memberId = "yara-hesham",
        maskedIdentifier = 6502246174164179089L,
        identifierHash = "bcffc7e7750dc1ef3645939352f77b125ff30a91a864990e59fe6fd9ec9c0707",
        initialPasswordHash = "5de530e871b0417daf155c1d231183017a0e307b19f07d7ae3c2bc34ca4d8bcb"
    ),
    TeamMemberAccountSeed(
        memberId = "aliaa-ibrahim",
        maskedIdentifier = 6502246172661458234L,
        identifierHash = "877b4f09d58ec85ccb8da62d71d6dcd3e2c52811994a9ee1d58e7116f6644ac0",
        initialPasswordHash = "cab781cee41b542053dec277230944f8598515bf641227a45ed5f2dd9fa0c886"
    )
)

private val TEAM_SEED_BY_IDENTIFIER_HASH: Map<String, TeamMemberAccountSeed> =
    TEAM_MEMBER_ACCOUNT_SEEDS.associateBy { it.identifierHash }

private val TEAM_SEED_BY_MEMBER_ID: Map<String, TeamMemberAccountSeed> =
    TEAM_MEMBER_ACCOUNT_SEEDS.associateBy { it.memberId }

private val TEAM_INITIAL_PASSWORD_HASH_SET: Set<String> =
    TEAM_MEMBER_ACCOUNT_SEEDS.mapTo(HashSet()) { it.initialPasswordHash }

/**
 * Converts Eastern Arabic (٠-٩) and Persian/Extended Arabic-Indic (۰-۹) digits to Western ASCII (0-9).
 */
fun toEnglishDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
        when (ch) {
            in '\u0660'..'\u0669' -> append(('0'.code + (ch.code - '\u0660'.code)).toChar())
            in '\u06F0'..'\u06F9' -> append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
            else -> append(ch)
        }
    }
}

/**
 * Strips leading/trailing spaces and invisible Unicode directional characters from a password,
 * and converts any Arabic-Indic digits inside the password to English digits.
 */
fun normalizePasswordInput(rawPassword: String): String {
    val cleaned = rawPassword
        .replace(Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]"), "")
        .trim()
    return toEnglishDigits(cleaned)
}

/**
 * Normalizes an Egyptian phone number:
 * 1) Strips spaces, symbols, and invisible directional marks.
 * 2) Converts Arabic/Persian digits (٠-٩ / ۰-۹) to English digits (0-9).
 * 3) Treats `+20` and `0020` (with or without an extra `0` after `20`) and 10-digit `1xxxxxxxxx` as `01xxxxxxxxx`.
 */
fun normalizeTeamOrCustomerPhone(raw: String): String {
    val strippedInvisible = raw
        .replace(Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]"), "")
        .trim()
    val english = toEnglishDigits(strippedInvisible)
    if (english.contains('@')) return english.trim()

    val digitsOnly = english.filter { it in '0'..'9' }
    if (digitsOnly.isEmpty()) return english

    return when {
        digitsOnly.startsWith("00200") && digitsOnly.length == 15 -> "0" + digitsOnly.substring(5)
        digitsOnly.startsWith("0020") && digitsOnly.length == 14 -> "0" + digitsOnly.substring(4)
        digitsOnly.startsWith("200") && digitsOnly.length == 13 -> "0" + digitsOnly.substring(3)
        digitsOnly.startsWith("20") && digitsOnly.length == 12 -> "0" + digitsOnly.substring(2)
        digitsOnly.startsWith("1") && digitsOnly.length == 10 -> "0$digitsOnly"
        digitsOnly.length == 11 && digitsOnly.startsWith("01") -> digitsOnly
        else -> digitsOnly
    }
}

fun findTeamAccountSeedByPhone(rawPhone: String): TeamMemberAccountSeed? {
    val normalized = normalizeTeamOrCustomerPhone(rawPhone)
    if (normalized.isBlank()) return null
    val idHash = com.example.util.SecurityUtils.hashPassword(normalized)
    return TEAM_SEED_BY_IDENTIFIER_HASH[idHash]
}

/**
 * Resolves a [TeamMember] from [TEAM_MEMBERS] (single source of truth) by phone number, member id,
 * or team member display name.
 *
 * Matches all 6 team members:
 * - The 5 team member accounts (`mahmoud-waleed`, `ali-yousef`, `mona-maher`, `yara-hesham`, `aliaa-ibrahim`)
 * - The pharmacist owner Mohamed Walid Haggag (`mohamed-waleed`, phone [com.example.config.PharmacyConfig.OWNER_PHONE])
 */
fun findTeamMemberByPhoneOrId(
    phoneOrId: String?,
    name: String? = null
): TeamMember? {
    val trimmed = phoneOrId?.trim().orEmpty()
    if (trimmed.isNotEmpty()) {
        // 1. Direct match by member id (e.g., "mahmoud-waleed", "mohamed-waleed")
        TEAM_MEMBERS.firstOrNull { it.id.equals(trimmed, ignoreCase = true) }?.let { return it }

        // 2. Match by normalized phone number or legacy owner email identifier
        val normalizedPhone = normalizeTeamOrCustomerPhone(trimmed)
        val ownerPhone = normalizeTeamOrCustomerPhone(com.example.config.PharmacyConfig.OWNER_PHONE)
        if (normalizedPhone == ownerPhone || trimmed.equals("owner@dawak.com", ignoreCase = true)) {
            TEAM_MEMBERS.firstOrNull { it.id == "mohamed-waleed" }?.let { return it }
        }

        val idHash = com.example.util.SecurityUtils.hashPassword(normalizedPhone)
        val matchedSeed = TEAM_SEED_BY_IDENTIFIER_HASH[idHash]
        if (matchedSeed != null) {
            TEAM_MEMBERS.firstOrNull { it.id == matchedSeed.memberId }?.let { return it }
        }
    }

    // 3. Fallback match by full name when provided
    val trimmedName = name?.trim().orEmpty()
    if (trimmedName.isNotEmpty()) {
        if (
            trimmedName.equals(com.example.config.PharmacyConfig.OWNER_NAME, ignoreCase = true) ||
            trimmedName == com.example.config.PharmacyConfig.OWNER_NAME_AR
        ) {
            TEAM_MEMBERS.firstOrNull { it.id == "mohamed-waleed" }?.let { return it }
        }
        TEAM_MEMBERS.firstOrNull {
            it.fullNameAr == trimmedName ||
                it.fullNameEn.equals(trimmedName, ignoreCase = true)
        }?.let { return it }
    }

    return null
}

/**
 * Resolves the matching [TeamMember] from [TEAM_MEMBERS] (single source of truth) for any of the
 * 6 team members (the 5 team accounts plus pharmacist owner Mohamed Walid Haggag).
 * Regular customers return `null`.
 */
fun findTeamMemberForUser(user: com.example.data.local.UserEntity?): TeamMember? {
    if (user == null) return null
    findTeamMemberByPhoneOrId(phoneOrId = user.identifier, name = null)?.let { return it }
    if (user.role == "member" || user.role == "owner") {
        return findTeamMemberByPhoneOrId(phoneOrId = null, name = user.name)
    }
    return null
}

/**
 * Returns `true` when [text] contains any Arabic Unicode characters.
 */
fun containsArabicScript(text: String): Boolean {
    return text.any { ch ->
        ch in '\u0600'..'\u06FF' ||
            ch in '\u0750'..'\u077F' ||
            ch in '\u08A0'..'\u08FF' ||
            ch in '\uFB50'..'\uFDFF' ||
            ch in '\uFE70'..'\uFEFF'
    }
}

/**
 * Given the required primary name and an optional name in the other language,
 * detects the script of [primaryName] and assigns `(nameAr, nameEn)` accordingly.
 */
fun resolveLocalizedNamePair(
    primaryName: String,
    otherLanguageName: String
): Pair<String, String> {
    val cleanPrimary = primaryName.trim()
    val cleanOther = otherLanguageName.trim()
    return if (containsArabicScript(cleanPrimary)) {
        cleanPrimary to cleanOther
    } else {
        cleanOther to cleanPrimary
    }
}

/**
 * Returns the user's display name for [language] ([AppLanguage.AR] or [AppLanguage.EN]).
 * - Team members resolve from [TEAM_MEMBERS] unless customized.
 * - Customers resolve from `nameAr`/`nameEn` (or detect script of legacy `name`), falling back
 *   to the other language field when the preferred one is blank so the greeting is never blank.
 */
fun resolveUserDisplayName(
    user: com.example.data.local.UserEntity,
    language: AppLanguage
): String {
    val member = findTeamMemberForUser(user)
    if (member != null) {
        val trimmed = user.name.trim()
        val isDefaultTeamName = trimmed.isEmpty() ||
            trimmed == member.fullNameAr ||
            trimmed.equals(member.fullNameEn, ignoreCase = true) ||
            (member.id == "mohamed-waleed" && (
                trimmed.equals(com.example.config.PharmacyConfig.OWNER_NAME, ignoreCase = true) ||
                    trimmed == com.example.config.PharmacyConfig.OWNER_NAME_AR
                ))
        if (isDefaultTeamName) return member.fullName(language)
    }

    val legacyName = user.name.trim()
    val resolvedAr = user.nameAr.trim().ifBlank {
        legacyName.takeIf { it.isNotBlank() && containsArabicScript(it) }.orEmpty()
    }
    val resolvedEn = user.nameEn.trim().ifBlank {
        legacyName.takeIf { it.isNotBlank() && !containsArabicScript(it) }.orEmpty()
    }

    return when (language) {
        AppLanguage.AR -> resolvedAr.ifBlank { resolvedEn }.ifBlank { legacyName }
        AppLanguage.EN -> resolvedEn.ifBlank { resolvedAr }.ifBlank { legacyName }
    }
}

/**
 * Returns `true` when a logged-in team member (`role == "member"`) still has their initial
 * temporary password hash and must choose a new password before entering the app.
 */
fun requiresFirstLoginPasswordChange(user: com.example.data.local.UserEntity?): Boolean {
    if (user == null || user.role != "member") return false
    val member = findTeamMemberForUser(user)
    val seed = member?.let { TEAM_SEED_BY_MEMBER_ID[it.id] }
    return if (seed != null) {
        user.password == seed.initialPasswordHash
    } else {
        user.password in TEAM_INITIAL_PASSWORD_HASH_SET
    }
}

