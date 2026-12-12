package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatPolicyUtils
import com.example.data.local.BookingStatus
import com.example.data.local.ImageStatus
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.data.orders.FirestoreOrderItem
import com.example.data.orders.OrderCloudStatus
import com.example.data.orders.OrderFulfillment
import com.example.data.orders.OrdersRepository
import com.example.data.prescriptions.PrescriptionItem
import com.example.data.promotions.PromotionItem
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffRole
import com.example.i18n.Strings
import com.example.importer.ImportField
import com.example.ui.ExcelImportState
import com.example.ui.ProductImageBatchState
import com.example.ui.components.BookingRequestCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.DawakEmptyState
import com.example.ui.components.DawakHorizontalLogo
import com.example.ui.components.DawakTextField
import com.example.ui.components.DawakUserAvatar
import com.example.ui.components.DeclineReasonDialog
import com.example.ui.components.ProductImageBox
import com.example.ui.components.ProposeDateTimeDialog
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.RoyalSectionDivider
import com.example.ui.components.RoyalStatusBadge
import com.example.ui.components.SalesLineChart
import com.example.ui.components.TopMedicinesBarChart
import com.example.ui.components.formatPrice
import com.example.ui.components.royalStaggeredEntrance
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentOrangeTop
import com.example.ui.theme.AccentPurpleTop
import com.example.ui.theme.AccentSkyLightTop
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfferGreen
import com.example.ui.theme.OfferOrange
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakBodyColor
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakPriceColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSectionAccentColor
import com.example.importer.BulkMedicinesImportState
import com.example.ui.CatalogManagementUiState
import com.example.ui.CatalogManagementViewModel
import com.example.ui.components.BulkMedicinesImportCard
import com.example.ui.staff.StaffManagementUiState
import com.example.ui.staff.StaffManagementViewModel
import com.example.util.ProductCleanupReport
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val OWNER_TAB_OVERVIEW = 0
const val OWNER_TAB_ORDERS = 1
const val OWNER_TAB_BOOKINGS = 2
const val OWNER_TAB_INVENTORY = 3
const val OWNER_TAB_IMPORT = 5
const val OWNER_TAB_CHATS = 6
const val OWNER_TAB_PROMOTIONS = 7
const val OWNER_TAB_SALES_REPORTS = 8
const val OWNER_TAB_PRESCRIPTIONS = 9
const val OWNER_TAB_CATALOG_MANAGER = 10
const val OWNER_TAB_STAFF = 11

private data class OwnerSectionSpec(
    val tabId: Int,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val badgeCount: Int = 0,
    val badgeTag: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    initialTab: Int = 0,
    products: List<ProductEntity>,
    lowStockProducts: List<ProductEntity>,
    orders: List<OrderEntity>,
    bookings: List<ServiceBookingEntity>,
    pendingBookingCount: Int,
    ownerUser: UserEntity? = null,
    usersById: Map<Long, UserEntity> = emptyMap(),
    excelState: ExcelImportState,
    imageBatchState: ProductImageBatchState,
    cleanupReport: ProductCleanupReport? = null,
    language: AppLanguage,
    strings: Strings,
    onBack: () -> Unit,
    onOpenAccount: (() -> Unit)? = null,
    onRunCatalogCleanup: () -> Unit = {},
    onUpdateOrderStatus: (Long, String) -> Unit,
    onOwnerAcceptBooking: (Long, String) -> Unit,
    onOwnerProposeBooking: (Long, String, String, String) -> Unit,
    onOwnerDeclineBooking: (Long, String) -> Unit,
    onOwnerUpdateAcceptedBookingStatus: (Long, String) -> Unit,
    onMarkOwnerBookingsRead: () -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onRestockProduct: (Long) -> Unit,
    onPickExcelUris: (List<android.net.Uri>) -> Unit,
    onLoadBundledCSVs: () -> Unit,
    onSelectImportFile: (Int) -> Unit,
    onSetImportPreviewFilter: (com.example.ui.ImportPreviewFilter) -> Unit,
    onUpdateMapping: (Int, Int, ImportField) -> Unit,
    onToggleUpdateExisting: (Boolean) -> Unit,
    onExecuteImport: () -> Unit,
    onResumeImport: () -> Unit,
    onResetImport: () -> Unit,
    onDownloadFailedCsv: (android.content.Context) -> Unit = {},
    onFetchMissingImages: () -> Unit,
    onPauseImageFetching: () -> Unit,
    onResumeImageFetching: () -> Unit,
    onApproveImage: (ProductEntity) -> Unit,
    onRemoveImage: (ProductEntity) -> Unit,
    onSearchAgainImage: (ProductEntity, String) -> Unit,
    onSetManualImageUrl: (ProductEntity, String) -> Unit,
    isConnectingChatSession: Boolean = false,
    chatSessionError: String? = null,
    patientConversations: List<ChatConversation> = emptyList(),
    unreadPharmacistChatCount: Int = 0,
    onRetryChatSession: () -> Unit = {},
    onOpenPatientChat: (ChatConversation) -> Unit = {},
    onToggleChatResolved: (ChatConversation, String) -> Unit = { _, _ -> },
    onMarkChatUnread: (ChatConversation) -> Unit = {},
    onMarkChatRead: (ChatConversation) -> Unit = {},
    onShowChatMessage: (String) -> Unit = {},
    promotions: List<PromotionItem> = emptyList(),
    onSavePromotion: (PromotionItem) -> Unit = {},
    onDeletePromotion: (String) -> Unit = {},
    onTogglePromotionActive: (String, Boolean) -> Unit = { _, _ -> },
    onMovePromotionOrder: (String, Boolean) -> Unit = { _, _ -> },
    prescriptions: List<PrescriptionItem> = emptyList(),
    newPrescriptionCount: Int = 0,
    onUpdatePrescriptionStatus: (PrescriptionItem, String) -> Unit = { _, _ -> },
    onLoadPrescriptionImageFile: suspend (PrescriptionItem) -> Result<File> = {
        Result.failure(IllegalStateException("Not wired"))
    },
    onOpenPatientChatFromPrescription: (PrescriptionItem) -> Unit = {},
    cloudOrders: List<FirestoreOrderItem> = emptyList(),
    pendingCloudOrderCount: Int = 0,
    updatingOrderIds: Set<String> = emptySet(),
    onFulfillCloudOrder: (FirestoreOrderItem) -> Unit = {},
    onSetCloudOrderStatus: (FirestoreOrderItem, String) -> Unit = { order, _ -> onFulfillCloudOrder(order) },
    isOwnerRole: Boolean = true,
    bulkImportState: BulkMedicinesImportState? = null,
    onSelectBulkCsvFile: (String) -> Unit = {},
    onStartBulkImport: () -> Unit = {},
    onPauseBulkImport: () -> Unit = {},
    onResumeBulkImport: () -> Unit = {},
    onResetBulkImport: () -> Unit = {},
    catalogManagementUiState: CatalogManagementUiState? = null,
    catalogManagementViewModel: CatalogManagementViewModel? = null,
    staffManagementUiState: StaffManagementUiState? = null,
    staffManagementViewModel: StaffManagementViewModel? = null,
    activeStaff: StaffMember? = null,
    hasMoreCloudOrders: Boolean = false,
    onLoadMoreCloudOrders: () -> Unit = {},
    hasMorePrescriptions: Boolean = false,
    onLoadMorePrescriptions: () -> Unit = {},
    hasMorePatientConversations: Boolean = false,
    onLoadMorePatientConversations: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic = language == AppLanguage.AR
    val isVerifiedOwner = activeStaff == null && isOwnerRole && (ownerUser == null || ownerUser.role == "owner")
    val staffPerms = activeStaff?.perms

    val canAccessCatalog = isVerifiedOwner || (staffPerms?.hasAnyMedicinesAccess() == true)
    val canAccessInventory = isVerifiedOwner || (staffPerms?.hasAnyInventoryAccess() == true)
    val canAccessOrders = isVerifiedOwner || (staffPerms?.orders == true)
    val canAccessPrescriptions = isVerifiedOwner || (staffPerms?.prescriptions == true)
    val canAccessBookings = isVerifiedOwner || (staffPerms?.services == true)
    val canAccessChats = isVerifiedOwner || (staffPerms?.chatView == true)
    val canAccessPromotions = isVerifiedOwner || (staffPerms?.offers == true)
    val canAccessReports = isVerifiedOwner || (staffPerms?.reports == true)
    val canAccessStaffAdmin = isVerifiedOwner

    fun isTabPermitted(tab: Int): Boolean = when (tab) {
        OWNER_TAB_OVERVIEW -> true
        OWNER_TAB_CATALOG_MANAGER -> canAccessCatalog
        OWNER_TAB_INVENTORY -> canAccessInventory
        OWNER_TAB_ORDERS -> canAccessOrders
        OWNER_TAB_PRESCRIPTIONS -> canAccessPrescriptions
        OWNER_TAB_BOOKINGS -> canAccessBookings
        OWNER_TAB_CHATS -> canAccessChats
        OWNER_TAB_PROMOTIONS -> canAccessPromotions
        OWNER_TAB_SALES_REPORTS -> canAccessReports
        OWNER_TAB_STAFF -> canAccessStaffAdmin
        else -> false
    }

    val safeInitialTab = if (initialTab == OWNER_TAB_IMPORT || !isTabPermitted(initialTab)) OWNER_TAB_OVERVIEW else initialTab
    var selectedTab by remember(safeInitialTab) { mutableIntStateOf(safeInitialTab) }
    var dateRange by rememberSaveable { mutableStateOf("week") } // today, week, month, all
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }

    // If owner revokes a permission live while staff is viewing that tab, bounce cleanly back to overview
    LaunchedEffect(activeStaff?.perms, isVerifiedOwner, selectedTab) {
        if (!isTabPermitted(selectedTab)) {
            selectedTab = OWNER_TAB_OVERVIEW
        }
    }

    // Android back button returns to Dashboard Home when inside a section; exits dashboard when on Home
    BackHandler {
        if (selectedTab != OWNER_TAB_OVERVIEW) {
            selectedTab = OWNER_TAB_OVERVIEW
        } else {
            onBack()
        }
    }

    val sectionSpecs = remember(
        strings,
        pendingBookingCount,
        unreadPharmacistChatCount,
        newPrescriptionCount,
        pendingCloudOrderCount,
        canAccessCatalog,
        canAccessPrescriptions,
        canAccessOrders,
        canAccessBookings,
        canAccessInventory,
        canAccessStaffAdmin
    ) {
        buildList {
            if (canAccessCatalog) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_CATALOG_MANAGER,
                        title = strings.manageMedicinesTab,
                        icon = Icons.Filled.Medication,
                        accentColor = DawakBrightBlue
                    )
                )
            }
            if (canAccessPrescriptions) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_PRESCRIPTIONS,
                        title = strings.ownerPrescriptionsSectionTitle,
                        icon = Icons.Filled.Medication,
                        accentColor = AccentTurquoise,
                        badgeCount = newPrescriptionCount,
                        badgeTag = "owner_prescriptions_card_badge"
                    )
                )
            }
            if (canAccessOrders) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_ORDERS,
                        title = strings.manageOrdersTab,
                        icon = Icons.Filled.ShoppingBag,
                        accentColor = AccentSkyLightTop,
                        badgeCount = pendingCloudOrderCount,
                        badgeTag = "owner_orders_card_badge"
                    )
                )
            }
            if (canAccessBookings) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_BOOKINGS,
                        title = strings.bookingRequestsTab,
                        icon = Icons.AutoMirrored.Filled.EventNote,
                        accentColor = AccentTurquoise,
                        badgeCount = pendingBookingCount,
                        badgeTag = "owner_bookings_card_badge"
                    )
                )
            }
            if (canAccessInventory) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_INVENTORY,
                        title = strings.inventoryTab,
                        icon = Icons.Filled.Inventory2,
                        accentColor = AccentPurpleTop
                    )
                )
            }
            if (canAccessStaffAdmin) {
                add(
                    OwnerSectionSpec(
                        tabId = OWNER_TAB_STAFF,
                        title = strings.staffTabTitle,
                        icon = Icons.Filled.Groups,
                        accentColor = AccentCyan
                    )
                )
            }
        }
    }

    val currentSectionTitle = remember(selectedTab, strings) {
        when (selectedTab) {
            OWNER_TAB_CATALOG_MANAGER -> strings.manageMedicinesTab
            OWNER_TAB_PRESCRIPTIONS -> strings.ownerPrescriptionsSectionTitle
            OWNER_TAB_ORDERS -> strings.manageOrdersTab
            OWNER_TAB_BOOKINGS -> strings.bookingRequestsTab
            OWNER_TAB_INVENTORY -> strings.inventoryTab
            OWNER_TAB_STAFF -> strings.staffTabTitle
            OWNER_TAB_IMPORT -> strings.importExcelTab
            OWNER_TAB_CHATS -> strings.ownerChatsSectionTitle
            OWNER_TAB_PROMOTIONS -> strings.managePromotionsTab
            OWNER_TAB_SALES_REPORTS -> strings.salesAndReportsTab
            else -> strings.ownerDashboard
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == OWNER_TAB_BOOKINGS) {
            onMarkOwnerBookingsRead()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
                    navigationIconContentColor = if (isDark) DawakWhite else DawakPrimaryBlue
                ),
                title = {
                    if (selectedTab == OWNER_TAB_OVERVIEW) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DawakHorizontalLogo(
                                height = 30.dp,
                                cornerRadius = 10.dp,
                                contentDescription = strings.pharmacyName
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                if (activeStaff != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = activeStaff.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = dawakHeadingColor(isDark),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val roleColor = if (activeStaff.role == StaffRole.MANAGER) AccentGold else AccentTurquoise
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = roleColor.copy(alpha = 0.20f),
                                            border = BorderStroke(0.8.dp, roleColor.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = when (activeStaff.role) {
                                                    StaffRole.MANAGER -> if (isArabic) "مدير" else "Manager"
                                                    StaffRole.WORKER -> if (isArabic) "موظف" else "Worker"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) roleColor else DawakPrimaryBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isArabic) "لوحة عمل الصيدلية" else "Pharmacy Workspace",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dawakSecondaryTextColor(isDark),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = strings.ownerDashboard,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ownerUser?.name ?: PharmacyConfig.OWNER_NAME,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDark) AccentGold else DawakPrimaryBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = currentSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("owner_section_topbar_title")
                        )
                    }
                },
                actions = {
                    if (onOpenAccount != null) {
                        IconButton(
                            onClick = onOpenAccount,
                            modifier = Modifier.testTag("owner_dashboard_account_button")
                        ) {
                            DawakUserAvatar(
                                user = ownerUser,
                                size = 34.dp,
                                borderWidth = 1.8.dp,
                                showGlow = false,
                                contentDescription = strings.account,
                                testTagPrefix = "owner_dashboard_header_avatar"
                            )
                        }
                    } else {
                        DawakUserAvatar(
                            user = ownerUser,
                            size = 34.dp,
                            borderWidth = 1.8.dp,
                            showGlow = false,
                            contentDescription = ownerUser?.name ?: PharmacyConfig.OWNER_NAME,
                            testTagPrefix = "owner_dashboard_header_avatar",
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (selectedTab != OWNER_TAB_OVERVIEW) {
                                selectedTab = OWNER_TAB_OVERVIEW
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("owner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.searchBack
                        )
                    }
                }
            )
        },
        bottomBar = {
            OwnerDashboardBottomBar(
                selectedTab = selectedTab,
                unreadChatCount = unreadPharmacistChatCount,
                strings = strings,
                isDark = isDark,
                showCatalogTab = canAccessCatalog,
                showChatsTab = canAccessChats,
                showPromotionsTab = canAccessPromotions,
                showReportsTab = canAccessReports,
                onSelectTab = { selectedTab = it }
            )
        },
        floatingActionButton = {
            if (selectedTab == OWNER_TAB_INVENTORY && (isVerifiedOwner || staffPerms?.productsEdit == true)) {
                FloatingActionButton(
                    onClick = { showAddProduct = true },
                    containerColor = DawakBrightBlue,
                    contentColor = DawakWhite,
                    modifier = Modifier.testTag("owner_add_product_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addProduct)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val isReturningHome = targetState == OWNER_TAB_OVERVIEW
                    val enterOffset: (Int) -> Int = { fullWidth ->
                        if (isReturningHome) -fullWidth / 3 else fullWidth / 3
                    }
                    val exitOffset: (Int) -> Int = { fullWidth ->
                        if (isReturningHome) fullWidth / 3 else -fullWidth / 3
                    }
                    (slideInHorizontally(animationSpec = tween(260), initialOffsetX = enterOffset) +
                        fadeIn(animationSpec = tween(220))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(240), targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = tween(180)))
                },
                label = "OwnerDashboardSectionTransition"
            ) { activeTab ->
                when (activeTab) {
                    OWNER_TAB_OVERVIEW -> OverviewDashboardHome(
                        products = products,
                        lowStockProducts = lowStockProducts,
                        orders = orders,
                        cloudOrders = cloudOrders,
                        dateRange = dateRange,
                        onDateRangeChange = { dateRange = it },
                        sectionSpecs = sectionSpecs,
                        strings = strings,
                        onOpenSection = { selectedTab = it }
                    )
                    OWNER_TAB_ORDERS -> OrdersAndCareTab(
                        cloudOrders = cloudOrders,
                        updatingOrderIds = updatingOrderIds,
                        usersById = usersById,
                        language = language,
                        strings = strings,
                        onFulfillCloudOrder = onFulfillCloudOrder,
                        onSetCloudOrderStatus = onSetCloudOrderStatus,
                        hasMoreOrders = hasMoreCloudOrders,
                        onLoadMoreOrders = onLoadMoreCloudOrders
                    )
                    OWNER_TAB_BOOKINGS -> BookingRequestsTab(
                        bookings = bookings,
                        pendingCount = pendingBookingCount,
                        usersById = usersById,
                        ownerUser = ownerUser,
                        language = language,
                        strings = strings,
                        onAcceptBooking = { id -> onOwnerAcceptBooking(id, "") },
                        onProposeNewTime = onOwnerProposeBooking,
                        onDeclineBooking = onOwnerDeclineBooking,
                        onMarkCompleted = { id -> onOwnerUpdateAcceptedBookingStatus(id, BookingStatus.COMPLETED) },
                        onCancelBooking = { id -> onOwnerUpdateAcceptedBookingStatus(id, BookingStatus.CANCELLED) }
                    )
                    OWNER_TAB_INVENTORY -> InventoryTab(
                        products = products,
                        cleanupReport = cleanupReport,
                        language = language,
                        strings = strings,
                        onRunCatalogCleanup = onRunCatalogCleanup,
                        onEditProduct = { editingProduct = it },
                        onDeleteProduct = onDeleteProduct,
                        onUploadManualImage = onSetManualImageUrl
                    )
                    OWNER_TAB_STAFF -> {
                        if (isVerifiedOwner && staffManagementUiState != null && staffManagementViewModel != null) {
                            StaffManagementTab(
                                uiState = staffManagementUiState,
                                viewModel = staffManagementViewModel,
                                ownerUser = ownerUser,
                                language = language,
                                strings = strings,
                                onShowMessage = onShowChatMessage
                            )
                        }
                    }
                    OWNER_TAB_CHATS -> PharmacistInboxTab(
                        isConnectingSession = isConnectingChatSession,
                        sessionError = chatSessionError,
                        conversations = patientConversations,
                        usersById = usersById,
                        strings = strings,
                        onRetrySession = onRetryChatSession,
                        onOpenConversation = onOpenPatientChat,
                        onToggleResolved = onToggleChatResolved,
                        onMarkUnread = onMarkChatUnread,
                        onMarkRead = onMarkChatRead,
                        onShowMessage = onShowChatMessage,
                        hasMoreConversations = hasMorePatientConversations,
                        onLoadMoreConversations = onLoadMorePatientConversations
                    )
                    OWNER_TAB_PROMOTIONS -> PromotionsManagementTabContent(
                        promotions = promotions,
                        products = products,
                        language = language,
                        strings = strings,
                        onSavePromotion = onSavePromotion,
                        onDeletePromotion = onDeletePromotion,
                        onTogglePromotionActive = onTogglePromotionActive,
                        onMovePromotionOrder = onMovePromotionOrder
                    )
                    OWNER_TAB_SALES_REPORTS -> SalesAndReportsTab(
                        products = products,
                        lowStockProducts = lowStockProducts,
                        orders = orders,
                        cloudOrders = cloudOrders,
                        dateRange = dateRange,
                        onDateRangeChange = { dateRange = it },
                        language = language,
                        strings = strings,
                        onRestock = onRestockProduct
                    )
                    OWNER_TAB_PRESCRIPTIONS -> PrescriptionsManagementTab(
                        prescriptions = prescriptions,
                        strings = strings,
                        onUpdateStatus = onUpdatePrescriptionStatus,
                        onLoadFullImageFile = onLoadPrescriptionImageFile,
                        onOpenPatientChat = onOpenPatientChatFromPrescription,
                        hasMorePrescriptions = hasMorePrescriptions,
                        onLoadMorePrescriptions = onLoadMorePrescriptions
                    )
                    OWNER_TAB_CATALOG_MANAGER -> {
                        if (canAccessCatalog && catalogManagementUiState != null && catalogManagementViewModel != null) {
                            CatalogManagementTab(
                                uiState = catalogManagementUiState,
                                viewModel = catalogManagementViewModel,
                                actorName = activeStaff?.name ?: ownerUser?.name ?: PharmacyConfig.OWNER_NAME,
                                isOwnerRole = isVerifiedOwner,
                                language = language,
                                strings = strings,
                                staffPermissions = staffPerms
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            strings = strings,
            onDismiss = {
                showAddProduct = false
                editingProduct = null
            },
            onSave = { prod ->
                onSaveProduct(prod)
                showAddProduct = false
                editingProduct = null
            }
        )
    }
}

@Composable
private fun OwnerDashboardBottomBar(
    selectedTab: Int,
    unreadChatCount: Int,
    strings: Strings,
    isDark: Boolean,
    showCatalogTab: Boolean = true,
    showChatsTab: Boolean = true,
    showPromotionsTab: Boolean = true,
    showReportsTab: Boolean = true,
    onSelectTab: (Int) -> Unit
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (isDark) DawakWhite else DawakPrimaryBlue,
        selectedTextColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
        indicatorColor = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
        unselectedIconColor = dawakSecondaryTextColor(isDark),
        unselectedTextColor = dawakSecondaryTextColor(isDark)
    )

    NavigationBar(
        containerColor = if (isDark) DawakTokens.DarkGlassElevated else DawakTokens.LightGlassElevated,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("owner_bottom_nav_bar")
    ) {
        NavigationBarItem(
            selected = selectedTab == OWNER_TAB_OVERVIEW,
            onClick = { onSelectTab(OWNER_TAB_OVERVIEW) },
            colors = itemColors,
            modifier = Modifier.testTag("owner_bottom_nav_home"),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Dashboard,
                    contentDescription = strings.navHome
                )
            },
            label = {
                Text(
                    text = strings.navHome,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selectedTab == OWNER_TAB_OVERVIEW) FontWeight.Bold else FontWeight.Medium
                )
            }
        )

        if (showCatalogTab) {
            NavigationBarItem(
                selected = selectedTab == OWNER_TAB_CATALOG_MANAGER,
                onClick = { onSelectTab(OWNER_TAB_CATALOG_MANAGER) },
                colors = itemColors,
                modifier = Modifier.testTag("owner_bottom_nav_catalog_mgmt"),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Medication,
                        contentDescription = strings.manageMedicinesTab
                    )
                },
                label = {
                    Text(
                        text = strings.manageMedicinesTab,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == OWNER_TAB_CATALOG_MANAGER) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
        }

        if (showChatsTab) {
            NavigationBarItem(
                selected = selectedTab == OWNER_TAB_CHATS,
                onClick = { onSelectTab(OWNER_TAB_CHATS) },
                colors = itemColors,
                modifier = Modifier.testTag("owner_bottom_nav_chats"),
                icon = {
                    BadgedBox(
                        badge = {
                            if (unreadChatCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = StatusError,
                                    modifier = Modifier.testTag("owner_chats_tab_badge")
                                ) {
                                    Text(
                                        text = if (unreadChatCount > 99) "99+" else "$unreadChatCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DawakWhite,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = strings.ownerChatsSectionTitle
                        )
                    }
                },
                label = {
                    Text(
                        text = strings.ownerChatsSectionTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == OWNER_TAB_CHATS) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
        }

        if (showPromotionsTab) {
            NavigationBarItem(
                selected = selectedTab == OWNER_TAB_PROMOTIONS,
                onClick = { onSelectTab(OWNER_TAB_PROMOTIONS) },
                colors = itemColors,
                modifier = Modifier.testTag("owner_bottom_nav_promotions"),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.LocalOffer,
                        contentDescription = strings.managePromotionsTab
                    )
                },
                label = {
                    Text(
                        text = strings.managePromotionsTab,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == OWNER_TAB_PROMOTIONS) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
        }

        if (showReportsTab) {
            NavigationBarItem(
                selected = selectedTab == OWNER_TAB_SALES_REPORTS,
                onClick = { onSelectTab(OWNER_TAB_SALES_REPORTS) },
                colors = itemColors,
                modifier = Modifier.testTag("owner_bottom_nav_sales"),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = strings.salesAndReportsTab
                    )
                },
                label = {
                    Text(
                        text = strings.salesAndReportsTab,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == OWNER_TAB_SALES_REPORTS) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
        }
    }
}

@Composable
private fun PeriodFilterRow(
    dateRange: String,
    onDateRangeChange: (String) -> Unit,
    strings: Strings,
    isDark: Boolean
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakWhite.copy(alpha = 0.78f),
        labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
    )
    val options = listOf(
        "today" to strings.today,
        "week" to strings.thisWeek,
        "month" to strings.thisMonth,
        "all" to strings.allTime
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (key, label) ->
            FilterChip(
                selected = dateRange == key,
                onClick = { onDateRangeChange(key) },
                colors = chipColors,
                modifier = Modifier
                    .weight(1f)
                    .testTag("owner_period_chip_$key"),
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }
    }
}

private data class AnalyticsOrderSnapshot(
    val key: String,
    val totalAmount: Double,
    val createdAt: Long,
    val itemsJson: String
)

private data class RequestedProductStat(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val category: String,
    val totalQty: Int
)

private fun combineOrdersForAnalytics(
    cloudOrders: List<FirestoreOrderItem>,
    localOrders: List<OrderEntity>,
    cutoff: Long
): List<AnalyticsOrderSnapshot> {
    val visibleCloud = cloudOrders.filter { !OrdersRepository.isTestOrderRecord(it) }
    val cloudLocalIds = visibleCloud.mapNotNull { it.localOrderId.takeIf { id -> id > 0L } }.toSet()
    val result = ArrayList<AnalyticsOrderSnapshot>(visibleCloud.size + localOrders.size)
    for (c in visibleCloud) {
        if (c.createdAtMillis >= cutoff && !OrderCloudStatus.isCancelled(c.status)) {
            result.add(
                AnalyticsOrderSnapshot(
                    key = "cloud_${c.id}",
                    totalAmount = c.totalAmount,
                    createdAt = c.createdAtMillis,
                    itemsJson = c.itemsJson
                )
            )
        }
    }
    for (l in localOrders) {
        val isLegacyTest = l.id == 999001L ||
            l.customerName.contains(OrdersRepository.TEST_ORDER_NAME_AR) ||
            l.customerName.equals("Test Order", ignoreCase = true)
        if (!isLegacyTest && l.id !in cloudLocalIds && l.createdAt >= cutoff && !OrderCloudStatus.isCancelled(l.status)) {
            result.add(
                AnalyticsOrderSnapshot(
                    key = "local_${l.id}",
                    totalAmount = l.totalAmount,
                    createdAt = l.createdAt,
                    itemsJson = l.itemsJson
                )
            )
        }
    }
    return result
}

private fun countOrderSnapshotUnits(orders: List<AnalyticsOrderSnapshot>): Int {
    var total = 0
    for (order in orders) {
        try {
            val arr = JSONArray(order.itemsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val qty = obj.optInt("quantity", obj.optInt("qty", 1)).coerceAtLeast(1)
                total += qty
            }
        } catch (_: Exception) {
        }
    }
    return total
}

private fun computeTopRequestedFromSnapshots(
    orders: List<AnalyticsOrderSnapshot>,
    fallbackProducts: List<ProductEntity>,
    language: AppLanguage
): List<ChartPoint> {
    val statsMap = LinkedHashMap<String, RequestedProductStat>()
    for (order in orders) {
        try {
            val arr = JSONArray(order.itemsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("code", "").trim()
                val nameAr = obj.optString("name_ar", obj.optString("nameAr", "")).trim()
                val nameEn = obj.optString("name_en", obj.optString("name", "")).trim()
                val category = obj.optString("category", "medicine").trim().ifBlank { "medicine" }
                val qty = obj.optInt("quantity", obj.optInt("qty", 1)).coerceAtLeast(1)
                val key = code.ifBlank { nameAr.ifBlank { nameEn } }.lowercase(Locale.ROOT)
                if (key.isBlank()) continue
                val prev = statsMap[key]
                if (prev == null) {
                    statsMap[key] = RequestedProductStat(
                        key = key,
                        nameAr = nameAr.ifBlank { nameEn },
                        nameEn = nameEn.ifBlank { nameAr },
                        category = category,
                        totalQty = qty
                    )
                } else {
                    statsMap[key] = prev.copy(
                        nameAr = prev.nameAr.ifBlank { nameAr },
                        nameEn = prev.nameEn.ifBlank { nameEn },
                        totalQty = prev.totalQty + qty
                    )
                }
            }
        } catch (_: Exception) {
        }
    }
    if (statsMap.isNotEmpty()) {
        return statsMap.values
            .sortedByDescending { it.totalQty }
            .take(10)
            .map { stat ->
                val label = if (language == AppLanguage.AR) {
                    stat.nameAr.ifBlank { stat.nameEn }
                } else {
                    stat.nameEn.ifBlank { stat.nameAr }
                }
                ChartPoint(label = label, value = stat.totalQty.toDouble())
            }
    }
    return fallbackProducts
        .sortedByDescending { it.salesCount }
        .take(10)
        .map {
            ChartPoint(
                label = if (language == AppLanguage.AR) it.nameAr else it.nameEn.ifBlank { it.nameAr },
                value = it.salesCount.toDouble()
            )
        }
}

@Composable
private fun OverviewDashboardHome(
    products: List<ProductEntity>,
    lowStockProducts: List<ProductEntity>,
    orders: List<OrderEntity>,
    cloudOrders: List<FirestoreOrderItem>,
    dateRange: String,
    onDateRangeChange: (String) -> Unit,
    sectionSpecs: List<OwnerSectionSpec>,
    strings: Strings,
    onOpenSection: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val now = System.currentTimeMillis()
    val cutoff = when (dateRange) {
        "today" -> now - 24 * 3_600_000L
        "week" -> now - 7 * 24 * 3_600_000L
        "month" -> now - 30 * 24 * 3_600_000L
        else -> 0L
    }

    val filteredOrders = remember(cloudOrders, orders, cutoff) {
        combineOrdersForAnalytics(cloudOrders, orders, cutoff)
    }
    val revenue = remember(filteredOrders) { filteredOrders.sumOf { it.totalAmount } }
    val unitsSold = remember(filteredOrders, products) {
        val snapshotUnits = countOrderSnapshotUnits(filteredOrders)
        if (snapshotUnits > 0) snapshotUnits else products.sumOf { it.salesCount }
    }
    val sectionPairs = remember(sectionSpecs) { sectionSpecs.chunked(2) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("owner_dashboard_home_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Period filter (اليوم / الأسبوع / الشهر / الكل)
        PeriodFilterRow(
            dateRange = dateRange,
            onDateRangeChange = onDateRangeChange,
            strings = strings,
            isDark = isDark
        )

        // 2. The 4 stat cards (revenue, orders count, units sold, low-stock alerts)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                title = strings.revenueLabel,
                value = formatPrice(revenue, strings),
                highlightColor = dawakPriceColor(isDark),
                accentColor = AccentCyan,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.totalOrders,
                value = "${filteredOrders.size}",
                highlightColor = AccentSkyLightTop,
                accentColor = AccentSkyLightTop,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                title = strings.totalSales,
                value = "$unitsSold",
                highlightColor = AccentPurpleTop,
                accentColor = AccentPurpleTop,
                modifier = Modifier.weight(1f)
            )
            val stockAlertColor = if (lowStockProducts.isNotEmpty()) OfferOrange else OfferGreen
            KpiCard(
                title = strings.lowStockAlerts,
                value = "${lowStockProducts.size}",
                highlightColor = stockAlertColor,
                accentColor = stockAlertColor,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Sections Grid header
        Text(
            text = strings.ownerSectionsTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = dawakHeadingColor(isDark),
            modifier = Modifier.padding(top = 4.dp)
        )

        // 4. 2-Column Sections Grid with large glass cards
        sectionPairs.forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .royalStaggeredEntrance(rowIdx),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { spec ->
                    OwnerSectionGridCard(
                        spec = spec,
                        isDark = isDark,
                        onClick = { onOpenSection(spec.tabId) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OwnerSectionGridCard(
    spec: OwnerSectionSpec,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = spec.badgeCount > 0,
        accentGlow = spec.badgeCount > 0,
        accentColor = spec.accentColor,
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("owner_tab_${spec.tabId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    spec.accentColor.copy(alpha = if (isDark) 0.30f else 0.20f),
                                    spec.accentColor.copy(alpha = if (isDark) 0.14f else 0.08f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = spec.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (spec.badgeCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = StatusError,
                        modifier = if (spec.badgeTag != null) Modifier.testTag(spec.badgeTag) else Modifier
                    ) {
                        Text(
                            text = if (spec.badgeCount > 99) "99+" else "${spec.badgeCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DawakWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SalesAndReportsTab(
    products: List<ProductEntity>,
    lowStockProducts: List<ProductEntity>,
    orders: List<OrderEntity>,
    cloudOrders: List<FirestoreOrderItem>,
    dateRange: String,
    onDateRangeChange: (String) -> Unit,
    language: AppLanguage,
    strings: Strings,
    onRestock: (Long) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val now = System.currentTimeMillis()
    val cutoff = when (dateRange) {
        "today" -> now - 24 * 3_600_000L
        "week" -> now - 7 * 24 * 3_600_000L
        "month" -> now - 30 * 24 * 3_600_000L
        else -> 0L
    }

    val filteredOrders = remember(cloudOrders, orders, cutoff) {
        combineOrdersForAnalytics(cloudOrders, orders, cutoff)
    }

    val linePoints = remember(filteredOrders) {
        val dayFmt = SimpleDateFormat("dd/MM", Locale.US)
        val grouped = filteredOrders.groupBy { dayFmt.format(Date(it.createdAt)) }
        if (grouped.isEmpty()) {
            listOf(ChartPoint("D-2", 620.0), ChartPoint("D-1", 940.0), ChartPoint("Today", 1250.0))
        } else {
            grouped.entries.take(7).reversed().map { (day, list) ->
                ChartPoint(day, list.sumOf { it.totalAmount })
            }
        }
    }

    val top10 = remember(filteredOrders, products, language) {
        computeTopRequestedFromSnapshots(filteredOrders, products, language)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_sales_reports_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PeriodFilterRow(
                dateRange = dateRange,
                onDateRangeChange = onDateRangeChange,
                strings = strings,
                isDark = isDark
            )
        }

        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                accentColor = AccentCyan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        strings.salesOverTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalSectionDivider(accentColor = AccentCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    SalesLineChart(points = linePoints, currency = strings.currency)
                }
            }
        }

        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                accentColor = AccentTurquoise,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        strings.top10Requested,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalSectionDivider(accentColor = AccentTurquoise)
                    Spacer(modifier = Modifier.height(10.dp))
                    TopMedicinesBarChart(items = top10)
                }
            }
        }

        if (lowStockProducts.isNotEmpty()) {
            item {
                Text(
                    strings.lowStockAlerts,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
            }
            itemsIndexed(lowStockProducts.take(15), key = { _, it -> it.id }) { idx, prod ->
                RoyalGlassCard(
                    cornerRadius = 18.dp,
                    accentColor = OfferOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .royalStaggeredEntrance(idx)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = OfferOrange)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.AR) prod.nameAr else prod.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${strings.stockQty}: ${prod.stock}", style = MaterialTheme.typography.labelMedium, color = OfferOrange)
                        }
                        OutlinedButton(
                            onClick = { onRestock(prod.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OfferOrange.copy(alpha = 0.50f))
                        ) {
                            Text(strings.restockPlus20, color = if (isDark) OfferOrange else DawakDarkNavy)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    highlightColor: Color? = null,
    accentColor: Color = DawakBrightBlue,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedHighlight = highlightColor ?: if (isDark) DawakSkyBlue else DawakPrimaryBlue
    RoyalGlassCard(
        cornerRadius = 20.dp,
        isHighlighted = true,
        accentColor = accentColor,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = dawakSecondaryTextColor(isDark))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = resolvedHighlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CleanupStatBox(
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) DawakDarkNavy.copy(alpha = 0.62f) else accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dawakSecondaryTextColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDark) accent else DawakDarkNavy
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = dawakSecondaryTextColor(isDark),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrdersAndCareTab(
    cloudOrders: List<FirestoreOrderItem>,
    updatingOrderIds: Set<String>,
    usersById: Map<Long, UserEntity>,
    language: AppLanguage,
    strings: Strings,
    onFulfillCloudOrder: (FirestoreOrderItem) -> Unit,
    onSetCloudOrderStatus: (FirestoreOrderItem, String) -> Unit = { order, _ -> onFulfillCloudOrder(order) },
    hasMoreOrders: Boolean = false,
    onLoadMoreOrders: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
    val usersByNormalizedPhone = remember(usersById) {
        usersById.values.associateBy { ChatPolicyUtils.normalizePhoneKey(it.identifier) }
    }
    val visibleOrders = remember(cloudOrders) {
        cloudOrders.filter { !OrdersRepository.isTestOrderRecord(it) }
    }

    if (visibleOrders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            DawakEmptyState(
                title = strings.orderNoPharmacistOrdersTitle,
                subtitle = strings.orderNoPharmacistOrdersSub
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "pharmacist_orders_header") {
            Text(
                text = strings.manageOrdersTab,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        }
        itemsIndexed(visibleOrders, key = { _, it -> it.id }) { idx, order ->
            val isPickup = OrderFulfillment.normalize(order.fulfillment) == OrderFulfillment.PICKUP
            val currentStatus = OrderCloudStatus.normalize(order.status)
            val isDelivered = currentStatus == OrderCloudStatus.DELIVERED
            val isCancelled = currentStatus == OrderCloudStatus.CANCELLED
            val activeTargetStatus = if (isPickup) {
                OrderCloudStatus.READY_FOR_PICKUP
            } else {
                OrderCloudStatus.ON_THE_WAY
            }
            val isUpdating = order.id in updatingOrderIds
            val customerUser = usersByNormalizedPhone[ChatPolicyUtils.normalizePhoneKey(order.phone)]
            val accentColor = when {
                isCancelled -> StatusError
                isDelivered -> StatusSuccess
                currentStatus == OrderCloudStatus.PREPARING -> AccentGold
                isPickup || currentStatus == OrderCloudStatus.READY_FOR_PICKUP -> AccentTurquoise
                else -> DawakBrightBlue
            }
            val currentStatusLabel = when (currentStatus) {
                OrderCloudStatus.RECEIVED -> if (language == AppLanguage.AR) "تم الاستلام" else "Received"
                OrderCloudStatus.PREPARING -> if (language == AppLanguage.AR) "جاري التجهيز" else "Preparing"
                OrderCloudStatus.ON_THE_WAY -> if (language == AppLanguage.AR) "في الطريق" else "On the Way"
                OrderCloudStatus.READY_FOR_PICKUP -> if (language == AppLanguage.AR) "جاهز للاستلام" else "Ready for Pickup"
                OrderCloudStatus.DELIVERED -> if (language == AppLanguage.AR) "تم التسليم" else "Delivered"
                OrderCloudStatus.CANCELLED -> if (language == AppLanguage.AR) "ملغي" else "Cancelled"
                else -> if (language == AppLanguage.AR) "تم الاستلام" else "Received"
            }
            val parsedItems = remember(order.itemsJson, language) {
                parsePharmacistOrderItems(order.itemsJson, language)
            }

            RoyalGlassCard(
                cornerRadius = 20.dp,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .royalStaggeredEntrance(idx)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header: Customer avatar + Order # + Customer Name + Total
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DawakUserAvatar(
                                user = customerUser,
                                size = 40.dp,
                                borderWidth = 1.5.dp,
                                showGlow = false,
                                contentDescription = order.customerName,
                                testTagPrefix = "owner_order_avatar_${order.id}"
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${order.orderNumber} • ${order.customerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dateFormat.format(Date(order.createdAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dawakSecondaryTextColor(isDark)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatPrice(order.totalAmount, strings),
                            style = MaterialTheme.typography.titleMedium,
                            color = dawakPriceColor(isDark),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Fulfillment method badge + current status badge + payment method
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoyalStatusBadge(
                                label = if (isPickup) strings.fulfillmentPharmacyPickup else strings.fulfillmentHomeDelivery,
                                color = if (isPickup) AccentTurquoise else DawakBrightBlue
                            )
                            RoyalStatusBadge(
                                label = currentStatusLabel,
                                color = accentColor
                            )
                        }
                        Text(
                            text = if (order.paymentMethod == "card") strings.cardOnDelivery else strings.cashOnDelivery,
                            style = MaterialTheme.typography.labelSmall,
                            color = dawakSecondaryTextColor(isDark),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Customer Contact & Address (address only for delivery)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = strings.phoneLabel,
                                tint = dawakSecondaryTextColor(isDark),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = order.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakBodyColor(isDark),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (!isPickup && order.address.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = strings.deliveryAddress,
                                    tint = DawakBrightBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = order.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakBodyColor(isDark)
                                )
                            }
                        }
                    }

                    RoyalSectionDivider(accentColor = accentColor)

                    // Order Items & Quantities
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.fulfillmentItemsTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark)
                        )
                        parsedItems.forEach { itemLine ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${itemLine.quantity}× ${itemLine.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dawakBodyColor(isDark),
                                    modifier = Modifier.weight(1f)
                                )
                                if (itemLine.lineTotal > 0.0) {
                                    Text(
                                        text = formatPrice(itemLine.lineTotal, strings),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dawakSecondaryTextColor(isDark),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    RoyalSectionDivider(accentColor = accentColor)

                    // Pharmacist status controls (live-synced to customer's Home & Orders screens)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PharmacistOrderStatusChip(
                                label = if (language == AppLanguage.AR) "تم الاستلام" else "Received",
                                icon = Icons.Filled.HourglassTop,
                                accentColor = DawakBrightBlue,
                                selected = currentStatus == OrderCloudStatus.RECEIVED,
                                isUpdating = isUpdating,
                                isDark = isDark,
                                onClick = { onSetCloudOrderStatus(order, OrderCloudStatus.RECEIVED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pharmacist_order_received_${order.id}")
                            )
                            PharmacistOrderStatusChip(
                                label = if (language == AppLanguage.AR) "جاري التجهيز" else "Preparing",
                                icon = Icons.Filled.Inventory2,
                                accentColor = AccentGold,
                                selected = currentStatus == OrderCloudStatus.PREPARING,
                                isUpdating = isUpdating,
                                isDark = isDark,
                                onClick = { onSetCloudOrderStatus(order, OrderCloudStatus.PREPARING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pharmacist_order_preparing_${order.id}")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PharmacistOrderStatusChip(
                                label = if (isPickup) {
                                    if (language == AppLanguage.AR) "جاهز للاستلام" else "Ready for Pickup"
                                } else {
                                    if (language == AppLanguage.AR) "في الطريق" else "On the Way"
                                },
                                icon = if (isPickup) Icons.Filled.Storefront else Icons.Filled.LocalShipping,
                                accentColor = AccentTurquoise,
                                selected = currentStatus == activeTargetStatus,
                                isUpdating = isUpdating,
                                isDark = isDark,
                                onClick = { onSetCloudOrderStatus(order, activeTargetStatus) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pharmacist_order_action_${order.id}")
                            )
                            PharmacistOrderStatusChip(
                                label = if (language == AppLanguage.AR) "تم التسليم" else "Delivered",
                                icon = Icons.Filled.CheckCircle,
                                accentColor = AccentEmerald,
                                selected = isDelivered,
                                isUpdating = isUpdating,
                                isDark = isDark,
                                onClick = { onSetCloudOrderStatus(order, OrderCloudStatus.DELIVERED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pharmacist_order_delivered_${order.id}")
                            )
                        }

                        PharmacistOrderStatusChip(
                            label = if (language == AppLanguage.AR) "إلغاء الطلب" else "Cancel Order",
                            icon = Icons.Filled.Cancel,
                            accentColor = StatusError,
                            selected = isCancelled,
                            isUpdating = isUpdating,
                            isDark = isDark,
                            onClick = { onSetCloudOrderStatus(order, OrderCloudStatus.CANCELLED) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pharmacist_order_cancelled_${order.id}")
                        )
                    }
                }
            }
        }
        if (hasMoreOrders) {
            item(key = "pharmacist_orders_load_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onLoadMoreOrders,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("owner_orders_load_more_button")
                    ) {
                        Text(
                            text = strings.loadMoreItemsAction,
                            color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PharmacistOrderStatusChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    isUpdating: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = {
            if (!isUpdating) onClick()
        },
        enabled = !isUpdating,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            accentColor.copy(alpha = if (isDark) 0.28f else 0.18f)
        } else {
            if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakWhite.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else accentColor.copy(alpha = 0.42f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isUpdating && !selected) {
                CircularProgressIndicator(
                    color = if (isDark) accentColor else DawakPrimaryBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        if (isDark) accentColor else DawakPrimaryBlue
                    } else {
                        dawakSecondaryTextColor(isDark)
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) {
                    if (isDark) DawakWhite else DawakDarkNavy
                } else {
                    dawakSecondaryTextColor(isDark)
                },
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class PharmacistOrderItemLine(
    val name: String,
    val quantity: Int,
    val lineTotal: Double
)

private fun parsePharmacistOrderItems(
    itemsJson: String,
    language: AppLanguage
): List<PharmacistOrderItemLine> = try {
    val arr = JSONArray(itemsJson)
    (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        val nm = if (language == AppLanguage.AR && obj.optString("nameAr").isNotBlank()) {
            obj.optString("nameAr")
        } else {
            obj.optString("name").ifBlank { obj.optString("nameAr") }
        }
        val qty = obj.optInt("quantity", 1).coerceAtLeast(1)
        val price = obj.optDouble("price", 0.0).coerceAtLeast(0.0)
        PharmacistOrderItemLine(name = nm, quantity = qty, lineTotal = price * qty)
    }
} catch (_: Exception) {
    emptyList()
}

@Composable
private fun BookingRequestsTab(
    bookings: List<ServiceBookingEntity>,
    pendingCount: Int,
    usersById: Map<Long, UserEntity>,
    ownerUser: UserEntity?,
    language: AppLanguage,
    strings: Strings,
    onAcceptBooking: (Long) -> Unit,
    onProposeNewTime: (bookingId: Long, proposedDate: String, proposedTime: String, message: String) -> Unit,
    onDeclineBooking: (bookingId: Long, reason: String) -> Unit,
    onMarkCompleted: (Long) -> Unit,
    onCancelBooking: (Long) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var selectedFilter by remember { mutableStateOf("all") }
    var proposeTarget by remember { mutableStateOf<ServiceBookingEntity?>(null) }
    var declineTarget by remember { mutableStateOf<ServiceBookingEntity?>(null) }

    val filtered = remember(bookings, selectedFilter) {
        when (selectedFilter) {
            "pending" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.PENDING }
            "proposed" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.PROPOSED }
            "accepted" -> bookings.filter { BookingStatus.normalize(it.status) == BookingStatus.ACCEPTED }
            "history" -> bookings.filter {
                BookingStatus.normalize(it.status) in listOf(
                    BookingStatus.COMPLETED,
                    BookingStatus.DECLINED,
                    BookingStatus.CANCELLED
                )
            }
            else -> bookings
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AccentTurquoise.copy(alpha = if (isDark) 0.26f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy,
        containerColor = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakWhite.copy(alpha = 0.85f),
        labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (pendingCount > 0) {
            RoyalGlassCard(
                cornerRadius = 18.dp,
                isHighlighted = true,
                accentGlow = true,
                accentColor = OfferOrange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("owner_pending_bookings_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = OfferOrange
                    )
                    Text(
                        text = "$pendingCount • ${strings.newBookingRequestsBanner}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "all" to strings.filterAll,
                "pending" to strings.statusPending,
                "proposed" to strings.statusProposed,
                "accepted" to strings.statusAccepted,
                "history" to strings.filterHistory
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    colors = chipColors,
                    label = { Text(label) },
                    modifier = Modifier.testTag("owner_bookings_filter_$key")
                )
            }
        }

        if (filtered.isEmpty()) {
            DawakEmptyState(
                title = strings.noBookingsTitle,
                subtitle = strings.noBookingsSub,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { booking ->
                    BookingRequestCard(
                        booking = booking,
                        isOwnerView = true,
                        language = language,
                        strings = strings,
                        customerUser = usersById[booking.customerId],
                        ownerUser = ownerUser,
                        onOwnerAccept = onAcceptBooking,
                        onOwnerPropose = { proposeTarget = it },
                        onOwnerDecline = { declineTarget = it },
                        onOwnerMarkCompleted = onMarkCompleted,
                        onOwnerCancel = onCancelBooking
                    )
                }
            }
        }
    }

    proposeTarget?.let { target ->
        ProposeDateTimeDialog(
            title = strings.suggestAnotherTimeAction,
            initialDate = target.proposedDate.ifBlank { target.scheduledDate },
            initialTime = target.proposedTime.ifBlank { target.scheduledTime },
            isOwnerMode = true,
            language = language,
            strings = strings,
            onDismiss = { proposeTarget = null },
            onSubmit = { date, time, message ->
                onProposeNewTime(target.id, date, time, message)
                proposeTarget = null
            }
        )
    }

    declineTarget?.let { target ->
        DeclineReasonDialog(
            strings = strings,
            onDismiss = { declineTarget = null },
            onConfirmDecline = { reason ->
                onDeclineBooking(target.id, reason)
                declineTarget = null
            }
        )
    }
}

@Composable
private fun InventoryTab(
    products: List<ProductEntity>,
    cleanupReport: ProductCleanupReport?,
    language: AppLanguage,
    strings: Strings,
    onRunCatalogCleanup: () -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onUploadManualImage: (ProductEntity, String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var search by remember { mutableStateOf("") }
    var isCleanupExpanded by rememberSaveable { mutableStateOf(false) }
    var targetProductForPhoto by remember { mutableStateOf<ProductEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = targetProductForPhoto
        if (uri != null && target != null) {
            onUploadManualImage(target, uri.toString())
        }
        targetProductForPhoto = null
    }

    val filtered = remember(products, search) {
        val normQ = com.example.util.SearchNormalizer.normalizeForSearch(search)
        if (normQ.isEmpty()) products
        else products.filter { com.example.util.SearchNormalizer.matchesSearch(it, normQ, alreadyNormalized = true) }
    }

    val pageSize = 50
    var currentPage by remember(search) { mutableIntStateOf(0) }
    val totalPages = ((filtered.size - 1).coerceAtLeast(0) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val paged = remember(filtered, safePage) {
        val from = safePage * pageSize
        val to = (from + pageSize).coerceAtMost(filtered.size)
        if (from >= filtered.size) emptyList() else filtered.subList(from, to)
    }

    val totalMeds = cleanupReport?.totalMedicines ?: products.count { it.section == "medicine" }
    val totalSkin = cleanupReport?.totalSkincare ?: products.count { it.section == "skincare" }
    val dupRemoved = cleanupReport?.duplicatesRemoved ?: 0
    val missingPriceCount = products.count { it.price <= 0.0 }
    val missingImageCount = products.count { it.imageUrl.isBlank() }
    val missingPriceOrImg = products.count { it.price <= 0.0 || it.imageUrl.isBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Collapsible Catalog Data Cleanup Report card inside Inventory
        item {
            RoyalGlassCard(
                cornerRadius = 22.dp,
                isHighlighted = true,
                accentColor = AccentGold,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_cleanup_report_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isCleanupExpanded = !isCleanupExpanded }
                            .testTag("cleanup_report_collapse_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.cleanupReportTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakHeadingColor(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = if (isCleanupExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = strings.cleanupReportTitle,
                                tint = if (isDark) AccentGold else DawakPrimaryBlue
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onRunCatalogCleanup,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("run_catalog_cleanup_button")
                        ) {
                            Text(
                                text = strings.runCleanupAction,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) AccentGold else DawakDarkNavy
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isCleanupExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RoyalSectionDivider(accentColor = AccentGold)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CleanupStatBox(
                                    label = strings.totalMedicinesLabel,
                                    value = "$totalMeds",
                                    accent = AccentCyan,
                                    isDark = isDark,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cleanup_stat_medicines")
                                )
                                CleanupStatBox(
                                    label = strings.totalSkincareLabel,
                                    value = "$totalSkin",
                                    accent = AccentTurquoise,
                                    isDark = isDark,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cleanup_stat_skincare")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CleanupStatBox(
                                    label = strings.duplicatesRemovedLabel,
                                    value = "$dupRemoved",
                                    accent = OfferGreen,
                                    isDark = isDark,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cleanup_stat_duplicates")
                                )
                                CleanupStatBox(
                                    label = strings.missingPriceOrImageLabel,
                                    value = "$missingPriceOrImg",
                                    subtitle = "${String.format(Locale.US, strings.missingPriceCountFormat, missingPriceCount)} • ${String.format(Locale.US, strings.missingImageCountFormat, missingImageCount)}",
                                    accent = if (missingPriceCount > 0) StatusError else StatusWarning,
                                    isDark = isDark,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cleanup_stat_missing")
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            DawakTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = strings.searchHint,
                leadingIcon = Icons.Filled.Search,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val startIdx = if (filtered.isEmpty()) 0 else safePage * pageSize + 1
                val endIdx = (safePage * pageSize + paged.size)
                Text(
                    text = String.format(Locale.US, strings.showingRangeFormat, startIdx, endIdx, filtered.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = dawakSecondaryTextColor(isDark)
                )
                if (totalPages > 1) {
                    Text(
                        text = "${safePage + 1} / $totalPages",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                }
            }
        }

        items(paged, key = { it.id }) { prod ->
            val sectionAccent = dawakSectionAccentColor(prod.section)
            RoyalGlassCard(
                cornerRadius = 18.dp,
                accentColor = sectionAccent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImageBox(
                        imageUrl = if (prod.imageStatus == ImageStatus.FOUND || prod.imageApproved) prod.imageUrl else "",
                        section = prod.section,
                        contentDescription = prod.nameEn,
                        product = prod,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (language == AppLanguage.AR) prod.nameAr else prod.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = formatPrice(prod.price, strings),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = dawakPriceColor(isDark)
                            )
                            Text(
                                text = "• ${strings.stockQty}: ${prod.stock}",
                                style = MaterialTheme.typography.bodySmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                    }
                    IconButton(onClick = {
                        targetProductForPhoto = prod
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.Image, contentDescription = strings.replaceUpload, tint = AccentCyan)
                    }
                    IconButton(onClick = { onEditProduct(prod) }) {
                        Icon(Icons.Filled.Edit, contentDescription = strings.editProduct, tint = AccentPurpleTop)
                    }
                    IconButton(onClick = { onDeleteProduct(prod) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = StatusError)
                    }
                }
            }
        }

        if (totalPages > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (safePage > 0) currentPage = safePage - 1 },
                        enabled = safePage > 0
                    ) {
                        Text(strings.previousPage)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("${safePage + 1} / $totalPages", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
                        enabled = safePage < totalPages - 1
                    ) {
                        Text(strings.nextPage)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: ProductEntity?,
    strings: Strings,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var nameEn by remember { mutableStateOf(initial?.nameEn.orEmpty()) }
    var nameAr by remember { mutableStateOf(initial?.nameAr.orEmpty()) }
    var section by remember { mutableStateOf(initial?.section ?: "medicine") }
    var categoryEn by remember { mutableStateOf(initial?.categoryEn ?: "Pain & Fever") }
    var activeIngredient by remember { mutableStateOf(initial?.activeIngredient.orEmpty()) }
    var strength by remember { mutableStateOf(initial?.strength.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf(initial?.stock?.toString() ?: "20") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) imageUrl = uri.toString()
    }

    var submitAttempted by remember { mutableStateOf(false) }
    val nameValid = nameEn.isNotBlank()
    val priceValid = (priceText.toDoubleOrNull() ?: 0.0) > 0.0
    val stockValid = stockText.toIntOrNull() != null && (stockText.toIntOrNull() ?: -1) >= 0

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = DawakBrightBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
        selectedLabelColor = if (isDark) DawakWhite else DawakDarkNavy
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        title = {
            Text(
                if (initial == null) strings.addProduct else strings.editProduct,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = section == "medicine",
                        onClick = { section = "medicine" },
                        colors = chipColors,
                        label = { Text(strings.medicineSection) }
                    )
                    FilterChip(
                        selected = section == "skincare",
                        onClick = { section = "skincare" },
                        colors = chipColors,
                        label = { Text(strings.skincareSection) }
                    )
                }
                DawakTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = "Name (EN)",
                    isRequired = true,
                    errorMessage = if (submitAttempted && !nameValid) strings.errRequiredField else null,
                    modifier = Modifier.fillMaxWidth()
                )
                DawakTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = "Name (AR)",
                    optionalLabel = strings.optionalTag,
                    modifier = Modifier.fillMaxWidth()
                )
                DawakTextField(
                    value = activeIngredient,
                    onValueChange = { activeIngredient = it },
                    label = strings.activeIngredient,
                    optionalLabel = strings.optionalTag,
                    modifier = Modifier.fillMaxWidth()
                )
                DawakTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = strings.strengthSize,
                    optionalLabel = strings.optionalTag,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DawakTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = strings.priceLabel,
                        isRequired = true,
                        enforceLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        errorMessage = if (submitAttempted && !priceValid) strings.errInvalidPrice else null,
                        modifier = Modifier.weight(1f)
                    )
                    DawakTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = strings.stockQty,
                        isRequired = true,
                        enforceLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorMessage = if (submitAttempted && !stockValid) strings.errInvalidStock else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                DawakTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = "Image URL",
                    optionalLabel = strings.optionalTag,
                    enforceLtr = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.replaceUpload)
                }
            }
        },
        confirmButton = {
            RoyalGradientButton(
                onClick = {
                    submitAttempted = true
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val stock = stockText.toIntOrNull() ?: 0
                    if (nameEn.isNotBlank() && price > 0.0) {
                        val base = initial ?: ProductEntity(
                            nameEn = nameEn,
                            nameAr = nameAr.ifBlank { nameEn },
                            section = section,
                            categoryEn = categoryEn,
                            categoryAr = categoryEn,
                            price = price,
                            stock = stock
                        )
                        val cleanImageUrl = imageUrl.trim()
                        onSave(
                            base.copy(
                                nameEn = nameEn,
                                nameAr = nameAr.ifBlank { nameEn },
                                section = section,
                                categoryEn = categoryEn,
                                activeIngredient = activeIngredient,
                                strength = strength,
                                price = price,
                                stock = stock,
                                imageUrl = cleanImageUrl,
                                imageConfidence = if (cleanImageUrl.isNotBlank()) 1.0 else 0.0,
                                imageStatus = if (cleanImageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
                                imageApproved = cleanImageUrl.isNotBlank()
                            )
                        )
                    }
                },
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(strings.save, color = DawakWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
