package com.example.i18n

import com.example.config.PharmacyConfig
import com.example.ui.theme.AppLanguage

interface Strings {
    val pharmacyName: String
    val tagline: String
    // Bottom Nav
    val navHome: String
    val navMedicines: String
    val navSkincare: String
    val navOrders: String
    val navServices: String
    // Top bar & settings
    val searchHint: String
    val account: String
    val ownerDashboard: String
    val switchLanguage: String
    val themeSystem: String
    val themeSystemDesc: String
    val themeLight: String
    val themeLightDesc: String
    val themeDark: String
    val themeDarkDesc: String
    val currency: String
    val backgroundEffects: String
    val emergencyMenu: String
    val emergencyNumbersTitle: String
    // Home
    val specialOffers: String
    val quickCategories: String
    val uploadPrescription: String
    val uploadPrescriptionSub: String
    val termsAndConditions: String
    val userGuide: String
    val leafletTagline: String
    val lastUpdatedLabel: String
    val gotItAction: String
    val leafletPlaceholderSection: String
    val leafletPlaceholderBody: String
    val prescriptionHeaderTitle: String
    val prescriptionSubtitle: String
    val prescriptionLastUpdated: String
    val prescriptionStampApproved: String
    val prescriptionSignButton: String
    val prescriptionFooterInquiry: String
    val term1Title: String
    val term1Body: String
    val term2Title: String
    val term2Body: String
    val term3Title: String
    val term3Body: String
    val term4Title: String
    val term4Body: String
    val term5Title: String
    val term5Body: String
    val term6Title: String
    val term6Body: String
    val term7Title: String
    val term7Body: String
    val selectRxImage: String
    val rxAttached: String
    val rxNotesHint: String
    val submitRxOrder: String
    val rxSubmittedToast: String
    val healthTips: String
    val viewAll: String
    val medicalDisclaimerTitle: String
    val medicalDisclaimerBody: String
    // Catalog
    val allCategories: String
    val periodAll: String
    val inStockOnly: String
    val available: String
    val lowStock: String
    val outOfStock: String
    val addToCart: String
    val addedToCart: String
    val noProductsFound: String
    val skinTypeLabel: String
    val skinAll: String
    val skinOily: String
    val skinDry: String
    val skinSensitive: String
    val skinCombination: String
    val skinAcne: String
    val allSubcategories: String
    val sortLabel: String
    val sortByTitle: String
    val sortDefault: String
    val sortNameAsc: String
    val sortNameDesc: String
    val sortPriceAsc: String
    val sortPriceDesc: String
    val searchMedicinesHint: String
    val searchSkincareHint: String
    val productCountFormat: String
    val singleProductCount: String
    val filterAction: String
    val availableOnlyLabel: String
    val dosageFormFilterLabel: String
    val subTypeLabel: String
    val priceRangeLabel: String
    val showResultsFormat: String
    val resetFiltersAction: String
    val noProductsMatchChoices: String
    val removeFilterDesc: String
    val showingRangeFormat: String
    val previousPage: String
    val nextPage: String
    val viewAllResultsInCatalog: String
    // Product Detail
    val productDetails: String
    val activeIngredient: String
    val dosageForm: String
    val strengthSize: String
    val manufacturer: String
    val barcode: String
    val description: String
    val usageInstructions: String
    val skincareTipsTitle: String
    val quantity: String
    val additionalDetails: String
    // Orders & Cart
    val cartTab: String
    val trackingTab: String
    val emptyCartTitle: String
    val emptyCartSub: String
    val browseMedicines: String
    val subtotal: String
    val deliveryFee: String
    val freeDelivery: String
    val total: String
    val checkoutDetails: String
    val fullName: String
    val fullNameHint: String
    val phoneLabel: String
    val phoneHint: String
    val deliveryAddress: String
    val deliveryAddressLabel: String
    val savedAddresses: String
    val paymentMethod: String
    val cashOnDelivery: String
    val cardOnDelivery: String
    val placeOrder: String
    val orderPlacedToast: String
    val orderTracking: String
    val orderHistory: String
    val reorder: String
    val stepReceived: String
    val stepPreparing: String
    val stepOutForDelivery: String
    val stepDelivered: String
    val noOrdersYet: String
    val trackOrder: String
    val viewOrderDetails: String
    val estDeliveryLabel: String
    val estDeliveryMinutes: String
    // How to Order Guide (empty orders state)
    val howToOrderTitle: String
    val howToOrderSubtitle: String
    val howToOrderStep1Title: String
    val howToOrderStep1Desc: String
    val howToOrderStep2Title: String
    val howToOrderStep2Desc: String
    val howToOrderStep3Title: String
    val howToOrderStep3Desc: String
    val howToOrderStep4Title: String
    val howToOrderStep4Desc: String
    val startShopping: String
    // Medical Services
    val medicalServicesTitle: String
    val medicalServicesSub: String
    val bookService: String
    val myBookings: String
    val preferredDate: String
    val preferredTime: String
    val preferredTimeLabel: String
    val notesOptional: String
    val prescriptionNotesLabel: String
    val confirmBooking: String
    val bookingConfirmedToast: String
    val statusPending: String
    val statusAccepted: String
    val statusProposed: String
    val statusDeclined: String
    val statusConfirmed: String
    val statusCompleted: String
    val statusCancelled: String
    val bookingRequestDisclaimer: String
    val quickToday: String
    val quickTomorrow: String
    val quickThisWeek: String
    val pickDate: String
    val pickTime: String
    val alternativeTimeOptional: String
    val addAlternativeTime: String
    val clearAlternativeTime: String
    val bookingRequestSentTitle: String
    val bookingRequestSummaryTitle: String
    val viewMyBookings: String
    val errInvalidName: String
    val errInvalidPhone: String
    val errPastDateTime: String
    val errPastAltTime: String
    val errUnauthorizedOwnerAction: String
    val offlineSavedNote: String
    val bookingRequestsTab: String
    val newBookingRequestsBanner: String
    val requestedDateTime: String
    val proposedDateTime: String
    val confirmedDateTime: String
    val createdAtLabel: String
    val pharmacistMessageLabel: String
    val acceptTimeAction: String
    val suggestAnotherTimeAction: String
    val declineAction: String
    val markCompletedAction: String
    val cancelBookingAction: String
    val callCustomer: String
    val whatsAppCustomer: String
    val optionalMessageHint: String
    val presetAvailableAtThisTime: String
    val declineReasonHint: String
    val acceptProposedTime: String
    val suggestAnotherTimeAgain: String
    val addToCalendar: String
    val noCalendarAppFound: String
    val reminderScheduledNote: String
    val customerNoteOptional: String
    val noBookingsTitle: String
    val noBookingsSub: String
    val filterAll: String
    val filterHistory: String
    val proposedTimeToast: String
    val bookingAcceptedToast: String
    val bookingDeclinedToast: String
    val bookingCancelledToast: String
    val pharmacistProposedNotif: String
    val pharmacistAcceptedNotif: String
    val pharmacistDeclinedNotif: String
    val customerCounterProposedNotif: String
    val servicesHeroBadge: String
    val servicesHeroSubtitle: String
    val servicesBpmUnit: String
    val servicesPillInPharmacy: String
    val servicesPillAtHome: String
    val servicesPillQuickBooking: String
    val servicesFilterAll: String
    val servicesFilterMeasurements: String
    val servicesFilterInjections: String
    val servicesFilterNursing: String
    val servicesChatAvailableNowFree: String
    val servicesChatStartShort: String
    val servicesAvailableSectionTitle: String
    val servicesBookShort: String
    // Auth & Account
    val customerPortal: String
    val ownerPortal: String
    val login: String
    val signUp: String
    val emailOrPhone: String
    val password: String
    val demoOwnerNote: String
    val fillDemoCredentials: String
    val invalidCredentials: String
    val authPhoneNotRegistered: String
    val authWrongPassword: String
    val authConnectionError: String
    val logout: String
    val profile: String
    val editProfileAction: String
    val editProfileTitle: String
    val noAddressAddedYet: String
    val deliveryAddressesTitle: String
    val defaultAddressBadge: String
    val setAsDefault: String
    val editAddress: String
    val saveChanges: String
    val profileUpdatedToast: String
    val addAddress: String
    val newAddressHint: String
    val save: String
    val cancel: String
    val delete: String
    // Owner Dashboard
    val overviewTab: String
    val manageOrdersTab: String
    val inventoryTab: String
    val productImagesTab: String
    val importExcelTab: String
    val ownerSectionsTitle: String
    val ownerChatsSectionTitle: String
    val salesAndReportsTab: String
    val today: String
    val thisWeek: String
    val thisMonth: String
    val allTime: String
    val totalSales: String
    val totalOrders: String
    val revenueLabel: String
    val lowStockAlerts: String
    val salesOverTime: String
    val topMedicines: String
    val top10Requested: String
    val incomingBookings: String
    val updateStatus: String
    val addProduct: String
    val editProduct: String
    val stockQty: String
    val priceLabel: String
    val sectionLabel: String
    val medicineSection: String
    val skincareSection: String
    val restockPlus20: String
    // Catalog Cleanup Report
    val cleanupReportTitle: String
    val totalMedicinesLabel: String
    val totalSkincareLabel: String
    val duplicatesRemovedLabel: String
    val missingPriceOrImageLabel: String
    val missingPriceCountFormat: String
    val missingImageCountFormat: String
    val runCleanupAction: String
    val cleanupCompleteToast: String
    // Excel Import
    val importTitle: String
    val importSubtitle: String
    val pickFilesBtn: String
    val importBundledCsvs: String
    val columnMapping: String
    val previewFirst20: String
    val previewTitle: String
    val validRows: String
    val invalidRows: String
    val newRowsLabel: String
    val duplicateRowsLabel: String
    val skippedRowsLabel: String
    val previewFilterAll: String
    val previewFilterNew: String
    val previewFilterDuplicates: String
    val previewFilterInvalid: String
    val willUpdateBadge: String
    val willInsertBadge: String
    val duplicateInFileBadge: String
    val sheetsDetectedFormat: String
    val importProgressFormat: String
    val retryResumeImport: String
    val importBatchErrorFormat: String
    val dbVerificationFormat: String
    val updateExistingToggle: String
    val updateExistingDesc: String
    val runImportBtn: String
    val importCompleteToast: String
    // Product Images Manager
    val aiImageFinder: String
    val aiImageFinderSub: String
    val foundTab: String
    val missingTab: String
    val needsReviewTab: String
    val fetchMissingImages: String
    val pauseFetching: String
    val resumeFetching: String
    val pausedStatus: String
    val imagesFoundProgressFormat: String
    val imageReviewNote: String
    val approveImage: String
    val removeImage: String
    val searchAgain: String
    val pasteImageUrl: String
    val replaceUpload: String
    val customSearchQuery: String
    val enterImageUrlHint: String
    val sourcePageLabel: String
    val confidenceLabel: String
    val searchingImages: String
    val invalidImageUrlToast: String
    val noImagesInCategory: String
    val searchBack: String
    // Settings & About
    val appearanceSettings: String
    val languageLabel: String
    val aboutAppTitle: String
    val aboutAppBody: String
    val aboutOwnerLabel: String
    val aboutOwnerValue: String
    val aboutPharmacistLabel: String
    val aboutPharmacistTitle: String
    val aboutPharmacistValue: String
    val aboutLocationLabel: String
    val aboutDesignersLabel: String
    val aboutDesignersValue: String
    val aboutServicesLine: String
    val appVersionLabel: String
    val orderReceiptTitle: String
    // Side Navigation Drawer
    val menu: String
    val drawerManagementTitle: String
    val cart: String
    val loginOrCreateAccount: String
    val quickLinks: String
    val aboutDawak: String
    val importProducts: String
    val importReviewTitle: String
    val importReviewTotalRows: String
    val importReviewNew: String
    val importReviewPriceUpdated: String
    val importReviewDuplicates: String
    val importReviewRejected: String
    val importPreviewFirst20: String
    val importReportAdded: String
    val importReportUpdated: String
    val importReportFailed: String
    val importFailedRowsTitle: String
    val downloadFailedCsv: String
    val quotaOrPermissionError: String
    val yourPharmacist: String
    val close: String
    val switchToLanguage: String
    val tapToToggle: String
    val alreadyHaveAccount: String
    val newToDawak: String
    val showPassword: String
    val hidePassword: String
    // Side Menu Redesign
    val appSettingsGroup: String
    val helpAndInfoGroup: String
    val pharmacistToolsGroup: String
    val verifiedAccount: String
    val guestUserLabel: String
    val guestSubtitle: String
    val signInCreateAccountCta: String
    val aboutDawakMenu: String
    val contactUs: String
    val privacyPolicy: String
    val tapToCall: String
    val pharmacyLocationLabel: String
    val privacyPolicyTitle: String
    val privacyPolicySections: List<Pair<String, String>>
    val activeStatusBadge: String
    // Profile Photo & Pharmacy Avatar System
    val chooseAvatarSectionTitle: String
    val chooseAvatarSectionSubtitle: String
    val personalPhotoTitle: String
    val uploadFromGallery: String
    val takeCameraPhoto: String
    val replacePhoto: String
    val deletePhoto: String
    val savePhotoAction: String
    val saveAvatarAction: String
    val restoreDefaultAvatar: String
    val adjustPhotoTitle: String
    val adjustPhotoHint: String
    val zoomLabel: String
    val resetCropAction: String
    val activeSourcePhoto: String
    val activeSourceAvatar: String
    val activeSourceDefault: String
    val usePersonalPhotoInstead: String
    val savedPhotoPreservedNote: String
    val pendingPreviewHint: String
    val photoSavedToast: String
    val photoDeletedToast: String
    val avatarSavedToast: String
    val defaultAvatarRestoredToast: String
    val photoErrUnsupportedFormat: String
    val photoErrTooLarge: String
    val photoErrReadFailed: String
    val photoErrSaveFailed: String
    val photoErrCameraDenied: String
    val photoErrCameraUnavailable: String
    val avatarYoungMan: String
    val avatarYoungWoman: String
    val avatarBeardedMan: String
    val avatarHijabWoman: String
    val avatarOlderMan: String
    val avatarOlderWoman: String
    val avatarBoyTeen: String
    val avatarGirlTeen: String
    // Shared Form Fields & Validation
    val optionalTag: String
    val addAlternativeDateAction: String
    val submittingLabel: String
    val errRequiredField: String
    val errInvalidPhoneEgyptian: String
    val errInvalidAddress: String
    val errPasswordTooShort: String
    val errInvalidPrice: String
    val errInvalidStock: String
    val phoneHintEgyptian: String
    val notesFieldHint: String
    // My Health | صحتي Module
    val myHealthTitle: String
    val myHealthGroupTitle: String
    val myHealthMedicationsItem: String
    val myHealthDoseScheduleItem: String
    val myHealthRefillsItem: String
    val myHealthProfileItem: String
    val dailyTrackingItem: String
    val womenHealthItem: String
    val comingSoon: String
    val bloodSugarTitle: String
    val bloodPressureTitle: String
    val fastingContext: String
    val postMealContext: String
    val bedtimeContext: String
    val randomContext: String
    val systolicLabel: String
    val diastolicLabel: String
    val pulseLabel: String
    val addReadingAction: String
    val averageLabel: String
    val last7DaysLabel: String
    val last30DaysLabel: String
    val sugarWarningCard: String
    val bpWarningCard: String
    val healthDisclaimerNote: String
    val myHealthHomeEmptySubtitle: String
    val myHealthAuthGateTitle: String
    val myHealthAuthGateBody: String
    val myHealthAuthGateCta: String
    val myHealthConsentTitle: String
    val myHealthConsentBody: String
    val myHealthConsentCta: String
    val addMedicationAction: String
    val editMedicationTitle: String
    val activeMedicationsTitle: String
    val pausedMedicationsTitle: String
    val nextDoseTitle: String
    val takenAction: String
    val logAsNeededDose: String
    val skipAction: String
    val snoozeAction: String
    val markPastTakenAction: String
    val doseMarkedTakenToast: String
    val doseSkippedToast: String
    val doseSnoozedToast: String
    val lowStockStripTitle: String
    val reorderRefillAction: String
    val receivedRefillAction: String
    val callPharmacyAction: String
    val noMedicationsTitle: String
    val noMedicationsBody: String
    val noScheduleDosesToday: String
    val noRefillsNeededTitle: String
    val noRefillsNeededBody: String
    val stepSearchAndForm: String
    val stepDoseAndSchedule: String
    val stepSupplyAndReminders: String
    val searchCatalogOrManualHint: String
    val medicationNameLabel: String
    val strengthLabel: String
    val activeIngredientLabel: String
    val dosageFormLabel: String
    val doseAmountLabel: String
    val doseUnitLabel: String
    val frequencyLabel: String
    val freqOnceDaily: String
    val freqTwiceDaily: String
    val freqThreeTimes: String
    val freqEveryXHours: String
    val freqSpecificDays: String
    val freqAsNeeded: String
    val everyHoursFormat: String
    val mealRelationLabel: String
    val mealBefore: String
    val mealWith: String
    val mealAfter: String
    val mealEmptyStomach: String
    val mealAnytime: String
    val remainingQtyLabel: String
    val alertWhenDaysLeftLabel: String
    val startDateLabel: String
    val endDateLabel: String
    val remindersToggleLabel: String
    val allergyConflictTitle: String
    val allergyConflictBody: String
    val allergyConflictSaveAnyway: String
    val allergyConflictGoBack: String
    val saveMedicationAction: String
    val medicationSavedToast: String
    val pauseMedicationAction: String
    val resumeMedicationAction: String
    val deleteMedicationAction: String
    val deleteMedicationConfirm: String
    val medicationPausedToast: String
    val medicationResumedToast: String
    val medicationDeletedToast: String
    val weeklyAdherenceTitle: String
    val todayPeriodMorning: String
    val todayPeriodNoon: String
    val todayPeriodEvening: String
    val todayPeriodNight: String
    val statusUpcoming: String
    val statusDoseTaken: String
    val statusMissed: String
    val statusSkipped: String
    val statusSnoozed: String
    val daysLeftFormat: String
    val chronicConditionsTitle: String
    val allergiesTitle: String
    val searchAllergyHint: String
    val customConditionOrAllergyHint: String
    val healthNotesLabel: String
    val saveHealthProfileAction: String
    val healthProfileSavedToast: String
    val myHealthMedicalDisclaimer: String
    val reminderPreferencesTitle: String
    val followUpReminderLabel: String
    val defaultSnoozeLabel: String
    val quietHoursLabel: String
    val missedGraceLabel: String
    val soundVibrationLabel: String
    val privateNotificationLabel: String
    val privateNotificationDesc: String
    val permissionRationaleTitle: String
    val permissionRationaleBody: String
    val permissionGrantAction: String
    val exactAlarmWarning: String
    val exactAlarmSettingsAction: String
    val deleteAllHealthDataAction: String
    val deleteAllHealthDataTitle: String
    val deleteAllHealthDataConfirm: String
    val deleteAllHealthDataDoneToast: String
    val productNotInCatalogForReorder: String
    val reorderAddedToCartToast: String
    val refillReceivedToast: String
    val retryAction: String
    // Phase 4: Pharmacist Chat (Service card + Patient chat)
    val chatWithPharmacistTitle: String
    val chatWithPharmacistDesc: String
    val chatFreeLabel: String
    val startChatAction: String
    val chatLoginRequiredTitle: String
    val chatLoginRequiredBody: String
    val chatConnectGoogleTitle: String
    val chatConnectGoogleBody: String
    val chatConnectGoogleAction: String
    val chatMissingInfoBannerTitle: String
    val chatMissingInfoNamePlaceholder: String
    val chatMissingInfoPhonePlaceholder: String
    val chatMissingInfoSaveAction: String
    val chatMissingInfoSavedToast: String
    val chatMissingInfoInvalidError: String
    val chatPharmacistStatus: String
    val chatEmergencyNotice: String
    val chatOpenEmergencyAction: String
    val chatMedicalDisclaimer: String
    val chatDeleteConversationAction: String
    val chatDeleteConfirmTitle: String
    val chatDeleteConfirmBody: String
    val chatDeletedToast: String
    val chatEmptyTitle: String
    val chatEmptyBody: String
    val chatSuggestionMedicine: String
    val chatSuggestionSideEffects: String
    val chatSuggestionAlternative: String
    val chatInputPlaceholder: String
    val chatSendAction: String
    val chatAttachAction: String
    val chatMicAction: String
    val chatToday: String
    val chatYesterday: String
    val chatLoadOlder: String
    val chatSendingStatus: String
    val chatFailedStatus: String
    val chatOfflineQueuedNote: String
    val chatRateLimitError: String
    val chatMoreOptions: String
    val chatDismissNotice: String
    // Phase 5: Chat Media (Photos & Voice Notes)
    val chatPhotoPreviewLabel: String
    val chatVoicePreviewLabel: String
    val chatChooseGallery: String
    val chatTakePhoto: String
    val chatAttachPhotoTitle: String
    val chatAddCaptionHint: String
    val chatSendPhotoAction: String
    val chatHoldToRecord: String
    val chatSlideToCancel: String
    val chatRecordingCancelled: String
    val chatVoiceTooShort: String
    val chatMaxVoiceDurationNote: String
    val chatCompressingPhoto: String
    val chatPhotoError: String
    val chatVoiceError: String
    val chatCameraRationaleTitle: String
    val chatCameraRationaleBody: String
    val chatMicRationaleTitle: String
    val chatMicRationaleBody: String
    val chatPermissionAllowAction: String
    val chatPermissionDeniedTitle: String
    val chatCameraDeniedBody: String
    val chatMicDeniedBody: String
    val chatOpenSettingsAction: String
    val chatPlayVoiceDesc: String
    val chatPauseVoiceDesc: String
    val chatCloseImageViewerDesc: String
    // Phase 6: Pharmacist Inbox & Chat
    val chatPatientChatsTitle: String
    val chatSearchPatientsHint: String
    val chatFilterAll: String
    val chatFilterUnread: String
    val chatFilterResolved: String
    val chatCopyNumberAction: String
    val chatNumberCopiedToast: String
    val chatMarkResolvedAction: String
    val chatReopenAction: String
    val chatStatusResolved: String
    val chatStatusOpen: String
    val chatNoConversationsYet: String
    val chatNoConversationsSub: String
    val chatNoMatchingConversations: String
    val chatPharmacistGoogleGateTitle: String
    val chatPharmacistGoogleGateBody: String
    val chatResolvedToast: String
    val chatReopenedToast: String
    val chatPatientPhoneLabel: String
    // Chat redesign: files, unlimited voice recorder, playback speed, silent session
    val chatAttachTitle: String
    val chatChooseFile: String
    val chatFilePreviewLabel: String
    val chatFileTooLargeError: String
    val chatFileError: String
    val chatPreparingFile: String
    val chatDownloadOpenFile: String
    val chatDownloadingFile: String
    val chatOpenFileError: String
    val chatPauseRecordingDesc: String
    val chatResumeRecordingDesc: String
    val chatCancelRecordingDesc: String
    val chatSendVoiceDesc: String
    val chatRecordingPausedLabel: String
    val chatPlaybackSpeedDesc: String
    val chatConnectingStatus: String
    val chatSessionErrorNote: String
    val chatStorageNotEnabledError: String
    val chatStoragePermissionError: String
    val chatStorageNetworkError: String
    val chatStorageRejectedError: String
    val chatVoiceSendFailedWithCode: String
    val chatMarkUnreadAction: String
    val chatMarkReadAction: String
    val chatMarkedUnreadToast: String
    val chatMarkedReadToast: String
    val chatScrollToBottomDesc: String
    val chatReleaseToSend: String
    val chatReleaseToCancel: String
    // Chat message actions: swipe-to-reply & delete for everyone
    val chatReplyAction: String
    val chatDeleteForEveryoneAction: String
    val chatDeleteMessageTitle: String
    val chatDeleteMessageBody: String
    val chatMessageDeletedPlaceholder: String
    val chatMessageDeletedToast: String
    val chatDeleteMessageFailedToast: String
    val chatReplyingToLabel: String
    val chatCancelReplyDesc: String
    val chatYouLabel: String
    val chatOriginalMessageNotFoundToast: String
    // Chat personalization: wallpaper & bubble color themes
    val chatWallpaperMenuAction: String
    val chatPersonalizeTitle: String
    val chatWallpaperSectionTitle: String
    val chatBubbleThemeSectionTitle: String
    val chatChooseFromGallery: String
    val chatCustomWallpaperLabel: String
    val chatWallpaperRoyalMedical: String
    val chatWallpaperCapsules: String
    val chatWallpaperBotanical: String
    val chatWallpaperWaves: String
    val chatWallpaperCrystal: String
    val chatThemeRoyalBlue: String
    val chatThemeClinicalTeal: String
    val chatThemeDeepIndigo: String
    val chatThemeEmeraldCare: String
    val chatThemeRoyalViolet: String
    val chatWallpaperUpdatedToast: String
    val chatWallpaperErrorToast: String
    val chatCompressingWallpaper: String
    val chatPreviewReceivedSample: String
    val chatPreviewSentSample: String
    val chatAttachUnavailableMessage: String
    val chatGalleryUnavailableError: String
    val chatCameraUnavailableError: String
    val chatFilePickerUnavailableError: String
    // Wellness Notifications & Senior Mode
    val notificationsSettingsGroup: String
    val notifMedicationRemindersTitle: String
    val notifMedicationRemindersSub: String
    val notifDailyTipTitle: String
    val notifDailyTipSub: String
    val notifDailyTipTimeLabel: String
    val notifWaterReminderTitle: String
    val notifWaterReminderSub: String
    val notifWaterWindowLabel: String
    val notifWaterStartLabel: String
    val notifWaterEndLabel: String
    val notifPickTimeTitle: String
    val notifPickWaterHoursTitle: String
    val notifSchedulePreviewLabel: String
    val notifMedLoginRequired: String
    val seniorModeTitle: String
    val seniorModeSubOn: String
    val seniorModeSubOff: String
    // Behind Dawak | وراء دواك
    val behindDawakMenu: String
    val behindDawakTopBarTitle: String
    val behindDawakSubtitle: String
    val behindDawakEmptyState: String
    val behindDawakFooterCopyright: String
    val behindDawakLinkedinLabel: String
    val behindDawakFacebookLabel: String
    val behindDawakPrevMemberDesc: String
    val behindDawakNextMemberDesc: String
    val behindDawakOpenLinkError: String
    val drawerAppGroup: String
    val drawerSettingsTitle: String
    val drawerSettingsSubtitle: String
    val drawerAppearanceTitle: String
    val drawerAppearanceSubtitle: String
    val drawerVisualQualityTitle: String
    val visualQualityAutoTitle: String
    val visualQualityAutoDesc: String
    val visualQualityHighTitle: String
    val visualQualityHighDesc: String
    val visualQualityMediumTitle: String
    val visualQualityMediumDesc: String
    val visualQualityLowTitle: String
    val visualQualityLowDesc: String
    val visualQualityHelperNote: String
    val pharmacistServiceNotificationTitle: String
    val batteryOptDialogTitle: String
    val batteryOptDialogMessage: String
    val batteryOptOpenSettings: String
    val batteryOptLater: String
    val loadMoreItemsAction: String
    val appearanceThemeSection: String
    val appearanceSeniorDesc: String
    val settingsLanguageSection: String
    val dawakTeamChip: String
    val accountAlreadyExistsError: String
    val firstLoginChangePasswordTitle: String
    val firstLoginChangePasswordSubtitle: String
    val newPasswordLabel: String
    val confirmNewPasswordLabel: String
    val saveNewPasswordButton: String
    val errPasswordMismatch: String
    val errNewPasswordSameAsTemp: String
    val passwordChangedSuccessToast: String
    // Featured Offers & Pharmacist Promotions Manager
    val featuredOffersTitle: String
    val managePromotionsTab: String
    val managePromotionsSub: String
    val addPromotionAction: String
    val editPromotionTitle: String
    val promotionTitleLabel: String
    val promotionPriceLabel: String
    val promotionOldPriceLabel: String
    val promotionBadgeLabel: String
    val promotionLinkProductLabel: String
    val promotionPickFromInventory: String
    val promotionUnlinkProduct: String
    val promotionNoProductLinked: String
    val promotionCustomImageLabel: String
    val promotionActiveLabel: String
    val promotionInactiveBadge: String
    val promotionMoveUpDesc: String
    val promotionMoveDownDesc: String
    val promotionSavedToast: String
    val promotionDeletedToast: String
    val noPromotionsYet: String
    val shopOfferAction: String
    // Prescriptions Upload & Pharmacist Prescriptions Management
    val rxLoginRequiredMessage: String
    val rxLoginRequiredButton: String
    val rxChooseFromGallery: String
    val rxTakePhotoCamera: String
    val rxChangePhoto: String
    val rxRemovePhoto: String
    val rxMissingAddressNotice: String
    val rxOpenAccountToAddAddress: String
    val rxSendingProgress: String
    val rxSubmitFailedError: String
    val rxFileTooLargeError: String
    val rxRetrySend: String
    val ownerPrescriptionsSectionTitle: String
    val rxStatusNew: String
    val rxStatusReviewing: String
    val rxStatusReady: String
    val rxStatusDelivered: String
    val rxCardTitle: String
    val rxNoNotesProvided: String
    val rxCustomerDetailsTitle: String
    val rxChangeStatusTitle: String
    val rxOpenPatientChatAction: String
    val rxTapToZoomHint: String
    val rxEmptyListTitle: String
    val rxEmptyListSub: String
    val rxStatusUpdatedToast: String
    val genderLabel: String
    val male: String
    val female: String
    val errSelectGender: String
    val missingGenderDialogTitle: String
    val missingGenderDialogDesc: String
    // My Medicines (Favorites)
    val myMedicinesMenu: String
    val myMedicinesSubtitle: String
    val myMedicinesSearchHint: String
    val myMedicinesEmptyTitle: String
    val myMedicinesEmptySub: String
    val myMedicinesNoSearchResults: String
    val myMedicinesBrowseAction: String
    val myMedicinesAddedToast: String
    val myMedicinesRemovedToast: String
    val myMedicinesRemoveAction: String
    val myMedicinesFavoriteDesc: String
    val myMedicinesUnfavoriteDesc: String
    val myMedicinesCloudSyncTitle: String
    val myMedicinesCloudSyncSub: String
    val myMedicinesCloudSyncedBadge: String
    val myMedicinesSignInGoogle: String
    val myMedicinesCountFormat: String
    // Phase 11: Simple Order Handling (Delivery / Pickup)
    val fulfillmentTitle: String
    val fulfillmentHomeDelivery: String
    val fulfillmentHomeDeliverySub: String
    val fulfillmentPharmacyPickup: String
    val fulfillmentPharmacyPickupSub: String
    val fulfillmentConfirmOrder: String
    val fulfillmentNoAddressPrompt: String
    val fulfillmentUsingSavedAddress: String
    val fulfillmentLabel: String
    val fulfillmentItemsTitle: String
    val orderWaitingPharmacy: String
    val pharmacistBtnDelivery: String
    val pharmacistBtnPickup: String
    val orderStatusOnTheWay: String
    val orderStatusReadyForPickup: String
    val orderNotifTitle: String
    val orderNewPharmacistNotifTitle: String
    val orderNewPharmacistNotifBody: String
    val orderPharmacistUpdatedToast: String
    val orderPlaceFailedToast: String
    val orderLoginRequiredToast: String
    val orderNoPharmacistOrdersTitle: String
    val orderNoPharmacistOrdersSub: String
    val orderPickupNoFee: String
    // First Aid | إسعافات أولية
    val firstAidMenu: String
    val firstAidSubtitle: String
    // Care Landing | العناية
    val careLandingTitle: String
    val careLandingSubtitle: String
    val careHairTitle: String
    val careHairSubtitle: String
    val careSkinTitle: String
    val careSkinSubtitle: String
    val careBodyTitle: String
    val careBodySubtitle: String
    val careShopNow: String
    val careSectionLabel: String
    val careShortHair: String
    val careShortSkin: String
    val careShortBody: String
    val careSearchHairHint: String
    val careSearchSkinHint: String
    val careSearchBodyHint: String
    // Account bilingual name fields
    val nameInEnglishLabel: String
    val nameInArabicLabel: String
    val otherLanguageNameHint: String
    // Health data delete dialog & snackbars
    val deleteAllHealthDataDialogTitle: String
    val deleteAllHealthDataDialogWarning: String
    val deleteConfirmButtonLabel: String
    val deleteAllHealthDataErrorToast: String
    // Health Profile redesign
    val healthProfileCompletionTitle: String
    val healthProfileCompleteAll: String
    val healthProfileMissingPrefix: String
    val healthSectionNotAddedYet: String
    val healthNotesSectionTitle: String
    val healthPersonalNotesLabel: String
    val showMoreAction: String
    val showLessAction: String
    val addOtherChipLabel: String
    val addOtherChipConfirm: String
    val dangerZoneTitle: String
    val dangerZoneSub: String
    val discardChangesTitle: String
    val discardChangesBody: String
    val discardAction: String
    val keepEditingAction: String
    // Pharmacist Catalog Management (إدارة الأدوية)
    val manageMedicinesTab: String
    val manageMedicinesSubtitle: String
    val catalogSearchPlaceholder: String
    val filterModifiedLabel: String
    val filterCustomLabel: String
    val filterOutOfStockLabel: String
    val filterHiddenLabel: String
    val badgeModified: String
    val badgeCustom: String
    val badgeHidden: String
    val addNewMedicineAction: String
    val editCustomMedicineTitle: String
    val bulkImportAction: String
    val categoryPriceAdjustAction: String
    val activityLogAction: String
    val editPriceDialogTitle: String
    val currentPriceLabel: String
    val oldPriceOptionalLabel: String
    val productPhotoAction: String
    val pickFromGalleryAction: String
    val captureWithCameraAction: String
    val removePhotoAction: String
    val hideFromCustomersAction: String
    val showToCustomersAction: String
    val resetToOriginalAction: String
    val deleteCustomProductAction: String
    val downloadCsvTemplateAction: String
    val chooseExcelOrCsvAction: String
    val applyBulkImportAction: String
    val linkPharmacistGoogleTitle: String
    val linkPharmacistGoogleSub: String
    val linkGoogleAccountButton: String
    val linkedAsLabel: String
    val concentrationFormLabel: String
    val packageTypeLabel: String
    val strengthCodeLabel: String
    val usesCommaSeparatedLabel: String
    val categoryLabel: String
    val percentageChangeLabel: String
    val applyPercentageAction: String
    val activityLogTitle: String
    val noActivityLogYet: String
    val retryLoadingAction: String
    // Staff Management (العاملين)
    val staffTabTitle: String
    val staffLoginTitle: String
    val staffLoginSubtitle: String
    val chatViewOnlyNote: String
    val changePasswordTitle: String
    val changePasswordSubtitle: String
}

object AppStrings {
    fun get(lang: AppLanguage): Strings = if (lang == AppLanguage.AR) ArabicStrings else EnglishStrings

    private object EnglishStrings : Strings {
        override val pharmacyName = PharmacyConfig.PHARMACY_NAME_EN
        override val tagline = PharmacyConfig.TAGLINE_EN
        override val navHome = "Home"
        override val navMedicines = "Medicines"
        override val navSkincare = "Skincare"
        override val navOrders = "Orders"
        override val navServices = "Services"
        override val searchHint = "Search medicines, active ingredients, skincare..."
        override val account = "Account"
        override val ownerDashboard = "Owner Studio"
        override val switchLanguage = "عربي"
        override val themeSystem = "System default"
        override val themeSystemDesc = "Match device system appearance automatically"
        override val themeLight = "Light"
        override val themeLightDesc = "Clean bright theme with royal blue accents"
        override val themeDark = "Dark"
        override val themeDarkDesc = "Calming dark theme optimized for night viewing"
        override val currency = PharmacyConfig.CURRENCY_EN
        override val backgroundEffects = "Background effects"
        override val emergencyMenu = "Emergency"
        override val emergencyNumbersTitle = "Emergency numbers"
        override val specialOffers = "Seasonal Health Offers"
        override val quickCategories = "Quick Shortcuts"
        override val uploadPrescription = "Upload Prescription"
        override val uploadPrescriptionSub = "Snap or choose your Rx photo — our pharmacists verify & prepare it."
        override val selectRxImage = "Choose Rx Photo"
        override val rxAttached = "Prescription attached"
        override val rxNotesHint = "Optional notes (dosage, allergies, delivery time)..."
        override val submitRxOrder = "Send Prescription Request"
        override val rxSubmittedToast = "Prescription sent! A pharmacist will review it shortly."
        override val healthTips = "Pharmacist Health Tips"
        override val viewAll = "View all"
        override val medicalDisclaimerTitle = "Medical Disclaimer"
        override val medicalDisclaimerBody = "Information in this app is for educational and ordering convenience only and does not replace a licensed physician's or pharmacist's medical advice."
        override val allCategories = "All"
        override val periodAll = "All"
        override val inStockOnly = "In Stock"
        override val available = "In Stock"
        override val lowStock = "Low Stock"
        override val outOfStock = "Out of Stock"
        override val addToCart = "Add to Cart"
        override val addedToCart = "Added to cart"
        override val noProductsFound = "No matching products found."
        override val skinTypeLabel = "Skin Type"
        override val skinAll = "All Skin"
        override val skinOily = "Oily"
        override val skinDry = "Dry"
        override val skinSensitive = "Sensitive"
        override val skinCombination = "Combination"
        override val skinAcne = "Acne-Prone"
        override val allSubcategories = "All Types"
        override val sortLabel = "Sort"
        override val sortByTitle = "Sort by"
        override val sortDefault = "Default"
        override val sortNameAsc = "Name A–Z"
        override val sortNameDesc = "Name Z–A"
        override val sortPriceAsc = "Price low to high"
        override val sortPriceDesc = "Price high to low"
        override val searchMedicinesHint = "Search medicines..."
        override val searchSkincareHint = "Search skincare..."
        override val productCountFormat = "%1\$d products"
        override val singleProductCount = "1 product"
        override val filterAction = "Filters"
        override val availableOnlyLabel = "Available only"
        override val dosageFormFilterLabel = "Dosage form"
        override val subTypeLabel = "Type"
        override val priceRangeLabel = "Price range"
        override val showResultsFormat = "Show results (%1\$d)"
        override val resetFiltersAction = "Reset"
        override val noProductsMatchChoices = "No products match your choices"
        override val removeFilterDesc = "Remove filter"
        override val showingRangeFormat = "Showing %1\$d–%2\$d of %3\$d"
        override val previousPage = "Previous"
        override val nextPage = "Next"
        override val viewAllResultsInCatalog = "View all in Catalog"
        override val productDetails = "Product Details"
        override val activeIngredient = "Active Ingredient"
        override val dosageForm = "Dosage Form"
        override val strengthSize = "Strength / Size"
        override val manufacturer = "Manufacturer / Brand"
        override val barcode = "Barcode"
        override val description = "Overview"
        override val usageInstructions = "Usage Instructions"
        override val skincareTipsTitle = "Dermatology Usage Tips"
        override val quantity = "Qty"
        override val additionalDetails = "Additional Product Data"
        override val cartTab = "Cart & Checkout"
        override val trackingTab = "Track & History"
        override val emptyCartTitle = "Your pharmacy bag is empty"
        override val emptyCartSub = "Add medicines or skincare essentials to start an express delivery order."
        override val browseMedicines = "Browse Medicines"
        override val subtotal = "Subtotal"
        override val deliveryFee = "Delivery Fee"
        override val freeDelivery = "Free"
        override val total = "Total"
        override val checkoutDetails = "Delivery & Payment"
        override val fullName = "Full Name"
        override val fullNameHint = "Full Name"
        override val phoneLabel = "Phone Number"
        override val phoneHint = "Phone Number"
        override val deliveryAddress = "Delivery Address"
        override val deliveryAddressLabel = "Delivery Address"
        override val savedAddresses = "Saved Addresses"
        override val paymentMethod = "Payment Method"
        override val cashOnDelivery = "Cash on Delivery"
        override val cardOnDelivery = "Card (POS / Online)"
        override val placeOrder = "Place Order"
        override val orderPlacedToast = "Order placed! Track its live status below."
        override val orderTracking = "Live Order Tracking"
        override val orderHistory = "Order History"
        override val reorder = "Reorder"
        override val stepReceived = "Received"
        override val stepPreparing = "Preparing"
        override val stepOutForDelivery = "Out for Delivery"
        override val stepDelivered = "Delivered"
        override val noOrdersYet = "No orders placed yet."
        override val trackOrder = "Track Order"
        override val viewOrderDetails = "View Order Details"
        override val estDeliveryLabel = "Est. Delivery"
        override val estDeliveryMinutes = "45 min"
        override val howToOrderTitle = "How to order from Dawak"
        override val howToOrderSubtitle = "Get your medicines & care essentials in 4 simple steps"
        override val howToOrderStep1Title = "Browse products"
        override val howToOrderStep1Desc = "Search for a medicine or product."
        override val howToOrderStep2Title = "Add to cart"
        override val howToOrderStep2Desc = "Choose the quantity and add it to your cart."
        override val howToOrderStep3Title = "Review your cart"
        override val howToOrderStep3Desc = "Check products, quantities, prices, and delivery details."
        override val howToOrderStep4Title = "Confirm your order"
        override val howToOrderStep4Desc = "Place the order and track its status."
        override val startShopping = "Start Shopping"
        override val medicalServicesTitle = "Clinical & Home Care Services"
        override val medicalServicesSub = "Certified pharmacy nursing & wellness checks at your convenience."
        override val bookService = "Book Now"
        override val myBookings = "My Service Bookings"
        override val preferredDate = "Preferred Date"
        override val preferredTime = "Time Slot"
        override val preferredTimeLabel = "Preferred Time"
        override val notesOptional = "Health Notes (optional)"
        override val prescriptionNotesLabel = "Prescription Notes"
        override val confirmBooking = "Send booking request"
        override val bookingConfirmedToast = "Booking request sent! Status: Pending."
        override val statusPending = "Pending"
        override val statusAccepted = "Accepted"
        override val statusProposed = "New time proposed"
        override val statusDeclined = "Declined"
        override val statusConfirmed = "Accepted"
        override val statusCompleted = "Completed"
        override val statusCancelled = "Cancelled"
        override val bookingRequestDisclaimer = "This is a request. The pharmacist will confirm the time or suggest another one."
        override val quickToday = "Today"
        override val quickTomorrow = "Tomorrow"
        override val quickThisWeek = "This week"
        override val pickDate = "Choose Date"
        override val pickTime = "Choose Time"
        override val alternativeTimeOptional = "Alternative time (optional)"
        override val addAlternativeTime = "Add alternative time"
        override val clearAlternativeTime = "Clear"
        override val bookingRequestSentTitle = "Booking Request Sent"
        override val bookingRequestSummaryTitle = "Request Summary"
        override val viewMyBookings = "View in My Bookings"
        override val errInvalidName = "Please enter your full name (at least 2 characters)."
        override val errInvalidPhone = "Enter a valid 11-digit phone number starting with 01"
        override val errPastDateTime = "Cannot select a date or time in the past."
        override val errPastAltTime = "Alternative date/time cannot be in the past."
        override val errUnauthorizedOwnerAction = "Only the pharmacist owner can perform this action."
        override val offlineSavedNote = "Saved locally (offline). Your request is stored safely."
        override val bookingRequestsTab = "Services"
        override val newBookingRequestsBanner = "New booking requests waiting for your confirmation"
        override val requestedDateTime = "Requested time"
        override val proposedDateTime = "Pharmacist suggested"
        override val confirmedDateTime = "Confirmed appointment"
        override val createdAtLabel = "Sent"
        override val pharmacistMessageLabel = "Pharmacist message"
        override val acceptTimeAction = "Accept"
        override val suggestAnotherTimeAction = "Suggest another time"
        override val declineAction = "Decline"
        override val markCompletedAction = "Mark Completed"
        override val cancelBookingAction = "Cancel Booking"
        override val callCustomer = "Call"
        override val whatsAppCustomer = "WhatsApp"
        override val optionalMessageHint = "Optional message (e.g., I'm available at this time)"
        override val presetAvailableAtThisTime = "I'm available at this time"
        override val declineReasonHint = "Optional reason for declining..."
        override val acceptProposedTime = "Accept"
        override val suggestAnotherTimeAgain = "Suggest another time"
        override val addToCalendar = "Add to calendar"
        override val noCalendarAppFound = "No calendar app available on this device."
        override val reminderScheduledNote = "Reminder scheduled 30 min before"
        override val customerNoteOptional = "Note for pharmacist (optional)"
        override val noBookingsTitle = "No medical service bookings yet"
        override val noBookingsSub = "Book injections, blood pressure or glucose checks, or home nursing anytime."
        override val filterAll = "All"
        override val filterHistory = "History"
        override val proposedTimeToast = "Suggested time sent to customer."
        override val bookingAcceptedToast = "Booking accepted and reminder scheduled!"
        override val bookingDeclinedToast = "Booking request declined."
        override val bookingCancelledToast = "Booking cancelled."
        override val pharmacistProposedNotif = "Pharmacist suggested a new time for your booking."
        override val pharmacistAcceptedNotif = "Your medical service booking has been accepted!"
        override val pharmacistDeclinedNotif = "Update on your medical service booking request."
        override val customerCounterProposedNotif = "Customer updated or sent a service booking request."
        override val servicesHeroBadge = "Dawak Medical"
        override val servicesHeroSubtitle = "Complete pharmacy care in-store or at home"
        override val servicesBpmUnit = "BPM"
        override val servicesPillInPharmacy = "In Pharmacy"
        override val servicesPillAtHome = "At Home"
        override val servicesPillQuickBooking = "Quick Booking"
        override val servicesFilterAll = "All"
        override val servicesFilterMeasurements = "Measurements"
        override val servicesFilterInjections = "Injections"
        override val servicesFilterNursing = "Nursing"
        override val servicesChatAvailableNowFree = "Available now, free"
        override val servicesChatStartShort = "Start"
        override val servicesAvailableSectionTitle = "Available Services"
        override val servicesBookShort = "Book"
        override val customerPortal = "Customer"
        override val ownerPortal = "Pharmacy Owner"
        override val login = "Sign In"
        override val signUp = "Create Account"
        override val emailOrPhone = "Phone or Email"
        override val password = "Password"
        override val demoOwnerNote = "Authorized Pharmacist Login (${PharmacyConfig.OWNER_NAME})"
        override val fillDemoCredentials = "Pharmacist Quick Fill"
        override val invalidCredentials = "Incorrect phone or password. Please try again."
        override val authPhoneNotRegistered = "الرقم غير مسجّل"
        override val authWrongPassword = "الباسورد غلط"
        override val authConnectionError = "مشكلة اتصال"
        override val logout = "Sign Out"
        override val profile = "My Profile"
        override val editProfileAction = "Edit"
        override val editProfileTitle = "Edit Profile"
        override val noAddressAddedYet = "No address added yet"
        override val deliveryAddressesTitle = "Delivery Addresses"
        override val defaultAddressBadge = "Default"
        override val setAsDefault = "Set as default"
        override val editAddress = "Edit address"
        override val saveChanges = "Save Changes"
        override val profileUpdatedToast = "Profile changes saved."
        override val addAddress = "Add Saved Address"
        override val newAddressHint = "Street, building, floor, apartment..."
        override val save = "Save"
        override val cancel = "Cancel"
        override val delete = "Delete"
        override val overviewTab = "Overview"
        override val manageOrdersTab = "Orders"
        override val inventoryTab = "Inventory"
        override val productImagesTab = "Product Images"
        override val importExcelTab = "Excel Import"
        override val ownerSectionsTitle = "Sections"
        override val drawerManagementTitle = "Management"
        override val ownerChatsSectionTitle = "Chats"
        override val salesAndReportsTab = "Sales & Reports"
        override val today = "Today"
        override val thisWeek = "Week"
        override val thisMonth = "Month"
        override val allTime = "All Time"
        override val totalSales = "Units Sold"
        override val totalOrders = "Orders"
        override val revenueLabel = "Revenue"
        override val lowStockAlerts = "Low Stock Alerts"
        override val salesOverTime = "Revenue Trend"
        override val topMedicines = "Most Requested Products"
        override val top10Requested = "Top 10 Requested Medicines"
        override val incomingBookings = "Incoming Service Bookings"
        override val updateStatus = "Advance Status"
        override val addProduct = "Add Product"
        override val editProduct = "Edit Product"
        override val stockQty = "Stock"
        override val priceLabel = "Price"
        override val sectionLabel = "Section"
        override val medicineSection = "Medicine"
        override val skincareSection = "Skincare"
        override val restockPlus20 = "+20 Stock"
        override val cleanupReportTitle = "Catalog Data Cleanup Report"
        override val totalMedicinesLabel = "Total Medicines"
        override val totalSkincareLabel = "Total Skincare"
        override val duplicatesRemovedLabel = "Duplicates Removed"
        override val missingPriceOrImageLabel = "Missing Price or Image"
        override val missingPriceCountFormat = "%1\$d missing price"
        override val missingImageCountFormat = "%1\$d missing image"
        override val runCleanupAction = "Run Cleanup"
        override val cleanupCompleteToast = "Catalog cleanup complete."
        override val importTitle = "Import Excel / CSV Catalog"
        override val importSubtitle = "Supports .xlsx, .xls, and .csv with automatic Arabic & English header detection for thousands of rows."
        override val pickFilesBtn = "Select Excel / CSV Files"
        override val importBundledCsvs = "Load Attached Pharmacy CSVs"
        override val columnMapping = "Verify Column Mapping"
        override val previewFirst20 = "Preview (Sample Rows)"
        override val previewTitle = "Pre-Import Validation Preview"
        override val validRows = "Valid"
        override val invalidRows = "Invalid"
        override val newRowsLabel = "New"
        override val duplicateRowsLabel = "Existing / Duplicates"
        override val skippedRowsLabel = "Skipped"
        override val previewFilterAll = "All"
        override val previewFilterNew = "New"
        override val previewFilterDuplicates = "Duplicates"
        override val previewFilterInvalid = "Invalid"
        override val willUpdateBadge = "Update DB"
        override val willInsertBadge = "New"
        override val duplicateInFileBadge = "Duplicate in file"
        override val sheetsDetectedFormat = "Worksheets: %1\$s"
        override val importProgressFormat = "Batch %1\$d / %2\$d • %3\$d / %4\$d rows"
        override val retryResumeImport = "Retry / Resume Remaining Batches"
        override val importBatchErrorFormat = "Import paused at batch %1\$d: %2\$s"
        override val dbVerificationFormat = "Database total: %1\$d Medicines + %2\$d Skincare = %3\$d products"
        override val updateExistingToggle = "Update existing products (match by Name or Barcode)"
        override val updateExistingDesc = "Re-uploading updates matching records in batches without creating duplicates."
        override val runImportBtn = "Import Valid Products"
        override val importCompleteToast = "Catalog import complete!"
        override val aiImageFinder = "Automatic Product Image Finder"
        override val aiImageFinderSub = "Fetches & validates direct product photos in batches of 5 (cached permanently per product ID)."
        override val foundTab = "Found"
        override val missingTab = "Missing"
        override val needsReviewTab = "Needs Review"
        override val fetchMissingImages = "Fetch missing images"
        override val pauseFetching = "Pause"
        override val resumeFetching = "Resume"
        override val pausedStatus = "Paused"
        override val imagesFoundProgressFormat = "%1\$d / %2\$d images found"
        override val imageReviewNote = "Note for owner: Automatically found images may be wrong or protected by copyright, so review them before publishing."
        override val approveImage = "Approve"
        override val removeImage = "Remove"
        override val searchAgain = "Search again"
        override val pasteImageUrl = "Paste URL"
        override val replaceUpload = "Upload"
        override val customSearchQuery = "Custom Search Query"
        override val enterImageUrlHint = "https://example.com/product-box.jpg"
        override val sourcePageLabel = "Source"
        override val confidenceLabel = "Confidence"
        override val searchingImages = "Fetching images in background..."
        override val invalidImageUrlToast = "Could not validate image URL (needs HTTP 200, image/* type, >=300x300, no social/hotlink block)."
        override val noImagesInCategory = "No products in this image status filter."
        override val searchBack = "Back"
        override val appearanceSettings = "Theme & Appearance"
        override val languageLabel = "App Language"
        override val aboutAppTitle = "About Dawak Pharmacy"
        override val aboutAppBody = "A pharmacy owned by Dr. Aya Matawa, offering medicines and skincare with fast delivery and trusted service."
        override val aboutOwnerLabel = "Pharmacy owner"
        override val aboutOwnerValue = "Dr. Aya Matawa"
        override val aboutPharmacistLabel = "Pharmacist: Mohamed Walid Haggag (working with Dr. Aya Matawa)"
        override val aboutPharmacistTitle = "Pharmacist"
        override val aboutPharmacistValue = "Mohamed Walid Haggag"
        override val aboutLocationLabel = "Pharmacy location"
        override val aboutDesignersLabel = "App designers"
        override val aboutDesignersValue = "Team Nova Bolt"
        override val aboutServicesLine = "Medicines · Skincare · Home nursing · Medical services"
        override val appVersionLabel = "Version ${PharmacyConfig.APP_VERSION}"
        override val orderReceiptTitle = "Dawak Pharmacy Receipt"
        override val menu = "Menu"
        override val cart = "Cart"
        override val loginOrCreateAccount = "Log in / Create account"
        override val quickLinks = "Quick links"
        override val aboutDawak = "About Dawak"
        override val importProducts = "Import Products"
        override val importReviewTitle = "Import Review & Summary"
        override val importReviewTotalRows = "Total Rows: %d"
        override val importReviewNew = "New: %d"
        override val importReviewPriceUpdated = "Price Updated: %d"
        override val importReviewDuplicates = "Duplicates: %d"
        override val importReviewRejected = "Rejected: %d"
        override val importPreviewFirst20 = "First 20 Rows Preview"
        override val importReportAdded = "Added: %d"
        override val importReportUpdated = "Updated: %d"
        override val importReportFailed = "Failed: %d"
        override val importFailedRowsTitle = "Failed Rows Report"
        override val downloadFailedCsv = "Download Failed Rows CSV"
        override val quotaOrPermissionError = "Error: Quota exceeded or permission denied. Please verify pharmacist access and Firebase usage."
        override val yourPharmacist = "Your Pharmacist"
        override val close = "Close"
        override val switchToLanguage = "العربية"
        override val tapToToggle = "Tap to switch language"
        override val alreadyHaveAccount = "Already have an account?"
        override val newToDawak = "New to Dawak?"
        override val showPassword = "Show password"
        override val hidePassword = "Hide password"
        override val appSettingsGroup = "App settings"
        override val helpAndInfoGroup = "Help and information"
        override val pharmacistToolsGroup = "Pharmacist tools"
        override val verifiedAccount = "Verified account"
        override val guestUserLabel = "Guest"
        override val guestSubtitle = "Sign in to sync orders & bookings"
        override val signInCreateAccountCta = "Sign in / Create account"
        override val aboutDawakMenu = "About Dawak"
        override val contactUs = "Contact us"
        override val privacyPolicy = "Privacy policy"
        override val termsAndConditions = "Terms & Conditions"
        override val userGuide = "User Guide"
        override val leafletTagline = "Usage Leaflet"
        override val lastUpdatedLabel = "Last updated: December 2026"
        override val gotItAction = "Got it"
        override val leafletPlaceholderSection = "Coming Soon"
        override val leafletPlaceholderBody = "Detailed content will be available soon in the upcoming update."
        override val prescriptionHeaderTitle = "Terms & Conditions"
        override val prescriptionSubtitle = "Dawak Usage Prescription"
        override val prescriptionLastUpdated = "Last updated: December 2026"
        override val prescriptionStampApproved = "APPROVED"
        override val prescriptionSignButton = "Sign & Approve"
        override val prescriptionFooterInquiry = "For inquiries regarding any clause, contact us from the Contact Us page."
        override val term1Title = "Acceptance of Terms"
        override val term1Body = "By using Dawak, you agree to these terms and conditions. If you do not agree to any of them, please stop using the app."
        override val term2Title = "App Usage"
        override val term2Body = "Prohibited from using the app for unlawful purposes. You must be 18 or older to create an account and make purchases."
        override val term3Title = "Orders & Delivery"
        override val term3Body = "Orders are confirmed by the pharmacy after review. Prices and availability may change; the pharmacy will contact you if any item is unavailable."
        override val term4Title = "Returns & Exchanges"
        override val term4Body = "Products can be returned within 7 days in original unused condition. Medications and medical products cannot be returned due to public health reasons."
        override val term5Title = "Liability"
        override val term5Body = "The pharmacy is not liable for damages resulting from misuse. Consult a doctor or pharmacist before using any medication."
        override val term6Title = "Intellectual Property"
        override val term6Body = "All content in the app is protected and may not be copied or reused without permission."
        override val term7Title = "Modifications"
        override val term7Body = "We reserve the right to modify these terms at any time and will notify you of major changes. Continued use constitutes agreement."
        override val tapToCall = "Tap to call"
        override val pharmacyLocationLabel = PharmacyConfig.PHARMACY_ADDRESS_EN
        override val privacyPolicyTitle = "Privacy Policy"
        override val privacyPolicySections = listOf(
            "Data we collect" to "Your name, phone number, and delivery address are collected only to prepare and deliver your orders and bookings.",
            "Prescriptions and health info" to "Prescription photos are viewed only by the pharmacy team to prepare your order and are never shared with anyone else.",
            "Contact" to "Contact the pharmacy through \"Contact us\" in the menu."
        )
        override val activeStatusBadge = "Online"
        override val chooseAvatarSectionTitle = "Choose Your Avatar"
        override val chooseAvatarSectionSubtitle = "Upload your personal photo or pick a Dawak healthcare avatar."
        override val personalPhotoTitle = "Personal Photo"
        override val uploadFromGallery = "Gallery"
        override val takeCameraPhoto = "Camera"
        override val replacePhoto = "Replace Photo"
        override val deletePhoto = "Delete Photo"
        override val savePhotoAction = "Save Photo"
        override val saveAvatarAction = "Save Avatar"
        override val restoreDefaultAvatar = "Restore default avatar"
        override val adjustPhotoTitle = "Adjust & Crop Photo"
        override val adjustPhotoHint = "Drag to reposition and pinch or slide to zoom inside the circle."
        override val zoomLabel = "Zoom"
        override val resetCropAction = "Reset"
        override val activeSourcePhoto = "Active: Personal Photo"
        override val activeSourceAvatar = "Active: Pharmacy Avatar"
        override val activeSourceDefault = "Active: Default Avatar"
        override val usePersonalPhotoInstead = "Use Personal Photo"
        override val savedPhotoPreservedNote = "Your personal photo stays saved and won't be deleted."
        override val pendingPreviewHint = "Preview selected — tap Save Avatar to apply."
        override val photoSavedToast = "Profile photo saved."
        override val photoDeletedToast = "Personal photo deleted."
        override val avatarSavedToast = "Avatar updated."
        override val defaultAvatarRestoredToast = "Default healthcare avatar restored."
        override val photoErrUnsupportedFormat = "Unsupported file type. Please choose a JPG, JPEG, PNG, or WEBP image."
        override val photoErrTooLarge = "Image is too large. Maximum allowed size is 8 MB."
        override val photoErrReadFailed = "Could not read the selected photo. Please try another image."
        override val photoErrSaveFailed = "Failed to save your photo. Please try again."
        override val photoErrCameraDenied = "Camera permission is required to take a profile photo."
        override val photoErrCameraUnavailable = "Camera could not be opened on this device."
        override val avatarYoungMan = "Young Man"
        override val avatarYoungWoman = "Young Woman"
        override val avatarBeardedMan = "Bearded Man"
        override val avatarHijabWoman = "Hijab Woman"
        override val avatarOlderMan = "Older Man"
        override val avatarOlderWoman = "Older Woman"
        override val avatarBoyTeen = "Boy / Teen"
        override val avatarGirlTeen = "Girl / Teen"
        override val optionalTag = "optional"
        override val addAlternativeDateAction = "Add alternative date"
        override val submittingLabel = "Submitting..."
        override val errRequiredField = "This field is required."
        override val errInvalidPhoneEgyptian = "Enter a valid 11-digit phone number starting with 01"
        override val errInvalidAddress = "Please enter a clear delivery address."
        override val errPasswordTooShort = "Password must be at least 4 characters."
        override val errInvalidPrice = "Enter a valid price greater than 0."
        override val errInvalidStock = "Enter a valid stock quantity."
        override val phoneHintEgyptian = "01xxxxxxxxx"
        override val notesFieldHint = "Any medical notes, allergies, or instructions..."
        override val myHealthTitle = "My Health"
        override val myHealthGroupTitle = "Healthcare"
        override val myHealthMedicationsItem = "Today & Medications"
        override val myHealthDoseScheduleItem = "Dose Schedule"
        override val myHealthRefillsItem = "Refills"
        override val myHealthProfileItem = "Health Profile"
        override val dailyTrackingItem = "Daily Tracking"
        override val womenHealthItem = "Women's Health"
        override val comingSoon = "Coming Soon"
        override val bloodSugarTitle = "Blood Sugar"
        override val bloodPressureTitle = "Blood Pressure"
        override val fastingContext = "Fasting"
        override val postMealContext = "Post-meal"
        override val bedtimeContext = "Bedtime"
        override val randomContext = "Random"
        override val systolicLabel = "Systolic"
        override val diastolicLabel = "Diastolic"
        override val pulseLabel = "Pulse (optional)"
        override val addReadingAction = "Add Reading"
        override val averageLabel = "Average"
        override val last7DaysLabel = "Last 7 Days"
        override val last30DaysLabel = "Last 30 Days"
        override val sugarWarningCard = "This reading needs attention, contact your doctor or pharmacist."
        override val bpWarningCard = "Very high reading, seek medical help immediately."
        override val healthDisclaimerNote = "This tracking is for recording purposes only and does not replace medical consultation." 
        override val myHealthHomeEmptySubtitle = "Track medicines & gentle dose reminders"
        override val myHealthAuthGateTitle = "Sign in to open My Health"
        override val myHealthAuthGateBody = "Your medications, dose reminders, and allergy profile stay private inside your personal account."
        override val myHealthAuthGateCta = "Sign in / Create account"
        override val myHealthConsentTitle = "Private Health Record"
        override val myHealthConsentBody = "Your medications, doses, and health notes are stored privately inside your account on this device and are never shared with other users or staff. You can delete all health data anytime."
        override val myHealthConsentCta = "I understand, continue"
        override val addMedicationAction = "Add medication"
        override val editMedicationTitle = "Edit medication"
        override val activeMedicationsTitle = "Active Medications"
        override val pausedMedicationsTitle = "Paused Medications"
        override val nextDoseTitle = "Next Scheduled Dose"
        override val takenAction = "Taken"
        override val logAsNeededDose = "Log dose taken"
        override val skipAction = "Skip"
        override val snoozeAction = "Snooze"
        override val markPastTakenAction = "Mark as taken"
        override val doseMarkedTakenToast = "Dose recorded. Remaining supply updated."
        override val doseSkippedToast = "Dose marked as skipped."
        override val doseSnoozedToast = "Reminder snoozed."
        override val lowStockStripTitle = "Running Low — Refills"
        override val reorderRefillAction = "Reorder 30d"
        override val receivedRefillAction = "I received it"
        override val callPharmacyAction = "Call pharmacy"
        override val noMedicationsTitle = "No medications added yet"
        override val noMedicationsBody = "Add your medicines to get timely reminders, track daily doses, and avoid running out."
        override val noScheduleDosesToday = "No scheduled doses for this day."
        override val noRefillsNeededTitle = "All supplies look good"
        override val noRefillsNeededBody = "We will highlight any medication running low before it finishes."
        override val stepSearchAndForm = "Step 1 • Medicine & Form"
        override val stepDoseAndSchedule = "Step 2 • Dose & Times"
        override val stepSupplyAndReminders = "Step 3 • Supply & Alerts"
        override val searchCatalogOrManualHint = "Search Dawak catalog or type name below..."
        override val medicationNameLabel = "Medication name"
        override val strengthLabel = "Strength (e.g. 500 mg)"
        override val activeIngredientLabel = "Active ingredient"
        override val dosageFormLabel = "Dosage form"
        override val doseAmountLabel = "Dose per intake"
        override val doseUnitLabel = "Unit"
        override val frequencyLabel = "How often"
        override val freqOnceDaily = "Once daily"
        override val freqTwiceDaily = "Twice daily"
        override val freqThreeTimes = "3 times daily"
        override val freqEveryXHours = "Every X hours"
        override val freqSpecificDays = "Specific days"
        override val freqAsNeeded = "When needed (PRN)"
        override val everyHoursFormat = "Every %1\$d hours"
        override val mealRelationLabel = "Relation to food"
        override val mealBefore = "Before meal"
        override val mealWith = "With meal"
        override val mealAfter = "After meal"
        override val mealEmptyStomach = "Empty stomach"
        override val mealAnytime = "Anytime"
        override val remainingQtyLabel = "Remaining supply quantity"
        override val alertWhenDaysLeftLabel = "Alert when remaining days reach"
        override val startDateLabel = "Start date"
        override val endDateLabel = "End date"
        override val remindersToggleLabel = "Enable dose reminders"
        override val allergyConflictTitle = "Allergy Match Warning"
        override val allergyConflictBody = "This medication may conflict with a saved allergy in your Health Profile: %1\$s. Please verify with your doctor or pharmacist."
        override val allergyConflictSaveAnyway = "Save anyway"
        override val allergyConflictGoBack = "Review"
        override val saveMedicationAction = "Save medication"
        override val medicationSavedToast = "Medication saved and reminders updated."
        override val pauseMedicationAction = "Pause"
        override val resumeMedicationAction = "Resume"
        override val deleteMedicationAction = "Delete medication"
        override val deleteMedicationConfirm = "Delete this medication and all its pending reminders?"
        override val medicationPausedToast = "Medication paused."
        override val medicationResumedToast = "Medication resumed."
        override val medicationDeletedToast = "Medication deleted."
        override val weeklyAdherenceTitle = "7-Day Adherence"
        override val todayPeriodMorning = "Morning"
        override val todayPeriodNoon = "Afternoon"
        override val todayPeriodEvening = "Evening"
        override val todayPeriodNight = "Night"
        override val statusUpcoming = "Upcoming"
        override val statusDoseTaken = "Taken"
        override val statusMissed = "Missed"
        override val statusSkipped = "Skipped"
        override val statusSnoozed = "Snoozed"
        override val daysLeftFormat = "%1\$d d left"
        override val chronicConditionsTitle = "Chronic Conditions"
        override val allergiesTitle = "Drug Allergies"
        override val searchAllergyHint = "Search drug class or ingredient..."
        override val customConditionOrAllergyHint = "Add custom item..."
        override val healthNotesLabel = "Personal health notes"
        override val saveHealthProfileAction = "Save health profile"
        override val healthProfileSavedToast = "Health profile saved."
        override val myHealthMedicalDisclaimer = "This record is for personal organization and does not replace medical or pharmacist advice."
        override val reminderPreferencesTitle = "Reminder Preferences"
        override val followUpReminderLabel = "Follow-up alert (+30 min if unconfirmed)"
        override val defaultSnoozeLabel = "Default snooze duration"
        override val quietHoursLabel = "Quiet hours"
        override val missedGraceLabel = "Mark missed after"
        override val soundVibrationLabel = "Sound & vibration"
        override val privateNotificationLabel = "Private notification mode"
        override val privateNotificationDesc = "Hide medication names on lock-screen alerts"
        override val permissionRationaleTitle = "Allow Medication Reminders"
        override val permissionRationaleBody = "Dawak uses notifications and exact alarms solely to remind you on time for your scheduled doses—even when the app is closed."
        override val permissionGrantAction = "Enable reminders"
        override val exactAlarmWarning = "Exact alarms are disabled by system settings. Enable Alarms & Reminders so doses fire reliably."
        override val exactAlarmSettingsAction = "Open settings"
        override val deleteAllHealthDataAction = "Delete all my health data"
        override val deleteAllHealthDataTitle = "Delete All Health Data?"
        override val deleteAllHealthDataConfirm = "This permanently removes your medications, dose logs, health profile, and all scheduled reminders for your account."
        override val deleteAllHealthDataDoneToast = "All your My Health data has been deleted."
        override val productNotInCatalogForReorder = "This medicine is currently unavailable in the store catalog. You can call the pharmacy directly."
        override val reorderAddedToCartToast = "Refill added to cart. Review and checkout."
        override val refillReceivedToast = "Supply updated with your new refill."
        override val retryAction = "Retry"
        override val chatWithPharmacistTitle = "Chat with a Pharmacist"
        override val chatWithPharmacistDesc = "Ask the pharmacist about your medicine, send a message, a voice note, or a photo"
        override val chatFreeLabel = "Free"
        override val startChatAction = "Start chat"
        override val chatLoginRequiredTitle = "Sign in to chat with a pharmacist"
        override val chatLoginRequiredBody = "Log in to your Dawak account to message the pharmacist privately and keep your chat history."
        override val chatConnectGoogleTitle = "Verify with Google to start chatting"
        override val chatConnectGoogleBody = "Sign in with Google once so your messages are securely synced in real time."
        override val chatConnectGoogleAction = "Continue with Google"
        override val chatMissingInfoBannerTitle = "Add your details so the pharmacist can recognize you"
        override val chatMissingInfoNamePlaceholder = "Your name"
        override val chatMissingInfoPhonePlaceholder = "Phone number (e.g. 010...)"
        override val chatMissingInfoSaveAction = "Save"
        override val chatMissingInfoSavedToast = "Details saved"
        override val chatMissingInfoInvalidError = "Please enter valid details"
        override val chatPharmacistStatus = "The pharmacist will reply as soon as available"
        override val chatEmergencyNotice = "This chat is not for emergencies. In an emergency open the Emergency numbers."
        override val chatOpenEmergencyAction = "Emergency numbers"
        override val chatMedicalDisclaimer = "Do not take medicine based only on chat. Consult the pharmacist."
        override val chatDeleteConversationAction = "Delete my conversation"
        override val chatDeleteConfirmTitle = "Delete my conversation?"
        override val chatDeleteConfirmBody = "This permanently removes your conversation, messages, photos, and voice notes."
        override val chatDeletedToast = "Conversation deleted."
        override val chatEmptyTitle = "Start a conversation with our pharmacist"
        override val chatEmptyBody = "Tap a quick topic below or write your question."
        override val chatSuggestionMedicine = "Ask about a medicine"
        override val chatSuggestionSideEffects = "Side effects"
        override val chatSuggestionAlternative = "Alternative medicine"
        override val chatInputPlaceholder = "Type a message..."
        override val chatSendAction = "Send"
        override val chatAttachAction = "Attach photo"
        override val chatMicAction = "Voice note"
        override val chatToday = "Today"
        override val chatYesterday = "Yesterday"
        override val chatLoadOlder = "Load older messages"
        override val chatSendingStatus = "Sending..."
        override val chatFailedStatus = "Failed to send"
        override val chatOfflineQueuedNote = "You are offline — messages will send automatically when reconnected."
        override val chatRateLimitError = "Limit reached (20 messages per minute). Please wait a moment."
        override val chatMoreOptions = "Chat options"
        override val chatDismissNotice = "Dismiss notice"
        override val chatPhotoPreviewLabel = "Photo"
        override val chatVoicePreviewLabel = "Voice note"
        override val chatChooseGallery = "Choose from gallery"
        override val chatTakePhoto = "Take photo"
        override val chatAttachPhotoTitle = "Send a photo"
        override val chatAddCaptionHint = "Add a caption (optional)"
        override val chatSendPhotoAction = "Send photo"
        override val chatHoldToRecord = "Hold to record a voice note"
        override val chatSlideToCancel = "Slide to cancel"
        override val chatRecordingCancelled = "Voice note cancelled"
        override val chatVoiceTooShort = "Hold the mic button to record a voice note"
        override val chatMaxVoiceDurationNote = "Max 2:00"
        override val chatCompressingPhoto = "Optimizing photo..."
        override val chatPhotoError = "Could not process this photo. Please try another image."
        override val chatVoiceError = "Could not record or play this voice note."
        override val chatCameraRationaleTitle = "Camera permission needed"
        override val chatCameraRationaleBody = "Allow camera access so you can take a clear photo of your medicine or prescription to share with the pharmacist."
        override val chatMicRationaleTitle = "Microphone permission needed"
        override val chatMicRationaleBody = "Allow microphone access so you can record voice notes for the pharmacist."
        override val chatPermissionAllowAction = "Continue"
        override val chatPermissionDeniedTitle = "Permission disabled"
        override val chatCameraDeniedBody = "Camera access was denied. You can enable it in App Settings to take photos."
        override val chatMicDeniedBody = "Microphone access was denied. You can enable it in App Settings to send voice notes."
        override val chatOpenSettingsAction = "Open settings"
        override val chatPlayVoiceDesc = "Play voice note"
        override val chatPauseVoiceDesc = "Pause voice note"
        override val chatCloseImageViewerDesc = "Close photo viewer"
        override val chatPatientChatsTitle = "Patient chats"
        override val chatSearchPatientsHint = "Search by patient name or phone..."
        override val chatFilterAll = "All"
        override val chatFilterUnread = "Unread"
        override val chatFilterResolved = "Resolved"
        override val chatCopyNumberAction = "Copy number"
        override val chatNumberCopiedToast = "Number copied"
        override val chatMarkResolvedAction = "Mark as resolved"
        override val chatReopenAction = "Reopen"
        override val chatStatusResolved = "Resolved"
        override val chatStatusOpen = "Open"
        override val chatNoConversationsYet = "No patient chats yet"
        override val chatNoConversationsSub = "Patient messages will appear here in real time."
        override val chatNoMatchingConversations = "No conversations match your filter."
        override val chatPharmacistGoogleGateTitle = "Connect Pharmacist Google Account"
        override val chatPharmacistGoogleGateBody = "Sign in with your authorized pharmacist Google account to view and reply to patient chats."
        override val chatResolvedToast = "Conversation marked as resolved."
        override val chatReopenedToast = "Conversation reopened."
        override val chatPatientPhoneLabel = "Patient phone"
        override val chatAttachTitle = "Attach"
        override val chatChooseFile = "File (PDF, Word, Excel, ZIP...)"
        override val chatFilePreviewLabel = "File"
        override val chatFileTooLargeError = "File exceeds the 15 MB size limit."
        override val chatFileError = "Could not attach this file. Please try another file."
        override val chatPreparingFile = "Preparing file..."
        override val chatDownloadOpenFile = "Open"
        override val chatDownloadingFile = "Downloading..."
        override val chatOpenFileError = "Could not open this file type on your device."
        override val chatPauseRecordingDesc = "Pause recording"
        override val chatResumeRecordingDesc = "Resume recording"
        override val chatCancelRecordingDesc = "Cancel recording"
        override val chatSendVoiceDesc = "Send voice note"
        override val chatRecordingPausedLabel = "Paused"
        override val chatPlaybackSpeedDesc = "Playback speed"
        override val chatConnectingStatus = "Connecting..."
        override val chatSessionErrorNote = "Could not connect to chat. Tap Retry."
        override val chatStorageNotEnabledError =
            "Attachment storage is currently unavailable."
        override val chatStoragePermissionError =
            "Upload blocked by storage permissions. Please contact pharmacy support."
        override val chatStorageNetworkError =
            "Connection interrupted while uploading. Tap Retry."
        override val chatStorageRejectedError =
            "This file could not be uploaded. Please choose another file."
        override val chatVoiceSendFailedWithCode = "Failed to send voice note (%s)"
        override val chatMarkUnreadAction = "Mark as unread"
        override val chatMarkReadAction = "Mark as read"
        override val chatMarkedUnreadToast = "Conversation marked as unread."
        override val chatMarkedReadToast = "Conversation marked as read."
        override val chatScrollToBottomDesc = "Scroll to latest message"
        override val chatReleaseToSend = "Release to send"
        override val chatReleaseToCancel = "Release to cancel"
        override val chatReplyAction = "Reply"
        override val chatDeleteForEveryoneAction = "Delete for everyone"
        override val chatDeleteMessageTitle = "Delete message?"
        override val chatDeleteMessageBody = "This message will be deleted for everyone in this chat."
        override val chatMessageDeletedPlaceholder = "This message was deleted"
        override val chatMessageDeletedToast = "Message deleted."
        override val chatDeleteMessageFailedToast = "Could not delete this message."
        override val chatReplyingToLabel = "Replying to"
        override val chatCancelReplyDesc = "Cancel reply"
        override val chatYouLabel = "You"
        override val chatOriginalMessageNotFoundToast = "Original message is not loaded yet. Tap Load older messages."
        override val chatWallpaperMenuAction = "Chat wallpaper"
        override val chatPersonalizeTitle = "Chat wallpaper & theme"
        override val chatWallpaperSectionTitle = "Wallpaper"
        override val chatBubbleThemeSectionTitle = "Bubble colors"
        override val chatChooseFromGallery = "From gallery"
        override val chatCustomWallpaperLabel = "Gallery photo"
        override val chatWallpaperRoyalMedical = "Royal Medical"
        override val chatWallpaperCapsules = "Capsules"
        override val chatWallpaperBotanical = "Herbal Care"
        override val chatWallpaperWaves = "Sapphire Waves"
        override val chatWallpaperCrystal = "Crystal Mesh"
        override val chatThemeRoyalBlue = "Royal Blue"
        override val chatThemeClinicalTeal = "Clinical Teal"
        override val chatThemeDeepIndigo = "Deep Indigo"
        override val chatThemeEmeraldCare = "Emerald"
        override val chatThemeRoyalViolet = "Royal Violet"
        override val chatWallpaperUpdatedToast = "Chat wallpaper updated."
        override val chatWallpaperErrorToast = "Could not load selected image."
        override val chatCompressingWallpaper = "Preparing wallpaper..."
        override val chatPreviewReceivedSample = "Hello! How can I help you today?"
        override val chatPreviewSentSample = "Is this medicine safe after meals?"
        override val chatAttachUnavailableMessage = "Attachments are unavailable right now."
        override val chatGalleryUnavailableError = "Could not open the photo gallery on this device."
        override val chatCameraUnavailableError = "No camera app is available on this device."
        override val chatFilePickerUnavailableError = "Could not open the file picker on this device."
        override val notificationsSettingsGroup = "Notifications"
        override val notifMedicationRemindersTitle = "Medication reminders"
        override val notifMedicationRemindersSub = "Dose schedules and follow-ups"
        override val notifDailyTipTitle = "Daily health tip"
        override val notifDailyTipSub = "One short safe wellness tip every day"
        override val notifDailyTipTimeLabel = "Tip time"
        override val notifWaterReminderTitle = "Water reminder"
        override val notifWaterReminderSub = "Friendly hydration nudge every 6 hours"
        override val notifWaterWindowLabel = "Active hours"
        override val notifWaterStartLabel = "Start hour"
        override val notifWaterEndLabel = "End hour"
        override val notifPickTimeTitle = "Daily tip time"
        override val notifPickWaterHoursTitle = "Water reminder hours"
        override val notifSchedulePreviewLabel = "Reminder times"
        override val notifMedLoginRequired = "Sign in to manage medication reminders"
        override val seniorModeTitle = "Senior Mode"
        override val seniorModeSubOn = "Large text, bigger buttons & high contrast"
        override val seniorModeSubOff = "Larger text, bigger targets & calmer screens"
        override val behindDawakMenu = "Behind Dawak"
        override val behindDawakTopBarTitle = "وراء دواك | Behind Dawak"
        override val behindDawakSubtitle = "Team Nova Bolt"
        override val behindDawakEmptyState = "Team members will appear here soon."
        override val behindDawakFooterCopyright = "Dawak © 2026"
        override val behindDawakLinkedinLabel = "LinkedIn"
        override val behindDawakFacebookLabel = "Facebook"
        override val behindDawakPrevMemberDesc = "Previous team member"
        override val behindDawakNextMemberDesc = "Next team member"
        override val behindDawakOpenLinkError = "Could not open link on this device."
        override val drawerAppGroup = "App"
        override val drawerSettingsTitle = "Settings"
        override val drawerSettingsSubtitle = "Language & notifications"
        override val drawerAppearanceTitle = "Appearance"
        override val drawerAppearanceSubtitle = "Dark mode & Senior Mode"
        override val drawerVisualQualityTitle = "Visual quality"
        override val visualQualityAutoTitle = "Auto"
        override val visualQualityAutoDesc = "Best for your phone"
        override val visualQualityHighTitle = "High"
        override val visualQualityHighDesc = "Smoothest"
        override val visualQualityMediumTitle = "Medium"
        override val visualQualityMediumDesc = "Balanced"
        override val visualQualityLowTitle = "Low"
        override val visualQualityLowDesc = "Saves battery"
        override val visualQualityHelperNote = "Looks the same in every option. Only smoothness and battery use differ."
        override val pharmacistServiceNotificationTitle = "Dawak is receiving orders"
        override val batteryOptDialogTitle = "Keep instant notifications active"
        override val batteryOptDialogMessage = "Disable battery optimization for Dawak in system settings so order, prescription, and chat alerts arrive on time in the background."
        override val batteryOptOpenSettings = "Open Settings"
        override val batteryOptLater = "Not now"
        override val loadMoreItemsAction = "Load more"
        override val appearanceThemeSection = "Theme"
        override val appearanceSeniorDesc = "Larger text and buttons for easier reading"
        override val settingsLanguageSection = "Language"
        override val dawakTeamChip = "Dawak Team"
        override val accountAlreadyExistsError = "Account already exists, please log in."
        override val firstLoginChangePasswordTitle = "Change Temporary Password"
        override val firstLoginChangePasswordSubtitle = "Welcome to the Dawak Team! Please choose a new password before entering the app."
        override val newPasswordLabel = "New Password"
        override val confirmNewPasswordLabel = "Confirm New Password"
        override val saveNewPasswordButton = "Save Password & Continue"
        override val errPasswordMismatch = "Passwords do not match."
        override val errNewPasswordSameAsTemp = "Please choose a new password different from the temporary password."
        override val passwordChangedSuccessToast = "Password updated successfully"
        override val featuredOffersTitle = "Featured Offers"
        override val managePromotionsTab = "Manage Promotions"
        override val managePromotionsSub = "Create, reorder, or toggle featured offers shown live on the Home screen."
        override val addPromotionAction = "Add Promotion"
        override val editPromotionTitle = "Edit Promotion"
        override val promotionTitleLabel = "Offer / Product Title"
        override val promotionPriceLabel = "Offer Price"
        override val promotionOldPriceLabel = "Old Price (optional)"
        override val promotionBadgeLabel = "Badge / Label (optional, e.g. 20% OFF, New)"
        override val promotionLinkProductLabel = "Linked Inventory Product (optional)"
        override val promotionPickFromInventory = "Pick from Inventory"
        override val promotionUnlinkProduct = "Unlink product"
        override val promotionNoProductLinked = "No product linked (tapping opens catalog)"
        override val promotionCustomImageLabel = "Offer Image"
        override val promotionActiveLabel = "Active on Home screen"
        override val promotionInactiveBadge = "Hidden"
        override val promotionMoveUpDesc = "Move up"
        override val promotionMoveDownDesc = "Move down"
        override val promotionSavedToast = "Promotion saved"
        override val promotionDeletedToast = "Promotion deleted"
        override val noPromotionsYet = "No promotions yet. Tap Add Promotion to create your first slide."
        override val shopOfferAction = "View Offer"
        override val rxLoginRequiredMessage = "Please sign in first so your prescription and details are saved"
        override val rxLoginRequiredButton = "Sign In"
        override val rxChooseFromGallery = "Choose from Gallery"
        override val rxTakePhotoCamera = "Take Photo"
        override val rxChangePhoto = "Change Photo"
        override val rxRemovePhoto = "Remove Photo"
        override val rxMissingAddressNotice = "No delivery address is saved in your account yet. Please add one from \"Account\"."
        override val rxOpenAccountToAddAddress = "Open Account"
        override val rxSendingProgress = "Uploading and saving prescription..."
        override val rxSubmitFailedError = "Failed to send prescription. Please check your connection and try again."
        override val rxFileTooLargeError = "Image file exceeds the 5 MB limit. Please select a smaller image."
        override val rxRetrySend = "Retry"
        override val ownerPrescriptionsSectionTitle = "Prescriptions"
        override val rxStatusNew = "New"
        override val rxStatusReviewing = "Under Review"
        override val rxStatusReady = "Ready"
        override val rxStatusDelivered = "Delivered"
        override val rxCardTitle = "Medical Prescription"
        override val rxNoNotesProvided = "No additional notes"
        override val rxCustomerDetailsTitle = "Customer Details"
        override val rxChangeStatusTitle = "Update Status"
        override val rxOpenPatientChatAction = "Open Patient Chat"
        override val rxTapToZoomHint = "Pinch or double-tap to zoom"
        override val rxEmptyListTitle = "No prescriptions yet"
        override val rxEmptyListSub = "Prescriptions uploaded by patients will appear here automatically."
        override val rxStatusUpdatedToast = "Prescription status updated"
        override val genderLabel = "Gender"
        override val male = "Male"
        override val female = "Female"
        override val errSelectGender = "Please select your gender"
        override val missingGenderDialogTitle = "Complete Your Profile"
        override val missingGenderDialogDesc = "Please select your gender to continue"
        override val myMedicinesMenu = "My Medicines"
        override val myMedicinesSubtitle = "Your favorite medicines for quick reorder"
        override val myMedicinesSearchHint = "Search your favorite medicines..."
        override val myMedicinesEmptyTitle = "No favorite medicines yet"
        override val myMedicinesEmptySub = "Tap the heart icon on any medicine to save it here for fast reordering anytime."
        override val myMedicinesNoSearchResults = "No saved medicines match your search."
        override val myMedicinesBrowseAction = "Browse Medicines"
        override val myMedicinesAddedToast = "Added to My Medicines"
        override val myMedicinesRemovedToast = "Removed from My Medicines"
        override val myMedicinesRemoveAction = "Remove"
        override val myMedicinesFavoriteDesc = "Add to My Medicines"
        override val myMedicinesUnfavoriteDesc = "Remove from My Medicines"
        override val myMedicinesCloudSyncTitle = "Sync to your private account"
        override val myMedicinesCloudSyncSub = "Sign in with Google to save your favorite medicines securely across devices."
        override val myMedicinesCloudSyncedBadge = "Saved privately"
        override val myMedicinesSignInGoogle = "Sign in with Google"
        override val myMedicinesCountFormat = "%d saved"
        override val fulfillmentTitle = "How would you like to receive your order?"
        override val fulfillmentHomeDelivery = "Home delivery"
        override val fulfillmentHomeDeliverySub = "Delivered directly to your address"
        override val fulfillmentPharmacyPickup = "Pick up from the pharmacy"
        override val fulfillmentPharmacyPickupSub = "No delivery fee • No address needed"
        override val fulfillmentConfirmOrder = "Confirm order"
        override val fulfillmentNoAddressPrompt = "Please enter your delivery address to continue"
        override val fulfillmentUsingSavedAddress = "Saved delivery address"
        override val fulfillmentLabel = "Receiving method"
        override val fulfillmentItemsTitle = "Order items"
        override val orderWaitingPharmacy = "Waiting for pharmacy confirmation"
        override val pharmacistBtnDelivery = "Order received - preparing and on the way"
        override val pharmacistBtnPickup = "Order is ready - you can come pick it up"
        override val orderStatusOnTheWay = "Order received - preparing and on the way"
        override val orderStatusReadyForPickup = "Order is ready - you can come pick it up"
        override val orderNotifTitle = "Order Update"
        override val orderNewPharmacistNotifTitle = "New Pharmacy Order"
        override val orderNewPharmacistNotifBody = "A new customer order just arrived."
        override val orderPharmacistUpdatedToast = "Order status sent to customer"
        override val orderPlaceFailedToast = "Could not send order. Please check your connection and try again."
        override val orderLoginRequiredToast = "Please sign in to place and track your orders."
        override val orderNoPharmacistOrdersTitle = "No orders yet"
        override val orderNoPharmacistOrdersSub = "Customer orders will appear here in real time."
        override val orderPickupNoFee = "Free (Pickup)"
        override val firstAidMenu = "First Aid"
        override val firstAidSubtitle = "Quick daily guidance"
        override val careLandingTitle = "Care"
        override val careLandingSubtitle = "Choose your world and touch the orb"
        override val careHairTitle = "Hair Care"
        override val careHairSubtitle = "Shampoo · Oils · Serum"
        override val careSkinTitle = "Skin Care"
        override val careSkinSubtitle = "Cleanser · Moisturizer · SPF"
        override val careBodyTitle = "Body Care"
        override val careBodySubtitle = "Lotion · Creams"
        override val careShopNow = "Shop Now ›"
        override val careSectionLabel = "Care Section"
        override val careShortHair = "Hair"
        override val careShortSkin = "Skin"
        override val careShortBody = "Body"
        override val careSearchHairHint = "Search in Hair products…"
        override val careSearchSkinHint = "Search in Skin products…"
        override val careSearchBodyHint = "Search in Body products…"
        override val nameInEnglishLabel = "Name in English"
        override val nameInArabicLabel = "Name in Arabic"
        override val otherLanguageNameHint = "Used when switching the app language"
        override val deleteAllHealthDataDialogTitle = "Delete all your health data?"
        override val deleteAllHealthDataDialogWarning = "This permanently clears your chronic conditions, allergies, health notes, follow-up data, and reminder settings. This cannot be undone."
        override val deleteConfirmButtonLabel = "Delete"
        override val deleteAllHealthDataErrorToast = "Could not clear data, please try again"
        override val healthProfileCompletionTitle = "Health profile completion"
        override val healthProfileCompleteAll = "Your health profile is complete"
        override val healthProfileMissingPrefix = "Missing:"
        override val healthSectionNotAddedYet = "Not added yet"
        override val healthNotesSectionTitle = "Health Notes"
        override val healthPersonalNotesLabel = "Personal health notes"
        override val showMoreAction = "Show more"
        override val showLessAction = "Show less"
        override val addOtherChipLabel = "+ Add"
        override val addOtherChipConfirm = "Add"
        override val dangerZoneTitle = "Danger Zone"
        override val dangerZoneSub = "Clear all saved health records"
        override val discardChangesTitle = "Discard unsaved changes?"
        override val discardChangesBody = "You have unsaved changes to your health profile. Do you want to discard them?"
        override val discardAction = "Discard"
        override val keepEditingAction = "Keep editing"
        // Pharmacist Catalog Management
        override val manageMedicinesTab = "Manage Medicines"
        override val manageMedicinesSubtitle = "Live cloud control for prices, photos & availability"
        override val catalogSearchPlaceholder = "Search by Arabic, English name or code..."
        override val filterModifiedLabel = "Modified"
        override val filterCustomLabel = "Added"
        override val filterOutOfStockLabel = "Out of Stock"
        override val filterHiddenLabel = "Hidden"
        override val badgeModified = "Modified"
        override val badgeCustom = "Added"
        override val badgeHidden = "Hidden"
        override val addNewMedicineAction = "Add New Medicine"
        override val editCustomMedicineTitle = "Edit Custom Medicine"
        override val bulkImportAction = "Bulk Import"
        override val categoryPriceAdjustAction = "Category % Pricing"
        override val activityLogAction = "Activity Log"
        override val editPriceDialogTitle = "Edit Price & Discount"
        override val currentPriceLabel = "Current Price (EGP)"
        override val oldPriceOptionalLabel = "Old Price before discount (optional)"
        override val productPhotoAction = "Product Photo"
        override val pickFromGalleryAction = "Choose from Gallery"
        override val captureWithCameraAction = "Take Photo with Camera"
        override val removePhotoAction = "Remove Photo"
        override val hideFromCustomersAction = "Hide from Customers"
        override val showToCustomersAction = "Show to Customers"
        override val resetToOriginalAction = "Reset to Original"
        override val deleteCustomProductAction = "Delete Permanently"
        override val downloadCsvTemplateAction = "Download CSV Template"
        override val chooseExcelOrCsvAction = "Choose Excel / CSV File"
        override val applyBulkImportAction = "Apply Valid Rows"
        override val linkPharmacistGoogleTitle = "Link Pharmacist Cloud Account"
        override val linkPharmacistGoogleSub = "Sign in with your authorized Google account to save changes live to customers."
        override val linkGoogleAccountButton = "Link Google Account"
        override val linkedAsLabel = "Authorized Cloud Sync:"
        override val concentrationFormLabel = "Concentration & Form (e.g. 500mg Tablets)"
        override val packageTypeLabel = "Package Type (e.g. 20 Tablets)"
        override val strengthCodeLabel = "Strength / Code"
        override val usesCommaSeparatedLabel = "Smart Search Uses (comma-separated)"
        override val categoryLabel = "Category"
        override val percentageChangeLabel = "Percentage Change (% e.g. +10 or -15)"
        override val applyPercentageAction = "Apply to Category"
        override val activityLogTitle = "Pharmacist Activity Log"
        override val noActivityLogYet = "No catalog changes logged yet"
        override val retryLoadingAction = "Retry"
        // Staff Management
        override val staffTabTitle = "Staff"
        override val staffLoginTitle = "Staff Login"
        override val staffLoginSubtitle = "Sign in with your pharmacy staff mobile & password"
        override val chatViewOnlyNote = "View only — you do not have permission to reply"
        override val changePasswordTitle = "Change Staff Password"
        override val changePasswordSubtitle = "Update your pharmacy staff login password"
    }

    private object ArabicStrings : Strings {
        override val pharmacyName = PharmacyConfig.PHARMACY_NAME_AR
        override val tagline = PharmacyConfig.TAGLINE_AR
        override val navHome = "الرئيسية"
        override val navMedicines = "الأدوية"
        override val navSkincare = "العناية"
        override val navOrders = "الطلبات"
        override val navServices = "الخدمات"
        override val searchHint = "ابحث عن دواء، مادة فعالة، أو منتج عناية..."
        override val account = "الحساب"
        override val ownerDashboard = "لوحة المالك"
        override val switchLanguage = "EN"
        override val themeSystem = "حسب الجهاز"
        override val themeSystemDesc = "مواءمة مظهر الجهاز والوضع الداكن تلقائياً"
        override val themeLight = "فاتح"
        override val themeLightDesc = "مظهر فاتح نقي مع لمسات بلون الأزرق الملكي"
        override val themeDark = "داكن"
        override val themeDarkDesc = "مظهر داكن هادئ مريح للعين في الإضاءة الخافتة"
        override val currency = PharmacyConfig.CURRENCY_AR
        override val backgroundEffects = "تأثيرات الخلفية"
        override val emergencyMenu = "طوارئ"
        override val emergencyNumbersTitle = "أرقام الطوارئ"
        override val specialOffers = "عروض صحية مميزة"
        override val quickCategories = "أقسام سريعة"
        override val uploadPrescription = "رفع الروشتة الطبية"
        override val uploadPrescriptionSub = "صوّر أو اختر صورة الروشتة ليقوم الصيدلي بمراجعتها وتجهيزها فوراً."
        override val selectRxImage = "اختيار صورة الروشتة"
        override val rxAttached = "تم إرفاق صورة الروشتة"
        override val rxNotesHint = "ملاحظات إضافية (الحساسية، الجرعة، وقت التوصيل)..."
        override val submitRxOrder = "إرسال طلب الروشتة"
        override val rxSubmittedToast = "تم إرسال الروشتة! سيقوم الصيدلي بمراجعتها قريباً."
        override val healthTips = "نصائح صيدلانية يومية"
        override val viewAll = "عرض الكل"
        override val medicalDisclaimerTitle = "إخلاء مسؤولية طبي"
        override val medicalDisclaimerBody = "المعلومات والمنتجات المعروضة في التطبيق لا تغني عن استشارة الطبيب أو الصيدلي المختص."
        override val allCategories = "الكل"
        override val periodAll = "الكل"
        override val inStockOnly = "المتوفر فقط"
        override val available = "متوفر"
        override val lowStock = "كمية محدودة"
        override val outOfStock = "غير متوفر"
        override val addToCart = "أضف للسلة"
        override val addedToCart = "تمت الإضافة إلى السلة"
        override val noProductsFound = "لا توجد منتجات مطابقة لبحثك."
        override val skinTypeLabel = "نوع البشرة"
        override val skinAll = "جميع الأنواع"
        override val skinOily = "دهنية"
        override val skinDry = "جافة"
        override val skinSensitive = "حساسة"
        override val skinCombination = "مختلطة"
        override val skinAcne = "معرضة للحبوب"
        override val allSubcategories = "جميع الأنواع"
        override val sortLabel = "الترتيب"
        override val sortByTitle = "ترتيب حسب"
        override val sortDefault = "الافتراضي"
        override val sortNameAsc = "الاسم أ–ي"
        override val sortNameDesc = "الاسم ي–أ"
        override val sortPriceAsc = "السعر: من الأقل للأعلى"
        override val sortPriceDesc = "السعر: من الأعلى للأقل"
        override val searchMedicinesHint = "ابحث في الأدوية..."
        override val searchSkincareHint = "ابحث في منتجات العناية..."
        override val productCountFormat = "%1\$d منتج"
        override val singleProductCount = "منتج واحد"
        override val filterAction = "الفلاتر"
        override val availableOnlyLabel = "المتوفر فقط"
        override val dosageFormFilterLabel = "الشكل الدوائي"
        override val subTypeLabel = "النوع"
        override val priceRangeLabel = "نطاق السعر"
        override val showResultsFormat = "عرض النتائج (%1\$d)"
        override val resetFiltersAction = "إعادة تعيين"
        override val noProductsMatchChoices = "لا توجد منتجات تطابق اختياراتك"
        override val removeFilterDesc = "إزالة الفلتر"
        override val showingRangeFormat = "عرض %1\$d–%2\$d من %3\$d"
        override val previousPage = "السابق"
        override val nextPage = "التالي"
        override val viewAllResultsInCatalog = "عرض الكل في الكتالوج"
        override val productDetails = "تفاصيل المنتج"
        override val activeIngredient = "المادة الفعالة"
        override val dosageForm = "الشكل الصيدلي"
        override val strengthSize = "التركيز / الحجم"
        override val manufacturer = "الشركة المنتجة"
        override val barcode = "الباركود"
        override val description = "نبذة عن المنتج"
        override val usageInstructions = "طريقة الاستخدام"
        override val skincareTipsTitle = "نصائح الاستخدام والعناية"
        override val quantity = "الكمية"
        override val additionalDetails = "بيانات إضافية للمنتج"
        override val cartTab = "السلة والدفع"
        override val trackingTab = "التتبع والسجل"
        override val emptyCartTitle = "سلة الصيدلية فارغة"
        override val emptyCartSub = "أضف الأدوية أو منتجات العناية بالبشرة لبدء طلب توصيل سريع."
        override val browseMedicines = "تصفح الأدوية"
        override val subtotal = "المجموع الفرعي"
        override val deliveryFee = "رسوم التوصيل"
        override val freeDelivery = "مجاني"
        override val total = "الإجمالي"
        override val checkoutDetails = "بيانات التوصيل والدفع"
        override val fullName = "الاسم بالكامل"
        override val fullNameHint = "الاسم بالكامل"
        override val phoneLabel = "رقم الهاتف"
        override val phoneHint = "رقم الهاتف"
        override val deliveryAddress = "عنوان التوصيل"
        override val deliveryAddressLabel = "عنوان التوصيل"
        override val savedAddresses = "العناوين المحفوظة"
        override val paymentMethod = "طريقة الدفع"
        override val cashOnDelivery = "الدفع عند الاستلام"
        override val cardOnDelivery = "بطاقة بنكية"
        override val placeOrder = "تأكيد الطلب"
        override val orderPlacedToast = "تم استلام طلبك بنجاح! تابع حالته بالأسفل."
        override val orderTracking = "تتبع الطلب المباشر"
        override val orderHistory = "سجل الطلبات"
        override val reorder = "إعادة الطلب"
        override val stepReceived = "تم الاستلام"
        override val stepPreparing = "قيد التجهيز"
        override val stepOutForDelivery = "جاري التوصيل"
        override val stepDelivered = "تم التوصيل"
        override val noOrdersYet = "لا توجد طلبات سابقة بعد."
        override val trackOrder = "تتبع الطلب"
        override val viewOrderDetails = "عرض تفاصيل الطلب"
        override val estDeliveryLabel = "الوقت المتوقع للتوصيل"
        override val estDeliveryMinutes = "45 دقيقة"
        override val howToOrderTitle = "كيف تطلب من دواك؟"
        override val howToOrderSubtitle = "اطلب أدويتك ومنتجات العناية في 4 خطوات بسيطة"
        override val howToOrderStep1Title = "تصفح المنتجات"
        override val howToOrderStep1Desc = "ابحث عن الدواء أو المنتج الذي تحتاجه."
        override val howToOrderStep2Title = "أضف إلى السلة"
        override val howToOrderStep2Desc = "اختر الكمية المناسبة وأضفها إلى سلتك."
        override val howToOrderStep3Title = "راجع سلتك"
        override val howToOrderStep3Desc = "تحقق من المنتجات والكميات والأسعار وتفاصيل التوصيل."
        override val howToOrderStep4Title = "أكّد طلبك"
        override val howToOrderStep4Desc = "أتمم الطلب وتابع حالته خطوة بخطوة."
        override val startShopping = "ابدأ التسوق"
        override val medicalServicesTitle = "الخدمات الطبية والتمريضية"
        override val medicalServicesSub = "رعاية صيدلانية متكاملة وقياسات دقيقة بالصيدلية أو المنزل."
        override val bookService = "احجز الآن"
        override val myBookings = "حجوزاتي الطبية"
        override val preferredDate = "التاريخ المفضل"
        override val preferredTime = "الفترة الزمنية"
        override val preferredTimeLabel = "الوقت المفضل"
        override val notesOptional = "ملاحظات صحية (اختياري)"
        override val prescriptionNotesLabel = "ملاحظات الروشتة"
        override val confirmBooking = "إرسال طلب الحجز"
        override val bookingConfirmedToast = "تم إرسال طلب الحجز بنجاح! الحالة: قيد المراجعة."
        override val statusPending = "قيد المراجعة"
        override val statusAccepted = "مقبول"
        override val statusProposed = "تم اقتراح موعد جديد"
        override val statusDeclined = "مرفوض"
        override val statusConfirmed = "مقبول"
        override val statusCompleted = "مكتمل"
        override val statusCancelled = "ملغي"
        override val bookingRequestDisclaimer = "هذا طلب مبدئي. سيقوم الصيدلي بتأكيد الموعد أو اقتراح موعد آخر."
        override val quickToday = "اليوم"
        override val quickTomorrow = "غداً"
        override val quickThisWeek = "هذا الأسبوع"
        override val pickDate = "اختر التاريخ"
        override val pickTime = "اختر الوقت"
        override val alternativeTimeOptional = "موعد بديل (اختياري)"
        override val addAlternativeTime = "إضافة موعد بديل"
        override val clearAlternativeTime = "مسح"
        override val bookingRequestSentTitle = "تم إرسال طلب الحجز"
        override val bookingRequestSummaryTitle = "ملخص طلب الحجز"
        override val viewMyBookings = "عرض في حجوزاتي"
        override val errInvalidName = "يرجى إدخال الاسم بالكامل (حرفين على الأقل)."
        override val errInvalidPhone = "أدخل رقم هاتف صحيح من 11 رقم يبدأ بـ 01"
        override val errPastDateTime = "لا يمكن اختيار تاريخ أو وقت في الماضي."
        override val errPastAltTime = "لا يمكن أن يكون الموعد البديل في الماضي."
        override val errUnauthorizedOwnerAction = "هذه الصلاحية متاحة للصيدلي المالك فقط."
        override val offlineSavedNote = "محفوظ محلياً بدون إنترنت وسيتم مراجعته."
        override val bookingRequestsTab = "الخدمات"
        override val newBookingRequestsBanner = "طلبات حجز جديدة بانتظار تأكيدك"
        override val requestedDateTime = "الموعد المطلوب"
        override val proposedDateTime = "موعد الصيدلي المقترح"
        override val confirmedDateTime = "الموعد المؤكد"
        override val createdAtLabel = "تاريخ الإرسال"
        override val pharmacistMessageLabel = "رسالة الصيدلي"
        override val acceptTimeAction = "قبول"
        override val suggestAnotherTimeAction = "اقتراح موعد آخر"
        override val declineAction = "رفض"
        override val markCompletedAction = "تم التنفيذ"
        override val cancelBookingAction = "إلغاء الحجز"
        override val callCustomer = "اتصال"
        override val whatsAppCustomer = "واتساب"
        override val optionalMessageHint = "رسالة اختيارية (مثل: أنا متاح في هذا الموعد)"
        override val presetAvailableAtThisTime = "أنا متاح في هذا الموعد"
        override val declineReasonHint = "سبب الرفض (اختياري)..."
        override val acceptProposedTime = "قبول الموعد"
        override val suggestAnotherTimeAgain = "اقتراح موعد آخر"
        override val addToCalendar = "إضافة للتقويم"
        override val noCalendarAppFound = "لا يوجد تطبيق تقويم على هذا الجهاز."
        override val reminderScheduledNote = "تم جدولة تذكير قبل الموعد بـ 30 دقيقة"
        override val customerNoteOptional = "ملاحظة للصيدلي (اختياري)"
        override val noBookingsTitle = "لا توجد حجوزات خدمات طبية بعد"
        override val noBookingsSub = "يمكنك حجز الحقن، قياس الضغط والسكر، أو التمريض المنزلي في أي وقت."
        override val filterAll = "الكل"
        override val filterHistory = "السجل"
        override val proposedTimeToast = "تم إرسال الموعد المقترح للعميل."
        override val bookingAcceptedToast = "تم قبول الموعد وجدولة التذكير!"
        override val bookingDeclinedToast = "تم رفض طلب الحجز."
        override val bookingCancelledToast = "تم إلغاء الحجز."
        override val pharmacistProposedNotif = "اقترح الصيدلي موعداً جديداً لحجزك."
        override val pharmacistAcceptedNotif = "تم قبول طلب الخدمة الطبية الخاص بك!"
        override val pharmacistDeclinedNotif = "تحديث بخصوص طلب الخدمة الطبية الخاص بك."
        override val customerCounterProposedNotif = "أرسل العميل تحديثاً على طلب الحجز."
        override val servicesHeroBadge = "دواك الطبية"
        override val servicesHeroSubtitle = "رعاية صيدلانية متكاملة بالصيدلية أو المنزل"
        override val servicesBpmUnit = "نبضة/د"
        override val servicesPillInPharmacy = "في الصيدلية"
        override val servicesPillAtHome = "في المنزل"
        override val servicesPillQuickBooking = "حجز سريع"
        override val servicesFilterAll = "الكل"
        override val servicesFilterMeasurements = "قياسات"
        override val servicesFilterInjections = "حقن"
        override val servicesFilterNursing = "تمريض"
        override val servicesChatAvailableNowFree = "متاح الآن، مجانًا"
        override val servicesChatStartShort = "ابدأ"
        override val servicesAvailableSectionTitle = "الخدمات المتاحة"
        override val servicesBookShort = "احجز"
        override val customerPortal = "عميل"
        override val ownerPortal = "مالك الصيدلية"
        override val login = "تسجيل الدخول"
        override val signUp = "إنشاء حساب"
        override val emailOrPhone = "رقم الهاتف أو البريد"
        override val password = "كلمة المرور"
        override val demoOwnerNote = "تسجيل دخول الصيدلي المسؤول (${PharmacyConfig.OWNER_NAME_AR})"
        override val fillDemoCredentials = "تعبئة سريعة للصيدلي"
        override val invalidCredentials = "رقم الهاتف أو كلمة المرور غير صحيحة. يرجى المحاولة مرة أخرى."
        override val authPhoneNotRegistered = "الرقم غير مسجّل"
        override val authWrongPassword = "الباسورد غلط"
        override val authConnectionError = "مشكلة اتصال"
        override val logout = "تسجيل الخروج"
        override val profile = "ملفي الشخصي"
        override val editProfileAction = "تعديل"
        override val editProfileTitle = "تعديل الملف الشخصي"
        override val noAddressAddedYet = "لم يتم إضافة عنوان بعد"
        override val deliveryAddressesTitle = "عناوين التوصيل"
        override val defaultAddressBadge = "الافتراضي"
        override val setAsDefault = "تعيين كافتراضي"
        override val editAddress = "تعديل العنوان"
        override val saveChanges = "حفظ التغييرات"
        override val profileUpdatedToast = "تم حفظ بيانات الملف الشخصي بنجاح."
        override val addAddress = "إضافة عنوان محفوظ"
        override val newAddressHint = "الشارع، رقم العقار، الدور، الشقة..."
        override val save = "حفظ"
        override val cancel = "إلغاء"
        override val delete = "حذف"
        override val overviewTab = "نظرة عامة"
        override val manageOrdersTab = "الطلبات"
        override val inventoryTab = "المخزون"
        override val productImagesTab = "صور المنتجات"
        override val importExcelTab = "استيراد Excel"
        override val ownerSectionsTitle = "الأقسام"
        override val drawerManagementTitle = "الإدارة"
        override val ownerChatsSectionTitle = "المحادثات"
        override val salesAndReportsTab = "المبيعات والتقارير"
        override val today = "اليوم"
        override val thisWeek = "الأسبوع"
        override val thisMonth = "الشهر"
        override val allTime = "الكل"
        override val totalSales = "الوحدات المباعة"
        override val totalOrders = "عدد الطلبات"
        override val revenueLabel = "الإيرادات"
        override val lowStockAlerts = "تنبيهات نقص المخزون"
        override val salesOverTime = "مؤشر المبيعات عبر الزمن"
        override val topMedicines = "الأدوية الأكثر طلباً"
        override val top10Requested = "أعلى 10 أدوية طلباً"
        override val incomingBookings = "طلبات الخدمات الطبية الواردة"
        override val updateStatus = "تحديث الحالة"
        override val addProduct = "إضافة منتج"
        override val editProduct = "تعديل منتج"
        override val stockQty = "الرصيد"
        override val priceLabel = "السعر"
        override val sectionLabel = "القسم"
        override val medicineSection = "الأدوية"
        override val skincareSection = "العناية بالبشرة"
        override val restockPlus20 = "+20 مخزون"
        override val cleanupReportTitle = "تقرير تنظيف بيانات المنتجات"
        override val totalMedicinesLabel = "إجمالي الأدوية"
        override val totalSkincareLabel = "إجمالي العناية بالبشرة"
        override val duplicatesRemovedLabel = "المكررات المحذوفة"
        override val missingPriceOrImageLabel = "ناقص السعر أو الصورة"
        override val missingPriceCountFormat = "%1\$d بدون سعر"
        override val missingImageCountFormat = "%1\$d بدون صورة"
        override val runCleanupAction = "تشغيل التنظيف"
        override val cleanupCompleteToast = "تم تنظيف بيانات الكتالوج بنجاح."
        override val importTitle = "استيراد كتالوج إكسل / CSV"
        override val importSubtitle = "يدعم ملفات .xlsx و .xls و .csv مع التعرف التلقائي على الأعمدة العربية والإنجليزية لآلاف الأصناف."
        override val pickFilesBtn = "اختيار ملفات Excel / CSV"
        override val importBundledCsvs = "استيراد قواعد الصيدلية المرفقة"
        override val columnMapping = "تأكيد مطابقة الأعمدة"
        override val previewFirst20 = "معاينة الصفوف"
        override val previewTitle = "معاينة التحقق قبل الحفظ"
        override val validRows = "صالح"
        override val invalidRows = "غير صالح"
        override val newRowsLabel = "جديد"
        override val duplicateRowsLabel = "موجود / مكرر"
        override val skippedRowsLabel = "متخطى"
        override val previewFilterAll = "الكل"
        override val previewFilterNew = "الجديد"
        override val previewFilterDuplicates = "المكرر"
        override val previewFilterInvalid = "غير الصالح"
        override val willUpdateBadge = "تحديث"
        override val willInsertBadge = "جديد"
        override val duplicateInFileBadge = "مكرر بالملف"
        override val sheetsDetectedFormat = "أوراق العمل: %1\$s"
        override val importProgressFormat = "دفعة %1\$d / %2\$d • %3\$d / %4\$d صنف"
        override val retryResumeImport = "إعادة المحاولة / استكمال الدفعات المتبقية"
        override val importBatchErrorFormat = "توقف الاستيراد عند الدفعة %1\$d: %2\$s"
        override val dbVerificationFormat = "إجمالي قاعدة البيانات: %1\$d دواء + %2\$d عناية وتجميل = %3\$d منتج"
        override val updateExistingToggle = "تحديث المنتجات الموجودة (مطابقة بالاسم أو الباركود)"
        override val updateExistingDesc = "إعادة الرفع تحدّث الأصناف المطابقة على دفعات دون إنشاء أي تكرار."
        override val runImportBtn = "استيراد الأصناف الصالحة"
        override val importCompleteToast = "تم استيراد الكتالوج بنجاح!"
        override val aiImageFinder = "الباحث التلقائي لصور المنتجات"
        override val aiImageFinderSub = "يجلب الصور ويتحقق من جودتها على دفعات من 5 منتجات مع حفظ دائم لكل صنف."
        override val foundTab = "تم العثور"
        override val missingTab = "مفقودة"
        override val needsReviewTab = "بحاجة لمراجعة"
        override val fetchMissingImages = "جلب الصور المفقودة"
        override val pauseFetching = "إيقاف مؤقت"
        override val resumeFetching = "استئناف"
        override val pausedStatus = "متوقف مؤقتاً"
        override val imagesFoundProgressFormat = "%1\$d / %2\$d صورة متوفرة"
        override val imageReviewNote = "تنبيه للمالك: الصور التي يتم جلبها تلقائياً قد تكون غير دقيقة أو محمية بحقوق نشر، يرجى مراجعتها."
        override val approveImage = "اعتماد"
        override val removeImage = "إزالة"
        override val searchAgain = "إعادة البحث"
        override val pasteImageUrl = "لصق رابط"
        override val replaceUpload = "رفع صورة"
        override val customSearchQuery = "استعلام بحث مخصص"
        override val enterImageUrlHint = "https://example.com/product-box.jpg"
        override val sourcePageLabel = "المصدر"
        override val confidenceLabel = "الثقة"
        override val searchingImages = "جاري جلب الصور في الخلفية..."
        override val invalidImageUrlToast = "تعذر التحقق من رابط الصورة (يجب أن يكون 300×300 على الأقل ومن مصدر مباشر)."
        override val noImagesInCategory = "لا توجد منتجات في هذا التصنيف حالياً."
        override val searchBack = "رجوع"
        override val appearanceSettings = "المظهر والوضع الداكن"
        override val languageLabel = "لغة التطبيق"
        override val aboutAppTitle = "عن صيدلية دواك"
        override val aboutAppBody = "صيدلية تابعة للدكتورة آية مطاوع، بنوفرلك الدواء ومنتجات العناية بتوصيل سريع وخدمة موثوقة."
        override val aboutOwnerLabel = "صاحبة الصيدلية"
        override val aboutOwnerValue = "د. آية مطاوع"
        override val aboutPharmacistLabel = "الصيدلي: محمد وليد حجاج (موجود مع الدكتورة آية مطاوع)"
        override val aboutPharmacistTitle = "الصيدلي"
        override val aboutPharmacistValue = "محمد وليد حجاج"
        override val aboutLocationLabel = "موقع الصيدلية"
        override val aboutDesignersLabel = "مصممو التطبيق"
        override val aboutDesignersValue = "Team Nova Bolt"
        override val aboutServicesLine = "أدوية · عناية بالبشرة · تمريض منزلي · خدمات طبية"
        override val appVersionLabel = "الإصدار ${PharmacyConfig.APP_VERSION}"
        override val orderReceiptTitle = "فاتورة صيدلية دواك"
        override val menu = "القائمة"
        override val cart = "السلة"
        override val loginOrCreateAccount = "تسجيل الدخول / إنشاء حساب"
        override val quickLinks = "روابط سريعة"
        override val aboutDawak = "عن صيدلية دواك"
        override val importProducts = "استيراد المنتجات"
        override val importReviewTitle = "مراجعة الاستيراد وملخص الملف"
        override val importReviewTotalRows = "إجمالي الصفوف: %d"
        override val importReviewNew = "الجديدة: %d"
        override val importReviewPriceUpdated = "المحدثة الأسعار: %d"
        override val importReviewDuplicates = "المكررة / المتطابقة: %d"
        override val importReviewRejected = "المرفوضة: %d"
        override val importPreviewFirst20 = "معاينة أول 20 صف"
        override val importReportAdded = "تمت الإضافة: %d"
        override val importReportUpdated = "تم التحديث: %d"
        override val importReportFailed = "فشل: %d"
        override val importFailedRowsTitle = "تقرير الصفوف الفاشلة"
        override val downloadFailedCsv = "تحميل الصفوف الفاشلة كملف CSV"
        override val quotaOrPermissionError = "خطأ: تجاوز حصة الاستخدام (Quota) أو رفض الصلاحيات (Permission Denied). يرجى التحقق من صلاحيات حساب الصيدلي."
        override val yourPharmacist = "الصيدلي المسؤول"
        override val close = "إغلاق"
        override val switchToLanguage = "English"
        override val tapToToggle = "انقر لتبديل اللغة"
        override val alreadyHaveAccount = "لديك حساب بالفعل؟"
        override val newToDawak = "ليس لديك حساب؟"
        override val showPassword = "إظهار كلمة المرور"
        override val hidePassword = "إخفاء كلمة المرور"
        override val appSettingsGroup = "إعدادات التطبيق"
        override val helpAndInfoGroup = "المساعدة والمعلومات"
        override val pharmacistToolsGroup = "أدوات الصيدلي"
        override val verifiedAccount = "حساب موثّق"
        override val guestUserLabel = "زائر"
        override val guestSubtitle = "سجّل الدخول لحفظ الطلبات والحجوزات"
        override val signInCreateAccountCta = "تسجيل الدخول / إنشاء حساب"
        override val aboutDawakMenu = "عن دواك"
        override val contactUs = "تواصل معنا"
        override val privacyPolicy = "سياسة الخصوصية"
        override val tapToCall = "اضغط للاتصال"
        override val pharmacyLocationLabel = PharmacyConfig.PHARMACY_ADDRESS_AR
        override val privacyPolicyTitle = "سياسة الخصوصية"
        override val privacyPolicySections = listOf(
            "البيانات التي نجمعها" to "نجمع الاسم ورقم الهاتف وعنوان التوصيل فقط لتجهيز وتوصيل طلباتك وحجوزاتك.",
            "الروشتات والبيانات الصحية" to "تُعرض صور الروشتات لفريق الصيدلية فقط لتجهيز طلبك ولا تتم مشاركتها مع أي طرف آخر.",
            "للاستفسار" to "يمكنك التواصل مع الصيدلية من خلال \"تواصل معنا\" في القائمة."
        )
        override val activeStatusBadge = "متاح"
        override val chooseAvatarSectionTitle = "اختر صورة حسابك"
        override val chooseAvatarSectionSubtitle = "ارفع صورتك الشخصية أو اختر أفاتار طبي من دواك."
        override val personalPhotoTitle = "الصورة الشخصية"
        override val uploadFromGallery = "من المعرض"
        override val takeCameraPhoto = "الكاميرا"
        override val replacePhoto = "تغيير الصورة"
        override val deletePhoto = "حذف الصورة"
        override val savePhotoAction = "حفظ الصورة"
        override val saveAvatarAction = "حفظ الأفاتار"
        override val restoreDefaultAvatar = "استعادة الأفاتار الافتراضي"
        override val adjustPhotoTitle = "تعديل وقص الصورة"
        override val adjustPhotoHint = "اسحب لتحريك الصورة وكبّرها باللمس أو الشريط داخل الدائرة."
        override val zoomLabel = "التكبير"
        override val resetCropAction = "إعادة ضبط"
        override val activeSourcePhoto = "المفعّل الآن: صورتك الشخصية"
        override val activeSourceAvatar = "المفعّل الآن: أفاتار الصيدلية"
        override val activeSourceDefault = "المفعّل الآن: الأفاتار الافتراضي"
        override val usePersonalPhotoInstead = "تفعيل صورتي الشخصية"
        override val savedPhotoPreservedNote = "صورتك الشخصية محفوظة بأمان ولن يتم حذفها."
        override val pendingPreviewHint = "معاينة مختارة — اضغط حفظ الأفاتار للتطبيق."
        override val photoSavedToast = "تم حفظ الصورة الشخصية بنجاح."
        override val photoDeletedToast = "تم حذف الصورة الشخصية."
        override val avatarSavedToast = "تم حفظ الأفاتار المختار."
        override val defaultAvatarRestoredToast = "تمت استعادة الأفاتار الافتراضي."
        override val photoErrUnsupportedFormat = "صيغة غير مدعومة. يرجى اختيار صورة JPG أو JPEG أو PNG أو WEBP فقط."
        override val photoErrTooLarge = "حجم الصورة يتجاوز الحد المسموح (8 ميجابايت كحد أقصى)."
        override val photoErrReadFailed = "تعذر قراءة الصورة المختارة. يرجى تجربة صورة أخرى."
        override val photoErrSaveFailed = "تعذر حفظ الصورة. يرجى المحاولة مرة أخرى."
        override val photoErrCameraDenied = "يلزم منح إذن الكاميرا لالتقاط صورة شخصية."
        override val photoErrCameraUnavailable = "تعذر فتح الكاميرا على هذا الجهاز."
        override val avatarYoungMan = "شاب"
        override val avatarYoungWoman = "شابة"
        override val avatarBeardedMan = "رجل ملتحي"
        override val avatarHijabWoman = "محجبة"
        override val avatarOlderMan = "رجل مسن"
        override val avatarOlderWoman = "امرأة مسنة"
        override val avatarBoyTeen = "صبي"
        override val avatarGirlTeen = "فتاة"
        override val optionalTag = "اختياري"
        override val addAlternativeDateAction = "إضافة موعد بديل"
        override val submittingLabel = "جاري الإرسال..."
        override val errRequiredField = "هذا الحقل مطلوب."
        override val errInvalidPhoneEgyptian = "أدخل رقم هاتف صحيح من 11 رقم يبدأ بـ 01"
        override val errInvalidAddress = "يرجى إدخال عنوان توصيل واضح."
        override val errPasswordTooShort = "كلمة المرور يجب أن تكون 4 أحرف على الأقل."
        override val errInvalidPrice = "أدخل سعراً صحيحاً أكبر من صفر."
        override val errInvalidStock = "أدخل كمية مخزون صحيحة."
        override val phoneHintEgyptian = "01xxxxxxxxx"
        override val notesFieldHint = "أي ملاحظات طبية أو حساسية أو تعليمات إضافية..."
        override val myHealthTitle = "صحتي"
        override val myHealthGroupTitle = "الرعاية الصحية"
        override val myHealthMedicationsItem = "اليوم والأدوية"
        override val myHealthDoseScheduleItem = "جدول الجرعات"
        override val myHealthRefillsItem = "إعادة التعبئة"
        override val myHealthProfileItem = "الملف الصحي"
        override val dailyTrackingItem = "متابعتي اليومية"
        override val womenHealthItem = "صحة المرأة"
        override val comingSoon = "قريبًا"
        override val bloodSugarTitle = "السكر"
        override val bloodPressureTitle = "الضغط"
        override val fastingContext = "صائم"
        override val postMealContext = "بعد الأكل"
        override val bedtimeContext = "قبل النوم"
        override val randomContext = "عشوائي"
        override val systolicLabel = "الضغط الانقباضي"
        override val diastolicLabel = "الضغط الانبساطي"
        override val pulseLabel = "النبض (اختياري)"
        override val addReadingAction = "إضافة قراءة جديدة"
        override val averageLabel = "المتوسط"
        override val last7DaysLabel = "آخر 7 أيام"
        override val last30DaysLabel = "آخر 30 يومًا"
        override val sugarWarningCard = "هذه قراءة تحتاج انتباه، تواصل مع طبيبك أو الصيدلي"
        override val bpWarningCard = "قراءة مرتفعة جدًا، اطلب مساعدة طبية فورًا"
        override val healthDisclaimerNote = "هذه المتابعة لأغراض التسجيل فقط ولا تغني عن استشارة الطبيب" 
        override val myHealthHomeEmptySubtitle = "نظّم أدويتك ومواعيد الجرعات بأمان"
        override val myHealthAuthGateTitle = "سجّل الدخول لفتح صحتي"
        override val myHealthAuthGateBody = "تبقى أدويتك ومواعيد جرعاتك وملفك الصحي خاصة داخل حسابك الشخصي فقط."
        override val myHealthAuthGateCta = "تسجيل الدخول / إنشاء حساب"
        override val myHealthConsentTitle = "سجل صحي خاص"
        override val myHealthConsentBody = "يتم حفظ أدويتك وجدول الجرعات وملاحظاتك الصحية بخصوصية تامة داخل حسابك على هذا الجهاز ولا تظهر لأي مستخدم آخر. يمكنك حذف جميع البيانات الصحية في أي وقت."
        override val myHealthConsentCta = "فهمت، متابعة"
        override val addMedicationAction = "إضافة دواء"
        override val editMedicationTitle = "تعديل الدواء"
        override val activeMedicationsTitle = "الأدوية الحالية"
        override val pausedMedicationsTitle = "الأدوية المتوقفة مؤقتاً"
        override val nextDoseTitle = "الجرعة القادمة"
        override val takenAction = "تم التناول"
        override val logAsNeededDose = "تسجيل تناول جرعة"
        override val skipAction = "تخطي"
        override val snoozeAction = "تأجيل"
        override val markPastTakenAction = "تحديد كمأخوذة"
        override val doseMarkedTakenToast = "تم تسجيل الجرعة وتحديث الرصيد المتبقي."
        override val doseSkippedToast = "تم تسجيل تخطي الجرعة."
        override val doseSnoozedToast = "تم تأجيل التذكير."
        override val lowStockStripTitle = "قاربت على الانتهاء"
        override val reorderRefillAction = "طلب 30 يوم"
        override val receivedRefillAction = "استلمته"
        override val callPharmacyAction = "اتصال بالصيدلية"
        override val noMedicationsTitle = "لم تُضف أي أدوية بعد"
        override val noMedicationsBody = "أضف أدويتك للحصول على تذكير دقيق بمواعيد الجرعات ومتابعة الرصيد المتبقي."
        override val noScheduleDosesToday = "لا توجد جرعات مجدولة لهذا اليوم."
        override val noRefillsNeededTitle = "رصيد أدويتك مطمئن"
        override val noRefillsNeededBody = "سننبهك هنا قبل نفاد أي دواء بوقت كافٍ."
        override val stepSearchAndForm = "1 • اسم الدواء والشكل"
        override val stepDoseAndSchedule = "2 • الجرعة والمواعيد"
        override val stepSupplyAndReminders = "3 • الرصيد والتنبيه"
        override val searchCatalogOrManualHint = "ابحث في كتالوج دواك أو اكتب الاسم..."
        override val medicationNameLabel = "اسم الدواء"
        override val strengthLabel = "التركيز (مثال: 500 mg)"
        override val activeIngredientLabel = "المادة الفعالة"
        override val dosageFormLabel = "الشكل الدوائي"
        override val doseAmountLabel = "الجرعة في المرة"
        override val doseUnitLabel = "الوحدة"
        override val frequencyLabel = "التكرار"
        override val freqOnceDaily = "مرة يومياً"
        override val freqTwiceDaily = "مرتين يومياً"
        override val freqThreeTimes = "3 مرات يومياً"
        override val freqEveryXHours = "كل X ساعات"
        override val freqSpecificDays = "أيام محددة"
        override val freqAsNeeded = "عند اللزوم"
        override val everyHoursFormat = "كل %1\$d ساعات"
        override val mealRelationLabel = "علاقة الجرعة بالأكل"
        override val mealBefore = "قبل الأكل"
        override val mealWith = "مع الأكل"
        override val mealAfter = "بعد الأكل"
        override val mealEmptyStomach = "على معدة فارغة"
        override val mealAnytime = "في أي وقت"
        override val remainingQtyLabel = "الكمية المتوفرة حالياً"
        override val alertWhenDaysLeftLabel = "تنبيه عند بقاء (أيام)"
        override val startDateLabel = "تاريخ البدء"
        override val endDateLabel = "تاريخ الانتهاء"
        override val remindersToggleLabel = "تفعيل تذكير الجرعات"
        override val allergyConflictTitle = "تنبيه تعارض مع الحساسية"
        override val allergyConflictBody = "قد يتعارض هذا الدواء مع حساسية محفوظة في ملفك الصحي: %1\$s. يرجى مراجعة الطبيب أو الصيدلي قبل التناول."
        override val allergyConflictSaveAnyway = "حفظ على أي حال"
        override val allergyConflictGoBack = "مراجعة"
        override val saveMedicationAction = "حفظ الدواء"
        override val medicationSavedToast = "تم حفظ الدواء وتحديث التذكيرات."
        override val pauseMedicationAction = "إيقاف مؤقت"
        override val resumeMedicationAction = "استئناف"
        override val deleteMedicationAction = "حذف الدواء"
        override val deleteMedicationConfirm = "هل تريد حذف هذا الدواء وجميع تذكيراته المجدولة؟"
        override val medicationPausedToast = "تم إيقاف الدواء مؤقتاً."
        override val medicationResumedToast = "تم استئناف الدواء."
        override val medicationDeletedToast = "تم حذف الدواء."
        override val weeklyAdherenceTitle = "الالتزام خلال 7 أيام"
        override val todayPeriodMorning = "الصباح"
        override val todayPeriodNoon = "الظهر"
        override val todayPeriodEvening = "المساء"
        override val todayPeriodNight = "الليل"
        override val statusUpcoming = "قادمة"
        override val statusDoseTaken = "تم التناول"
        override val statusMissed = "فائتة"
        override val statusSkipped = "متخطاة"
        override val statusSnoozed = "مؤجلة"
        override val daysLeftFormat = "يكفي %1\$d ي"
        override val chronicConditionsTitle = "الأمراض المزمنة"
        override val allergiesTitle = "حساسية الأدوية"
        override val searchAllergyHint = "ابحث عن نوع أو مادة حساسية..."
        override val customConditionOrAllergyHint = "إضافة بند آخر..."
        override val healthNotesLabel = "ملاحظات صحية شخصية"
        override val saveHealthProfileAction = "حفظ الملف الصحي"
        override val healthProfileSavedToast = "تم حفظ الملف الصحي"
        override val myHealthMedicalDisclaimer = "هذا السجل لتنظيمك الشخصي ولا يغني عن استشارة الطبيب أو الصيدلي."
        override val reminderPreferencesTitle = "إعدادات التذكير"
        override val followUpReminderLabel = "تنبيه متابعة (+30 دقيقة عند عدم التأكيد)"
        override val defaultSnoozeLabel = "مدة التأجيل الافتراضية"
        override val quietHoursLabel = "ساعات الهدوء"
        override val missedGraceLabel = "تُحسب فائتة بعد"
        override val soundVibrationLabel = "الصوت والاهتزاز"
        override val privateNotificationLabel = "الوضع الخاص للإشعارات"
        override val privateNotificationDesc = "إخفاء أسماء الأدوية من تنبيهات شاشة القفل"
        override val permissionRationaleTitle = "تفعيل تذكير الأدوية"
        override val permissionRationaleBody = "يستخدم تطبيق دواك الإشعارات والمنبهات الدقيقة لتذكيرك بمواعيد جرعاتك في وقتها حتى عند إغلاق التطبيق."
        override val permissionGrantAction = "تفعيل التذكيرات"
        override val exactAlarmWarning = "المنبهات الدقيقة معطلة في إعدادات النظام. يُرجى السماح بالمنبهات والتذكيرات لضمان وصول التنبيه في موعده."
        override val exactAlarmSettingsAction = "فتح الإعدادات"
        override val deleteAllHealthDataAction = "حذف جميع بياناتي الصحية"
        override val deleteAllHealthDataTitle = "حذف جميع البيانات الصحية؟"
        override val deleteAllHealthDataConfirm = "سيتم حذف جميع الأدوية وسجلات الجرعات والملف الصحي وإلغاء التذكيرات نهائياً من حسابك."
        override val deleteAllHealthDataDoneToast = "تم مسح بياناتك الصحية"
        override val productNotInCatalogForReorder = "هذا الدواء غير متوفر حالياً في المتجر. يمكنك الاتصال بالصيدلية مباشرة."
        override val reorderAddedToCartToast = "تمت إضافة كمية إعادة التعبئة إلى السلة."
        override val refillReceivedToast = "تم تحديث رصيد الدواء بنجاح."
        override val retryAction = "إعادة المحاولة"
        override val chatWithPharmacistTitle = "تواصل مع صيدلي"
        override val chatWithPharmacistDesc = "اسأل الصيدلي عن دوائك، ابعت رسالة أو تسجيل صوتي أو صورة"
        override val chatFreeLabel = "مجانًا"
        override val startChatAction = "ابدأ المحادثة"
        override val chatLoginRequiredTitle = "سجّل الدخول للتواصل مع صيدلي"
        override val chatLoginRequiredBody = "سجّل الدخول بحسابك في دواك لمراسلة الصيدلي بخصوصية والاحتفاظ بسجل محادثتك."
        override val chatConnectGoogleTitle = "تأكيد حساب Google لبدء المحادثة"
        override val chatConnectGoogleBody = "سجّل الدخول بحساب Google مرة واحدة لتفعيل المحادثة الفورية الآمنة مع الصيدلي."
        override val chatConnectGoogleAction = "المتابعة بحساب Google"
        override val chatMissingInfoBannerTitle = "أضف بياناتك ليتمكن الصيدلي من التعرف عليك"
        override val chatMissingInfoNamePlaceholder = "الاسم"
        override val chatMissingInfoPhonePlaceholder = "رقم الهاتف (مثال 010...)"
        override val chatMissingInfoSaveAction = "حفظ"
        override val chatMissingInfoSavedToast = "تم حفظ البيانات"
        override val chatMissingInfoInvalidError = "يرجى إدخال بيانات صحيحة"
        override val chatPharmacistStatus = "سيرد عليك الصيدلي في أقرب وقت"
        override val chatEmergencyNotice = "هذه المحادثة ليست لحالات الطوارئ. في حالة الطوارئ افتح أرقام الطوارئ."
        override val chatOpenEmergencyAction = "أرقام الطوارئ"
        override val chatMedicalDisclaimer = "لا تتناول دواء بناءً على المحادثة فقط. استشر الصيدلي."
        override val chatDeleteConversationAction = "حذف محادثتي"
        override val chatDeleteConfirmTitle = "حذف محادثتي؟"
        override val chatDeleteConfirmBody = "سيتم حذف المحادثة وجميع الرسائل والصور والتسجيلات الصوتية نهائياً."
        override val chatDeletedToast = "تم حذف المحادثة."
        override val chatEmptyTitle = "ابدأ محادثة مع صيدلي دواك"
        override val chatEmptyBody = "اختر موضوعاً سريعاً بالأسفل أو اكتب سؤالك."
        override val chatSuggestionMedicine = "اسأل عن دواء"
        override val chatSuggestionSideEffects = "الآثار الجانبية"
        override val chatSuggestionAlternative = "بديل دوائي"
        override val chatInputPlaceholder = "اكتب رسالة..."
        override val chatSendAction = "إرسال"
        override val chatAttachAction = "إرفاق صورة"
        override val chatMicAction = "تسجيل صوتي"
        override val chatToday = "اليوم"
        override val chatYesterday = "أمس"
        override val chatLoadOlder = "تحميل رسائل أقدم"
        override val chatSendingStatus = "جاري الإرسال..."
        override val chatFailedStatus = "فشل الإرسال"
        override val chatOfflineQueuedNote = "لا يوجد اتصال — سيتم إرسال رسائلك تلقائياً عند عودة الإنترنت."
        override val chatRateLimitError = "بلغت الحد الأقصى (20 رسالة في الدقيقة). يرجى الانتظار لحظة."
        override val chatMoreOptions = "خيارات المحادثة"
        override val chatDismissNotice = "إغلاق التنبيه"
        override val chatPhotoPreviewLabel = "صورة"
        override val chatVoicePreviewLabel = "تسجيل صوتي"
        override val chatChooseGallery = "اختيار من المعرض"
        override val chatTakePhoto = "التقاط صورة"
        override val chatAttachPhotoTitle = "إرسال صورة"
        override val chatAddCaptionHint = "أضف تعليقاً (اختياري)"
        override val chatSendPhotoAction = "إرسال الصورة"
        override val chatHoldToRecord = "اضغط مطولاً لتسجيل رسالة صوتية"
        override val chatSlideToCancel = "اسحب للإلغاء"
        override val chatRecordingCancelled = "تم إلغاء التسجيل الصوتي"
        override val chatVoiceTooShort = "اضغط مطولاً على زر الميكروفون للتسجيل"
        override val chatMaxVoiceDurationNote = "الحد الأقصى 2:00"
        override val chatCompressingPhoto = "جاري تجهيز الصورة..."
        override val chatPhotoError = "تعذّر معالجة الصورة. يرجى اختيار صورة أخرى."
        override val chatVoiceError = "تعذّر تسجيل أو تشغيل الرسالة الصوتية."
        override val chatCameraRationaleTitle = "مطلوب إذن الكاميرا"
        override val chatCameraRationaleBody = "اسمح بالوصول إلى الكاميرا لتصوير الدواء أو الروشتة وإرسالها إلى الصيدلي."
        override val chatMicRationaleTitle = "مطلوب إذن الميكروفون"
        override val chatMicRationaleBody = "اسمح بالوصول إلى الميكروفون لتسجيل رسائل صوتية وإرسالها إلى الصيدلي."
        override val chatPermissionAllowAction = "متابعة"
        override val chatPermissionDeniedTitle = "الإذن غير مفعّل"
        override val chatCameraDeniedBody = "تم رفض إذن الكاميرا. يمكنك تفعيله من إعدادات التطبيق لالتقاط الصور."
        override val chatMicDeniedBody = "تم رفض إذن الميكروفون. يمكنك تفعيله من إعدادات التطبيق لإرسال تسجيلات صوتية."
        override val chatOpenSettingsAction = "فتح الإعدادات"
        override val chatPlayVoiceDesc = "تشغيل التسجيل الصوتي"
        override val chatPauseVoiceDesc = "إيقاف مؤقت للتسجيل الصوتي"
        override val chatCloseImageViewerDesc = "إغلاق عارض الصورة"
        override val chatPatientChatsTitle = "محادثات المرضى"
        override val chatSearchPatientsHint = "ابحث باسم المريض أو رقم الهاتف..."
        override val chatFilterAll = "الكل"
        override val chatFilterUnread = "غير مقروءة"
        override val chatFilterResolved = "تم حلها"
        override val chatCopyNumberAction = "نسخ الرقم"
        override val chatNumberCopiedToast = "تم نسخ الرقم"
        override val chatMarkResolvedAction = "تحديد كمحلولة"
        override val chatReopenAction = "إعادة فتح"
        override val chatStatusResolved = "محلولة"
        override val chatStatusOpen = "مفتوحة"
        override val chatNoConversationsYet = "لا توجد محادثات مرضى بعد"
        override val chatNoConversationsSub = "ستظهر رسائل المرضى هنا فور وصولها."
        override val chatNoMatchingConversations = "لا توجد محادثات مطابقة للبحث أو الفلتر."
        override val chatPharmacistGoogleGateTitle = "ربط حساب Google للصيدلي"
        override val chatPharmacistGoogleGateBody = "سجّل الدخول بحساب Google المعتمد للصيدلي لعرض محادثات المرضى والرد عليها."
        override val chatResolvedToast = "تم تحديد المحادثة كمحلولة."
        override val chatReopenedToast = "تم إعادة فتح المحادثة."
        override val chatPatientPhoneLabel = "هاتف المريض"
        override val chatAttachTitle = "إرفاق"
        override val chatChooseFile = "ملف (PDF، Word، Excel، ZIP...)"
        override val chatFilePreviewLabel = "ملف"
        override val chatFileTooLargeError = "حجم الملف يتجاوز الحد الأقصى 15 ميجابايت."
        override val chatFileError = "تعذّر إرفاق هذا الملف. يرجى اختيار ملف آخر."
        override val chatPreparingFile = "جاري تجهيز الملف..."
        override val chatDownloadOpenFile = "فتح"
        override val chatDownloadingFile = "جاري التحميل..."
        override val chatOpenFileError = "لا يوجد تطبيق لفتح هذا النوع من الملفات."
        override val chatPauseRecordingDesc = "إيقاف التسجيل مؤقتاً"
        override val chatResumeRecordingDesc = "استئناف التسجيل"
        override val chatCancelRecordingDesc = "إلغاء التسجيل"
        override val chatSendVoiceDesc = "إرسال التسجيل الصوتي"
        override val chatRecordingPausedLabel = "متوقف مؤقتاً"
        override val chatPlaybackSpeedDesc = "سرعة التشغيل"
        override val chatConnectingStatus = "جاري الاتصال..."
        override val chatSessionErrorNote = "تعذّر الاتصال بخدمة المحادثة. اضغط إعادة المحاولة."
        override val chatStorageNotEnabledError =
            "خدمة تخزين المرفقات غير متاحة حالياً."
        override val chatStoragePermissionError =
            "تم رفض رفع المرفق بسبب صلاحيات التخزين. يرجى التواصل مع الدعم."
        override val chatStorageNetworkError =
            "انقطع الاتصال أثناء رفع المرفق. اضغط إعادة المحاولة."
        override val chatStorageRejectedError =
            "تعذّر رفع هذا الملف. يرجى اختيار ملف آخر."
        override val chatVoiceSendFailedWithCode = "فشل إرسال التسجيل الصوتي (%s)"
        override val chatMarkUnreadAction = "تحديد كغير مقروءة"
        override val chatMarkReadAction = "تحديد كمقروءة"
        override val chatMarkedUnreadToast = "تم تحديد المحادثة كغير مقروءة."
        override val chatMarkedReadToast = "تم تحديد المحادثة كمقروءة."
        override val chatScrollToBottomDesc = "الانتقال إلى أحدث رسالة"
        override val chatReleaseToSend = "ارفع إصبعك للإرسال"
        override val chatReleaseToCancel = "ارفع إصبعك للإلغاء"
        override val chatReplyAction = "رد"
        override val chatDeleteForEveryoneAction = "حذف لدى الجميع"
        override val chatDeleteMessageTitle = "حذف الرسالة؟"
        override val chatDeleteMessageBody = "سيتم حذف هذه الرسالة لدى الجميع في هذه المحادثة."
        override val chatMessageDeletedPlaceholder = "تم حذف هذه الرسالة"
        override val chatMessageDeletedToast = "تم حذف الرسالة."
        override val chatDeleteMessageFailedToast = "تعذّر حذف هذه الرسالة."
        override val chatReplyingToLabel = "الرد على"
        override val chatCancelReplyDesc = "إلغاء الرد"
        override val chatYouLabel = "أنت"
        override val chatOriginalMessageNotFoundToast = "الرسالة الأصلية غير محمّلة بعد. اضغط تحميل الرسائل الأقدم."
        override val chatWallpaperMenuAction = "خلفية المحادثة"
        override val chatPersonalizeTitle = "خلفية وألوان المحادثة"
        override val chatWallpaperSectionTitle = "الخلفية"
        override val chatBubbleThemeSectionTitle = "ألوان الرسائل"
        override val chatChooseFromGallery = "من المعرض"
        override val chatCustomWallpaperLabel = "صورة من المعرض"
        override val chatWallpaperRoyalMedical = "الأزرق الملكي"
        override val chatWallpaperCapsules = "كبسولات الصيدلية"
        override val chatWallpaperBotanical = "العناية الطبيعية"
        override val chatWallpaperWaves = "أمواج الياقوت"
        override val chatWallpaperCrystal = "الشبكة الكريستالية"
        override val chatThemeRoyalBlue = "أزرق ملكي"
        override val chatThemeClinicalTeal = "أخضر طبي"
        override val chatThemeDeepIndigo = "نيلي فاخر"
        override val chatThemeEmeraldCare = "زمردي هادئ"
        override val chatThemeRoyalViolet = "بنفسجي ملكي"
        override val chatWallpaperUpdatedToast = "تم تحديث خلفية المحادثة."
        override val chatWallpaperErrorToast = "تعذّر تحميل الصورة المختارة."
        override val chatCompressingWallpaper = "جارٍ تجهيز الخلفية..."
        override val chatPreviewReceivedSample = "أهلاً بك! كيف يمكنني مساعدتك اليوم؟"
        override val chatPreviewSentSample = "هل هذا الدواء آمن بعد الأكل؟"
        override val chatAttachUnavailableMessage = "الإرفاق غير متاح حالياً."
        override val chatGalleryUnavailableError = "تعذّر فتح معرض الصور على هذا الجهاز."
        override val chatCameraUnavailableError = "لا يوجد تطبيق كاميرا متاح على هذا الجهاز."
        override val chatFilePickerUnavailableError = "تعذّر فتح منتقي الملفات على هذا الجهاز."
        override val notificationsSettingsGroup = "الإشعارات"
        override val notifMedicationRemindersTitle = "تذكيرات الأدوية"
        override val notifMedicationRemindersSub = "مواعيد الجرعات والمتابعة"
        override val notifDailyTipTitle = "نصيحة طبية يومية"
        override val notifDailyTipSub = "نصيحة صحية قصيرة وآمنة كل يوم"
        override val notifDailyTipTimeLabel = "وقت النصيحة"
        override val notifWaterReminderTitle = "تذكير شرب الماء"
        override val notifWaterReminderSub = "تذكير لطيف كل 6 ساعات خلال النهار"
        override val notifWaterWindowLabel = "ساعات التذكير"
        override val notifWaterStartLabel = "بداية التذكير"
        override val notifWaterEndLabel = "نهاية التذكير"
        override val notifPickTimeTitle = "اختر وقت النصيحة اليومية"
        override val notifPickWaterHoursTitle = "اختر ساعات تذكير الماء"
        override val notifSchedulePreviewLabel = "مواعيد التذكير"
        override val notifMedLoginRequired = "سجّل الدخول لإدارة تذكيرات الأدوية"
        override val seniorModeTitle = "وضع كبار السن"
        override val seniorModeSubOn = "خط كبير وأزرار أوسع وتباين عالٍ"
        override val seniorModeSubOff = "تكبير الخط والأزرار وشاشات أهدأ"
        override val behindDawakMenu = "وراء دواك"
        override val behindDawakTopBarTitle = "وراء دواك | Behind Dawak"
        override val behindDawakSubtitle = "Team Nova Bolt"
        override val behindDawakEmptyState = "لا يوجد أعضاء فريق مضافون حالياً."
        override val behindDawakFooterCopyright = "Dawak © 2026"
        override val behindDawakLinkedinLabel = "LinkedIn"
        override val behindDawakFacebookLabel = "Facebook"
        override val behindDawakPrevMemberDesc = "العضو السابق"
        override val behindDawakNextMemberDesc = "العضو التالي"
        override val behindDawakOpenLinkError = "تعذّر فتح الرابط على هذا الجهاز."
        override val drawerAppGroup = "التطبيق"
        override val drawerSettingsTitle = "الإعدادات"
        override val drawerSettingsSubtitle = "اللغة والإشعارات"
        override val drawerAppearanceTitle = "المظهر"
        override val drawerAppearanceSubtitle = "الوضع الداكن وكبار السن"
        override val drawerVisualQualityTitle = "جودة العرض"
        override val visualQualityAutoTitle = "تلقائي"
        override val visualQualityAutoDesc = "الأنسب لجهازك"
        override val visualQualityHighTitle = "عالية"
        override val visualQualityHighDesc = "أنعم"
        override val visualQualityMediumTitle = "متوسطة"
        override val visualQualityMediumDesc = "متوازن"
        override val visualQualityLowTitle = "منخفضة"
        override val visualQualityLowDesc = "يوفر"
        override val visualQualityHelperNote = "الشكل واحد في كل الاختيارات، والفرق في سلاسة الحركة واستهلاك البطارية"
        override val pharmacistServiceNotificationTitle = "دواك يستقبل الطلبات"
        override val batteryOptDialogTitle = "تفعيل الإشعارات الفورية في الخلفية"
        override val batteryOptDialogMessage = "يرجى إيقاف تحسين البطارية لتطبيق دواك من إعدادات النظام لضمان وصول إشعارات الطلبات والروشتات والرسائل فوراً في الخلفية."
        override val batteryOptOpenSettings = "فتح الإعدادات"
        override val batteryOptLater = "لاحقاً"
        override val loadMoreItemsAction = "تحميل المزيد"
        override val appearanceThemeSection = "المظهر"
        override val appearanceSeniorDesc = "تكبير الخط والأزرار لقراءة أريح"
        override val settingsLanguageSection = "اللغة"
        override val dawakTeamChip = "فريق دواك"
        override val accountAlreadyExistsError = "الحساب موجود بالفعل، يرجى تسجيل الدخول."
        override val firstLoginChangePasswordTitle = "تغيير كلمة المرور المؤقتة"
        override val firstLoginChangePasswordSubtitle = "أهلاً بك في فريق دواك! يرجى اختيار كلمة مرور جديدة قبل الدخول إلى التطبيق."
        override val newPasswordLabel = "كلمة المرور الجديدة"
        override val confirmNewPasswordLabel = "تأكيد كلمة المرور الجديدة"
        override val saveNewPasswordButton = "حفظ كلمة المرور والدخول"
        override val errPasswordMismatch = "كلمتا المرور غير متطابقتين."
        override val errNewPasswordSameAsTemp = "يرجى اختيار كلمة مرور جديدة تختلف عن كلمة المرور المؤقتة."
        override val passwordChangedSuccessToast = "تم تحديث كلمة المرور بنجاح"
        override val featuredOffersTitle = "عروض مميزة"
        override val managePromotionsTab = "إدارة العروض"
        override val managePromotionsSub = "إضافة وترتيب وتفعيل العروض المميزة التي تظهر فوراً في الصفحة الرئيسية."
        override val addPromotionAction = "إضافة عرض جديد"
        override val editPromotionTitle = "تعديل العرض"
        override val promotionTitleLabel = "عنوان العرض أو المنتج"
        override val promotionPriceLabel = "سعر العرض"
        override val promotionOldPriceLabel = "السعر قبل الخصم (اختياري)"
        override val promotionBadgeLabel = "شارة العرض (اختياري، مثل: خصم 20%، جديد)"
        override val promotionLinkProductLabel = "ربط بمنتج من المخزون (اختياري)"
        override val promotionPickFromInventory = "اختيار منتج من المخزون"
        override val promotionUnlinkProduct = "إلغاء ربط المنتج"
        override val promotionNoProductLinked = "غير مرتبط بمنتج محدد (الضغط يفتح الكتالوج)"
        override val promotionCustomImageLabel = "صورة العرض"
        override val promotionActiveLabel = "مفعّل في الصفحة الرئيسية"
        override val promotionInactiveBadge = "مخفي"
        override val promotionMoveUpDesc = "تحريك لأعلى"
        override val promotionMoveDownDesc = "تحريك لأسفل"
        override val promotionSavedToast = "تم حفظ العرض بنجاح"
        override val promotionDeletedToast = "تم حذف العرض"
        override val noPromotionsYet = "لا توجد عروض حالياً. اضغط إضافة عرض جديد لإنشاء أول شريحة."
        override val shopOfferAction = "عرض التفاصيل"
        override val rxLoginRequiredMessage = "سجّل دخولك الأول عشان روشتتك وبياناتك تتحفظ"
        override val rxLoginRequiredButton = "تسجيل الدخول"
        override val rxChooseFromGallery = "اختيار من المعرض"
        override val rxTakePhotoCamera = "تصوير بالكاميرا"
        override val rxChangePhoto = "تغيير الصورة"
        override val rxRemovePhoto = "حذف الصورة"
        override val rxMissingAddressNotice = "العنوان غير مسجّل في حسابك، يمكنك إضافته من «الحساب»."
        override val rxOpenAccountToAddAddress = "إضافة من الحساب"
        override val rxSendingProgress = "جارٍ رفع الروشتة وتأكيد حفظها..."
        override val rxSubmitFailedError = "تعذّر إرسال الروشتة. تأكد من الاتصال بالإنترنت وحاول مرة أخرى."
        override val rxFileTooLargeError = "حجم الصورة أكبر من 5 ميجابايت. اختر صورة بحجم أصغر."
        override val rxRetrySend = "إعادة المحاولة"
        override val ownerPrescriptionsSectionTitle = "الروشتات"
        override val rxStatusNew = "جديد"
        override val rxStatusReviewing = "قيد المراجعة"
        override val rxStatusReady = "جاهزة"
        override val rxStatusDelivered = "اتسلّمت"
        override val rxCardTitle = "روشتة طبية"
        override val rxNoNotesProvided = "بدون ملاحظات إضافية"
        override val rxCustomerDetailsTitle = "بيانات العميل"
        override val rxChangeStatusTitle = "تغيير حالة الروشتة"
        override val rxOpenPatientChatAction = "فتح شات المريض"
        override val rxTapToZoomHint = "اسحب بإصبعين أو اضغط مرتين للتكبير"
        override val rxEmptyListTitle = "لا توجد روشتات حالياً"
        override val rxEmptyListSub = "ستظهر هنا جميع الروشتات الطبية المرسلة من المرضى فور رفعها."
        override val rxStatusUpdatedToast = "تم تحديث حالة الروشتة"
        override val genderLabel = "الجنس"
        override val male = "ذكر"
        override val female = "أنثى"
        override val errSelectGender = "من فضلك اختار الجنس"
        override val missingGenderDialogTitle = "استكمال ملفك الشخصي"
        override val missingGenderDialogDesc = "من فضلك اختر الجنس للمتابعة"
        override val termsAndConditions = "الأحكام والشروط"
        override val userGuide = "دليل الاستخدام"
        override val leafletTagline = "نشرة الاستخدام"
        override val lastUpdatedLabel = "آخر تحديث: ديسمبر 2026"
        override val gotItAction = "فهمت"
        override val leafletPlaceholderSection = "قريبًا"
        override val leafletPlaceholderBody = "المحتوى التفصيلي سيكون متاحاً قريباً في التحديث القادم."
        override val prescriptionHeaderTitle = "الأحكام والشروط"
        override val prescriptionSubtitle = "وصفة استخدام دواك"
        override val prescriptionLastUpdated = "آخر تحديث: ديسمبر 2026"
        override val prescriptionStampApproved = "موافق"
        override val prescriptionSignButton = "وقّع بالموافقة"
        override val prescriptionFooterInquiry = "للاستفسار عن أي بند، تواصل معنا من صفحة تواصل معنا."
        override val term1Title = "قبول الشروط"
        override val term1Body = "باستخدامك لتطبيق دواك فإنك توافق على هذه الشروط والأحكام. إذا لم توافق على أي منها، يرجى التوقف عن استخدام التطبيق."
        override val term2Title = "استخدام التطبيق"
        override val term2Body = "يمنع استخدام التطبيق لأي أغراض غير مشروعة أو مخالفة للقوانين. يجب أن يكون عمرك 18 عامًا أو أكثر لإنشاء حساب وإجراء عمليات الشراء."
        override val term3Title = "الطلبات والتوصيل"
        override val term3Body = "يتم تأكيد الطلب من الصيدلية بعد مراجعته. قد تتغير الأسعار وتوفر المنتجات من وقت لآخر، وتتواصل معك الصيدلية إذا تعذر توفير أي منتج."
        override val term4Title = "الإرجاع والاستبدال"
        override val term4Body = "يمكن إرجاع المنتجات خلال 7 أيام من تاريخ الاستلام، بشرط أن تكون في حالتها الأصلية وغير مستخدمة. لا يمكن إرجاع الأدوية والمستحضرات الطبية لأسباب تتعلق بالصحة العامة."
        override val term5Title = "المسؤولية"
        override val term5Body = "لا تتحمل الصيدلية المسؤولية عن أي أضرار ناتجة عن الاستخدام الخاطئ للمنتجات. يجب استشارة الطبيب أو الصيدلي قبل استخدام أي دواء."
        override val term6Title = "الملكية الفكرية"
        override val term6Body = "جميع المحتويات الموجودة في التطبيق من نصوص وصور وشعارات محمية، ولا يجوز نسخها أو إعادة استخدامها دون إذن."
        override val term7Title = "التعديلات"
        override val term7Body = "نحتفظ بالحق في تعديل هذه الشروط في أي وقت، وسنُعلمك بأي تغييرات جوهرية. استمرارك في استخدام التطبيق بعدها يعني موافقتك عليها."
        override val myMedicinesMenu = "أدويتي"
        override val myMedicinesSubtitle = "أدويتك المفضلة لإعادة الطلب بسهولة"
        override val myMedicinesSearchHint = "ابحث في أدويتك المفضلة..."
        override val myMedicinesEmptyTitle = "لا توجد أدوية مفضلة بعد"
        override val myMedicinesEmptySub = "اضغط على أيقونة القلب على أي دواء لحفظه هنا وإعادة طلبه بسرعة في أي وقت."
        override val myMedicinesNoSearchResults = "لا توجد أدوية محفوظة تطابق بحثك."
        override val myMedicinesBrowseAction = "تصفح الأدوية"
        override val myMedicinesAddedToast = "تمت الإضافة إلى أدويتي"
        override val myMedicinesRemovedToast = "تمت الإزالة من أدويتي"
        override val myMedicinesRemoveAction = "إزالة"
        override val myMedicinesFavoriteDesc = "إضافة إلى أدويتي"
        override val myMedicinesUnfavoriteDesc = "إزالة من أدويتي"
        override val myMedicinesCloudSyncTitle = "مزامنة مع حسابك الشخصي"
        override val myMedicinesCloudSyncSub = "سجّل الدخول بحساب جوجل لحفظ أدويتك المفضلة بأمان وخصوصية على جميع أجهزتك."
        override val myMedicinesCloudSyncedBadge = "محفوظة بأمان"
        override val myMedicinesSignInGoogle = "تسجيل الدخول بحساب جوجل"
        override val myMedicinesCountFormat = "%d محفوظ"
        override val fulfillmentTitle = "كيف تفضل استلام طلبك؟"
        override val fulfillmentHomeDelivery = "التوصيل للمنزل"
        override val fulfillmentHomeDeliverySub = "توصيل الطلب مباشرة إلى عنوانك"
        override val fulfillmentPharmacyPickup = "الاستلام من الصيدلية"
        override val fulfillmentPharmacyPickupSub = "بدون رسوم توصيل • لا يحتاج عنوان"
        override val fulfillmentConfirmOrder = "تأكيد الطلب"
        override val fulfillmentNoAddressPrompt = "يرجى إدخال عنوان التوصيل للمتابعة"
        override val fulfillmentUsingSavedAddress = "عنوان التوصيل المحفوظ"
        override val fulfillmentLabel = "طريقة الاستلام"
        override val fulfillmentItemsTitle = "الأصناف المطلوبة"
        override val orderWaitingPharmacy = "في انتظار تأكيد الصيدلية"
        override val pharmacistBtnDelivery = "تم استلام الطلب - جاري التجهيز وفي الطريق إليك"
        override val pharmacistBtnPickup = "الطلب جاهز - يمكنك الحضور لاستلامه"
        override val orderStatusOnTheWay = "تم استلام الطلب - جاري التجهيز وفي الطريق إليك"
        override val orderStatusReadyForPickup = "الطلب جاهز - يمكنك الحضور لاستلامه"
        override val orderNotifTitle = "تحديث حالة الطلب"
        override val orderNewPharmacistNotifTitle = "طلب جديد للصيدلية"
        override val orderNewPharmacistNotifBody = "وصل طلب جديد من أحد العملاء."
        override val orderPharmacistUpdatedToast = "تم إرسال تحديث الطلب للعميل"
        override val orderPlaceFailedToast = "تعذر إرسال الطلب. يرجى التحقق من الاتصال والمحاولة مرة أخرى."
        override val orderLoginRequiredToast = "يرجى تسجيل الدخول لتأكيد طلبك ومتابعته."
        override val orderNoPharmacistOrdersTitle = "لا توجد طلبات بعد"
        override val orderNoPharmacistOrdersSub = "ستظهر طلبات العملاء هنا بشكل فوري."
        override val orderPickupNoFee = "مجاني (استلام من الصيدلية)"
        override val firstAidMenu = "إسعافات أولية"
        override val firstAidSubtitle = "خطوات سريعة وبسيطة"
        override val careLandingTitle = "العناية"
        override val careLandingSubtitle = "اختر عالمك والمس الكرة"
        override val careHairTitle = "العناية بالشعر"
        override val careHairSubtitle = "شامبو · زيوت · سيروم"
        override val careSkinTitle = "العناية بالبشرة"
        override val careSkinSubtitle = "غسول · مرطب · واقي شمس"
        override val careBodyTitle = "العناية بالجسم"
        override val careBodySubtitle = "لوشن · كريمات"
        override val careShopNow = "تسوق الآن ‹"
        override val careSectionLabel = "قسم العناية"
        override val careShortHair = "الشعر"
        override val careShortSkin = "البشرة"
        override val careShortBody = "الجسم"
        override val careSearchHairHint = "ابحث في منتجات الشعر…"
        override val careSearchSkinHint = "ابحث في منتجات البشرة…"
        override val careSearchBodyHint = "ابحث في منتجات الجسم…"
        override val nameInEnglishLabel = "الاسم بالإنجليزية"
        override val nameInArabicLabel = "الاسم بالعربية"
        override val otherLanguageNameHint = "يُستخدم عند تغيير لغة التطبيق"
        override val deleteAllHealthDataDialogTitle = "مسح جميع بياناتك الصحية؟"
        override val deleteAllHealthDataDialogWarning = "سيتم مسح أمراضك المزمنة والحساسيات والملاحظات وبيانات المتابعة وإعدادات التذكير نهائياً، ولا يمكن التراجع عن هذا الإجراء."
        override val deleteConfirmButtonLabel = "مسح"
        override val deleteAllHealthDataErrorToast = "تعذر المسح، حاول مرة أخرى"
        override val healthProfileCompletionTitle = "اكتمال ملفك الصحي"
        override val healthProfileCompleteAll = "ملفك الصحي مكتمل بالكامل"
        override val healthProfileMissingPrefix = "المتبقي:"
        override val healthSectionNotAddedYet = "لم تُضف بعد"
        override val healthNotesSectionTitle = "ملاحظات صحية"
        override val healthPersonalNotesLabel = "ملاحظات صحية شخصية"
        override val showMoreAction = "عرض المزيد"
        override val showLessAction = "عرض أقل"
        override val addOtherChipLabel = "+ إضافة"
        override val addOtherChipConfirm = "إضافة"
        override val dangerZoneTitle = "منطقة حساسة"
        override val dangerZoneSub = "مسح جميع السجلات الصحية المحفوظة"
        override val discardChangesTitle = "تجاهل التغييرات؟"
        override val discardChangesBody = "لديك تغييرات غير محفوظة في ملفك الصحي، هل تريد تجاهلها؟"
        override val discardAction = "تجاهل"
        override val keepEditingAction = "متابعة التعديل"
        // Pharmacist Catalog Management
        override val manageMedicinesTab = "إدارة الأدوية"
        override val manageMedicinesSubtitle = "تحكم مباشر في الأسعار والصور والتوفر لعملاء دواءك"
        override val catalogSearchPlaceholder = "ابحث بالاسم العربي أو الإنجليزي أو الكود..."
        override val filterModifiedLabel = "معدّل"
        override val filterCustomLabel = "مضاف"
        override val filterOutOfStockLabel = "غير متوفر"
        override val filterHiddenLabel = "مخفي"
        override val badgeModified = "معدّل"
        override val badgeCustom = "مضاف"
        override val badgeHidden = "مخفي"
        override val addNewMedicineAction = "إضافة دواء جديد"
        override val editCustomMedicineTitle = "تعديل منتج مضاف"
        override val bulkImportAction = "استيراد جماعي"
        override val categoryPriceAdjustAction = "تعديل الأسعار %"
        override val activityLogAction = "سجل التعديلات"
        override val editPriceDialogTitle = "تعديل السعر والخصم"
        override val currentPriceLabel = "السعر الحالي (ج.م)"
        override val oldPriceOptionalLabel = "السعر القديم قبل الخصم (اختياري)"
        override val productPhotoAction = "صورة المنتج"
        override val pickFromGalleryAction = "اختيار من المعرض"
        override val captureWithCameraAction = "التقاط بالكاميرا"
        override val removePhotoAction = "إزالة الصورة"
        override val hideFromCustomersAction = "إخفاء عن العملاء"
        override val showToCustomersAction = "إظهار للعملاء"
        override val resetToOriginalAction = "استعادة الأصلي"
        override val deleteCustomProductAction = "حذف نهائي"
        override val downloadCsvTemplateAction = "تحميل نموذج CSV"
        override val chooseExcelOrCsvAction = "اختيار ملف Excel / CSV"
        override val applyBulkImportAction = "تطبيق الصفوف الصالحة"
        override val linkPharmacistGoogleTitle = "ربط حساب الصيدلي السحابي"
        override val linkPharmacistGoogleSub = "سجّل الدخول بحساب Google المصرّح له لحفظ التعديلات مباشرة لتطبيق العملاء."
        override val linkGoogleAccountButton = "ربط حساب الصيدلي (Google)"
        override val linkedAsLabel = "مزامنة سحابية مفعّلة:"
        override val concentrationFormLabel = "التركيز والشكل الدوائي (مثال: 500 مجم أقراص)"
        override val packageTypeLabel = "نوع العبوة (مثال: 20 قرص)"
        override val strengthCodeLabel = "التركيز / الكود"
        override val usesCommaSeparatedLabel = "الاستخدامات للبحث الذكي (مفصولة بفاصلة)"
        override val categoryLabel = "القسم"
        override val percentageChangeLabel = "نسبة التغيير (% مثال: +10 أو -15)"
        override val applyPercentageAction = "تطبيق على القسم"
        override val activityLogTitle = "سجل تعديلات الصيادلة"
        override val noActivityLogYet = "لا توجد تعديلات مسجّلة بعد"
        override val retryLoadingAction = "إعادة المحاولة"
        // Staff Management
        override val staffTabTitle = "العاملين"
        override val staffLoginTitle = "دخول العاملين"
        override val staffLoginSubtitle = "سجّل الدخول برقم موبايل الموظف وكلمة المرور"
        override val chatViewOnlyNote = "عرض فقط — ليس لديك صلاحية الرد على العملاء"
        override val changePasswordTitle = "تغيير كلمة مرور الموظف"
        override val changePasswordSubtitle = "تحديث كلمة مرور دخولك لحساب العاملين"
    }
}
