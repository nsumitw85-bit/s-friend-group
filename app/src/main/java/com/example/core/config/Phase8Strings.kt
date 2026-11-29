package com.example.core.config

import androidx.compose.runtime.Immutable

/**
 * Complete English (default), Marathi, and Hindi localization contract
 * for Phase 8 Massage Services Marketplace (Customer, Provider, Booking,
 * Payment, Reviews, Safety, and Admin Management).
 */
@Immutable
interface Phase8Strings {
    val massageServicesHeader: String
    val massageLiveSubtitle: String
    val searchServicesPlaceholder: String
    val selectCityLabel: String
    val selectDistrictLabel: String
    val allCitiesLabel: String
    val allDistrictsLabel: String
    val serviceCategoriesTitle: String
    val featuredServicesTitle: String
    val verifiedProvidersTitle: String
    val nearbyServicesTitle: String
    val popularServicesTitle: String
    val myBookingsBtn: String
    val becomeProviderBtn: String
    val providerDashboardBtn: String
    val helpAndSafetyBtn: String

    // Categories & Services
    val noCategoriesLabel: String
    val noServicesFoundLabel: String
    val durationMinutesSuffix: String
    val startingFromPrefix: String
    val viewServiceDetailsBtn: String
    val serviceDetailsTitle: String
    val serviceAreaLabel: String
    val availableSlotsTitle: String
    val cancellationPolicyTitle: String
    val safetyInfoTitle: String
    val customerReviewsTitle: String
    val noReviewsYetLabel: String
    val bookThisServiceBtn: String

    // Provider Registration & Dashboard
    val providerRegistrationTitle: String
    val providerFullNameLabel: String
    val providerDisplayNameLabel: String
    val providerCityLabel: String
    val providerDistrictLabel: String
    val providerServiceAreaLabel: String
    val providerExperienceLabel: String
    val providerQualificationsLabel: String
    val providerDescriptionLabel: String
    val providerServicesOfferedLabel: String
    val providerPricingLabel: String
    val providerAvailabilityLabel: String
    val providerPhotoUploadBtn: String
    val providerDocUploadBtn: String
    val providerSaveDraftBtn: String
    val providerSubmitAppBtn: String
    val providerResubmitBtn: String
    val providerVerificationTitle: String
    val providerVerifiedBadge: String
    val providerUnverifiedWarning: String
    val providerDashboardTitle: String
    val providerOverviewTab: String
    val providerEditProfileTab: String
    val providerManageServicesTab: String
    val providerManagePricesTab: String
    val providerServiceAreasTab: String
    val providerAvailabilityTab: String
    val providerNewRequestsTab: String
    val providerConfirmedTab: String
    val providerCompletedTab: String
    val providerCancelledTab: String
    val providerEarningsTab: String
    val providerPaymentHistoryTab: String
    val providerReviewsTab: String
    val providerComplaintsTab: String
    val providerStatusTab: String

    // Booking Workflow & Statuses
    val bookServiceTitle: String
    val selectDateLabel: String
    val selectTimeSlotLabel: String
    val serviceLocationTypeLabel: String
    val locationProviderVenue: String
    val locationPermittedPartnerCenter: String
    val acceptConsentLabel: String
    val reviewTermsAndPriceNote: String
    val confirmBookingRequestBtn: String
    val bookingConfirmationTitle: String
    val proceedToPaymentBtn: String
    val myBookingsTitle: String
    val bookingDetailsTitle: String
    val tabAll: String
    val tabRequested: String
    val tabUpcoming: String
    val tabConfirmed: String
    val tabCompleted: String
    val tabCancelled: String
    val bookingIdLabel: String
    val bookingDateTimeLabel: String
    val servicePriceLabel: String
    val paymentStatusLabel: String
    val bookingStatusLabel: String
    val cancelBookingBtn: String
    val requestRescheduleBtn: String
    val requestRefundBtn: String
    val submitReviewBtn: String
    val acceptBookingBtn: String
    val rejectBookingBtn: String
    val suggestAlternativeTimeBtn: String
    val markStartedBtn: String
    val markCompletedBtn: String

    // Booking Status Labels
    val bkRequested: String
    val bkAwaitingConfirmation: String
    val bkConfirmed: String
    val bkPaymentPending: String
    val bkPaid: String
    val bkInProgress: String
    val bkCompleted: String
    val bkCancelled: String
    val bkRejected: String
    val bkRefundRequested: String
    val bkRefunded: String

    // Separate Massage Payment System
    val massagePaymentTitle: String
    val massagePaymentPurposeBadge: String
    val massagePaymentIsolationNote: String
    val massagePaymentHistoryTitle: String
    val submitMassagePaymentBtn: String
    val receiptProofDisclaimer: String

    // Reviews, Safety & Admin
    val writeReviewTitle: String
    val ratingLabel: String
    val reviewCommentLabel: String
    val reportProviderBtn: String
    val reportCustomerBtn: String
    val blockProviderBtn: String
    val blockCustomerBtn: String
    val helpSafetyTitle: String
    val adminMassageHubTitle: String
}

object EnglishPhase8Strings : Phase8Strings {
    override val massageServicesHeader = "Massage Services"
    override val massageLiveSubtitle = "Lawful, Verified Maharashtra 18+ Wellness Marketplace"
    override val searchServicesPlaceholder = "Search massage services, categories, or areas..."
    override val selectCityLabel = "Select City"
    override val selectDistrictLabel = "Select District"
    override val allCitiesLabel = "All Cities"
    override val allDistrictsLabel = "All Districts"
    override val serviceCategoriesTitle = "Service Categories"
    override val featuredServicesTitle = "Featured Services"
    override val verifiedProvidersTitle = "Verified Providers"
    override val nearbyServicesTitle = "Nearby Services"
    override val popularServicesTitle = "Popular Services"
    override val myBookingsBtn = "My Bookings"
    override val becomeProviderBtn = "Become a Provider"
    override val providerDashboardBtn = "Provider Dashboard"
    override val helpAndSafetyBtn = "Help & Safety"

    override val noCategoriesLabel = "No active wellness categories available."
    override val noServicesFoundLabel = "No verified massage services match your filters yet."
    override val durationMinutesSuffix = "mins"
    override val startingFromPrefix = "₹"
    override val viewServiceDetailsBtn = "View Details"
    override val serviceDetailsTitle = "Service Details"
    override val serviceAreaLabel = "Service Area"
    override val availableSlotsTitle = "Available Booking Slots"
    override val cancellationPolicyTitle = "Cancellation Policy"
    override val safetyInfoTitle = "Safety Information"
    override val customerReviewsTitle = "Customer Reviews"
    override val noReviewsYetLabel = "No customer reviews yet."
    override val bookThisServiceBtn = "Book Service"

    override val providerRegistrationTitle = "Become a Service Provider"
    override val providerFullNameLabel = "Full Legal Name"
    override val providerDisplayNameLabel = "Professional Display Name"
    override val providerCityLabel = "City"
    override val providerDistrictLabel = "District (Maharashtra)"
    override val providerServiceAreaLabel = "Service Area / Locality"
    override val providerExperienceLabel = "Professional Experience (Years)"
    override val providerQualificationsLabel = "Qualifications / Certified Training"
    override val providerDescriptionLabel = "Professional Description (No private phone or home address)"
    override val providerServicesOfferedLabel = "Services Offered"
    override val providerPricingLabel = "Base Session Price (INR)"
    override val providerAvailabilityLabel = "Working Hours Summary"
    override val providerPhotoUploadBtn = "Upload Profile Photo"
    override val providerDocUploadBtn = "Upload Qualification Document"
    override val providerSaveDraftBtn = "Save Draft"
    override val providerSubmitAppBtn = "Submit Application"
    override val providerResubmitBtn = "Update & Resubmit Application"
    override val providerVerificationTitle = "Provider Verification Status"
    override val providerVerifiedBadge = "Verified Provider"
    override val providerUnverifiedWarning = "Applications remain private until verified by an authorized Admin."
    override val providerDashboardTitle = "Provider Dashboard"
    override val providerOverviewTab = "Overview"
    override val providerEditProfileTab = "Edit Profile"
    override val providerManageServicesTab = "Manage Services"
    override val providerManagePricesTab = "Manage Prices"
    override val providerServiceAreasTab = "Service Areas"
    override val providerAvailabilityTab = "Availability"
    override val providerNewRequestsTab = "New Requests"
    override val providerConfirmedTab = "Confirmed"
    override val providerCompletedTab = "Completed"
    override val providerCancelledTab = "Cancelled"
    override val providerEarningsTab = "Earnings"
    override val providerPaymentHistoryTab = "Pay History"
    override val providerReviewsTab = "Reviews"
    override val providerComplaintsTab = "Complaints"
    override val providerStatusTab = "Verification"

    override val bookServiceTitle = "Book Wellness Session"
    override val selectDateLabel = "Select Booking Date"
    override val selectTimeSlotLabel = "Select Time Slot"
    override val serviceLocationTypeLabel = "Permitted Service Location"
    override val locationProviderVenue = "Approved Provider Wellness Center"
    override val locationPermittedPartnerCenter = "Authorized Partner Wellness Clinic"
    override val acceptConsentLabel = "I confirm this booking is strictly for lawful, non-sexual wellness massage and I accept the cancellation policy."
    override val reviewTermsAndPriceNote = "Exact service price and cancellation policy apply. Private contact details are never shared publicly."
    override val confirmBookingRequestBtn = "Confirm Booking Request"
    override val bookingConfirmationTitle = "Booking Confirmation"
    override val proceedToPaymentBtn = "Proceed to Massage Payment"
    override val myBookingsTitle = "My Massage Bookings"
    override val bookingDetailsTitle = "Booking Details"
    override val tabAll = "All"
    override val tabRequested = "Requested"
    override val tabUpcoming = "Upcoming"
    override val tabConfirmed = "Confirmed"
    override val tabCompleted = "Completed"
    override val tabCancelled = "Cancelled"
    override val bookingIdLabel = "Booking ID"
    override val bookingDateTimeLabel = "Date & Time"
    override val servicePriceLabel = "Service Price"
    override val paymentStatusLabel = "Payment Status"
    override val bookingStatusLabel = "Booking Status"
    override val cancelBookingBtn = "Cancel Booking"
    override val requestRescheduleBtn = "Request Reschedule"
    override val requestRefundBtn = "Request Refund"
    override val submitReviewBtn = "Submit Review"
    override val acceptBookingBtn = "Accept"
    override val rejectBookingBtn = "Reject"
    override val suggestAlternativeTimeBtn = "Suggest Time"
    override val markStartedBtn = "Mark Started"
    override val markCompletedBtn = "Mark Completed"

    override val bkRequested = "Requested"
    override val bkAwaitingConfirmation = "Awaiting Confirmation"
    override val bkConfirmed = "Confirmed"
    override val bkPaymentPending = "Payment Pending"
    override val bkPaid = "Paid"
    override val bkInProgress = "In Progress"
    override val bkCompleted = "Completed"
    override val bkCancelled = "Cancelled"
    override val bkRejected = "Rejected"
    override val bkRefundRequested = "Refund Requested"
    override val bkRefunded = "Refunded"

    override val massagePaymentTitle = "Massage Service Payment"
    override val massagePaymentPurposeBadge = "Purpose: MASSAGE_BOOKING"
    override val massagePaymentIsolationNote = "Completely separate from ₹199 Premium Membership. Paying for a Massage booking does not unlock Premium, and Premium does not pay for Massage bookings."
    override val massagePaymentHistoryTitle = "Massage Payment History"
    override val submitMassagePaymentBtn = "Submit Massage Payment Proof"
    override val receiptProofDisclaimer = "A screenshot alone does not mark a booking Paid; authorized Admin verification is required."

    override val writeReviewTitle = "Rate & Review Session"
    override val ratingLabel = "Rating (1–5 Stars)"
    override val reviewCommentLabel = "Your honest review"
    override val reportProviderBtn = "Report Provider"
    override val reportCustomerBtn = "Report Customer"
    override val blockProviderBtn = "Block Provider"
    override val blockCustomerBtn = "Block Customer"
    override val helpSafetyTitle = "Massage Safety, Consent & Support"
    override val adminMassageHubTitle = "Admin Massage Management"
}

object MarathiPhase8Strings : Phase8Strings {
    override val massageServicesHeader = "मसाज सेवा"
    override val massageLiveSubtitle = "कायदेशीर, सत्यापित महाराष्ट्र १८+ वेलनेस सेवा विभाग"
    override val searchServicesPlaceholder = "मसाज सेवा, श्रेणी किंवा परिसर शोधा..."
    override val selectCityLabel = "शहर निवडा"
    override val selectDistrictLabel = "जिल्हा निवडा"
    override val allCitiesLabel = "सर्व शहरे"
    override val allDistrictsLabel = "सर्व जिल्हे"
    override val serviceCategoriesTitle = "सेवा श्रेणी"
    override val featuredServicesTitle = "विशेष सेवा"
    override val verifiedProvidersTitle = "सत्यापित सेवा प्रदाते"
    override val nearbyServicesTitle = "जवळच्या सेवा"
    override val popularServicesTitle = "लोकप्रिय सेवा"
    override val myBookingsBtn = "माझ्या बुकिंग्ज"
    override val becomeProviderBtn = "सेवा प्रदाता व्हा"
    override val providerDashboardBtn = "प्रदाता डॅशबोर्ड"
    override val helpAndSafetyBtn = "मदत व सुरक्षा"

    override val noCategoriesLabel = "सक्रिय वेलनेस श्रेणी उपलब्ध नाहीत."
    override val noServicesFoundLabel = "तुमच्या फिल्टरशी जुळणाऱ्या सत्यापित सेवा उपलब्ध नाहीत."
    override val durationMinutesSuffix = "मिनिटे"
    override val startingFromPrefix = "₹"
    override val viewServiceDetailsBtn = "तपशील पहा"
    override val serviceDetailsTitle = "सेवा तपशील"
    override val serviceAreaLabel = "सेवा परिसर"
    override val availableSlotsTitle = "उपलब्ध बुकिंग वेळा"
    override val cancellationPolicyTitle = "रद्द करण्याचे नियम"
    override val safetyInfoTitle = "सुरक्षा माहिती"
    override val customerReviewsTitle = "ग्राहक अभिप्राय"
    override val noReviewsYetLabel = "अद्याप कोणतेही अभिप्राय नाहीत."
    override val bookThisServiceBtn = "सेवा बुक करा"

    override val providerRegistrationTitle = "सेवा प्रदाता नोंदणी"
    override val providerFullNameLabel = "पूर्ण कायदेशीर नाव"
    override val providerDisplayNameLabel = "व्यावसायिक नाव"
    override val providerCityLabel = "शहर"
    override val providerDistrictLabel = "जिल्हा (महाराष्ट्र)"
    override val providerServiceAreaLabel = "सेवा परिसर"
    override val providerExperienceLabel = "व्यावसायिक अनुभव (वर्षे)"
    override val providerQualificationsLabel = "पात्रता / प्रशिक्षण प्रमाणपत्र"
    override val providerDescriptionLabel = "व्यावसायिक माहिती (वैयक्तिक फोन किंवा घरचा पत्ता नको)"
    override val providerServicesOfferedLabel = "दिलेल्या सेवा"
    override val providerPricingLabel = "मूळ सेवा शुल्क (INR)"
    override val providerAvailabilityLabel = "कामाची वेळ"
    override val providerPhotoUploadBtn = "प्रोफाइल फोटो अपलोड करा"
    override val providerDocUploadBtn = "पात्रता कागदपत्र अपलोड करा"
    override val providerSaveDraftBtn = "मसुदा जतन करा"
    override val providerSubmitAppBtn = "अर्ज सबमिट करा"
    override val providerResubmitBtn = "सुधारून पुन्हा सबमिट करा"
    override val providerVerificationTitle = "प्रदाता पडताळणी स्थिती"
    override val providerVerifiedBadge = "सत्यापित प्रदाता"
    override val providerUnverifiedWarning = "अॅडमिन पडताळणी पूर्ण होईपर्यंत अर्ज सार्वजनिक दिसणार नाही."
    override val providerDashboardTitle = "प्रदाता डॅशबोर्ड"
    override val providerOverviewTab = "सारांश"
    override val providerEditProfileTab = "प्रोफाइल संपादन"
    override val providerManageServicesTab = "सेवा व्यवस्थापन"
    override val providerManagePricesTab = "दर व्यवस्थापन"
    override val providerServiceAreasTab = "सेवा क्षेत्रे"
    override val providerAvailabilityTab = "उपलब्धता"
    override val providerNewRequestsTab = "नवीन विनंत्या"
    override val providerConfirmedTab = "निश्चित बुकिंग्ज"
    override val providerCompletedTab = "पूर्ण बुकिंग्ज"
    override val providerCancelledTab = "रद्द बुकिंग्ज"
    override val providerEarningsTab = "उत्पन्न"
    override val providerPaymentHistoryTab = "पेमेंट इतिहास"
    override val providerReviewsTab = "अभिप्राय"
    override val providerComplaintsTab = "तक्रारी"
    override val providerStatusTab = "पडताळणी"

    override val bookServiceTitle = "वेलनेस सत्र बुक करा"
    override val selectDateLabel = "बुकिंग दिनांक निवडा"
    override val selectTimeSlotLabel = "वेळ निवडा"
    override val serviceLocationTypeLabel = "अनुमत सेवा ठिकाण"
    override val locationProviderVenue = "सत्यापित प्रदाता वेलनेस केंद्र"
    override val locationPermittedPartnerCenter = "अधिकृत वेलनेस क्लिनिक"
    override val acceptConsentLabel = "ही बुकिंग केवळ कायदेशीर, अ-लैंगिक वेलनेस सेवेसाठी आहे व मला रद्द नियम मान्य आहेत."
    override val reviewTermsAndPriceNote = "अचूक सेवा दर व रद्द करण्याचे नियम लागू होतील. वैयक्तिक संपर्क कधीही सार्वजनिक होत नाही."
    override val confirmBookingRequestBtn = "बुकिंग विनंती निश्चित करा"
    override val bookingConfirmationTitle = "बुकिंग पुष्टीकरण"
    override val proceedToPaymentBtn = "मसाज पेमेंटकडे जा"
    override val myBookingsTitle = "माझ्या मसाज बुकिंग्ज"
    override val bookingDetailsTitle = "बुकिंग तपशील"
    override val tabAll = "सर्व"
    override val tabRequested = "विनंती"
    override val tabUpcoming = "आगामी"
    override val tabConfirmed = "निश्चित"
    override val tabCompleted = "पूर्ण"
    override val tabCancelled = "रद्द"
    override val bookingIdLabel = "बुकिंग आयडी"
    override val bookingDateTimeLabel = "दिनांक व वेळ"
    override val servicePriceLabel = "सेवा दर"
    override val paymentStatusLabel = "पेमेंट स्थिती"
    override val bookingStatusLabel = "बुकिंग स्थिती"
    override val cancelBookingBtn = "बुकिंग रद्द करा"
    override val requestRescheduleBtn = "वेळ बदल विनंती"
    override val requestRefundBtn = "परतावा विनंती"
    override val submitReviewBtn = "अभिप्राय द्या"
    override val acceptBookingBtn = "स्वीकारा"
    override val rejectBookingBtn = "नाकारा"
    override val suggestAlternativeTimeBtn = "पर्यायी वेळ सुचवा"
    override val markStartedBtn = "सेवा सुरू करा"
    override val markCompletedBtn = "सेवा पूर्ण झाली"

    override val bkRequested = "विनंती केली"
    override val bkAwaitingConfirmation = "प्रदाता प्रतीक्षेत"
    override val bkConfirmed = "निश्चित"
    override val bkPaymentPending = "पेमेंट प्रलंबित"
    override val bkPaid = "पेड (पडताळलेले)"
    override val bkInProgress = "सुरू आहे"
    override val bkCompleted = "पूर्ण झाले"
    override val bkCancelled = "रद्द"
    override val bkRejected = "नाकारले"
    override val bkRefundRequested = "परतावा विनंती"
    override val bkRefunded = "परतावा पूर्ण"

    override val massagePaymentTitle = "मसाज सेवा पेमेंट"
    override val massagePaymentPurposeBadge = "उद्देश: MASSAGE_BOOKING"
    override val massagePaymentIsolationNote = "₹199 प्रीमियम सदस्यत्वापेक्षा पूर्णपणे वेगळे. मसाज पेमेंटने प्रीमियम अनलॉक होत नाही आणि प्रीमियमने मसाज बुकिंग होत नाही."
    override val massagePaymentHistoryTitle = "मसाज पेमेंट इतिहास"
    override val submitMassagePaymentBtn = "मसाज पेमेंट पुरावा सबमिट करा"
    override val receiptProofDisclaimer = "फक्त स्क्रीनशॉट पेमेंटचा अंतिम पुरावा मानला जात नाही; अॅडमिन पडताळणी आवश्यक आहे."

    override val writeReviewTitle = "सेवा अभिप्राय व रेटिंग"
    override val ratingLabel = "रेटिंग (१–५ तारे)"
    override val reviewCommentLabel = "तुमचा प्रामाणिक अनुभव"
    override val reportProviderBtn = "प्रदात्याची तक्रार करा"
    override val reportCustomerBtn = "ग्राहकाची तक्रार करा"
    override val blockProviderBtn = "प्रदाता ब्लॉक करा"
    override val blockCustomerBtn = "ग्राहक ब्लॉक करा"
    override val helpSafetyTitle = "मसाज सुरक्षा, संमती व मदत"
    override val adminMassageHubTitle = "अॅडमिन मसाज व्यवस्थापन"
}

object HindiPhase8Strings : Phase8Strings {
    override val massageServicesHeader = "मसाज सेवाएँ"
    override val massageLiveSubtitle = "वैध, सत्यापित महाराष्ट्र 18+ वेलनेस सेवा बाज़ार"
    override val searchServicesPlaceholder = "मसाज सेवा, श्रेणी या क्षेत्र खोजें..."
    override val selectCityLabel = "शहर चुनें"
    override val selectDistrictLabel = "जिला चुनें"
    override val allCitiesLabel = "सभी शहर"
    override val allDistrictsLabel = "सभी जिले"
    override val serviceCategoriesTitle = "सेवा श्रेणियाँ"
    override val featuredServicesTitle = "विशेष सेवाएँ"
    override val verifiedProvidersTitle = "सत्यापित प्रदाता"
    override val nearbyServicesTitle = "आस-पास की सेवाएँ"
    override val popularServicesTitle = "लोकप्रिय सेवाएँ"
    override val myBookingsBtn = "मेरी बुकिंग"
    override val becomeProviderBtn = "प्रदाता बनें"
    override val providerDashboardBtn = "प्रदाता डैशबोर्ड"
    override val helpAndSafetyBtn = "सहायता और सुरक्षा"

    override val noCategoriesLabel = "कोई सक्रिय वेलनेस श्रेणी उपलब्ध नहीं है।"
    override val noServicesFoundLabel = "आपके फ़िल्टर से मेल खाने वाली कोई सत्यापित सेवा नहीं मिली।"
    override val durationMinutesSuffix = "मिनट"
    override val startingFromPrefix = "₹"
    override val viewServiceDetailsBtn = "विवरण देखें"
    override val serviceDetailsTitle = "सेवा विवरण"
    override val serviceAreaLabel = "सेवा क्षेत्र"
    override val availableSlotsTitle = "उपलब्ध बुकिंग स्लॉट"
    override val cancellationPolicyTitle = "रद्दीकरण नीति"
    override val safetyInfoTitle = "सुरक्षा जानकारी"
    override val customerReviewsTitle = "ग्राहक समीक्षाएँ"
    override val noReviewsYetLabel = "अभी तक कोई समीक्षा नहीं है।"
    override val bookThisServiceBtn = "सेवा बुक करें"

    override val providerRegistrationTitle = "सेवा प्रदाता पंजीकरण"
    override val providerFullNameLabel = "पूरा कानूनी नाम"
    override val providerDisplayNameLabel = "व्यावसायिक नाम"
    override val providerCityLabel = "शहर"
    override val providerDistrictLabel = "जिला (महाराष्ट्र)"
    override val providerServiceAreaLabel = "सेवा क्षेत्र / इलाका"
    override val providerExperienceLabel = "व्यावसायिक अनुभव (वर्ष)"
    override val providerQualificationsLabel = "योग्यता / प्रमाणित प्रशिक्षण"
    override val providerDescriptionLabel = "व्यावसायिक विवरण (निजी फ़ोन या घर का पता न डालें)"
    override val providerServicesOfferedLabel = "प्रदान की जाने वाली सेवाएँ"
    override val providerPricingLabel = "आधार सत्र मूल्य (INR)"
    override val providerAvailabilityLabel = "कार्य समय सारांश"
    override val providerPhotoUploadBtn = "प्रोफ़ाइल फ़ोटो अपलोड करें"
    override val providerDocUploadBtn = "योग्यता दस्तावेज़ अपलोड करें"
    override val providerSaveDraftBtn = "ड्राफ्ट सहेजें"
    override val providerSubmitAppBtn = "आवेदन सबमिट करें"
    override val providerResubmitBtn = "अपडेट करें और पुनः सबमिट करें"
    override val providerVerificationTitle = "प्रदाता सत्यापन स्थिति"
    override val providerVerifiedBadge = "सत्यापित प्रदाता"
    override val providerUnverifiedWarning = "अधिकृत एडमिन द्वारा सत्यापित होने तक आवेदन सार्वजनिक रूप से नहीं दिखेंगे।"
    override val providerDashboardTitle = "प्रदाता डैशबोर्ड"
    override val providerOverviewTab = "सारांश"
    override val providerEditProfileTab = "प्रोफ़ाइल संपादित करें"
    override val providerManageServicesTab = "सेवा प्रबंधन"
    override val providerManagePricesTab = "मूल्य प्रबंधन"
    override val providerServiceAreasTab = "सेवा क्षेत्र"
    override val providerAvailabilityTab = "उपलब्धता"
    override val providerNewRequestsTab = "नए अनुरोध"
    override val providerConfirmedTab = "पुष्ट बुकिंग"
    override val providerCompletedTab = "पूर्ण बुकिंग"
    override val providerCancelledTab = "रद्द बुकिंग"
    override val providerEarningsTab = "कमाई"
    override val providerPaymentHistoryTab = "भुगतान इतिहास"
    override val providerReviewsTab = "समीक्षाएँ"
    override val providerComplaintsTab = "शिकायतें"
    override val providerStatusTab = "सत्यापन"

    override val bookServiceTitle = "वेलनेस सत्र बुक करें"
    override val selectDateLabel = "बुकिंग तिथि चुनें"
    override val selectTimeSlotLabel = "समय स्लॉट चुनें"
    override val serviceLocationTypeLabel = "अनुमत सेवा स्थान"
    override val locationProviderVenue = "स्वीकृत प्रदाता वेलनेस केंद्र"
    override val locationPermittedPartnerCenter = "अधिकृत पार्टनर वेलनेस क्लिनिक"
    override val acceptConsentLabel = "मैं पुष्टि करता/करती हूँ कि यह बुकिंग केवल वैध, गैर-यौन वेलनेस मसाज के लिए है और रद्दीकरण नीति स्वीकार करता/करती हूँ।"
    override val reviewTermsAndPriceNote = "सटीक सेवा मूल्य और रद्दीकरण नियम लागू होते हैं। निजी संपर्क विवरण कभी सार्वजनिक नहीं किए जाते।"
    override val confirmBookingRequestBtn = "बुकिंग अनुरोध पुष्टि करें"
    override val bookingConfirmationTitle = "बुकिंग पुष्टि"
    override val proceedToPaymentBtn = "मसाज भुगतान पर जाएँ"
    override val myBookingsTitle = "मेरी मसाज बुकिंग"
    override val bookingDetailsTitle = "बुकिंग विवरण"
    override val tabAll = "सभी"
    override val tabRequested = "अनुरोधित"
    override val tabUpcoming = "आगामी"
    override val tabConfirmed = "पुष्ट"
    override val tabCompleted = "पूर्ण"
    override val tabCancelled = "रद्द"
    override val bookingIdLabel = "बुकिंग आईडी"
    override val bookingDateTimeLabel = "तिथि और समय"
    override val servicePriceLabel = "सेवा मूल्य"
    override val paymentStatusLabel = "भुगतान स्थिति"
    override val bookingStatusLabel = "बुकिंग स्थिति"
    override val cancelBookingBtn = "बुकिंग रद्द करें"
    override val requestRescheduleBtn = "समय बदलने का अनुरोध"
    override val requestRefundBtn = "रिफ़ंड अनुरोध"
    override val submitReviewBtn = "समीक्षा लिखें"
    override val acceptBookingBtn = "स्वीकार करें"
    override val rejectBookingBtn = "अस्वीकार करें"
    override val suggestAlternativeTimeBtn = "वैकल्पिक समय सुझाएँ"
    override val markStartedBtn = "सेवा शुरू करें"
    override val markCompletedBtn = "सेवा पूर्ण करें"

    override val bkRequested = "अनुरोधित"
    override val bkAwaitingConfirmation = "प्रदाता पुष्टि लंबित"
    override val bkConfirmed = "पुष्ट"
    override val bkPaymentPending = "भुगतान लंबित"
    override val bkPaid = "भुगतान पूर्ण"
    override val bkInProgress = "प्रगति पर"
    override val bkCompleted = "पूर्ण"
    override val bkCancelled = "रद्द"
    override val bkRejected = "अस्वीकृत"
    override val bkRefundRequested = "रिफ़ंड अनुरोधित"
    override val bkRefunded = "रिफ़ंड पूर्ण"

    override val massagePaymentTitle = "मसाज सेवा भुगतान"
    override val massagePaymentPurposeBadge = "उद्देश्य: MASSAGE_BOOKING"
    override val massagePaymentIsolationNote = "₹199 प्रीमियम सदस्यता से पूर्णतः अलग। मसाज भुगतान से प्रीमियम अनलॉक नहीं होता और न ही प्रीमियम से मसाज बुकिंग होती है।"
    override val massagePaymentHistoryTitle = "मसाज भुगतान इतिहास"
    override val submitMassagePaymentBtn = "मसाज भुगतान प्रमाण सबमिट करें"
    override val receiptProofDisclaimer = "केवल स्क्रीनशॉट सफल भुगतान का प्रमाण नहीं है; अधिकृत एडमिन सत्यापन आवश्यक है।"

    override val writeReviewTitle = "सत्र रेटिंग और समीक्षा"
    override val ratingLabel = "रेटिंग (1–5 सितारे)"
    override val reviewCommentLabel = "आपकी ईमानदार समीक्षा"
    override val reportProviderBtn = "प्रदाता की रिपोर्ट करें"
    override val reportCustomerBtn = "ग्राहक की रिपोर्ट करें"
    override val blockProviderBtn = "प्रदाता को ब्लॉक करें"
    override val blockCustomerBtn = "ग्राहक को ब्लॉक करें"
    override val helpSafetyTitle = "मसाज सुरक्षा, सहमति और सहायता"
    override val adminMassageHubTitle = "एडमिन मसाज प्रबंधन"
}
