package com.example

import com.example.data.TEAM_MEMBERS
import com.example.data.TeamMember
import com.example.data.computeFaceCropTransform
import com.example.data.isValidHttpsTeamUrl
import com.example.data.parseTeamAccentColor
import com.example.i18n.AppStrings
import com.example.ui.theme.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.hypot

class BehindDawakTeamTest {

    @Test
    fun teamMembersContainsExactSixMembersInOrder() {
        assertEquals(6, TEAM_MEMBERS.size)
        assertEquals(
            listOf(
                "mahmoud-waleed",
                "ali-yousef",
                "mona-maher",
                "mohamed-waleed",
                "yara-hesham",
                "aliaa-ibrahim"
            ),
            TEAM_MEMBERS.map { it.id }
        )
    }

    @Test
    fun allTeamMemberPhotoAssetsExistOnDisk() {
        val assetDirCandidates = listOf(
            File("src/main/assets/team"),
            File("app/src/main/assets/team")
        )
        val assetDir = assetDirCandidates.firstOrNull { it.isDirectory }
        assertNotNull("Expected assets/team directory to exist", assetDir)

        TEAM_MEMBERS.forEach { member ->
            val photoFile = File(assetDir, member.photo)
            assertTrue(
                "Photo asset missing for ${member.id}: ${photoFile.path}",
                photoFile.isFile && photoFile.length() > 0L
            )
            assertTrue(
                "Asset URI must target file:///android_asset/team/",
                member.assetUri().startsWith("file:///android_asset/team/")
            )
        }
    }

    @Test
    fun shortRoleLabelsMatchSpecAndFallbackToFullRole() {
        val byId = TEAM_MEMBERS.associateBy { it.id }

        assertEquals("مصمم التطبيق", byId.getValue("mahmoud-waleed").roleShort(AppLanguage.AR))
        assertEquals("App Designer", byId.getValue("mahmoud-waleed").roleShort(AppLanguage.EN))

        assertEquals("مراجع UX/UI", byId.getValue("ali-yousef").roleShort(AppLanguage.AR))
        assertEquals("UX/UI Reviewer", byId.getValue("ali-yousef").roleShort(AppLanguage.EN))

        assertEquals("جمع وتنظيم البيانات", byId.getValue("mona-maher").roleShort(AppLanguage.AR))
        assertEquals("Data Specialist", byId.getValue("mona-maher").roleShort(AppLanguage.EN))
        assertEquals("مسؤولة جمع البيانات وتنظيمها ومراجعتها", byId.getValue("mona-maher").role(AppLanguage.AR))
        assertEquals("Data Collection & Organization Specialist", byId.getValue("mona-maher").role(AppLanguage.EN))

        assertEquals("الصيدلي", byId.getValue("mohamed-waleed").roleShort(AppLanguage.AR))
        assertEquals("Pharmacist", byId.getValue("mohamed-waleed").roleShort(AppLanguage.EN))

        assertEquals("الدعاية والتسويق", byId.getValue("yara-hesham").roleShort(AppLanguage.AR))
        assertEquals("Marketing", byId.getValue("yara-hesham").roleShort(AppLanguage.EN))

        assertEquals("الدعاية والتسويق", byId.getValue("aliaa-ibrahim").roleShort(AppLanguage.AR))
        assertEquals("Marketing", byId.getValue("aliaa-ibrahim").roleShort(AppLanguage.EN))

        val futureMember = TeamMember(
            id = "future-member",
            fullNameAr = "عضو جديد",
            fullNameEn = "New Member",
            roleAr = "دور كامل",
            roleEn = "Full Role",
            bioAr = "نبذة",
            bioEn = "Bio",
            photo = "example.jpg"
        )
        assertEquals("دور كامل", futureMember.roleShort(AppLanguage.AR))
        assertEquals("Full Role", futureMember.roleShort(AppLanguage.EN))
        assertEquals(0.5f, futureMember.faceX, 0.0001f)
        assertEquals(0.4f, futureMember.faceY, 0.0001f)
        assertEquals(0.3f, futureMember.faceW, 0.0001f)
    }

    @Test
    fun faceCropTransformFramesAllSixMembersWithoutEmptySpaceOrBorders() {
        val imageSizes = mapOf(
            "mahmoud-waleed" to (3024f to 4032f),
            "ali-yousef" to (960f to 1280f),
            "mona-maher" to (864f to 1184f),
            "mohamed-waleed" to (1200f to 1600f),
            "yara-hesham" to (827f to 827f),
            "aliaa-ibrahim" to (1578f to 1600f)
        )

        val frames = listOf(200f to 294f, 200f to 200f)

        TEAM_MEMBERS.forEach { member ->
            val (imgW, imgH) = imageSizes.getValue(member.id)
            frames.forEach { (frameW, frameH) ->
                val crop = computeFaceCropTransform(
                    frameWidthPx = frameW,
                    frameHeightPx = frameH,
                    imageWidthPx = imgW,
                    imageHeightPx = imgH,
                    faceX = member.faceX,
                    faceY = member.faceY,
                    faceW = member.faceW,
                    safeMinX = member.safeMinX,
                    safeMaxX = member.safeMaxX,
                    safeCircleRadius = member.safeCircleRadius
                )

                // Never leaves empty space on any edge
                assertTrue("renderWidth >= frameWidth for ${member.id}", crop.renderWidthPx >= frameW - 0.01f)
                assertTrue("renderHeight >= frameHeight for ${member.id}", crop.renderHeightPx >= frameH - 0.01f)
                assertTrue("offsetX <= 0 for ${member.id}", crop.offsetXPx <= 0.01f)
                assertTrue("offsetY <= 0 for ${member.id}", crop.offsetYPx <= 0.01f)
                assertTrue(
                    "right edge covers frame for ${member.id}",
                    crop.offsetXPx + crop.renderWidthPx >= frameW - 0.01f
                )
                assertTrue(
                    "bottom edge covers frame for ${member.id}",
                    crop.offsetYPx + crop.renderHeightPx >= frameH - 0.01f
                )

                val faceScreenX = (crop.offsetXPx + member.faceX * crop.renderWidthPx) / frameW
                val faceScreenY = (crop.offsetYPx + member.faceY * crop.renderHeightPx) / frameH
                val faceScreenW = (member.faceW * crop.renderWidthPx) / frameW

                // Balanced head-shoulders-chest framing: ~30% width (up to ~35% only when edge/circle clamped), centered horizontally, ~33% from top unless image hits bottom edge
                assertEquals("faceScreenX for ${member.id}", 0.50f, faceScreenX, 0.04f)
                assertTrue("faceScreenW >= 0.29 for ${member.id} (was $faceScreenW)", faceScreenW >= 0.29f)
                assertTrue("faceScreenW <= 0.36 for ${member.id} (was $faceScreenW)", faceScreenW <= 0.36f)
                if (member.id != "mona-maher") {
                    assertEquals("faceScreenY for ${member.id}", 0.33f, faceScreenY, 0.02f)
                }

                val u0 = -crop.offsetXPx / crop.renderWidthPx
                val u1 = (frameW - crop.offsetXPx) / crop.renderWidthPx
                val v0 = -crop.offsetYPx / crop.renderHeightPx
                val v1 = (frameH - crop.offsetYPx) / crop.renderHeightPx

                // Yara: stay strictly inside real photo area (outside blurred sidebars at ~0.122 and ~0.878)
                if (member.id == "yara-hesham") {
                    assertTrue("Yara left crop $u0 must stay >= 0.125", u0 >= 0.125f)
                    assertTrue("Yara right crop $u1 must stay <= 0.875", u1 <= 0.875f)
                }

                // Aliaa: pill/circle boundary stays strictly inside circular photo region (radius ~0.456)
                if (member.id == "aliaa-ibrahim") {
                    val cx = 0.5 * (u0 + u1)
                    val du = 0.5 * (u1 - u0)
                    val dv = 0.5 * (v1 - v0)
                    val capRy = minOf(dv, du * (imgW / imgH))
                    val rCap = maxOf(du, capRy)
                    val topDist = hypot(cx - 0.5, (v0 + capRy) - 0.5) + rCap
                    val botDist = hypot(cx - 0.5, (v1 - capRy) - 0.5) + rCap
                    assertTrue("Aliaa top pill dist=$topDist must stay <= 0.456", topDist <= 0.456)
                    assertTrue("Aliaa bot pill dist=$botDist must stay <= 0.456", botDist <= 0.456)
                }
            }
        }
    }

    @Test
    fun faceCropClampsExtremeCoordinatesAndLargeFaceWidthWithoutEmptySpace() {
        val edgeCrop = computeFaceCropTransform(
            frameWidthPx = 200f,
            frameHeightPx = 300f,
            imageWidthPx = 1000f,
            imageHeightPx = 1000f,
            faceX = 0.01f,
            faceY = 0.99f,
            faceW = 0.90f
        )
        assertTrue(edgeCrop.renderWidthPx >= 200f)
        assertTrue(edgeCrop.renderHeightPx >= 300f)
        assertTrue(edgeCrop.offsetXPx <= 0f)
        assertTrue(edgeCrop.offsetYPx <= 0f)
        assertTrue(edgeCrop.offsetXPx + edgeCrop.renderWidthPx >= 200f - 0.01f)
        assertTrue(edgeCrop.offsetYPx + edgeCrop.renderHeightPx >= 300f - 0.01f)
    }

    @Test
    fun socialLinksMatchSpecifiedMembersAndHttpsOnly() {
        val byId = TEAM_MEMBERS.associateBy { it.id }

        listOf("mahmoud-waleed", "ali-yousef", "mona-maher").forEach { id ->
            val m = byId.getValue(id)
            assertTrue("LinkedIn must be valid https for $id", isValidHttpsTeamUrl(m.linkedin))
            assertTrue("Facebook must be valid https for $id", isValidHttpsTeamUrl(m.facebook))
        }

        listOf("mohamed-waleed", "yara-hesham", "aliaa-ibrahim").forEach { id ->
            val m = byId.getValue(id)
            assertNull("LinkedIn must be null for $id", m.linkedin)
            assertTrue("Facebook must be valid https for $id", isValidHttpsTeamUrl(m.facebook))
        }
    }

    @Test
    fun urlValidatorRejectsUnsafeAndBlankUrls() {
        assertTrue(isValidHttpsTeamUrl("https://www.linkedin.com/in/mahmoud-waleed716"))
        assertTrue(isValidHttpsTeamUrl("  https://www.facebook.com/share/1DcCWxh5qU/  "))

        assertFalse(isValidHttpsTeamUrl(null))
        assertFalse(isValidHttpsTeamUrl(""))
        assertFalse(isValidHttpsTeamUrl("   "))
        assertFalse(isValidHttpsTeamUrl("http://example.com"))
        assertFalse(isValidHttpsTeamUrl("javascript:alert(1)"))
        assertFalse(isValidHttpsTeamUrl("file:///etc/passwd"))
        assertFalse(isValidHttpsTeamUrl("https://"))
        assertFalse(isValidHttpsTeamUrl("https:///missing-host"))
        assertFalse(isValidHttpsTeamUrl("https://example.com/with space"))
    }

    @Test
    fun accentColorsAndFirstNameHelpersWork() {
        val cyan = parseTeamAccentColor("#38D5F5")
        assertEquals(0xFF38D5F5.toInt(), cyan.value.shr(32).toInt())

        val fallback = parseTeamAccentColor("not-a-color")
        assertEquals(0xFF258BE8.toInt(), fallback.value.shr(32).toInt())

        val mahmoud = TEAM_MEMBERS.first()
        assertEquals("محمود", mahmoud.firstName(AppLanguage.AR))
        assertEquals("Mahmoud", mahmoud.firstName(AppLanguage.EN))
    }

    @Test
    fun bilingualStringsUseTeamNovaBoltSubtitle() {
        val ar = AppStrings.get(AppLanguage.AR)
        val en = AppStrings.get(AppLanguage.EN)
        assertEquals("وراء دواك", ar.behindDawakMenu)
        assertEquals("Behind Dawak", en.behindDawakMenu)
        assertEquals("Team Nova Bolt", ar.behindDawakSubtitle)
        assertEquals("Team Nova Bolt", en.behindDawakSubtitle)
        assertEquals("Team Nova Bolt", ar.aboutDesignersValue)
        assertEquals("Team Nova Bolt", en.aboutDesignersValue)
        assertEquals("التطبيق", ar.drawerAppGroup)
        assertEquals("App", en.drawerAppGroup)
        assertEquals("الإعدادات", ar.drawerSettingsTitle)
        assertEquals("Settings", en.drawerSettingsTitle)
        assertEquals("اللغة والإشعارات", ar.drawerSettingsSubtitle)
        assertEquals("Language & notifications", en.drawerSettingsSubtitle)
        assertEquals("المظهر", ar.drawerAppearanceTitle)
        assertEquals("Appearance", en.drawerAppearanceTitle)
        assertEquals("الوضع الداكن وكبار السن", ar.drawerAppearanceSubtitle)
        assertEquals("Dark mode & Senior Mode", en.drawerAppearanceSubtitle)
        assertEquals("تكبير الخط والأزرار لقراءة أريح", ar.appearanceSeniorDesc)
        assertEquals("فريق دواك", ar.dawakTeamChip)
        assertEquals("Dawak Team", en.dawakTeamChip)
        assertTrue(ar.behindDawakFooterCopyright.contains("2026"))
        assertTrue(en.behindDawakFooterCopyright.contains("2026"))
    }

    @Test
    fun teamMemberAccountsLinkToTeamMembersAndEnforceFirstLoginPasswordChange() {
        val seeds = com.example.data.TEAM_MEMBER_ACCOUNT_SEEDS
        assertEquals(
            listOf(
                "mahmoud-waleed",
                "ali-yousef",
                "mona-maher",
                "yara-hesham",
                "aliaa-ibrahim"
            ),
            seeds.map { it.memberId }
        )
        assertFalse(
            "Pharmacist owner mohamed-waleed must not be duplicated in team member seeds",
            seeds.any { it.memberId == "mohamed-waleed" }
        )

        for (seed in seeds) {
            val teamMember = TEAM_MEMBERS.first { it.id == seed.memberId }
            val resolvedPhone = seed.resolveIdentifier()
            assertEquals(11, resolvedPhone.length)
            assertTrue(resolvedPhone.startsWith("01"))
            assertEquals(
                seed.identifierHash,
                com.example.util.SecurityUtils.hashPassword(resolvedPhone)
            )
            // Initial password is stored strictly as a 64-char SHA-256 hex digest
            assertEquals(64, seed.initialPasswordHash.length)
            assertTrue(seed.initialPasswordHash.all { it in '0'..'9' || it in 'a'..'f' })

            val seededUser = com.example.data.local.UserEntity(
                id = 100L,
                name = teamMember.fullNameAr,
                identifier = resolvedPhone,
                password = seed.initialPasswordHash,
                role = "member"
            )

            // Resolves exact TeamMember from TEAM_MEMBERS (single source of truth for photo & crop)
            val resolvedMember = com.example.data.findTeamMemberForUser(seededUser)
            assertNotNull("Expected TeamMember match for ${seed.memberId}", resolvedMember)
            assertEquals(teamMember.id, resolvedMember?.id)
            assertEquals(teamMember.photo, resolvedMember?.photo)

            // Bilingual full name resolution from TEAM_MEMBERS
            assertEquals(
                teamMember.fullNameAr,
                com.example.data.resolveUserDisplayName(seededUser, AppLanguage.AR)
            )
            assertEquals(
                teamMember.fullNameEn,
                com.example.data.resolveUserDisplayName(seededUser, AppLanguage.EN)
            )

            // Custom edited name is preserved if member edits their profile name
            val renamedUser = seededUser.copy(name = "Custom Display Name")
            assertEquals(
                "Custom Display Name",
                com.example.data.resolveUserDisplayName(renamedUser, AppLanguage.AR)
            )
            assertEquals(
                "Custom Display Name",
                com.example.data.resolveUserDisplayName(renamedUser, AppLanguage.EN)
            )

            // First-login password change is required while initial temporary password hash is active
            assertTrue(
                "First login must require password change for ${seed.memberId}",
                com.example.data.requiresFirstLoginPasswordChange(seededUser)
            )

            // Once member chooses a new password, requiresFirstLoginPasswordChange becomes false
            val updatedUser = seededUser.copy(
                password = com.example.util.SecurityUtils.hashPassword("newSecurePass2026!")
            )
            assertFalse(
                "Password change gate must clear after updating password for ${seed.memberId}",
                com.example.data.requiresFirstLoginPasswordChange(updatedUser)
            )
        }
    }

    @Test
    fun allSixTeamMembersIncludingOwnerResolveWhileRegularCustomersStayUnchanged() {
        // 1. Pharmacist owner Mohamed Walid Haggag resolves to mohamed-waleed
        val ownerUser = com.example.data.local.UserEntity(
            id = 1L,
            name = com.example.config.PharmacyConfig.OWNER_NAME,
            identifier = com.example.config.PharmacyConfig.OWNER_PHONE,
            password = "hashed_owner_password",
            role = "owner"
        )
        val resolvedOwnerMember = com.example.data.findTeamMemberForUser(ownerUser)
        assertNotNull("Pharmacist owner must resolve as a team member", resolvedOwnerMember)
        assertEquals("mohamed-waleed", resolvedOwnerMember?.id)
        assertEquals("mohamed_waleed.jpeg", resolvedOwnerMember?.photo)
        assertEquals("الصيدلي", resolvedOwnerMember?.roleShort(AppLanguage.AR))
        assertEquals("Pharmacist", resolvedOwnerMember?.roleShort(AppLanguage.EN))
        assertEquals(
            "محمد وليد حجاج",
            com.example.data.resolveUserDisplayName(ownerUser, AppLanguage.AR)
        )
        assertEquals(
            "Mohamed Waleed Hagag",
            com.example.data.resolveUserDisplayName(ownerUser, AppLanguage.EN)
        )
        assertFalse(
            "Owner account must never trigger first-login temporary password gate",
            com.example.data.requiresFirstLoginPasswordChange(ownerUser)
        )

        // 2. Match by member id or phone via findTeamMemberByPhoneOrId for all 6 members
        TEAM_MEMBERS.forEach { member ->
            val byId = com.example.data.findTeamMemberByPhoneOrId(phoneOrId = member.id)
            assertEquals(member.id, byId?.id)
        }
        val byOwnerPhone = com.example.data.findTeamMemberByPhoneOrId(
            phoneOrId = "+20${com.example.config.PharmacyConfig.OWNER_PHONE.removePrefix("0")}"
        )
        assertEquals("mohamed-waleed", byOwnerPhone?.id)

        // 3. Regular customers return null and keep their display name untouched
        val regularCustomer = com.example.data.local.UserEntity(
            id = 42L,
            name = "أحمد كمال",
            identifier = "01122334455",
            password = "customer_password_hash",
            role = "customer"
        )
        assertNull(
            "Regular customer must not match TEAM_MEMBERS",
            com.example.data.findTeamMemberForUser(regularCustomer)
        )
        assertNull(
            "Regular customer phone must not match TEAM_MEMBERS",
            com.example.data.findTeamMemberByPhoneOrId(phoneOrId = regularCustomer.identifier, name = regularCustomer.name)
        )
        assertEquals(
            "أحمد كمال",
            com.example.data.resolveUserDisplayName(regularCustomer, AppLanguage.AR)
        )
        assertEquals(
            "أحمد كمال",
            com.example.data.resolveUserDisplayName(regularCustomer, AppLanguage.EN)
        )
    }
}

