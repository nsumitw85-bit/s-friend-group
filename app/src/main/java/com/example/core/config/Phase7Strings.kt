package com.example.core.config

import androidx.compose.runtime.Immutable

/**
 * Modular localization contract for Phase 7 Payment Verification, Payment History,
 * Admin Payment Management, and Isolated Massage Services Scaffolding across
 * English (default), Marathi, and Hindi.
 */
@Immutable
interface Phase7Strings {
    // 7-Step Payment Instructions
    val paymentStepsTitle: String
    val paymentStep1: String
    val paymentStep2: String
    val paymentStep3: String
    val paymentStep4: String
    val paymentStep5: String
    val paymentStep6: String
    val paymentStep7: String

    // Status Badges
    val statusNotSubmitted: String
    val statusSubmitted: String
    val statusPendingVerification: String
    val statusUnderReview: String
    val statusApproved: String
    val statusRejected: String
    val statusCancelled: String

    // Validation & Submission Feedback
    val screenshotRequiredError: String
    val invalidUtrError: String
    val duplicateUtrError: String
    val repeatPendingRequestError: String
    val amountMismatchError: String
    val purposeMismatchError: String
    val cancelRequestBtn: String
    val cancelRequestConfirmTitle: String
    val cancelRequestConfirmBody: String

    // Dedicated Payment History Screen
    val paymentHistoryScreenTitle: String
    val viewPaymentHistoryBtn: String
    val requestIdLabel: String
    val paymentMethodLabel: String
    val paymentPurposeLabel: String
    val verifiedOnLabel: String
    val rejectionReasonLabel: String
    val tapReceiptToViewLabel: String
    val paymentHistoryEmptySubtitle: String

    // Admin Payment Management (9 Sections + Detail Modal + Reports)
    val adminPaymentHubTitle: String
    val adminSearchPaymentsHint: String
    val adminTabAll: String
    val adminTabPending: String
    val adminTabUnderReview: String
    val adminTabApproved: String
    val adminTabRejected: String
    val adminTabSubscriptions: String
    val adminTabExpired: String
    val adminTabReports: String
    val adminTabSettings: String
    val adminMobileLabel: String
    val adminSfgIdLabel: String
    val adminViewDetailsBtn: String
    val adminPaymentDetailTitle: String
    val adminPreviousAttemptsTitle: String
    val adminNoPreviousAttempts: String
    val adminApproveConfirmTitle: String
    val adminApproveConfirmBody: String
    val adminApprovePaymentBtn: String
    val adminRejectPaymentBtn: String
    val adminRejectionReasonRequiredHint: String
    val adminReportsTitle: String
    val adminVerifiedRevenueLabel: String
    val adminTotalApprovedLabel: String
    val adminTotalPendingLabel: String
    val adminTotalUnderReviewLabel: String
    val adminTotalRejectedLabel: String
    val adminActiveSubsLabel: String
    val adminExpiredMembershipsLabel: String
    val adminPaymentAuditTitle: String

    // Separate Massage Services Module (Phase 7 Scaffolding Only)
    val massageModuleTitle: String
    val massageModuleSubtitle: String
    val massageIsolationNotice: String
    val massageScaffoldStatusBadge: String
    val massageScaffoldDisabledCta: String
    val massageNavHome: String
    val massageNavCategories: String
    val massageNavProviders: String
    val massageNavOnboarding: String
    val massageNavBooking: String
    val massageNavSafety: String
    val massageCategoriesHeader: String
    val massageProvidersHeader: String
    val massageVerifiedProviderBadge: String
    val massagePendingProviderBadge: String
    val massageFilterAllGenders: String
    val massageFilterMaleCustomerFemaleProvider: String
    val massageFilterFemaleCustomerFemaleProvider: String
    val massageFilterMaleCustomerMaleProvider: String
    val massageFilterFemaleCustomerMaleProvider: String
    val massageOnboardingTitle: String
    val massageOnboardingNote: String
    val massageSubmitApplicationBtn: String
    val massageBookingScaffoldTitle: String
    val massageBookingPurposeNote: String
    val massageSafetyPolicyTitle: String
    val massageSafetyPolicyRules: String
    val massagePrivacyContactNotice: String
    val massageReportProviderBtn: String
}

object EnglishPhase7Strings : Phase7Strings {
    override val paymentStepsTitle = "7-Step PhonePe Payment Guide"
    override val paymentStep1 = "1. Open the Premium Membership / Upgrade section."
    override val paymentStep2 = "2. Scan the Admin's official PhonePe QR code or copy the UPI ID."
    override val paymentStep3 = "3. Complete ₹199 payment in your PhonePe / UPI app."
    override val paymentStep4 = "4. Copy your PhonePe UTR / Transaction Reference ID."
    override val paymentStep5 = "5. Upload your clear payment screenshot below."
    override val paymentStep6 = "6. Submit your payment verification request."
    override val paymentStep7 = "7. Wait for Admin verification & 30-day Premium activation."

    override val statusNotSubmitted = "Not Submitted"
    override val statusSubmitted = "Submitted"
    override val statusPendingVerification = "Pending Verification"
    override val statusUnderReview = "Under Review"
    override val statusApproved = "Approved"
    override val statusRejected = "Rejected"
    override val statusCancelled = "Cancelled"

    override val screenshotRequiredError = "Please upload your PhonePe payment screenshot before submitting."
    override val invalidUtrError = "Enter a valid PhonePe UTR / Transaction ID (6–32 letters or digits)."
    override val duplicateUtrError = "This UTR / Transaction Reference has already been submitted."
    override val repeatPendingRequestError = "You already have an active payment request under review. Check Payment History or cancel it first."
    override val amountMismatchError = "Payment amount does not match the active ₹199 plan."
    override val purposeMismatchError = "Invalid payment purpose for Premium subscription."
    override val cancelRequestBtn = "Cancel Request"
    override val cancelRequestConfirmTitle = "Cancel Payment Request?"
    override val cancelRequestConfirmBody = "This unreviewed payment request will be marked Cancelled. You can submit a new request anytime."

    override val paymentHistoryScreenTitle = "Payment History"
    override val viewPaymentHistoryBtn = "View Payment History"
    override val requestIdLabel = "Request ID"
    override val paymentMethodLabel = "Method"
    override val paymentPurposeLabel = "Purpose"
    override val verifiedOnLabel = "Verified On"
    override val rejectionReasonLabel = "Rejection Reason"
    override val tapReceiptToViewLabel = "Tap receipt to inspect"
    override val paymentHistoryEmptySubtitle = "Your submitted PhonePe UTR requests, receipts, and Admin verification updates appear here."

    override val adminPaymentHubTitle = "Admin Payment Management"
    override val adminSearchPaymentsHint = "Search by name, SFG ID, UTR, or Request ID"
    override val adminTabAll = "All Requests"
    override val adminTabPending = "Pending"
    override val adminTabUnderReview = "Under Review"
    override val adminTabApproved = "Approved"
    override val adminTabRejected = "Rejected"
    override val adminTabSubscriptions = "Subscriptions"
    override val adminTabExpired = "Expired"
    override val adminTabReports = "Reports"
    override val adminTabSettings = "Pay Settings"
    override val adminMobileLabel = "Mobile (Admin Only)"
    override val adminSfgIdLabel = "SFG ID"
    override val adminViewDetailsBtn = "View Details"
    override val adminPaymentDetailTitle = "Payment Verification Details"
    override val adminPreviousAttemptsTitle = "Previous Payment Attempts"
    override val adminNoPreviousAttempts = "No prior payment attempts from this user."
    override val adminApproveConfirmTitle = "Approve & Activate Premium?"
    override val adminApproveConfirmBody = "Confirm UTR %s for %s (₹%d / %d Days)? This will immediately activate Premium and log an immutable audit entry."
    override val adminApprovePaymentBtn = "Approve Payment"
    override val adminRejectPaymentBtn = "Reject Payment"
    override val adminRejectionReasonRequiredHint = "Mandatory rejection reason (visible to user)"
    override val adminReportsTitle = "Verified Payment & Revenue Analytics"
    override val adminVerifiedRevenueLabel = "Verified Revenue"
    override val adminTotalApprovedLabel = "Approved"
    override val adminTotalPendingLabel = "Pending"
    override val adminTotalUnderReviewLabel = "Under Review"
    override val adminTotalRejectedLabel = "Rejected"
    override val adminActiveSubsLabel = "Active Premium"
    override val adminExpiredMembershipsLabel = "Expired"
    override val adminPaymentAuditTitle = "Payment Audit Logs"

    override val massageModuleTitle = "Massage & Wellness Services"
    override val massageModuleSubtitle = "Independent Maharashtra 18+ Professional Wellness Directory"
    override val massageIsolationNotice = "Strictly separated from S Friend Group Friendship, Dating, and ₹199 Premium memberships."
    override val massageScaffoldStatusBadge = "Phase 7 Scaffold • Booking Coming Soon"
    override val massageScaffoldDisabledCta = "Live Booking & Payment Opening in Next Phase"
    override val massageNavHome = "Overview"
    override val massageNavCategories = "Services"
    override val massageNavProviders = "Providers"
    override val massageNavOnboarding = "Join as Therapist"
    override val massageNavBooking = "Booking Info"
    override val massageNavSafety = "Safety Rules"
    override val massageCategoriesHeader = "7 Official Wellness Massage Categories"
    override val massageProvidersHeader = "Verified Therapist Directory (Scaffold)"
    override val massageVerifiedProviderBadge = "Admin Verified Therapist"
    override val massagePendingProviderBadge = "Pending Verification"
    override val massageFilterAllGenders = "All Combinations"
    override val massageFilterMaleCustomerFemaleProvider = "Male Client -> Female Therapist"
    override val massageFilterFemaleCustomerFemaleProvider = "Female Client -> Female Therapist"
    override val massageFilterMaleCustomerMaleProvider = "Male Client -> Male Therapist"
    override val massageFilterFemaleCustomerMaleProvider = "Female Client -> Male Therapist"
    override val massageOnboardingTitle = "Therapist Onboarding Application"
    override val massageOnboardingNote = "New provider applications start as Pending Review. Only Admin verification grants the Verified Therapist badge."
    override val massageSubmitApplicationBtn = "Submit Application Scaffold"
    override val massageBookingScaffoldTitle = "Service Booking & Payment Architecture"
    override val massageBookingPurposeNote = "Purpose Code: MASSAGE_BOOKING — Completely separate from PREMIUM_SUBSCRIPTION (₹199). Live booking execution unlocks in the next phase."
    override val massageSafetyPolicyTitle = "Wellness Safety & Conduct Policy"
    override val massageSafetyPolicyRules = "• Strictly lawful therapeutic wellness services only (no adult/sexual content).\n• Zero tolerance for harassment, coercion, or solicitation.\n• Adults 18+ in Maharashtra only.\n• Personal phone numbers and home addresses are never shown publicly."
    override val massagePrivacyContactNotice = "Privacy Guard: Personal mobile numbers & home addresses are never publicly listed."
    override val massageReportProviderBtn = "Report Concern"
}

object MarathiPhase7Strings : Phase7Strings {
    override val paymentStepsTitle = "७-टप्पी PhonePe पेमेंट मार्गदर्शन"
    override val paymentStep1 = "१. प्रीमियम सदस्यत्व / अपग्रेड विभाग उघडा."
    override val paymentStep2 = "२. अॅडमिनचा अधिकृत PhonePe QR कोड स्कॅन करा किंवा UPI आयडी कॉपी करा."
    override val paymentStep3 = "३. तुमच्या PhonePe / UPI अॅपमधून ₹199 पेमेंट पूर्ण करा."
    override val paymentStep4 = "४. तुमचा PhonePe UTR / व्यवहार संदर्भ क्रमांक कॉपी करा."
    override val paymentStep5 = "५. पेमेंटचा स्पष्ट स्क्रीनशॉट खाली अपलोड करा."
    override val paymentStep6 = "६. पेमेंट पडताळणी विनंती सबमिट करा."
    override val paymentStep7 = "७. अॅडमिन पडताळणी व ३० दिवसांच्या प्रीमियम सक्रियतेची प्रतीक्षा करा."

    override val statusNotSubmitted = "सबमिट नाही"
    override val statusSubmitted = "सबमिट केले"
    override val statusPendingVerification = "पडताळणी प्रलंबित"
    override val statusUnderReview = "तपासणी सुरू"
    override val statusApproved = "मंजूर"
    override val statusRejected = "नाकारले"
    override val statusCancelled = "रद्द केले"

    override val screenshotRequiredError = "कृपया सबमिट करण्यापूर्वी PhonePe पेमेंट स्क्रीनशॉट अपलोड करा."
    override val invalidUtrError = "वैध PhonePe UTR / व्यवहार क्रमांक टाका (६–३२ अक्षरे किंवा अंक)."
    override val duplicateUtrError = "हा UTR / व्यवहार क्रमांक आधीच वापरला गेला आहे."
    override val repeatPendingRequestError = "तुमची एक पेमेंट विनंती आधीच प्रलंबित आहे. पेमेंट इतिहास पहा किंवा ती रद्द करा."
    override val amountMismatchError = "पेमेंट रक्कम सक्रिय ₹199 प्लॅनशी जुळत नाही."
    override val purposeMismatchError = "प्रीमियम सदस्यत्वासाठी अवैध पेमेंट उद्देश."
    override val cancelRequestBtn = "विनंती रद्द करा"
    override val cancelRequestConfirmTitle = "पेमेंट विनंती रद्द करायची?"
    override val cancelRequestConfirmBody = "ही प्रलंबित पेमेंट विनंती रद्द केली जाईल. तुम्ही नंतर नवीन विनंती सबमिट करू शकता."

    override val paymentHistoryScreenTitle = "पेमेंट इतिहास"
    override val viewPaymentHistoryBtn = "पेमेंट इतिहास पहा"
    override val requestIdLabel = "विनंती आयडी"
    override val paymentMethodLabel = "पद्धत"
    override val paymentPurposeLabel = "उद्देश"
    override val verifiedOnLabel = "पडताळणी दिनांक"
    override val rejectionReasonLabel = "नाकारण्याचे कारण"
    override val tapReceiptToViewLabel = "पावती पाहण्यासाठी टॅप करा"
    override val paymentHistoryEmptySubtitle = "तुम्ही सबमिट केलेल्या PhonePe UTR विनंत्या, पावत्या व अॅडमिन निर्णय येथे दिसतील."

    override val adminPaymentHubTitle = "अॅडमिन पेमेंट व्यवस्थापन"
    override val adminSearchPaymentsHint = "नाव, SFG ID, UTR किंवा विनंती आयडीने शोधा"
    override val adminTabAll = "सर्व विनंत्या"
    override val adminTabPending = "प्रलंबित"
    override val adminTabUnderReview = "तपासणीत"
    override val adminTabApproved = "मंजूर"
    override val adminTabRejected = "नाकारलेले"
    override val adminTabSubscriptions = "सदस्यत्वे"
    override val adminTabExpired = "कालबाह्य"
    override val adminTabReports = "अहवाल"
    override val adminTabSettings = "पेमेंट सेटिंग्ज"
    override val adminMobileLabel = "मोबाईल (फक्त अॅडमिन)"
    override val adminSfgIdLabel = "SFG आयडी"
    override val adminViewDetailsBtn = "तपशील पहा"
    override val adminPaymentDetailTitle = "पेमेंट पडताळणी तपशील"
    override val adminPreviousAttemptsTitle = "मागील पेमेंट प्रयत्न"
    override val adminNoPreviousAttempts = "या सदस्याचे मागील पेमेंट प्रयत्न नाहीत."
    override val adminApproveConfirmTitle = "पेमेंट मंजूर व प्रीमियम सक्रिय करा?"
    override val adminApproveConfirmBody = "UTR %s (%s • ₹%d / %d दिवस) निश्चित करा? यानंतर प्रीमियम त्वरित सक्रिय होईल व ऑडिट नोंद होईल."
    override val adminApprovePaymentBtn = "पेमेंट मंजूर करा"
    override val adminRejectPaymentBtn = "पेमेंट नाकारा"
    override val adminRejectionReasonRequiredHint = "नाकारण्याचे कारण आवश्यक (सदस्याला दिसेल)"
    override val adminReportsTitle = "पडताळलेले पेमेंट व महसूल विश्लेषण"
    override val adminVerifiedRevenueLabel = "पडताळलेला महसूल"
    override val adminTotalApprovedLabel = "मंजूर"
    override val adminTotalPendingLabel = "प्रलंबित"
    override val adminTotalUnderReviewLabel = "तपासणीत"
    override val adminTotalRejectedLabel = "नाकारलेले"
    override val adminActiveSubsLabel = "सक्रिय प्रीमियम"
    override val adminExpiredMembershipsLabel = "कालबाह्य"
    override val adminPaymentAuditTitle = "पेमेंट ऑडिट लॉग्स"

    override val massageModuleTitle = "मसाज व वेलनेस सेवा"
    override val massageModuleSubtitle = "स्वतंत्र महाराष्ट्र १८+ व्यावसायिक वेलनेस विभाग"
    override val massageIsolationNotice = "S Friend Group मैत्री, डेटिंग आणि ₹199 प्रीमियम सदस्यत्वापासून पूर्णपणे वेगळा विभाग."
    override val massageScaffoldStatusBadge = "फेज ७ साचा • बुकिंग लवकरच सुरू"
    override val massageScaffoldDisabledCta = "थेट बुकिंग व पेमेंट पुढील फेजमध्ये सुरू होईल"
    override val massageNavHome = "सारांश"
    override val massageNavCategories = "सेवा"
    override val massageNavProviders = "प्रदाते"
    override val massageNavOnboarding = "थेरपिस्ट नोंदणी"
    override val massageNavBooking = "बुकिंग माहिती"
    override val massageNavSafety = "सुरक्षा नियम"
    override val massageCategoriesHeader = "७ अधिकृत वेलनेस मसाज श्रेणी"
    override val massageProvidersHeader = "सत्यापित थेरपिस्ट यादी (साचा)"
    override val massageVerifiedProviderBadge = "अॅडमिन सत्यापित थेरपिस्ट"
    override val massagePendingProviderBadge = "पडताळणी प्रलंबित"
    override val massageFilterAllGenders = "सर्व संयोजने"
    override val massageFilterMaleCustomerFemaleProvider = "पुरुष ग्राहक -> महिला थेरपिस्ट"
    override val massageFilterFemaleCustomerFemaleProvider = "महिला ग्राहक -> महिला थेरपिस्ट"
    override val massageFilterMaleCustomerMaleProvider = "पुरुष ग्राहक -> पुरुष थेरपिस्ट"
    override val massageFilterFemaleCustomerMaleProvider = "महिला ग्राहक -> पुरुष थेरपिस्ट"
    override val massageOnboardingTitle = "थेरपिस्ट नोंदणी अर्ज"
    override val massageOnboardingNote = "नवीन प्रदाता अर्ज प्रलंबित स्थितीत सुरू होतात. फक्त अॅडमिन पडताळणीनंतरच सत्यापित बॅज दिला जातो."
    override val massageSubmitApplicationBtn = "अर्ज साचा सबमिट करा"
    override val massageBookingScaffoldTitle = "सेवा बुकिंग व पेमेंट रचना"
    override val massageBookingPurposeNote = "उद्देश कोड: MASSAGE_BOOKING — ₹199 प्रीमियमपासून पूर्णपणे वेगळा. थेट बुकिंग पुढील फेजमध्ये सुरू होईल."
    override val massageSafetyPolicyTitle = "वेलनेस सुरक्षा व आचारसंहिता"
    override val massageSafetyPolicyRules = "• फक्त कायदेशीर आरोग्यदायी वेलनेस सेवा (कोणतीही अश्लील सेवा नाही).\n• छळ, जबरदस्ती किंवा गैरवर्तनास शून्य सहनशीलता.\n• फक्त महाराष्ट्रातील १८+ प्रौढांसाठी.\n• वैयक्तिक मोबाईल नंबर व घराचा पत्ता कधीही सार्वजनिक केला जात नाही."
    override val massagePrivacyContactNotice = "गोपनीयता सुरक्षा: वैयक्तिक मोबाईल नंबर व घरचा पत्ता कधीही सार्वजनिक दाखवला जात नाही."
    override val massageReportProviderBtn = "तक्रार नोंदवा"
}

object HindiPhase7Strings : Phase7Strings {
    override val paymentStepsTitle = "7-चरणीय PhonePe भुगतान गाइड"
    override val paymentStep1 = "1. प्रीमियम सदस्यता / अपग्रेड अनुभाग खोलें।"
    override val paymentStep2 = "2. एडमिन का आधिकारिक PhonePe QR कोड स्कैन करें या UPI आईडी कॉपी करें।"
    override val paymentStep3 = "3. अपने PhonePe / UPI ऐप से ₹199 का भुगतान पूरा करें।"
    override val paymentStep4 = "4. अपना PhonePe UTR / लेन-देन संदर्भ नंबर कॉपी करें।"
    override val paymentStep5 = "5. नीचे भुगतान का स्पष्ट स्क्रीनशॉट अपलोड करें।"
    override val paymentStep6 = "6. अपना भुगतान सत्यापन अनुरोध सबमिट करें।"
    override val paymentStep7 = "7. एडमिन सत्यापन और 30-दिन प्रीमियम सक्रियण की प्रतीक्षा करें।"

    override val statusNotSubmitted = "सबमिट नहीं"
    override val statusSubmitted = "सबमिट किया गया"
    override val statusPendingVerification = "सत्यापन लंबित"
    override val statusUnderReview = "समीक्षाधीन"
    override val statusApproved = "स्वीकृत"
    override val statusRejected = "अस्वीकृत"
    override val statusCancelled = "रद्द"

    override val screenshotRequiredError = "कृपया सबमिट करने से पहले PhonePe भुगतान स्क्रीनशॉट अपलोड करें।"
    override val invalidUtrError = "मान्य PhonePe UTR / लेन-देन नंबर दर्ज करें (6–32 अक्षर या अंक)।"
    override val duplicateUtrError = "यह UTR / लेन-देन संदर्भ पहले ही सबमिट किया जा चुका है।"
    override val repeatPendingRequestError = "आपका एक भुगतान अनुरोध पहले से समीक्षाधीन है। भुगतान इतिहास देखें या पहले उसे रद्द करें।"
    override val amountMismatchError = "भुगतान राशि सक्रिय ₹199 प्लान से मेल नहीं खाती।"
    override val purposeMismatchError = "प्रीमियम सदस्यता के लिए अमान्य भुगतान उद्देश्य।"
    override val cancelRequestBtn = "अनुरोध रद्द करें"
    override val cancelRequestConfirmTitle = "भुगतान अनुरोध रद्द करें?"
    override val cancelRequestConfirmBody = "यह लंबित भुगतान अनुरोध रद्द कर दिया जाएगा। आप कभी भी नया अनुरोध सबमिट कर सकते हैं।"

    override val paymentHistoryScreenTitle = "भुगतान इतिहास"
    override val viewPaymentHistoryBtn = "भुगतान इतिहास देखें"
    override val requestIdLabel = "अनुरोध आईडी"
    override val paymentMethodLabel = "विधि"
    override val paymentPurposeLabel = "उद्देश्य"
    override val verifiedOnLabel = "सत्यापन तिथि"
    override val rejectionReasonLabel = "अस्वीकृति कारण"
    override val tapReceiptToViewLabel = "रसीद देखने के लिए टैप करें"
    override val paymentHistoryEmptySubtitle = "आपके सबमिट किए गए PhonePe UTR अनुरोध, रसीदें और एडमिन निर्णय यहाँ दिखेंगे।"

    override val adminPaymentHubTitle = "एडमिन भुगतान प्रबंधन"
    override val adminSearchPaymentsHint = "नाम, SFG ID, UTR या अनुरोध आईडी से खोजें"
    override val adminTabAll = "सभी अनुरोध"
    override val adminTabPending = "लंबित"
    override val adminTabUnderReview = "समीक्षाधीन"
    override val adminTabApproved = "स्वीकृत"
    override val adminTabRejected = "अस्वीकृत"
    override val adminTabSubscriptions = "सदस्यताएँ"
    override val adminTabExpired = "समाप्त"
    override val adminTabReports = "रिपोर्ट्स"
    override val adminTabSettings = "भुगतान सेटिंग्स"
    override val adminMobileLabel = "मोबाइल (केवल एडमिन)"
    override val adminSfgIdLabel = "SFG आईडी"
    override val adminViewDetailsBtn = "विवरण देखें"
    override val adminPaymentDetailTitle = "भुगतान सत्यापन विवरण"
    override val adminPreviousAttemptsTitle = "पिछले भुगतान प्रयास"
    override val adminNoPreviousAttempts = "इस उपयोगकर्ता का कोई पिछला भुगतान प्रयास नहीं है।"
    override val adminApproveConfirmTitle = "भुगतान स्वीकृत और प्रीमियम सक्रिय करें?"
    override val adminApproveConfirmBody = "UTR %s (%s • ₹%d / %d दिन) की पुष्टि करें? इससे तुरंत प्रीमियम सक्रिय होगा और ऑडिट लॉग बनेगा।"
    override val adminApprovePaymentBtn = "भुगतान स्वीकृत करें"
    override val adminRejectPaymentBtn = "भुगतान अस्वीकार करें"
    override val adminRejectionReasonRequiredHint = "अस्वीकृति का अनिवार्य कारण (उपयोगकर्ता को दिखेगा)"
    override val adminReportsTitle = "सत्यापित भुगतान और राजस्व रिपोर्ट"
    override val adminVerifiedRevenueLabel = "सत्यापित राजस्व"
    override val adminTotalApprovedLabel = "स्वीकृत"
    override val adminTotalPendingLabel = "लंबित"
    override val adminTotalUnderReviewLabel = "समीक्षाधीन"
    override val adminTotalRejectedLabel = "अस्वीकृत"
    override val adminActiveSubsLabel = "सक्रिय प्रीमियम"
    override val adminExpiredMembershipsLabel = "समाप्त"
    override val adminPaymentAuditTitle = "भुगतान ऑडिट लॉग्स"

    override val massageModuleTitle = "मसाज और वेलनेस सेवाएँ"
    override val massageModuleSubtitle = "स्वतंत्र महाराष्ट्र 18+ व्यावसायिक वेलनेस निर्देशिका"
    override val massageIsolationNotice = "S Friend Group मित्रता, डेटिंग और ₹199 प्रीमियम सदस्यता से पूरी तरह पृथक।"
    override val massageScaffoldStatusBadge = "फेज़ 7 ढांचा • बुकिंग जल्द आ रही है"
    override val massageScaffoldDisabledCta = "लाइव बुकिंग और भुगतान अगले फेज़ में शुरू होंगे"
    override val massageNavHome = "सारांश"
    override val massageNavCategories = "सेवाएँ"
    override val massageNavProviders = "प्रदाता"
    override val massageNavOnboarding = "थेरेपिस्ट पंजीकरण"
    override val massageNavBooking = "बुकिंग जानकारी"
    override val massageNavSafety = "सुरक्षा नियम"
    override val massageCategoriesHeader = "7 आधिकारिक वेलनेस मसाज श्रेणियाँ"
    override val massageProvidersHeader = "सत्यापित थेरेपिस्ट निर्देशिका (ढांचा)"
    override val massageVerifiedProviderBadge = "एडमिन सत्यापित थेरेपिस्ट"
    override val massagePendingProviderBadge = "सत्यापन लंबित"
    override val massageFilterAllGenders = "सभी संयोजन"
    override val massageFilterMaleCustomerFemaleProvider = "पुरुष ग्राहक -> महिला थेरेपिस्ट"
    override val massageFilterFemaleCustomerFemaleProvider = "महिला ग्राहक -> महिला थेरेपिस्ट"
    override val massageFilterMaleCustomerMaleProvider = "पुरुष ग्राहक -> पुरुष थेरेपिस्ट"
    override val massageFilterFemaleCustomerMaleProvider = "महिला ग्राहक -> पुरुष थेरेपिस्ट"
    override val massageOnboardingTitle = "थेरेपिस्ट ऑनबोर्डिंग आवेदन"
    override val massageOnboardingNote = "नए प्रदाता आवेदन समीक्षाधीन स्थिति से शुरू होते हैं। केवल एडमिन सत्यापन से ही सत्यापित बैज मिलता है।"
    override val massageSubmitApplicationBtn = "आवेदन ढांचा सबमिट करें"
    override val massageBookingScaffoldTitle = "सेवा बुकिंग और भुगतान वास्तुकला"
    override val massageBookingPurposeNote = "उद्देश्य कोड: MASSAGE_BOOKING — ₹199 प्रीमियम से पूर्णतः अलग। लाइव बुकिंग अगले फेज़ में अनलॉक होगी।"
    override val massageSafetyPolicyTitle = "वेलनेस सुरक्षा एवं आचार संहिता"
    override val massageSafetyPolicyRules = "• केवल वैध चिकित्सीय वेलनेस सेवाएँ (कोई अश्लील सेवा नहीं)।\n• उत्पीड़न, दबाव या अनुचित आचरण पर शून्य सहनशीलता।\n• केवल महाराष्ट्र के 18+ वयस्कों के लिए।\n• व्यक्तिगत फ़ोन नंबर और घर का पता कभी सार्वजनिक नहीं किया जाता।"
    override val massagePrivacyContactNotice = "गोपनीयता सुरक्षा: व्यक्तिगत मोबाइल नंबर और घर का पता कभी सार्वजनिक रूप से नहीं दिखाए जाते।"
    override val massageReportProviderBtn = "चिंता रिपोर्ट करें"
}
