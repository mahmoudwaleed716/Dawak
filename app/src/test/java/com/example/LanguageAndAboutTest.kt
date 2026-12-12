package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.UserPreferences
import com.example.i18n.AppStrings
import com.example.ui.PharmacyViewModel
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageAndAboutTest {

    @Test
    fun `default language on fresh launch is Arabic and persists user choice`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = UserPreferences(app)

        // Fresh launch has no saved preference -> must default to Arabic
        assertEquals(AppLanguage.AR, prefs.language.first())

        val viewModel = PharmacyViewModel(app)
        assertEquals(AppLanguage.AR, viewModel.language.value)

        // Toggle to English and verify persistence
        viewModel.toggleLanguage()
        val deadline = System.currentTimeMillis() + 5_000L
        while (viewModel.language.value != AppLanguage.EN && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(30)
        }
        assertEquals(AppLanguage.EN, viewModel.language.value)
        assertEquals(AppLanguage.EN, prefs.language.first())

        // Switch back to Arabic and verify persistence
        viewModel.setLanguage(AppLanguage.AR)
        val deadline2 = System.currentTimeMillis() + 5_000L
        while (viewModel.language.value != AppLanguage.AR && System.currentTimeMillis() < deadline2) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(30)
        }
        assertEquals(AppLanguage.AR, prefs.language.first())
    }

    @Test
    fun `about dialog strings and language toggle target labels match specification`() {
        val ar = AppStrings.get(AppLanguage.AR)
        val en = AppStrings.get(AppLanguage.EN)

        // Toggle target label: when AR -> "English", when EN -> "العربية"
        assertEquals("English", ar.switchToLanguage)
        assertEquals("العربية", en.switchToLanguage)

        // About Dawak Pharmacy English copy
        assertEquals("About Dawak Pharmacy", en.aboutAppTitle)
        assertEquals("Pharmacy owner", en.aboutOwnerLabel)
        assertEquals("Dr. Aya Matawa", en.aboutOwnerValue)
        assertEquals("Pharmacist", en.aboutPharmacistTitle)
        assertEquals("Mohamed Walid Haggag", en.aboutPharmacistValue)
        assertEquals("Pharmacy location", en.aboutLocationLabel)
        assertEquals("Shebin El Kom - Kafr El Maslaha", en.pharmacyLocationLabel)
        assertEquals("App designers", en.aboutDesignersLabel)
        assertEquals("Team Nova Bolt", en.aboutDesignersValue)
        assertEquals("Medicines · Skincare · Home nursing · Medical services", en.aboutServicesLine)
        assertEquals("Close", en.close)

        // About Dawak Pharmacy Arabic copy
        assertEquals("عن صيدلية دواك", ar.aboutAppTitle)
        assertEquals("صاحبة الصيدلية", ar.aboutOwnerLabel)
        assertEquals("د. آية مطاوع", ar.aboutOwnerValue)
        assertEquals("الصيدلي", ar.aboutPharmacistTitle)
        assertEquals("محمد وليد حجاج", ar.aboutPharmacistValue)
        assertEquals("موقع الصيدلية", ar.aboutLocationLabel)
        assertEquals("شبين الكوم - كفر المصلحة", ar.pharmacyLocationLabel)
        assertEquals("مصممو التطبيق", ar.aboutDesignersLabel)
        assertEquals("Team Nova Bolt", ar.aboutDesignersValue)
        assertEquals("أدوية · عناية بالبشرة · تمريض منزلي · خدمات طبية", ar.aboutServicesLine)
        assertEquals("إغلاق", ar.close)

        // Bottom navigation bar labels in Arabic and English
        assertEquals("الرئيسية", ar.navHome)
        assertEquals("الأدوية", ar.navMedicines)
        assertEquals("العناية", ar.navSkincare)
        assertEquals("الطلبات", ar.navOrders)
        assertEquals("الخدمات", ar.navServices)

        assertEquals("Home", en.navHome)
        assertEquals("Medicines", en.navMedicines)
        assertEquals("Skincare", en.navSkincare)
        assertEquals("Orders", en.navOrders)
        assertEquals("Services", en.navServices)
    }

    @Test
    fun `side menu bilingual strings match Dawak spelling and labels`() {
        val ar = AppStrings.get(AppLanguage.AR)
        val en = AppStrings.get(AppLanguage.EN)

        assertEquals("إعدادات التطبيق", ar.appSettingsGroup)
        assertEquals("المساعدة والمعلومات", ar.helpAndInfoGroup)
        assertEquals("أدوات الصيدلي", ar.pharmacistToolsGroup)
        assertEquals("حساب موثّق", ar.verifiedAccount)
        assertEquals("عن دواك", ar.aboutDawakMenu)
        assertEquals("تواصل معنا", ar.contactUs)
        assertEquals("سياسة الخصوصية", ar.privacyPolicy)
        assertEquals("شبين الكوم - كفر المصلحة", ar.pharmacyLocationLabel)
        assertEquals(3, ar.privacyPolicySections.size)

        assertEquals("App settings", en.appSettingsGroup)
        assertEquals("Help and information", en.helpAndInfoGroup)
        assertEquals("Pharmacist tools", en.pharmacistToolsGroup)
        assertEquals("Verified account", en.verifiedAccount)
        assertEquals("About Dawak", en.aboutDawakMenu)
        assertEquals("Contact us", en.contactUs)
        assertEquals("Privacy policy", en.privacyPolicy)
        assertEquals("Shebin El Kom - Kafr El Maslaha", en.pharmacyLocationLabel)
        assertEquals(3, en.privacyPolicySections.size)
    }
}
