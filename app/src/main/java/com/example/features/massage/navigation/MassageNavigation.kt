package com.example.features.massage.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AdminSettings
import com.example.data.model.PrivateUserData
import com.example.data.model.PublicProfile
import com.example.features.massage.booking.BookingAvailabilityManager
import com.example.features.massage.booking.MassageBookingRepository
import com.example.features.massage.booking.MassageBookingViewModel
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.payment.MassagePaymentRepository
import com.example.features.massage.payment.MassagePaymentViewModel
import com.example.features.massage.provider.ProviderDashboardScreen
import com.example.features.massage.provider.ProviderRegistrationScreen
import com.example.features.massage.provider.ProviderRepository
import com.example.features.massage.reviews.MassageReviewRepository
import com.example.features.massage.safety.MassageReportRepository
import com.example.features.massage.screens.MassageBookingConfirmationScreen
import com.example.features.massage.screens.MassageBookingDetailsScreen
import com.example.features.massage.screens.MassageBookingScreen
import com.example.features.massage.screens.MassageCategoryScreen
import com.example.features.massage.screens.MassageHelpScreen
import com.example.features.massage.screens.MassageHomeScreen
import com.example.features.massage.screens.MassagePaymentHistoryScreen
import com.example.features.massage.screens.MassagePaymentScreen
import com.example.features.massage.screens.MassageProviderProfileScreen
import com.example.features.massage.screens.MassageReviewScreen
import com.example.features.massage.screens.MassageSearchScreen
import com.example.features.massage.screens.MassageServiceDetailsScreen
import com.example.features.massage.screens.MassageServiceListScreen
import com.example.features.massage.screens.MyMassageBookingsScreen
import com.example.features.massage.services.MassageCategoryRepository
import com.example.features.massage.services.MassageServiceRepository
import com.example.features.massage.viewmodel.MassageViewModel
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Self-contained navigation host for the isolated Phase 8 Massage Services Marketplace.
 * Strictly separated from Friendship, Dating, Private Chat, and ₹199 Premium Subscriptions.
 */
@Composable
fun MassageNavigationHost(
    db: FirebaseFirestore,
    currentProfile: PublicProfile,
    privateData: PrivateUserData? = null,
    userEmail: String = "",
    adminSettings: AdminSettings = AdminSettings(),
    onExitMassage: () -> Unit
) {
    val context = LocalContext.current
    val uid = currentProfile.userId.ifBlank { currentProfile.id }
    val snackbarHostState = remember { SnackbarHostState() }

    val categoryRepo = remember(db) { MassageCategoryRepository(db) }
    val serviceRepo = remember(db) { MassageServiceRepository(db) }
    val providerRepo = remember(db) { ProviderRepository(db) }
    val reviewRepo = remember(db) { MassageReviewRepository(db) }
    val reportRepo = remember(db) { MassageReportRepository(db) }
    val bookingRepo = remember(db) { MassageBookingRepository(db) }
    val paymentRepo = remember(db) { MassagePaymentRepository(db) }

    val massageVm: MassageViewModel = viewModel(
        key = "massage_vm_$uid",
        factory = MassageViewModel.Factory(categoryRepo, serviceRepo, providerRepo, reviewRepo, reportRepo, uid)
    )
    val bookingVm: MassageBookingViewModel = viewModel(
        key = "massage_booking_vm_$uid",
        factory = MassageBookingViewModel.Factory(bookingRepo, uid)
    )
    val paymentVm: MassagePaymentViewModel = viewModel(
        key = "massage_payment_vm_$uid",
        factory = MassagePaymentViewModel.Factory(paymentRepo, uid)
    )

    val categories by massageVm.categoriesState.collectAsState()
    val allApprovedServices by massageVm.approvedServicesState.collectAsState()
    val verifiedProviders by massageVm.verifiedProvidersState.collectAsState()
    val filteredServices by massageVm.filteredServicesState.collectAsState()
    val filteredProviders by massageVm.filteredProvidersState.collectAsState()
    val searchFilter by massageVm.searchFilter.collectAsState()
    val blockedUids by massageVm.blockedUidsState.collectAsState()
    val ownReports by massageVm.ownReportsState.collectAsState()
    val ownProvider by massageVm.ownProviderState.collectAsState()
    val ownApplication by massageVm.ownApplicationState.collectAsState()
    val ownDocs by massageVm.ownDocumentsState.collectAsState()
    val ownProviderServices by massageVm.ownProviderServicesState.collectAsState()

    val customerBookings by bookingVm.customerBookingsState.collectAsState()
    val providerBookings by bookingVm.providerBookingsState.collectAsState()
    val massageSettings by paymentVm.massageSettingsState.collectAsState()
    val customerPaymentRequests by paymentVm.customerPaymentRequestsState.collectAsState()
    val customerPaymentHistory by paymentVm.customerPaymentHistoryState.collectAsState()
    val providerPaymentHistory by paymentVm.providerPaymentHistoryState.collectAsState()
    val customerRefunds by paymentVm.customerRefundRequestsState.collectAsState()

    val massageBanner by massageVm.banner.collectAsState()
    val bookingBanner by bookingVm.banner.collectAsState()
    val paymentBanner by paymentVm.banner.collectAsState()
    val busy = massageVm.busy.collectAsState().value ||
        bookingVm.busy.collectAsState().value ||
        paymentVm.busy.collectAsState().value

    LaunchedEffect(massageBanner) {
        massageBanner?.let {
            snackbarHostState.showSnackbar(it)
            massageVm.clearBanner()
        }
    }
    LaunchedEffect(bookingBanner) {
        bookingBanner?.let {
            snackbarHostState.showSnackbar(it)
            bookingVm.clearBanner()
        }
    }
    LaunchedEffect(paymentBanner) {
        paymentBanner?.let {
            snackbarHostState.showSnackbar(it)
            paymentVm.clearBanner()
        }
    }

    val routeStack = remember { mutableStateListOf(MassageRoute.HOME) }
    val currentRoute = routeStack.lastOrNull() ?: MassageRoute.HOME

    fun navigateTo(route: MassageRoute) {
        if (routeStack.lastOrNull() != route) {
            routeStack.add(route)
        }
    }

    fun popRoute() {
        if (routeStack.size > 1) {
            routeStack.removeAt(routeStack.lastIndex)
        } else {
            onExitMassage()
        }
    }

    var selectedCategory by remember { mutableStateOf<MassageCategoryModel?>(null) }
    var selectedService by remember { mutableStateOf<MassageServiceModel?>(null) }
    var selectedProvider by remember { mutableStateOf<MassageProviderModel?>(null) }
    var selectedBooking by remember { mutableStateOf<MassageBookingModel?>(null) }

    val providersById = remember(verifiedProviders) { verifiedProviders.associateBy { it.providerId.ifBlank { it.id } } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRoute) {
                MassageRoute.HOME -> {
                    val featured = remember(filteredServices) {
                        val f = filteredServices.filter { it.featured }
                        f.ifEmpty { filteredServices }
                    }
                    val nearby = remember(filteredServices, currentProfile.district) {
                        val near = filteredServices.filter { it.district.equals(currentProfile.district, ignoreCase = true) }
                        near.ifEmpty { filteredServices }
                    }
                    val popular = remember(filteredServices) {
                        filteredServices.sortedByDescending { it.popularScore + it.reviewCount }
                    }
                    MassageHomeScreen(
                        currentProfile = currentProfile,
                        categories = categories,
                        featuredServices = featured,
                        verifiedProviders = filteredProviders,
                        nearbyServices = nearby,
                        popularServices = popular,
                        searchFilter = searchFilter,
                        hasProviderAccount = ownProvider != null || ownApplication != null,
                        bookingsCount = customerBookings.size,
                        onBack = onExitMassage,
                        onUpdateQuery = { massageVm.updateSearchQuery(it) },
                        onSelectCity = { massageVm.updateCityFilter(it) },
                        onSelectDistrict = { massageVm.updateDistrictFilter(it) },
                        onOpenSearch = { navigateTo(MassageRoute.SEARCH) },
                        onOpenAllCategories = { navigateTo(MassageRoute.CATEGORIES) },
                        onSelectCategory = { cat ->
                            selectedCategory = cat
                            navigateTo(MassageRoute.SERVICE_LIST)
                        },
                        onSelectService = { srv ->
                            selectedService = srv
                            selectedProvider = providersById[srv.providerId]
                            navigateTo(MassageRoute.SERVICE_DETAILS)
                        },
                        onSelectProvider = { prov ->
                            selectedProvider = prov
                            navigateTo(MassageRoute.PROVIDER_PROFILE)
                        },
                        onOpenMyBookings = { navigateTo(MassageRoute.MY_BOOKINGS) },
                        onOpenPaymentHistory = { navigateTo(MassageRoute.PAYMENT_HISTORY) },
                        onOpenProviderPortal = {
                            if (ownProvider != null || ownApplication != null) {
                                navigateTo(MassageRoute.PROVIDER_DASHBOARD)
                            } else {
                                navigateTo(MassageRoute.PROVIDER_REGISTRATION)
                            }
                        },
                        onOpenHelpAndSafety = { navigateTo(MassageRoute.HELP_SAFETY) }
                    )
                }

                MassageRoute.CATEGORIES -> {
                    MassageCategoryScreen(
                        categories = categories,
                        onBack = { popRoute() },
                        onSelectCategory = { cat ->
                            selectedCategory = cat
                            navigateTo(MassageRoute.SERVICE_LIST)
                        }
                    )
                }

                MassageRoute.SERVICE_LIST -> {
                    val cat = selectedCategory
                    val catServices = remember(filteredServices, cat) {
                        if (cat == null) filteredServices
                        else filteredServices.filter {
                            it.categoryId == cat.categoryId || it.categoryName.equals(cat.name, ignoreCase = true)
                        }
                    }
                    MassageServiceListScreen(
                        category = cat,
                        services = catServices,
                        onBack = { popRoute() },
                        onSelectService = { srv ->
                            selectedService = srv
                            selectedProvider = providersById[srv.providerId]
                            navigateTo(MassageRoute.SERVICE_DETAILS)
                        }
                    )
                }

                MassageRoute.SERVICE_DETAILS -> {
                    val srv = selectedService
                    if (srv == null) {
                        popRoute()
                    } else {
                        val prov = selectedProvider ?: providersById[srv.providerId]
                        val reviews by massageVm.observeServiceReviews(srv.serviceId).collectAsState(initial = emptyList())
                        val availability by massageVm.observeProviderAvailability(srv.providerId).collectAsState(initial = null)
                        val slots = remember(availability) {
                            availability?.timeSlots?.takeIf { it.isNotEmpty() } ?: BookingAvailabilityManager.DEFAULT_SLOTS
                        }
                        MassageServiceDetailsScreen(
                            service = srv,
                            provider = prov,
                            availableSlots = slots,
                            reviews = reviews,
                            currentUid = uid,
                            onBack = { popRoute() },
                            onOpenProviderProfile = { p ->
                                selectedProvider = p
                                navigateTo(MassageRoute.PROVIDER_PROFILE)
                            },
                            onBookService = {
                                if (prov != null) selectedProvider = prov
                                navigateTo(MassageRoute.BOOKING_CREATE)
                            }
                        )
                    }
                }

                MassageRoute.PROVIDER_PROFILE -> {
                    val prov = selectedProvider
                    if (prov == null) {
                        popRoute()
                    } else {
                        val provServices = remember(allApprovedServices, prov.providerId) {
                            allApprovedServices.filter { it.providerId == prov.providerId }
                        }
                        val reviews by massageVm.observeProviderReviews(prov.providerId).collectAsState(initial = emptyList())
                        MassageProviderProfileScreen(
                            provider = prov,
                            providerServices = provServices,
                            reviews = reviews,
                            currentUid = uid,
                            onBack = { popRoute() },
                            onSelectService = { srv ->
                                selectedService = srv
                                navigateTo(MassageRoute.SERVICE_DETAILS)
                            },
                            onReportProvider = { reason, details ->
                                massageVm.submitSafetyReport("CUSTOMER", prov.userId, prov.providerId, "", "PROVIDER_CONCERN", reason, details)
                            },
                            onBlockProvider = {
                                massageVm.blockUser(prov.userId, prov.displayName) { popRoute() }
                            }
                        )
                    }
                }

                MassageRoute.SEARCH -> {
                    MassageSearchScreen(
                        searchFilter = searchFilter,
                        categories = categories,
                        services = filteredServices,
                        providers = filteredProviders,
                        onUpdateQuery = { massageVm.updateSearchQuery(it) },
                        onSelectDistrict = { massageVm.updateDistrictFilter(it) },
                        onSelectCategory = { id, name -> massageVm.updateCategoryFilter(id, name) },
                        onSelectGenderCombination = { massageVm.updateGenderCombination(it) },
                        onClearFilters = { massageVm.clearFilters() },
                        onSelectService = { srv ->
                            selectedService = srv
                            selectedProvider = providersById[srv.providerId]
                            navigateTo(MassageRoute.SERVICE_DETAILS)
                        },
                        onSelectProvider = { prov ->
                            selectedProvider = prov
                            navigateTo(MassageRoute.PROVIDER_PROFILE)
                        },
                        onBack = { popRoute() }
                    )
                }

                MassageRoute.BOOKING_CREATE -> {
                    val srv = selectedService
                    val prov = selectedProvider ?: srv?.let { providersById[it.providerId] }
                    if (srv == null || prov == null) {
                        popRoute()
                    } else {
                        val availability by massageVm.observeProviderAvailability(prov.providerId).collectAsState(initial = null)
                        val occupied by bookingVm.observeProviderBookedSlots(prov.providerId).collectAsState(initial = emptyList())
                        MassageBookingScreen(
                            service = srv,
                            provider = prov,
                            availability = availability,
                            occupiedBookings = occupied,
                            bookingsEnabled = massageSettings.bookingsEnabled,
                            busy = busy,
                            onBack = { popRoute() },
                            onSubmitBooking = { date, time, locType, consent ->
                                bookingVm.createBooking(
                                    customer = currentProfile,
                                    service = srv,
                                    provider = prov,
                                    bookingDate = date,
                                    bookingTime = time,
                                    serviceLocationType = locType,
                                    consentAccepted = consent
                                ) { created ->
                                    selectedBooking = created
                                    routeStack.removeAt(routeStack.lastIndex)
                                    navigateTo(MassageRoute.BOOKING_CONFIRMATION)
                                }
                            }
                        )
                    }
                }

                MassageRoute.BOOKING_CONFIRMATION -> {
                    val booking = selectedBooking
                    if (booking == null) {
                        popRoute()
                    } else {
                        MassageBookingConfirmationScreen(
                            booking = booking,
                            onProceedToPayment = { navigateTo(MassageRoute.PAYMENT) },
                            onViewMyBookings = {
                                routeStack.clear()
                                routeStack.add(MassageRoute.HOME)
                                routeStack.add(MassageRoute.MY_BOOKINGS)
                            },
                            onBackHome = {
                                routeStack.clear()
                                routeStack.add(MassageRoute.HOME)
                            }
                        )
                    }
                }

                MassageRoute.MY_BOOKINGS -> {
                    MyMassageBookingsScreen(
                        bookings = customerBookings,
                        onBack = { popRoute() },
                        onSelectBooking = { bk ->
                            selectedBooking = bk
                            navigateTo(MassageRoute.BOOKING_DETAILS)
                        }
                    )
                }

                MassageRoute.BOOKING_DETAILS -> {
                    val liveBooking = selectedBooking?.let { sel ->
                        customerBookings.firstOrNull { it.bookingId == sel.bookingId } ?: sel
                    }
                    if (liveBooking == null) {
                        popRoute()
                    } else {
                        MassageBookingDetailsScreen(
                            booking = liveBooking,
                            busy = busy,
                            onBack = { popRoute() },
                            onProceedToPayment = {
                                selectedBooking = liveBooking
                                navigateTo(MassageRoute.PAYMENT)
                            },
                            onCancelBooking = { reason -> bookingVm.cancelBookingByCustomer(liveBooking, reason) },
                            onRescheduleBooking = { d, t, n -> bookingVm.requestReschedule(liveBooking, d, t, n) },
                            onRequestRefund = { reason -> paymentVm.submitRefundRequest(liveBooking, reason) },
                            onWriteReview = {
                                selectedBooking = liveBooking
                                navigateTo(MassageRoute.REVIEW)
                            },
                            onReportProvider = { r, d ->
                                massageVm.submitSafetyReport("CUSTOMER", liveBooking.providerUid, liveBooking.providerId, liveBooking.bookingId, "BOOKING_ISSUE", r, d)
                            },
                            onBlockProvider = {
                                massageVm.blockUser(liveBooking.providerUid, liveBooking.providerName) { popRoute() }
                            }
                        )
                    }
                }

                MassageRoute.PAYMENT -> {
                    val booking = selectedBooking
                    if (booking == null) {
                        popRoute()
                    } else {
                        MassagePaymentScreen(
                            booking = booking,
                            massageSettings = massageSettings,
                            fallbackAdminSettings = adminSettings,
                            busy = busy,
                            onBack = { popRoute() },
                            onSubmitPayment = { utr, payer, notes, uri ->
                                paymentVm.submitMassagePayment(
                                    context = context,
                                    customer = currentProfile,
                                    booking = booking,
                                    utrNumberRaw = utr,
                                    payerName = payer,
                                    userNotes = notes,
                                    receiptImageUri = uri
                                ) {
                                    navigateTo(MassageRoute.PAYMENT_HISTORY)
                                }
                            }
                        )
                    }
                }

                MassageRoute.PAYMENT_HISTORY -> {
                    MassagePaymentHistoryScreen(
                        requests = customerPaymentRequests,
                        history = customerPaymentHistory,
                        refunds = customerRefunds,
                        busy = busy,
                        onCancelPendingPayment = { req -> paymentVm.cancelPendingPayment(req) },
                        onBack = { popRoute() }
                    )
                }

                MassageRoute.REVIEW -> {
                    val booking = selectedBooking
                    if (booking == null) {
                        popRoute()
                    } else {
                        MassageReviewScreen(
                            booking = booking,
                            busy = busy,
                            onBack = { popRoute() },
                            onSubmitReview = { rating, text ->
                                massageVm.submitReview(booking, currentProfile.displayName, rating, text) {
                                    popRoute()
                                }
                            }
                        )
                    }
                }

                MassageRoute.HELP_SAFETY -> {
                    MassageHelpScreen(
                        ownReports = ownReports,
                        blockedUids = blockedUids,
                        busy = busy,
                        onSubmitSupportOrSafetyReport = { reason, details ->
                            massageVm.submitSafetyReport("CUSTOMER", "", "", "", "SAFETY_SUPPORT", reason, details)
                        },
                        onUnblockUser = { targetUid -> massageVm.unblockUser(targetUid) },
                        onBack = { popRoute() }
                    )
                }

                MassageRoute.PROVIDER_REGISTRATION -> {
                    ProviderRegistrationScreen(
                        currentProfile = currentProfile,
                        privateData = privateData,
                        userEmail = userEmail,
                        existingApplication = ownApplication,
                        uploadedDocs = ownDocs,
                        categories = categories,
                        busy = busy,
                        onUploadPhoto = { uri, onUrl -> massageVm.uploadProviderPhoto(context, uri, onUrl) },
                        onUploadDoc = { uri, appId, provId, type, title, onDoc ->
                            massageVm.uploadQualificationDoc(context, uri, appId, provId, type, title, onDoc)
                        },
                        onSaveOrSubmit = { fullName, dispName, photo, mobVer, mail, city, dist, area, pGender, clients, exp, qual, desc, srvList, price, avail, docs, submit ->
                            massageVm.saveOrSubmitApplication(
                                existingApplication = ownApplication,
                                fullName = fullName,
                                displayName = dispName,
                                photoUrl = photo,
                                mobileVerified = mobVer,
                                email = mail,
                                city = city,
                                district = dist,
                                serviceArea = area,
                                providerGender = pGender,
                                supportedClientGenders = clients,
                                experienceYears = exp,
                                qualifications = qual,
                                description = desc,
                                servicesOffered = srvList,
                                startingPriceInr = price,
                                availabilitySummary = avail,
                                documentUrls = docs,
                                submitForReview = submit
                            ) {
                                navigateTo(MassageRoute.PROVIDER_DASHBOARD)
                            }
                        },
                        onBack = { popRoute() }
                    )
                }

                MassageRoute.PROVIDER_DASHBOARD -> {
                    val provId = ownProvider?.providerId.orEmpty()
                    val availability by massageVm.observeProviderAvailability(provId).collectAsState(initial = null)
                    val provReviews by massageVm.observeProviderReviews(provId).collectAsState(initial = emptyList())
                    ProviderDashboardScreen(
                        provider = ownProvider,
                        application = ownApplication,
                        documents = ownDocs,
                        categories = categories,
                        ownServices = ownProviderServices,
                        availability = availability,
                        providerBookings = providerBookings,
                        paymentHistory = providerPaymentHistory,
                        reviews = provReviews,
                        complaints = ownReports,
                        busy = busy,
                        onBack = { popRoute() },
                        onOpenRegistration = { navigateTo(MassageRoute.PROVIDER_REGISTRATION) },
                        onUploadPhoto = { uri, onUrl -> massageVm.uploadProviderPhoto(context, uri, onUrl) },
                        onSaveProfile = { dName, city, dist, area, qual, bio, venue, fee, photo ->
                            ownProvider?.let { p ->
                                massageVm.updateProviderProfile(p, dName, city, dist, area, qual, bio, venue, fee, photo)
                            }
                        },
                        onSaveService = { exId, cId, cName, title, desc, dur, price, area, policy, act ->
                            ownProvider?.let { p ->
                                massageVm.saveProviderService(
                                    exId, p, cId, cName, title, desc, dur, price, area,
                                    listOf("PROVIDER_BUSINESS_VENUE"), policy, act
                                )
                            }
                        },
                        onDeleteService = { id -> massageVm.deleteProviderService(id) },
                        onSaveAvailability = { days, slots, blocked, dur, act ->
                            if (provId.isNotBlank()) {
                                massageVm.saveAvailability(provId, days, slots, blocked, dur, act)
                            }
                        },
                        onAcceptBooking = { b -> bookingVm.acceptBooking(b) },
                        onRejectBooking = { b, r -> bookingVm.rejectBooking(b, r) },
                        onSuggestAlternativeTime = { b, d, t, n -> bookingVm.suggestAlternativeTime(b, d, t, n) },
                        onMarkStarted = { b -> bookingVm.markServiceStarted(b) },
                        onMarkCompleted = { b -> bookingVm.markServiceCompleted(b) },
                        onReportCustomer = { b, r, d ->
                            massageVm.submitSafetyReport("PROVIDER", b.customerUid, b.providerId, b.bookingId, "CUSTOMER_CONCERN", r, d)
                        },
                        onBlockCustomer = { b ->
                            massageVm.blockUser(b.customerUid, b.customerName)
                        }
                    )
                }
            }
        }
    }
}
