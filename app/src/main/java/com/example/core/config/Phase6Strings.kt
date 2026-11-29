package com.example.core.config

import androidx.compose.runtime.Immutable

/**
 * Modular localization contract for all Phase 6 Premium, Settings, Privacy,
 * Location, Support, and Legal strings across English (default), Marathi, and Hindi.
 * Uses @Immutable interface + singleton objects to avoid DEX 255-argument constructor limits.
 */
@Immutable
interface Phase6Strings {
    // Dashboard & Profile badges
    val badgeActive: String
    val heroPremiumRemaining: String // "%d days left"
    val heroFreeMember: String       // "Free Member"
    val unreadBadgeSuffix: String
    val newBadgeSuffix: String
    val daysLeftSuffix: String
    val daysUnit: String
    val statusOn: String
    val statusOff: String
    val manageBtn: String
    val customizeAndPhotosBtn: String
    val highlightTagsLabel: String
    val galleryPhotosLabel: String
    val accountStatusLabel: String
    val deactivateDialogBody: String

    // 10 Premium Feature Catalog Titles & Descriptions
    val featBadgeTitle: String
    val featBadgeDesc: String
    val featWhoLikedMeTitle: String
    val featWhoLikedMeDesc: String
    val featAdvFriendSearchTitle: String
    val featAdvFriendSearchDesc: String
    val featAdvDatingFiltersTitle: String
    val featAdvDatingFiltersDesc: String
    val featVisitorsTitle: String
    val featVisitorsDesc: String
    val featPriorityTitle: String
    val featPriorityDesc: String
    val featAdditionalPhotosTitle: String
    val featAdditionalPhotosDesc: String
    val featCustomizationTitle: String
    val featCustomizationDesc: String
    val featContactShareTitle: String
    val featContactShareDesc: String
    val featSupportTitle: String
    val featSupportDesc: String

    // Premium Membership & Locked Screen
    val validUntilPrefix: String
    val expiredOnPrefix: String
    val planLabel: String
    val statusLabel: String
    val startDateLabel: String
    val expiryDateLabel: String
    val subscriptionIdLabel: String
    val notActivatedLabel: String
    val statusActiveRemaining: String // "Active (%d days remaining)"
    val statusExpiredFree: String
    val statusFreePlan: String
    val expiryAutoRevertNote: String
    val officialPhonePeQrTitle: String
    val receiptSelectedChange: String
    val utrReferenceLabel: String
    val amountPlanLabel: String
    val submittedOnLabel: String
    val adminNotePrefix: String
    val noPaymentHistoryYet: String
    val recentLabel: String
    val openLabel: String
    val lockActionOpen: String
    val lockActionLocked: String

    // Premium Upgrade Screen
    val premiumUpgradeTitle: String
    val premiumUpgradeHeroSubtitle: String
    val featuredBenefitsTitle: String
    val scanWithPhonePeLabel: String
    val qrPlaceholderCaption: String
    val submitTransactionBtn: String
    val viewMembershipDetailsBtn: String
    val moreBenefitsIncludedNote: String
    val adminPaymentSettingsTitle: String
    val upiIdLabel: String
    val copyUpiIdBtn: String
    val upiIdCopiedMsg: String
    val uploadPaymentProofHeader: String
    val uploadPaymentScreenshotBtn: String

    // Who Liked Me & Profile Visitors
    val noLikesYetTitle: String
    val noLikesYetBody: String
    val noVisitorsYetTitle: String
    val noVisitorsYetBody: String
    val visitedPrefix: String
    val discoverLabel: String

    // Customization & Priority Support Dialogs
    val profileThemeStyleLabel: String
    val profileHighlightTagsLabel: String
    val tagPlaceholder: String
    val addBtn: String
    val removeBtn: String
    val additionalGalleryLabel: String // "Additional Gallery Photos (%d/5 extra • 6 total)"
    val addGalleryPhotoBtn: String
    val priorityBillingLabel: String
    val prioritySafetyLabel: String
    val prioritySupportLabel: String
    val ticketSubjectLabel: String
    val priorityTicketMessageLabel: String
    val yourPriorityTicketsLabel: String
    val submitPriorityTicketBtn: String
    val adminReplyPrefix: String

    // Settings Home & Account Details
    val settingsControlsHeader: String
    val settingsEditProfileTitle: String // "Edit Profile (%s)"
    val settingsMemberIdPrefix: String
    val settingsAccountDetailsTitle: String
    val settingsAccountDetailsSub: String
    val settingsMobileVerifyStatusLabel: String
    val settingsChangeMobileTitle: String
    val settingsChangeMobileNote: String
    val settingsManagePhotosTitle: String
    val settingsDatingMgmtTitle: String
    val settingsFriendshipPrefTitle: String
    val settingsUpgradePrompt: String // "Upgrade for ₹%d / %d Days"
    val settingsDeactivateSub: String
    val settingsDeleteSub: String
    val settingsLanguageNote: String
    val settingsPrivacySubTemplate: String // "Visibility: %s • Blocked (%d)"
    val settingsSecuritySub: String
    val settingsNotificationsEnabledSub: String
    val settingsNotificationsPausedSub: String
    val settingsChatSub: String
    val settingsDatingSub: String
    val settingsLocationCurrentPrefix: String
    val settingsHelpFaqTitle: String
    val settingsHelpFaqSub: String
    val settingsPriorityQueueUnlocked: String
    val settingsPriorityQueueLocked: String // "Premium • ₹%d / %d Days"
    val settingsAboutAppRow: String
    val settingsCommunityGuidelinesRow: String
    val settingsSafetyGuidelinesRow: String
    val settingsSubscriptionTermsRow: String
    val settingsContactInfoRow: String

    // Privacy & Security Dialogs
    val privacyProfileVisibilityLabel: String
    val privacyShowOnlineLabel: String
    val privacyShowLastSeenLabel: String
    val privacyRecordVisitorsLabel: String
    val privacyIncomingLikesLabel: String
    val privacyDatingVisibleLabel: String
    val privacyContactLockedNotice: String
    val privacyMyDataBtn: String
    val blockedUsersEmpty: String
    val unblockBtn: String
    val securityMobileVerificationTitle: String
    val securityLoginInfoTitle: String
    val securityAuthProviderPrefix: String
    val securityActiveSessionNote: String
    val securityAlertsToggleLabel: String
    val securitySignOutSessionBtn: String
    val changePwCurrentLabel: String
    val changePwNewLabel: String
    val changePwConfirmLabel: String

    // Notification & Chat Settings Dialogs
    val notifFriendRequests: String
    val notifChatMessages: String
    val notifDatingLikesRequests: String
    val notifMutualMatches: String
    val notifDateInvitations: String
    val notifProfileActivity: String
    val notifPremiumExpiry: String
    val notifSecurityAlerts: String
    val notifPromotional: String
    val chatReadReceiptsLabel: String
    val chatTypingIndicatorLabel: String
    val chatWifiMediaOnlyLabel: String

    // Location Settings Dialog
    val locationPermissionStatusLabel: String
    val locationPermissionGranted: String
    val locationPermissionManualOnly: String
    val locationGrantPermissionBtn: String
    val locationSelectDistrictBtn: String
    val locationCityInputLabel: String
    val locationVillageInputLabel: String
    val locationMaxDistanceLabel: String
    val locationApproxVisibilityNote: String

    // Help, Support & Legal Content
    val faqTitle: String
    val faqBody: String
    val unlockedTag: String
    val premiumTag: String
    val submitTicketHeader: String
    val catHelp: String
    val catProblem: String
    val catAccount: String
    val catSecurity: String
    val ticketMessageLabel: String
    val recentTicketsLabel: String
    val sendTicketBtn: String
    val legalAboutBody: String
    val legalCommunityBody: String
    val legalSafetyBody: String
    val legalSubscriptionBody: String
    val legalContactBody: String

    // Admin Phase 6 Sections
    val adminPaymentQueueTitle: String
    val adminPaymentQueueEmpty: String
    val adminPayerNamePrefix: String
    val adminNoteLabel: String
    val adminApproveDaysBtn: String // "Approve (%dd)"
    val adminUnderReviewBtn: String
    val adminSupportTicketsTitle: String
    val adminNoSupportTickets: String
    val adminRespondResolveBtn: String
    val adminApprovePremiumTitle: String
    val adminUnderReviewTitle: String
    val adminRejectPaymentTitle: String
    val adminVerificationNotesLabel: String
    val adminRespondTicketTitle: String
    val adminReplyLabel: String
    val adminInProgressBtn: String
    val adminResolveBtn: String
}

object EnglishPhase6Strings : Phase6Strings {
    override val badgeActive = "Active"
    override val heroPremiumRemaining = "Premium • %d days left"
    override val heroFreeMember = "Free Member"
    override val unreadBadgeSuffix = "unread"
    override val newBadgeSuffix = "new"
    override val daysLeftSuffix = "days left"
    override val daysUnit = "Days"
    override val statusOn = "ON"
    override val statusOff = "OFF"
    override val manageBtn = "Manage"
    override val customizeAndPhotosBtn = "Customize & Photos"
    override val highlightTagsLabel = "Highlight Tags"
    override val galleryPhotosLabel = "Gallery Photos"
    override val accountStatusLabel = "Account Status"
    override val deactivateDialogBody = "Your profile will be hidden from Discovery and Dating until you reactivate by signing back in."

    override val featBadgeTitle = "Premium Profile Badge"
    override val featBadgeDesc = "Stand out with a verified gold Premium badge on your profile, discovery cards, and chat headers."
    override val featWhoLikedMeTitle = "See Who Liked You"
    override val featWhoLikedMeDesc = "Reveal every member who liked your Friend or Dating profile without waiting."
    override val featAdvFriendSearchTitle = "Advanced Friend Search"
    override val featAdvFriendSearchDesc = "Filter Friend Discovery by custom age range, gender, Maharashtra district, city, radius, and intent."
    override val featAdvDatingFiltersTitle = "Advanced Dating Filters"
    override val featAdvDatingFiltersDesc = "Filter adult Dating Discovery by relationship intent, age range, preferred gender, district, and distance."
    override val featVisitorsTitle = "Profile Visitors"
    override val featVisitorsDesc = "See who viewed your S Friend Group profile recently."
    override val featPriorityTitle = "Priority Profile Visibility"
    override val featPriorityDesc = "Boost your profile higher in Friend Discovery and Dating queues across Maharashtra."
    override val featAdditionalPhotosTitle = "Additional Profile Photos (Up to 6)"
    override val featAdditionalPhotosDesc = "Showcase up to 5 extra gallery photos in addition to your primary profile photo."
    override val featCustomizationTitle = "Profile Customization & Themes"
    override val featCustomizationDesc = "Unlock exclusive profile theme styles and custom interest highlights."
    override val featContactShareTitle = "Mutual-Consent Contact Sharing"
    override val featContactShareDesc = "Send private contact-sharing requests inside approved chats (strictly mutual consent only)."
    override val featSupportTitle = "Priority Premium Support"
    override val featSupportDesc = "Submit priority support tickets directly to S Friend Group administrators."

    override val validUntilPrefix = "Valid until"
    override val expiredOnPrefix = "Expired on"
    override val planLabel = "Plan"
    override val statusLabel = "Status"
    override val startDateLabel = "Start Date"
    override val expiryDateLabel = "Expiry Date"
    override val subscriptionIdLabel = "Subscription ID"
    override val notActivatedLabel = "Not activated"
    override val statusActiveRemaining = "Active (%d days remaining)"
    override val statusExpiredFree = "Expired — Free Plan Active"
    override val statusFreePlan = "Free Plan"
    override val expiryAutoRevertNote = "Note: After 30 days, your account automatically reverts to the standard Free tier with your profile, friends, matches, and chats safely preserved."
    override val officialPhonePeQrTitle = "PhonePe QR"
    override val receiptSelectedChange = "Receipt Selected • Change Screenshot"
    override val utrReferenceLabel = "UTR / Reference"
    override val amountPlanLabel = "Amount / Plan"
    override val submittedOnLabel = "Submitted On"
    override val adminNotePrefix = "Admin Note:"
    override val noPaymentHistoryYet = "No Premium payment submissions recorded yet."
    override val recentLabel = "Recent"
    override val openLabel = "Open"
    override val lockActionOpen = "Open"
    override val lockActionLocked = "Locked"

    override val premiumUpgradeTitle = "Premium Upgrade"
    override val premiumUpgradeHeroSubtitle = "Stand out across Maharashtra with Priority Visibility, Advanced Search, and Visitor Insights."
    override val featuredBenefitsTitle = "Key Premium Benefits"
    override val scanWithPhonePeLabel = "Scan & Pay via PhonePe QR"
    override val qrPlaceholderCaption = "Official PhonePe QR Placeholder • Manual UTR Verification"
    override val submitTransactionBtn = "Submit Transaction"
    override val viewMembershipDetailsBtn = "View My Membership & History"
    override val moreBenefitsIncludedNote = "+7 more benefits included (Who Liked Me, Dating Filters, Priority Boost, 6 Photos, Themes, Contact Request, Priority Support)"
    override val adminPaymentSettingsTitle = "Admin Payment Settings"
    override val upiIdLabel = "UPI ID"
    override val copyUpiIdBtn = "Copy"
    override val upiIdCopiedMsg = "UPI ID copied: %s"
    override val uploadPaymentProofHeader = "Upload Payment Screenshot / Enter UTR Number"
    override val uploadPaymentScreenshotBtn = "Upload Payment Screenshot"

    override val noLikesYetTitle = "No likes yet"
    override val noLikesYetBody = "When Maharashtra members like your Friend or Dating profile, they will appear here."
    override val noVisitorsYetTitle = "No recent profile visitors"
    override val noVisitorsYetBody = "When verified members open your profile, recent visitors appear here."
    override val visitedPrefix = "Visited"
    override val discoverLabel = "Discover"

    override val profileThemeStyleLabel = "Profile Theme Style"
    override val profileHighlightTagsLabel = "Profile Highlight Tags (max 8)"
    override val tagPlaceholder = "Traveler, Foodie, Music..."
    override val addBtn = "Add"
    override val removeBtn = "Remove"
    override val additionalGalleryLabel = "Additional Gallery Photos (%d/5 extra • 6 total)"
    override val addGalleryPhotoBtn = "Add Gallery Photo"
    override val priorityBillingLabel = "Billing"
    override val prioritySafetyLabel = "Safety"
    override val prioritySupportLabel = "Priority Help"
    override val ticketSubjectLabel = "Subject"
    override val priorityTicketMessageLabel = "How can our Priority Support team help?"
    override val yourPriorityTicketsLabel = "Your Priority Tickets"
    override val submitPriorityTicketBtn = "Submit Priority Ticket"
    override val adminReplyPrefix = "Admin Reply:"

    override val settingsControlsHeader = "Privacy, Security & Controls"
    override val settingsEditProfileTitle = "Edit Profile (%s)"
    override val settingsMemberIdPrefix = "Member ID:"
    override val settingsAccountDetailsTitle = "Account Overview & Verification"
    override val settingsAccountDetailsSub = "Personal info, mobile status, S Friend Group ID & preferences"
    override val settingsMobileVerifyStatusLabel = "Mobile Verification"
    override val settingsChangeMobileTitle = "Change Mobile Number"
    override val settingsChangeMobileNote = "Your verified mobile number is protected in Private User Data. To re-link a new +91 mobile number via OTP, contact Admin Support or sign in with your new Phone OTP account."
    override val settingsManagePhotosTitle = "Manage Profile & Gallery Photos"
    override val settingsDatingMgmtTitle = "Manage Adult (18+) Dating Profile"
    override val settingsFriendshipPrefTitle = "Friendship & Social Intent"
    override val settingsUpgradePrompt = "Upgrade for ₹%d / %d Days"
    override val settingsDeactivateSub = "Temporarily hide your profile and sign out"
    override val settingsDeleteSub = "Permanently erase account & profile data"
    override val settingsLanguageNote = "Primary Default: English • Instant switch across app"
    override val settingsPrivacySubTemplate = "Visibility: %s • Blocked (%d) • My Data"
    override val settingsSecuritySub = "Mobile status, password, session info & suspicious reports"
    override val settingsNotificationsEnabledSub = "Enabled • Customize alerts & previews"
    override val settingsNotificationsPausedSub = "Paused"
    override val settingsChatSub = "Read receipts, typing indicator & Wi-Fi media loading"
    override val settingsDatingSub = "Manage 18+ dating profile, filters & safety settings"
    override val settingsLocationCurrentPrefix = "Current District:"
    override val settingsHelpFaqTitle = "FAQ, Contact Support & Report a Problem"
    override val settingsHelpFaqSub = "Submit a help ticket or view support responses"
    override val settingsPriorityQueueUnlocked = "Priority queue unlocked"
    override val settingsPriorityQueueLocked = "Premium feature • ₹%d / %d Days"
    override val settingsAboutAppRow = "About S Friend Group (v1.0)"
    override val settingsCommunityGuidelinesRow = "Community Guidelines"
    override val settingsSafetyGuidelinesRow = "Safety Guidelines"
    override val settingsSubscriptionTermsRow = "Subscription & Refund Terms"
    override val settingsContactInfoRow = "Contact Information"

    override val privacyProfileVisibilityLabel = "Profile Visibility"
    override val privacyShowOnlineLabel = "Show Online Status"
    override val privacyShowLastSeenLabel = "Show Last Seen Timestamp"
    override val privacyRecordVisitorsLabel = "Record My Visits on Others' Profiles"
    override val privacyIncomingLikesLabel = "Allow Incoming Likes Visibility"
    override val privacyDatingVisibleLabel = "Keep Dating Profile Active in Discovery"
    override val privacyContactLockedNotice = "Contact Privacy Locked: Mobile numbers & exact addresses are never exposed unless you explicitly approve a request."
    override val privacyMyDataBtn = "My Data"
    override val blockedUsersEmpty = "You haven't blocked any members."
    override val unblockBtn = "Unblock"
    override val securityMobileVerificationTitle = "Mobile Verification"
    override val securityLoginInfoTitle = "Login Security & Active Session"
    override val securityAuthProviderPrefix = "Sign-in Method:"
    override val securityActiveSessionNote = "Your Firebase Auth session is active on this device. Sign out below to end this session immediately."
    override val securityAlertsToggleLabel = "Security & Suspicious Login Alerts"
    override val securitySignOutSessionBtn = "Sign Out Active Session"
    override val changePwCurrentLabel = "Current Password"
    override val changePwNewLabel = "New Password (8+ chars)"
    override val changePwConfirmLabel = "Confirm New Password"

    override val notifFriendRequests = "Friend Request Alerts"
    override val notifChatMessages = "Private Chat Alerts"
    override val notifDatingLikesRequests = "Dating Likes & Request Alerts"
    override val notifMutualMatches = "Mutual Match Alerts"
    override val notifDateInvitations = "Date Invitation Alerts"
    override val notifProfileActivity = "Profile Activity & Visitor Alerts"
    override val notifPremiumExpiry = "Premium Renewal & Expiry Alerts"
    override val notifSecurityAlerts = "Security Alerts"
    override val notifPromotional = "Promotional & Feature Announcements"
    override val chatReadReceiptsLabel = "Send Read Receipts"
    override val chatTypingIndicatorLabel = "Show Typing Indicator"
    override val chatWifiMediaOnlyLabel = "Auto-Load Chat Photos on Wi-Fi Only"

    override val locationPermissionStatusLabel = "Device Location Permission"
    override val locationPermissionGranted = "Coarse Approximate GPS Granted"
    override val locationPermissionManualOnly = "Manual Maharashtra District Selection Only"
    override val locationGrantPermissionBtn = "Allow Approximate Location"
    override val locationSelectDistrictBtn = "Select Maharashtra District"
    override val locationCityInputLabel = "Preferred City / Town"
    override val locationVillageInputLabel = "Village / Area (optional)"
    override val locationMaxDistanceLabel = "Maximum Discovery Distance"
    override val locationApproxVisibilityNote = "Privacy Protection: Exact GPS coordinates are never stored or shared. Only approximate district-level distance is used."

    override val faqTitle = "Quick FAQ"
    override val faqBody = "• Adults 18+ in Maharashtra only.\n• Phone numbers & home addresses stay private unless mutually shared.\n• S Friend Group Premium costs ₹199 for 30 Days via PhonePe QR & Admin verification."
    override val unlockedTag = "Unlocked"
    override val premiumTag = "Premium"
    override val submitTicketHeader = "Submit Support / Problem Report"
    override val catHelp = "Help"
    override val catProblem = "Problem"
    override val catAccount = "Account"
    override val catSecurity = "Security"
    override val ticketMessageLabel = "Describe your issue or question"
    override val recentTicketsLabel = "Recent Tickets"
    override val sendTicketBtn = "Send Ticket"

    override val legalAboutBody = "${AppConstants.APP_NAME} (v1.0)\n\nA respectful, verified 18+ Friendship, Real-Time Chat, and Dating community exclusive to Maharashtra.\nOperated by ${AppConstants.ADMIN_NAME} (${AppConstants.ADMIN_EMAIL})."
    override val legalCommunityBody = "1. Respectful Conduct: Treat all Maharashtra members with dignity. Harassment, hate speech, threats, or non-consensual behaviour results in permanent suspension.\n2. Adults Only (18+): Every member must be at least 18 years old.\n3. Privacy & Safety: Never coerce anyone into sharing phone numbers, home addresses, or financial details.\n4. Authentic Profiles: Impersonation and duplicate UTR fraud are prohibited."
    override val legalSafetyBody = "1. Keep initial conversations inside S Friend Group's number-free chat.\n2. Always choose well-lit public places for first meetings.\n3. Inform a trusted friend or family member of your meeting plans.\n4. Use the Report / Block tools immediately if any user acts suspiciously."
    override val legalSubscriptionBody = "${AppConstants.PREMIUM_PLAN_NAME} Plan: ₹199 INR for 30 Days.\n\n• Activation occurs manually after Admin verification of your submitted PhonePe UTR / Transaction Reference.\n• Membership runs for 30 calendar days from approval and automatically reverts to the Free plan upon expiry (no silent auto-debit).\n• Refund Policy: Duplicate or unverified rejected transactions can be reviewed via Help & Support with your UTR proof within 7 days."
    override val legalContactBody = "Administrator: ${AppConstants.ADMIN_NAME}\nOfficial Support Email: ${AppConstants.ADMIN_EMAIL}\nRegion: ${AppConstants.TARGET_STATE}, India\nFor priority assistance, Active Premium members can submit Priority Support tickets directly in-app."

    override val adminPaymentQueueTitle = "PhonePe Premium Payment Requests"
    override val adminPaymentQueueEmpty = "No PhonePe Premium payment verification requests submitted yet."
    override val adminPayerNamePrefix = "Payer Name:"
    override val adminNoteLabel = "Note:"
    override val adminApproveDaysBtn = "Approve (%dd)"
    override val adminUnderReviewBtn = "Under Review"
    override val adminSupportTicketsTitle = "Support & Priority Premium Tickets"
    override val adminNoSupportTickets = "No open support tickets."
    override val adminRespondResolveBtn = "Respond / Resolve"
    override val adminApprovePremiumTitle = "Approve Premium Membership"
    override val adminUnderReviewTitle = "Mark Payment Under Review"
    override val adminRejectPaymentTitle = "Reject Payment Request"
    override val adminVerificationNotesLabel = "Admin Verification Notes"
    override val adminRespondTicketTitle = "Respond to Ticket"
    override val adminReplyLabel = "Admin Reply"
    override val adminInProgressBtn = "In Progress"
    override val adminResolveBtn = "Resolve"
}

object MarathiPhase6Strings : Phase6Strings {
    override val badgeActive = "सक्रिय"
    override val heroPremiumRemaining = "प्रीमियम • %d दिवस शिल्लक"
    override val heroFreeMember = "मोफत सदस्य"
    override val unreadBadgeSuffix = "न वाचलेले"
    override val newBadgeSuffix = "नवीन"
    override val daysLeftSuffix = "दिवस शिल्लक"
    override val daysUnit = "दिवस"
    override val statusOn = "सुरू"
    override val statusOff = "बंद"
    override val manageBtn = "व्यवस्थापन"
    override val customizeAndPhotosBtn = "सानुकूलन व फोटो"
    override val highlightTagsLabel = "हायलाइट टॅग्स"
    override val galleryPhotosLabel = "गॅलरी फोटो"
    override val accountStatusLabel = "खाते स्थिती"
    override val deactivateDialogBody = "तुमचे प्रोफाइल डिस्कव्हरी आणि डेटिंगमधून लपवले जाईल. पुन्हा साइन इन केल्यास तुम्ही खाते सक्रिय करू शकता."

    override val featBadgeTitle = "प्रीमियम प्रोफाइल बॅज"
    override val featBadgeDesc = "तुमच्या प्रोफाइल, डिस्कव्हरी कार्ड आणि चॅट हेडरवर अधिकृत गोल्ड प्रीमियम बॅज दिसेल."
    override val featWhoLikedMeTitle = "मला कोणी लाईक केले पहा"
    override val featWhoLikedMeDesc = "तुमच्या फ्रेंड किंवा डेटिंग प्रोफाइलला कोणी लाईक केले ते लगेच पहा."
    override val featAdvFriendSearchTitle = "प्रगत फ्रेंड शोध फिल्टर्स"
    override val featAdvFriendSearchDesc = "वय, लिंग, महाराष्ट्र जिल्हा, शहर, अंतर आणि पसंतीनुसार प्रगत शोध घ्या."
    override val featAdvDatingFiltersTitle = "प्रगत डेटिंग फिल्टर्स"
    override val featAdvDatingFiltersDesc = "नात्याचा प्रकार, वयोमर्यादा, जिल्हा आणि अंतरानुसार डेटिंग प्रोफाइल फिल्टर करा."
    override val featVisitorsTitle = "प्रोफाइल व्हिजिटर्स"
    override val featVisitorsDesc = "नुकतेच कोणी तुमचे S Friend Group प्रोफाइल पाहिले ते पहा."
    override val featPriorityTitle = "प्राधान्य प्रोफाइल दृश्यमानता"
    override val featPriorityDesc = "संपूर्ण महाराष्ट्रातील फ्रेंड आणि डेटिंग डिस्कव्हरीमध्ये तुमचे प्रोफाइल वरच्या क्रमांकावर दिसेल."
    override val featAdditionalPhotosTitle = "अतिरिक्त प्रोफाइल फोटो (एकूण ६ पर्यंत)"
    override val featAdditionalPhotosDesc = "मुख्य प्रोफाइल फोटोव्यतिरिक्त ५ अतिरिक्त गॅलरी फोटो जोडा."
    override val featCustomizationTitle = "प्रोफाइल सानुकूलन व थीम्स"
    override val featCustomizationDesc = "विशेष प्रोफाइल कार्ड थीम शैली आणि आवडीनिवडींचे टॅग्स अनलॉक करा."
    override val featContactShareTitle = "परस्पर संमतीने संपर्क शेअरिंग"
    override val featContactShareDesc = "मंजूर चॅटमध्ये खाजगी संपर्क शेअर विनंती पाठवा (फक्त दोन्ही बाजूंच्या संमतीने)."
    override val featSupportTitle = "प्राधान्य प्रीमियम ग्राहक मदत"
    override val featSupportDesc = "S Friend Group अॅडमिनकडे प्राधान्य मदत तिकीट थेट पाठवा."

    override val validUntilPrefix = "वैधता:"
    override val expiredOnPrefix = "संपण्याची तारीख:"
    override val planLabel = "प्लॅन"
    override val statusLabel = "स्थिती"
    override val startDateLabel = "सुरुवात तारीख"
    override val expiryDateLabel = "समाप्ती तारीख"
    override val subscriptionIdLabel = "सदस्यत्व आयडी"
    override val notActivatedLabel = "सक्रिय नाही"
    override val statusActiveRemaining = "सक्रिय (%d दिवस शिल्लक)"
    override val statusExpiredFree = "कालबाह्य — मोफत प्लॅन सक्रिय"
    override val statusFreePlan = "मोफत प्लॅन"
    override val expiryAutoRevertNote = "टीप: ३० दिवसांनंतर तुमचे खाते आपोआप मोफत प्लॅनवर येईल; तुमचे प्रोफाइल, मित्र, मॅचेस आणि चॅट्स सुरक्षित राहतील."
    override val officialPhonePeQrTitle = "PhonePe QR"
    override val receiptSelectedChange = "पावती निवडली • फोटो बदला"
    override val utrReferenceLabel = "UTR / व्यवहार क्रमांक"
    override val amountPlanLabel = "रक्कम / प्लॅन"
    override val submittedOnLabel = "सबमिट तारीख"
    override val adminNotePrefix = "अॅडमिन टीप:"
    override val noPaymentHistoryYet = "अद्याप कोणतेही प्रीमियम पेमेंट सबमिट केलेले नाही."
    override val recentLabel = "अलीकडील"
    override val openLabel = "उघडा"
    override val lockActionOpen = "उघडा"
    override val lockActionLocked = "लॉक"

    override val premiumUpgradeTitle = "प्रीमियम अपग्रेड"
    override val premiumUpgradeHeroSubtitle = "प्राधान्य दृश्यमानता, प्रगत शोध आणि व्हिजिटर इतिहासासह संपूर्ण महाराष्ट्रात वेगळे उठा."
    override val featuredBenefitsTitle = "मुख्य प्रीमियम फायदे"
    override val scanWithPhonePeLabel = "PhonePe QR द्वारे स्कॅन करून पेमेंट करा"
    override val qrPlaceholderCaption = "अधिकृत PhonePe QR प्लेसहोल्डर • मॅन्युअल UTR पडताळणी"
    override val submitTransactionBtn = "व्यवहार सबमिट करा"
    override val viewMembershipDetailsBtn = "माझे सदस्यत्व व पेमेंट इतिहास पहा"
    override val moreBenefitsIncludedNote = "+७ अतिरिक्त फायदे समाविष्ट (मला कोणी लाईक केले, डेटिंग फिल्टर्स, प्राधान्य बूस्ट, ६ फोटो, थीम्स, संपर्क विनंती, प्राधान्य मदत)"
    override val adminPaymentSettingsTitle = "अॅडमिन पेमेंट सेटिंग्ज"
    override val upiIdLabel = "UPI आयडी"
    override val copyUpiIdBtn = "कॉपी करा"
    override val upiIdCopiedMsg = "UPI आयडी कॉपी केला: %s"
    override val uploadPaymentProofHeader = "पेमेंट स्क्रीनशॉट अपलोड करा / UTR क्रमांक टाका"
    override val uploadPaymentScreenshotBtn = "पेमेंट स्क्रीनशॉट अपलोड करा"

    override val noLikesYetTitle = "अद्याप लाईक्स नाहीत"
    override val noLikesYetBody = "महाराष्ट्रातील सदस्यांनी तुमच्या प्रोफाइलला लाईक केल्यास ते येथे दिसतील."
    override val noVisitorsYetTitle = "अलीकडील प्रोफाइल व्हिजिटर्स नाहीत"
    override val noVisitorsYetBody = "सत्यापित सदस्यांनी तुमचे प्रोफाइल पाहिल्यास त्यांची माहिती येथे दिसेल."
    override val visitedPrefix = "पाहिले:"
    override val discoverLabel = "शोधा"

    override val profileThemeStyleLabel = "प्रोफाइल थीम शैली"
    override val profileHighlightTagsLabel = "प्रोफाइल हायलाइट टॅग्स (कमाल ८)"
    override val tagPlaceholder = "प्रवास, संगीत, वाचन..."
    override val addBtn = "जोडा"
    override val removeBtn = "काढा"
    override val additionalGalleryLabel = "अतिरिक्त गॅलरी फोटो (%d/5 अतिरिक्त • एकूण ६)"
    override val addGalleryPhotoBtn = "गॅलरी फोटो जोडा"
    override val priorityBillingLabel = "बिलिंग"
    override val prioritySafetyLabel = "सुरक्षा"
    override val prioritySupportLabel = "प्राधान्य मदत"
    override val ticketSubjectLabel = "विषय"
    override val priorityTicketMessageLabel = "आमची प्राधान्य मदत टीम तुम्हाला कशी मदत करू शकते?"
    override val yourPriorityTicketsLabel = "तुमची प्राधान्य तिकिटे"
    override val submitPriorityTicketBtn = "प्राधान्य तिकीट पाठवा"
    override val adminReplyPrefix = "अॅडमिन उत्तर:"

    override val settingsControlsHeader = "गोपनीयता, सुरक्षा व नियंत्रणे"
    override val settingsEditProfileTitle = "प्रोफाइल संपादित करा (%s)"
    override val settingsMemberIdPrefix = "सदस्य आयडी:"
    override val settingsAccountDetailsTitle = "खाते तपशील व पडताळणी"
    override val settingsAccountDetailsSub = "वैयक्तिक माहिती, मोबाईल स्थिती, S Friend Group आयडी व प्राधान्ये"
    override val settingsMobileVerifyStatusLabel = "मोबाईल पडताळणी"
    override val settingsChangeMobileTitle = "मोबाईल नंबर बदला"
    override val settingsChangeMobileNote = "तुमचा पडताळलेला मोबाईल नंबर खाजगी डेटामध्ये सुरक्षित आहे. नवीन +91 मोबाईल नंबर लिंक करण्यासाठी अॅडमिन मदतीशी संपर्क साधा किंवा नवीन Phone OTP ने साइन इन करा."
    override val settingsManagePhotosTitle = "प्रोफाइल व गॅलरी फोटो व्यवस्थापित करा"
    override val settingsDatingMgmtTitle = "१८+ डेटिंग प्रोफाइल व्यवस्थापित करा"
    override val settingsFriendshipPrefTitle = "मैत्री व सामाजिक प्राधान्य"
    override val settingsUpgradePrompt = "₹%d / %d दिवसांसाठी अपग्रेड करा"
    override val settingsDeactivateSub = "तुमचे प्रोफाइल तात्पुरते लपवा आणि लॉगआउट करा"
    override val settingsDeleteSub = "खाते आणि प्रोफाइल डेटा कायमचा हटवा"
    override val settingsLanguageNote = "प्राथमिक डीफॉल्ट: English • संपूर्ण अॅपमध्ये त्वरित बदल"
    override val settingsPrivacySubTemplate = "दृश्यमानता: %s • ब्लॉक (%d) • माझा डेटा"
    override val settingsSecuritySub = "मोबाईल स्थिती, पासवर्ड, सत्र माहिती व संशयास्पद तक्रार"
    override val settingsNotificationsEnabledSub = "सुरू • सूचना आणि प्रिव्ह्यू नियंत्रित करा"
    override val settingsNotificationsPausedSub = "थांबवलेले"
    override val settingsChatSub = "रीड रिसीप्ट्स, टायपिंग दर्शक व Wi-Fi मीडिया लोडिंग"
    override val settingsDatingSub = "१८+ डेटिंग प्रोफाइल, फिल्टर्स व सुरक्षा सेटिंग्ज"
    override val settingsLocationCurrentPrefix = "सध्याचा जिल्हा:"
    override val settingsHelpFaqTitle = "नेहमीचे प्रश्न, संपर्क व समस्या कळवा"
    override val settingsHelpFaqSub = "मदत तिकीट पाठवा किंवा उत्तरे पहा"
    override val settingsPriorityQueueUnlocked = "प्राधान्य रांग अनलॉक आहे"
    override val settingsPriorityQueueLocked = "प्रीमियम वैशिष्ट्य • ₹%d / %d दिवस"
    override val settingsAboutAppRow = "S Friend Group विषयी (v1.0)"
    override val settingsCommunityGuidelinesRow = "समुदाय मार्गदर्शक तत्त्वे"
    override val settingsSafetyGuidelinesRow = "सुरक्षा मार्गदर्शक तत्त्वे"
    override val settingsSubscriptionTermsRow = "सदस्यत्व व परतावा नियम"
    override val settingsContactInfoRow = "संपर्क माहिती"

    override val privacyProfileVisibilityLabel = "प्रोफाइल दृश्यमानता"
    override val privacyShowOnlineLabel = "ऑनलाइन स्थिती दाखवा"
    override val privacyShowLastSeenLabel = "शेवटचे पाहिलेली वेळ (Last Seen) दाखवा"
    override val privacyRecordVisitorsLabel = "इतरांच्या प्रोफाइलवर माझी भेट नोंदवा"
    override val privacyIncomingLikesLabel = "मला आलेले लाईक्स दर्शवा"
    override val privacyDatingVisibleLabel = "डेटिंग प्रोफाइल डिस्कव्हरीमध्ये सक्रिय ठेवा"
    override val privacyContactLockedNotice = "संपर्क गोपनीयता सुरक्षित: तुम्ही स्पष्ट परवानगी दिल्याशिवाय मोबाईल नंबर व पत्ता कोणालाही दिसणार नाही."
    override val privacyMyDataBtn = "माझा डेटा"
    override val blockedUsersEmpty = "तुम्ही कोणालाही ब्लॉक केलेले नाही."
    override val unblockBtn = "अनब्लॉक"
    override val securityMobileVerificationTitle = "मोबाईल पडताळणी"
    override val securityLoginInfoTitle = "लॉगिन सुरक्षा व सक्रिय सत्र"
    override val securityAuthProviderPrefix = "साइन-इन पद्धत:"
    override val securityActiveSessionNote = "तुमचे Firebase Auth सत्र या डिव्हाइसवर सक्रिय आहे. सत्र त्वरित संपवण्यासाठी खाली साइन आउट करा."
    override val securityAlertsToggleLabel = "सुरक्षा व संशयास्पद लॉगिन सूचना"
    override val securitySignOutSessionBtn = "सक्रिय सत्र साइन आउट करा"
    override val changePwCurrentLabel = "सध्याचा पासवर्ड"
    override val changePwNewLabel = "नवीन पासवर्ड (किमान ८ अक्षरे)"
    override val changePwConfirmLabel = "नवीन पासवर्डची पुष्टी करा"

    override val notifFriendRequests = "मित्र विनंती सूचना"
    override val notifChatMessages = "खाजगी चॅट संदेश सूचना"
    override val notifDatingLikesRequests = "डेटिंग लाईक व विनंती सूचना"
    override val notifMutualMatches = "नवीन मॅच सूचना"
    override val notifDateInvitations = "डेट आमंत्रण सूचना"
    override val notifProfileActivity = "प्रोफाइल भेट व क्रियाकलाप सूचना"
    override val notifPremiumExpiry = "प्रीमियम नूतनीकरण व समाप्ती सूचना"
    override val notifSecurityAlerts = "सुरक्षा सूचना"
    override val notifPromotional = "प्रचारात्मक व नवीन वैशिष्ट्य सूचना"
    override val chatReadReceiptsLabel = "रीड रिसीप्ट्स (Blue Ticks) पाठवा"
    override val chatTypingIndicatorLabel = "टायपिंग दर्शक दाखवा"
    override val chatWifiMediaOnlyLabel = "फक्त Wi-Fi वर चॅट फोटो डाउनलोड करा"

    override val locationPermissionStatusLabel = "डिव्हाइस लोकेशन परवानगी"
    override val locationPermissionGranted = "अंदाजे GPS परवानगी दिली आहे"
    override val locationPermissionManualOnly = "फक्त हाताने निवडलेला महाराष्ट्र जिल्हा"
    override val locationGrantPermissionBtn = "अंदाजे लोकेशन परवानगी द्या"
    override val locationSelectDistrictBtn = "महाराष्ट्रातील जिल्हा निवडा"
    override val locationCityInputLabel = "पसंतीचे शहर / गाव"
    override val locationVillageInputLabel = "गाव / परिसर (ऐच्छिक)"
    override val locationMaxDistanceLabel = "कमाल शोध अंतर"
    override val locationApproxVisibilityNote = "गोपनीयता संरक्षण: अचूक GPS लोकेशन कधीही सेव्ह किंवा शेअर केले जात नाही. फक्त जिल्हा व अंदाजे अंतर वापरले जाते."

    override val faqTitle = "नेहमीचे प्रश्न (FAQ)"
    override val faqBody = "• फक्त महाराष्ट्रातील १८+ प्रौढ सदस्यांसाठी.\n• परस्पर संमतीशिवाय मोबाईल नंबर व पत्ता नेहमी गुप्त राहतो.\n• S Friend Group Premium ३० दिवसांसाठी ₹199 मध्ये PhonePe QR व अॅडमिन पडताळणीद्वारे मिळते."
    override val unlockedTag = "अनलॉक"
    override val premiumTag = "प्रीमियम"
    override val submitTicketHeader = "मदत तिकीट / समस्या नोंदवा"
    override val catHelp = "मदत"
    override val catProblem = "समस्या"
    override val catAccount = "खाते"
    override val catSecurity = "सुरक्षा"
    override val ticketMessageLabel = "तुमची समस्या किंवा प्रश्न सविस्तर लिहा"
    override val recentTicketsLabel = "अलीकडील तिकिटे"
    override val sendTicketBtn = "तिकीट पाठवा"

    override val legalAboutBody = "${AppConstants.APP_NAME} (v1.0)\n\nमहाराष्ट्रापुरता मर्यादित, सुरक्षित व सत्यापित १८+ मैत्री, रिअल-टाइम चॅट आणि डेटिंग समुदाय.\nसंचालक: ${AppConstants.ADMIN_NAME} (${AppConstants.ADMIN_EMAIL})."
    override val legalCommunityBody = "१. सन्मानजनक वर्तन: सर्व सदस्यांशी आदराने वागा. छळ, धमकी किंवा गैरवर्तन केल्यास खाते कायमचे बंद केले जाईल.\n२. फक्त १८+: प्रत्येक सदस्य किमान १८ वर्षांचा असणे आवश्यक आहे.\n३. गोपनीयता व सुरक्षा: कोणाचाही मोबाईल नंबर, पत्ता किंवा आर्थिक माहिती जबरदस्तीने मागू नका.\n४. खरे प्रोफाइल: बनावट प्रोफाइल व डुप्लिकेट UTR फसवणुकीस सक्त मनाई आहे."
    override val legalSafetyBody = "१. सुरुवातीची ओळख अॅपमधील नंबर-मुक्त चॅटद्वारेच ठेवा.\n२. पहिल्या भेटीसाठी नेहमी गर्दीचे सार्वजनिक ठिकाण निवडा.\n३. तुमच्या भेटीची माहिती जवळच्या मित्राला किंवा कुटुंबाला द्या.\n४. संशयास्पद वर्तन दिसल्यास त्वरित Report किंवा Block वापरा."
    override val legalSubscriptionBody = "${AppConstants.PREMIUM_PLAN_NAME} प्लॅन: ३० दिवसांसाठी ₹199 INR.\n\n• PhonePe UTR सबमिट केल्यानंतर अॅडमिन पडताळणीद्वारे प्रीमियम सक्रिय होते.\n• मंजुरीपासून ३० दिवस सदस्यत्व सुरू राहते व नंतर आपोआप मोफत प्लॅनवर परत येते (स्वयंचलित पैसे कपात नाही).\n• परतावा नियम: नाकारलेले किंवा दुहेरी व्यवहार UTR पुराव्यासह ७ दिवसांत मदत केंद्राद्वारे तपासले जाऊ शकतात."
    override val legalContactBody = "प्रशासक: ${AppConstants.ADMIN_NAME}\nअधिकृत मदत ईमेल: ${AppConstants.ADMIN_EMAIL}\nप्रदेश: ${AppConstants.TARGET_STATE}, भारत\nप्राधान्य मदतीसाठी सक्रिय प्रीमियम सदस्य अॅपमधूनच Priority Support तिकीट पाठवू शकतात."

    override val adminPaymentQueueTitle = "PhonePe प्रीमियम पेमेंट विनंत्या"
    override val adminPaymentQueueEmpty = "अद्याप कोणतीही PhonePe प्रीमियम पेमेंट विनंती आलेली नाही."
    override val adminPayerNamePrefix = "पैसे पाठवणाऱ्याचे नाव:"
    override val adminNoteLabel = "टीप:"
    override val adminApproveDaysBtn = "मंजूर (%dd)"
    override val adminUnderReviewBtn = "तपासणीत ठेवा"
    override val adminSupportTicketsTitle = "मदत व प्राधान्य प्रीमियम तिकिटे"
    override val adminNoSupportTickets = "कोणतीही प्रलंबित तिकिटे नाहीत."
    override val adminRespondResolveBtn = "उत्तर द्या / सोडवा"
    override val adminApprovePremiumTitle = "प्रीमियम सदस्यत्व मंजूर करा"
    override val adminUnderReviewTitle = "पेमेंट तपासणीत चिन्हांकित करा"
    override val adminRejectPaymentTitle = "पेमेंट विनंती नाकारा"
    override val adminVerificationNotesLabel = "अॅडमिन पडताळणी टीप"
    override val adminRespondTicketTitle = "तिकिटाला उत्तर द्या"
    override val adminReplyLabel = "अॅडमिन उत्तर"
    override val adminInProgressBtn = "प्रगतीपथावर"
    override val adminResolveBtn = "सोडवा"
}

object HindiPhase6Strings : Phase6Strings {
    override val badgeActive = "सक्रिय"
    override val heroPremiumRemaining = "प्रीमियम • %d दिन शेष"
    override val heroFreeMember = "मुफ़्त सदस्य"
    override val unreadBadgeSuffix = "अपठित"
    override val newBadgeSuffix = "नया"
    override val daysLeftSuffix = "दिन शेष"
    override val daysUnit = "दिन"
    override val statusOn = "चालू"
    override val statusOff = "बंद"
    override val manageBtn = "प्रबंधन"
    override val customizeAndPhotosBtn = "कस्टमाइज़ व फ़ोटो"
    override val highlightTagsLabel = "हाइलाइट टैग"
    override val galleryPhotosLabel = "गैलरी फ़ोटो"
    override val accountStatusLabel = "खाता स्थिति"
    override val deactivateDialogBody = "आपकी प्रोफ़ाइल डिस्कवरी और डेटिंग से छिप जाएगी। वापस साइन इन करके आप खाता पुनः सक्रिय कर सकते हैं।"

    override val featBadgeTitle = "प्रीमियम प्रोफ़ाइल बैज"
    override val featBadgeDesc = "आपकी प्रोफ़ाइल, डिस्कवरी कार्ड और चैट हेडर पर सत्यापित गोल्ड प्रीमियम बैज दिखेगा।"
    override val featWhoLikedMeTitle = "मुझे किसने लाइक किया देखें"
    override val featWhoLikedMeDesc = "जानें कि किस सदस्य ने आपकी फ्रेंड या डेटिंग प्रोफ़ाइल को लाइक किया है।"
    override val featAdvFriendSearchTitle = "उन्नत फ्रेंड खोज फ़िल्टर"
    override val featAdvFriendSearchDesc = "आयु, लिंग, महाराष्ट्र ज़िला, शहर, दूरी और उद्देश्य के अनुसार उन्नत खोज करें।"
    override val featAdvDatingFiltersTitle = "उन्नत डेटिंग फ़िल्टर"
    override val featAdvDatingFiltersDesc = "रिश्ते के उद्देश्य, आयु सीमा, ज़िला और दूरी के आधार पर डेटिंग प्रोफ़ाइल फ़िल्टर करें।"
    override val featVisitorsTitle = "प्रोफ़ाइल विज़िटर्स"
    override val featVisitorsDesc = "देखें कि हाल ही में आपकी S Friend Group प्रोफ़ाइल किसने देखी।"
    override val featPriorityTitle = "प्राथमिकता प्रोफ़ाइल दृश्यता"
    override val featPriorityDesc = "महाराष्ट्र भर में फ्रेंड और डेटिंग डिस्कवरी में आपकी प्रोफ़ाइल ऊपर दिखेगी।"
    override val featAdditionalPhotosTitle = "अतिरिक्त प्रोफ़ाइल फ़ोटो (कुल 6 तक)"
    override val featAdditionalPhotosDesc = "मुख्य प्रोफ़ाइल फ़ोटो के अलावा 5 अतिरिक्त गैलरी फ़ोटो जोड़ें।"
    override val featCustomizationTitle = "प्रोफ़ाइल कस्टमाइज़ेशन और थीम"
    override val featCustomizationDesc = "विशेष प्रोफ़ाइल कार्ड थीम स्टाइल और रुचि टैग अनलॉक करें।"
    override val featContactShareTitle = "आपसी सहमति से संपर्क साझाकरण"
    override val featContactShareDesc = "स्वीकृत चैट के अंदर निजी संपर्क साझा अनुरोध भेजें (केवल आपसी सहमति से)।"
    override val featSupportTitle = "प्राथमिकता प्रीमियम सहायता"
    override val featSupportDesc = "सीधे S Friend Group एडमिन को प्राथमिकता सहायता टिकट भेजें।"

    override val validUntilPrefix = "मान्य तिथि:"
    override val expiredOnPrefix = "समाप्ति तिथि:"
    override val planLabel = "प्लान"
    override val statusLabel = "स्थिति"
    override val startDateLabel = "प्रारंभ तिथि"
    override val expiryDateLabel = "समाप्ति तिथि"
    override val subscriptionIdLabel = "सदस्यता आईडी"
    override val notActivatedLabel = "सक्रिय नहीं"
    override val statusActiveRemaining = "सक्रिय (%d दिन शेष)"
    override val statusExpiredFree = "समाप्त — मुफ़्त प्लान सक्रिय"
    override val statusFreePlan = "मुफ़्त प्लान"
    override val expiryAutoRevertNote = "नोट: 30 दिनों के बाद आपका खाता स्वतः मुफ़्त प्लान पर आ जाएगा; आपकी प्रोफ़ाइल, मित्र, मैच और चैट सुरक्षित रहेंगे।"
    override val officialPhonePeQrTitle = "PhonePe QR"
    override val receiptSelectedChange = "रसीद चुनी गई • स्क्रीनशॉट बदलें"
    override val utrReferenceLabel = "UTR / संदर्भ संख्या"
    override val amountPlanLabel = "राशि / प्लान"
    override val submittedOnLabel = "सबमिट तिथि"
    override val adminNotePrefix = "एडमिन नोट:"
    override val noPaymentHistoryYet = "अभी तक कोई प्रीमियम भुगतान सबमिट नहीं किया गया है।"
    override val recentLabel = "हाल का"
    override val openLabel = "खोलें"
    override val lockActionOpen = "खोलें"
    override val lockActionLocked = "लॉक"

    override val premiumUpgradeTitle = "प्रीमियम अपग्रेड"
    override val premiumUpgradeHeroSubtitle = "प्राथमिकता दृश्यता, उन्नत खोज और विज़िटर इतिहास के साथ पूरे महाराष्ट्र में अलग दिखें।"
    override val featuredBenefitsTitle = "प्रमुख प्रीमियम लाभ"
    override val scanWithPhonePeLabel = "PhonePe QR से स्कैन करें और भुगतान करें"
    override val qrPlaceholderCaption = "आधिकारिक PhonePe QR प्लेसहोल्डर • मैन्युअल UTR सत्यापन"
    override val submitTransactionBtn = "लेन-देन सबमिट करें"
    override val viewMembershipDetailsBtn = "मेरी सदस्यता और भुगतान इतिहास देखें"
    override val moreBenefitsIncludedNote = "+7 अन्य लाभ शामिल (मुझे किसने लाइक किया, डेटिंग फ़िल्टर, प्राथमिकता बूस्ट, 6 फ़ोटो, थीम, संपर्क अनुरोध, प्राथमिकता सहायता)"
    override val adminPaymentSettingsTitle = "एडमिन भुगतान सेटिंग्स"
    override val upiIdLabel = "UPI आईडी"
    override val copyUpiIdBtn = "कॉपी करें"
    override val upiIdCopiedMsg = "UPI आईडी कॉपी की गई: %s"
    override val uploadPaymentProofHeader = "भुगतान स्क्रीनशॉट अपलोड करें / UTR नंबर दर्ज करें"
    override val uploadPaymentScreenshotBtn = "भुगतान स्क्रीनशॉट अपलोड करें"

    override val noLikesYetTitle = "अभी कोई लाइक नहीं"
    override val noLikesYetBody = "जब महाराष्ट्र के सदस्य आपकी फ्रेंड या डेटिंग प्रोफ़ाइल को लाइक करेंगे, तो वे यहाँ दिखेंगे।"
    override val noVisitorsYetTitle = "कोई हालिया प्रोफ़ाइल विज़िटर नहीं"
    override val noVisitorsYetBody = "जब सत्यापित सदस्य आपकी प्रोफ़ाइल देखेंगे, तो हाल के विज़िटर यहाँ दिखेंगे।"
    override val visitedPrefix = "देखा:"
    override val discoverLabel = "खोजें"

    override val profileThemeStyleLabel = "प्रोफ़ाइल थीम स्टाइल"
    override val profileHighlightTagsLabel = "प्रोफ़ाइल हाइलाइट टैग (अधिकतम 8)"
    override val tagPlaceholder = "यात्रा, संगीत, भोजन..."
    override val addBtn = "जोड़ें"
    override val removeBtn = "हटाएँ"
    override val additionalGalleryLabel = "अतिरिक्त गैलरी फ़ोटो (%d/5 अतिरिक्त • कुल 6)"
    override val addGalleryPhotoBtn = "गैलरी फ़ोटो जोड़ें"
    override val priorityBillingLabel = "बिलिंग"
    override val prioritySafetyLabel = "सुरक्षा"
    override val prioritySupportLabel = "प्राथमिकता सहायता"
    override val ticketSubjectLabel = "विषय"
    override val priorityTicketMessageLabel = "हमारी प्राथमिकता सहायता टीम आपकी क्या मदद कर सकती है?"
    override val yourPriorityTicketsLabel = "आपके प्राथमिकता टिकट"
    override val submitPriorityTicketBtn = "प्राथमिकता टिकट भेजें"
    override val adminReplyPrefix = "एडमिन उत्तर:"

    override val settingsControlsHeader = "गोपनीयता, सुरक्षा और नियंत्रण"
    override val settingsEditProfileTitle = "प्रोफ़ाइल संपादित करें (%s)"
    override val settingsMemberIdPrefix = "सदस्य आईडी:"
    override val settingsAccountDetailsTitle = "खाता विवरण और सत्यापन"
    override val settingsAccountDetailsSub = "व्यक्तिगत जानकारी, मोबाइल स्थिति, S Friend Group आईडी व प्राथमिकताएँ"
    override val settingsMobileVerifyStatusLabel = "मोबाइल सत्यापन"
    override val settingsChangeMobileTitle = "मोबाइल नंबर बदलें"
    override val settingsChangeMobileNote = "आपका सत्यापित मोबाइल नंबर निजी डेटा में सुरक्षित है। नया +91 मोबाइल नंबर लिंक करने के लिए एडमिन सहायता से संपर्क करें या नए Phone OTP से साइन इन करें।"
    override val settingsManagePhotosTitle = "प्रोफ़ाइल और गैलरी फ़ोटो प्रबंधित करें"
    override val settingsDatingMgmtTitle = "18+ डेटिंग प्रोफ़ाइल प्रबंधित करें"
    override val settingsFriendshipPrefTitle = "मित्रता और सामाजिक उद्देश्य"
    override val settingsUpgradePrompt = "₹%d / %d दिन में अपग्रेड करें"
    override val settingsDeactivateSub = "अपनी प्रोफ़ाइल अस्थायी रूप से छिपाएँ और साइन आउट करें"
    override val settingsDeleteSub = "खाता और प्रोफ़ाइल डेटा स्थायी रूप से हटाएँ"
    override val settingsLanguageNote = "प्राथमिक डिफ़ॉल्ट: English • पूरे ऐप में तुरंत बदलाव"
    override val settingsPrivacySubTemplate = "दृश्यता: %s • ब्लॉक (%d) • मेरा डेटा"
    override val settingsSecuritySub = "मोबाइल स्थिति, पासवर्ड, सत्र जानकारी और संदिग्ध रिपोर्ट"
    override val settingsNotificationsEnabledSub = "चालू • अलर्ट और प्रीव्यू नियंत्रित करें"
    override val settingsNotificationsPausedSub = "रुका हुआ"
    override val settingsChatSub = "रीड रिसीट्स, टाइपिंग इंडिकेटर और Wi-Fi मीडिया लोडिंग"
    override val settingsDatingSub = "18+ डेटिंग प्रोफ़ाइल, फ़िल्टर और सुरक्षा सेटिंग्स"
    override val settingsLocationCurrentPrefix = "वर्तमान ज़िला:"
    override val settingsHelpFaqTitle = "FAQ, सहायता से संपर्क और समस्या रिपोर्ट"
    override val settingsHelpFaqSub = "सहायता टिकट भेजें या एडमिन उत्तर देखें"
    override val settingsPriorityQueueUnlocked = "प्राथमिकता कतार अनलॉक है"
    override val settingsPriorityQueueLocked = "प्रीमियम सुविधा • ₹%d / %d दिन"
    override val settingsAboutAppRow = "S Friend Group के बारे में (v1.0)"
    override val settingsCommunityGuidelinesRow = "समुदाय दिशानिर्देश"
    override val settingsSafetyGuidelinesRow = "सुरक्षा दिशानिर्देश"
    override val settingsSubscriptionTermsRow = "सदस्यता और रिफंड नियम"
    override val settingsContactInfoRow = "संपर्क जानकारी"

    override val privacyProfileVisibilityLabel = "प्रोफ़ाइल दृश्यता"
    override val privacyShowOnlineLabel = "ऑनलाइन स्थिति दिखाएँ"
    override val privacyShowLastSeenLabel = "अंतिम देखा गया समय (Last Seen) दिखाएँ"
    override val privacyRecordVisitorsLabel = "दूसरों की प्रोफ़ाइल पर मेरी विज़िट दर्ज करें"
    override val privacyIncomingLikesLabel = "आने वाले लाइक की दृश्यता अनुमति दें"
    override val privacyDatingVisibleLabel = "डिस्कवरी में डेटिंग प्रोफ़ाइल सक्रिय रखें"
    override val privacyContactLockedNotice = "संपर्क गोपनीयता सुरक्षित: जब तक आप स्पष्ट स्वीकृति न दें, मोबाइल नंबर और पता कभी साझा नहीं होते।"
    override val privacyMyDataBtn = "मेरा डेटा"
    override val blockedUsersEmpty = "आपने किसी सदस्य को ब्लॉक नहीं किया है।"
    override val unblockBtn = "अनब्लॉक"
    override val securityMobileVerificationTitle = "मोबाइल सत्यापन"
    override val securityLoginInfoTitle = "लॉगिन सुरक्षा और सक्रिय सत्र"
    override val securityAuthProviderPrefix = "साइन-इन विधि:"
    override val securityActiveSessionNote = "आपका Firebase Auth सत्र इस डिवाइस पर सक्रिय है। इसे तुरंत समाप्त करने के लिए नीचे साइन आउट करें।"
    override val securityAlertsToggleLabel = "सुरक्षा और संदिग्ध लॉगिन अलर्ट"
    override val securitySignOutSessionBtn = "सक्रिय सत्र साइन आउट करें"
    override val changePwCurrentLabel = "वर्तमान पासवर्ड"
    override val changePwNewLabel = "नया पासवर्ड (कम से कम 8 अक्षर)"
    override val changePwConfirmLabel = "नए पासवर्ड की पुष्टि करें"

    override val notifFriendRequests = "मित्र अनुरोध अलर्ट"
    override val notifChatMessages = "निजी चैट संदेश अलर्ट"
    override val notifDatingLikesRequests = "डेटिंग लाइक और अनुरोध अलर्ट"
    override val notifMutualMatches = "आपसी मैच अलर्ट"
    override val notifDateInvitations = "डेट आमंत्रण अलर्ट"
    override val notifProfileActivity = "प्रोफ़ाइल विज़िट और गतिविधि अलर्ट"
    override val notifPremiumExpiry = "प्रीमियम नवीनीकरण और समाप्ति अलर्ट"
    override val notifSecurityAlerts = "सुरक्षा अलर्ट"
    override val notifPromotional = "प्रचार और नई सुविधा अलर्ट"
    override val chatReadReceiptsLabel = "रीड रिसीट्स (ब्लू टिक) भेजें"
    override val chatTypingIndicatorLabel = "टाइपिंग इंडिकेटर दिखाएँ"
    override val chatWifiMediaOnlyLabel = "केवल Wi-Fi पर चैट फ़ोटो डाउनलोड करें"

    override val locationPermissionStatusLabel = "डिवाइस लोकेशन अनुमति"
    override val locationPermissionGranted = "अनुमानित GPS अनुमति दी गई है"
    override val locationPermissionManualOnly = "केवल मैन्युअल महाराष्ट्र ज़िला चयन"
    override val locationGrantPermissionBtn = "अनुमानित लोकेशन अनुमति दें"
    override val locationSelectDistrictBtn = "महाराष्ट्र ज़िला चुनें"
    override val locationCityInputLabel = "पसंदीदा शहर / कस्बा"
    override val locationVillageInputLabel = "गाँव / क्षेत्र (वैकल्पिक)"
    override val locationMaxDistanceLabel = "अधिकतम खोज दूरी"
    override val locationApproxVisibilityNote = "गोपनीयता सुरक्षा: सटीक GPS निर्देशांक कभी सेव या साझा नहीं किए जाते। केवल ज़िला और अनुमानित दूरी उपयोग होती है।"

    override val faqTitle = "त्वरित FAQ"
    override val faqBody = "• केवल महाराष्ट्र के 18+ वयस्क सदस्यों के लिए।\n• आपसी सहमति के बिना मोबाइल नंबर और पता हमेशा गोपनीय रहते हैं।\n• S Friend Group Premium की कीमत PhonePe QR व एडमिन सत्यापन के साथ 30 दिनों के लिए ₹199 है।"
    override val unlockedTag = "अनलॉक"
    override val premiumTag = "प्रीमियम"
    override val submitTicketHeader = "सहायता / समस्या रिपोर्ट भेजें"
    override val catHelp = "सहायता"
    override val catProblem = "समस्या"
    override val catAccount = "खाता"
    override val catSecurity = "सुरक्षा"
    override val ticketMessageLabel = "अपनी समस्या या प्रश्न लिखें"
    override val recentTicketsLabel = "हाल के टिकट"
    override val sendTicketBtn = "टिकट भेजें"

    override val legalAboutBody = "${AppConstants.APP_NAME} (v1.0)\n\nकेवल महाराष्ट्र के लिए एक सम्मानजनक, सत्यापित 18+ मित्रता, रीयल-टाइम चैट और डेटिंग समुदाय।\nसंचालक: ${AppConstants.ADMIN_NAME} (${AppConstants.ADMIN_EMAIL})."
    override val legalCommunityBody = "1. सम्मानजनक व्यवहार: सभी सदस्यों से सम्मानपूर्वक व्यवहार करें। उत्पीड़न, धमकी या दुर्व्यवहार पर खाता स्थायी रूप से निलंबित कर दिया जाएगा।\n2. केवल वयस्क (18+): प्रत्येक सदस्य की आयु कम से कम 18 वर्ष होनी चाहिए।\n3. गोपनीयता और सुरक्षा: किसी से भी फ़ोन नंबर, पता या वित्तीय जानकारी साझा करने का दबाव न डालें।\n4. वास्तविक प्रोफ़ाइल: नकली पहचान और डुप्लिकेट UTR धोखाधड़ी सख्त वर्जित है।"
    override val legalSafetyBody = "1. शुरुआती बातचीत S Friend Group की नंबर-मुक्त चैट के अंदर ही रखें।\n2. पहली मुलाकात के लिए हमेशा भीड़भाड़ वाले सार्वजनिक स्थान चुनें।\n3. किसी विश्वसनीय मित्र या परिवार के सदस्य को अपनी योजना बताएं।\n4. संदिग्ध व्यवहार होने पर तुरंत Report या Block का उपयोग करें।"
    override val legalSubscriptionBody = "${AppConstants.PREMIUM_PLAN_NAME} प्लान: 30 दिनों के लिए ₹199 INR।\n\n• आपके सबमिट किए गए PhonePe UTR के एडमिन सत्यापन के बाद सदस्यता सक्रिय होती है।\n• स्वीकृति से 30 कैलेंडर दिनों तक सक्रिय रहती है और फिर स्वतः मुफ़्त प्लान पर लौटती है (कोई ऑटो-डेबिट नहीं)।\n• रिफंड नियम: अस्वीकृत या डुप्लिकेट लेनदेन की समीक्षा 7 दिनों के भीतर UTR प्रमाण के साथ सहायता केंद्र से की जा सकती है।"
    override val legalContactBody = "प्रशासक: ${AppConstants.ADMIN_NAME}\nआधिकारिक सहायता ईमेल: ${AppConstants.ADMIN_EMAIL}\nक्षेत्र: ${AppConstants.TARGET_STATE}, भारत\nप्राथमिकता सहायता के लिए सक्रिय प्रीमियम सदस्य सीधे ऐप से Priority Support टिकट भेज सकते हैं।"

    override val adminPaymentQueueTitle = "PhonePe प्रीमियम भुगतान अनुरोध"
    override val adminPaymentQueueEmpty = "अभी तक कोई PhonePe प्रीमियम भुगतान सत्यापन अनुरोध नहीं है।"
    override val adminPayerNamePrefix = "भुगतानकर्ता:"
    override val adminNoteLabel = "नोट:"
    override val adminApproveDaysBtn = "स्वीकृत (%dd)"
    override val adminUnderReviewBtn = "समीक्षाधीन"
    override val adminSupportTicketsTitle = "सहायता व प्राथमिकता प्रीमियम टिकट"
    override val adminNoSupportTickets = "कोई खुला सहायता टिकट नहीं है।"
    override val adminRespondResolveBtn = "उत्तर दें / हल करें"
    override val adminApprovePremiumTitle = "प्रीमियम सदस्यता स्वीकृत करें"
    override val adminUnderReviewTitle = "भुगतान समीक्षाधीन चिह्नित करें"
    override val adminRejectPaymentTitle = "भुगतान अनुरोध अस्वीकार करें"
    override val adminVerificationNotesLabel = "एडमिन सत्यापन नोट्स"
    override val adminRespondTicketTitle = "टिकट का उत्तर दें"
    override val adminReplyLabel = "एडमिन उत्तर"
    override val adminInProgressBtn = "प्रगति पर"
    override val adminResolveBtn = "हल करें"
}
