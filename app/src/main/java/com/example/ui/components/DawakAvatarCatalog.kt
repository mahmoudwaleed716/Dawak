package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.i18n.Strings

data class PharmacyAvatarSpec(
    val id: String,
    val svgAssetPath: String,
    @DrawableRes val drawableRes: Int,
    val labelProvider: (Strings) -> String
)

object DawakAvatarCatalog {
    const val DEFAULT_AVATAR_ID = "young_man"

    val all: List<PharmacyAvatarSpec> = listOf(
        PharmacyAvatarSpec(
            id = "young_man",
            svgAssetPath = "avatars/av_01_young_man.svg",
            drawableRes = R.drawable.av_01_young_man,
            labelProvider = { it.avatarYoungMan }
        ),
        PharmacyAvatarSpec(
            id = "young_woman",
            svgAssetPath = "avatars/av_02_young_woman.svg",
            drawableRes = R.drawable.av_02_young_woman,
            labelProvider = { it.avatarYoungWoman }
        ),
        PharmacyAvatarSpec(
            id = "bearded_man",
            svgAssetPath = "avatars/av_03_bearded_man.svg",
            drawableRes = R.drawable.av_03_bearded_man,
            labelProvider = { it.avatarBeardedMan }
        ),
        PharmacyAvatarSpec(
            id = "hijab_woman",
            svgAssetPath = "avatars/av_04_hijab_woman.svg",
            drawableRes = R.drawable.av_04_hijab_woman,
            labelProvider = { it.avatarHijabWoman }
        ),
        PharmacyAvatarSpec(
            id = "older_man",
            svgAssetPath = "avatars/av_05_older_man.svg",
            drawableRes = R.drawable.av_05_older_man,
            labelProvider = { it.avatarOlderMan }
        ),
        PharmacyAvatarSpec(
            id = "older_woman",
            svgAssetPath = "avatars/av_06_older_woman.svg",
            drawableRes = R.drawable.av_06_older_woman,
            labelProvider = { it.avatarOlderWoman }
        ),
        PharmacyAvatarSpec(
            id = "boy_teen",
            svgAssetPath = "avatars/av_07_boy_teen.svg",
            drawableRes = R.drawable.av_07_boy_teen,
            labelProvider = { it.avatarBoyTeen }
        ),
        PharmacyAvatarSpec(
            id = "girl_teen",
            svgAssetPath = "avatars/av_08_girl_teen.svg",
            drawableRes = R.drawable.av_08_girl_teen,
            labelProvider = { it.avatarGirlTeen }
        )
    )

    private val byId = all.associateBy { it.id }

    fun findById(avatarId: String?): PharmacyAvatarSpec? =
        if (avatarId.isNullOrBlank()) null else byId[avatarId]

    @DrawableRes
    fun resolveDrawable(avatarId: String?): Int =
        findById(avatarId)?.drawableRes ?: R.drawable.av_01_young_man
}
