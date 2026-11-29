package com.example.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.config.SettingsPrefsStore
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.ChatMessage
import com.example.data.model.ContactShareStatus
import com.example.data.model.ConversationStatus
import com.example.data.model.DeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.PendingOutgoingMessage
import com.example.data.model.PendingSendState
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivateUserData
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.ChatRepository
import com.example.domain.ChatSecurityHelper
import com.example.ui.components.MemberAvatar
import com.example.ui.premium.PremiumBadgeChip
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date
import kotlin.math.abs

private val QUICK_EMOJIS = listOf(
    "🙏", "😊", "❤️", "😂", "🔥", "👍", "🌸", "🎉",
    "😍", "🤝", "☕", "🌅", "✨", "🙌", "😎", "🥳",
    "💐", "🫶", "🤗", "💬"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    conversationId: String,
    otherUserId: String,
    currentProfile: PublicProfile,
    privateData: PrivateUserData?,
    selectedLanguage: AppLanguage,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenLockedFeature: (PremiumFeatureId) -> Unit = { onOpenPremium() }
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val prefsStore = remember(context) { SettingsPrefsStore(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUid = currentProfile.userId.ifBlank { currentProfile.id }

    val viewModel: ChatRoomViewModel = viewModel(
        key = "chat_room_${currentUid}_$conversationId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ChatRoomViewModel(
                    repository = ChatRepository(db),
                    conversationId = conversationId,
                    currentUserId = currentUid,
                    otherUserId = otherUserId
                )
            }
        }
    )

    val conversationState by viewModel.conversationState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingMessages by viewModel.pendingMessages.collectAsStateWithLifecycle()
    val chatSettings by viewModel.chatSettingsState.collectAsStateWithLifecycle()
    val otherPresence by viewModel.otherPresenceState.collectAsStateWithLifecycle()
    val otherProfile by viewModel.otherProfile.collectAsStateWithLifecycle()
    val contactShareRequests by viewModel.contactSharingRequests.collectAsStateWithLifecycle()
    val hasMoreOlder by viewModel.hasMoreOlder.collectAsStateWithLifecycle()
    val loadingOlder by viewModel.loadingOlder.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()

    val conversation = (conversationState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val otherName = conversation?.otherDisplayName(currentUid) ?: otherProfile?.displayName ?: "Member"
    val otherPhotoUri = conversation?.otherPhotoUri(currentUid) ?: otherProfile?.photoUri
    val isMuted = chatSettings?.muted == true
    val isOtherTyping = conversation?.isOtherTyping(currentUid) == true
    val isConversationActive = conversation?.status == ConversationStatus.ACTIVE.code
    val isPendingIncoming = conversation?.status == ConversationStatus.PENDING_REQUEST.code &&
        conversation.initiatedBy != currentUid
    val isPendingOutgoing = conversation?.status == ConversationStatus.PENDING_REQUEST.code &&
        conversation.initiatedBy == currentUid

    var messageText by remember { mutableStateOf("") }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showContactShareDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportedMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showDeleteChatDialog by remember { mutableStateOf(false) }
    var messageActionTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var fullScreenImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    val listState = rememberLazyListState()

    // Zero-permission Android Photo Picker for secure image sharing
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && conversation != null && isConversationActive) {
            viewModel.sendImageMessage(
                context = context,
                conversation = conversation,
                currentProfile = currentProfile,
                imageUri = uri,
                caption = messageText.trim()
            )
            messageText = ""
            showEmojiTray = false
        }
    }

    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it.message)
            viewModel.clearBanner()
        }
    }

    // Mark incoming messages as Delivered & Read automatically while viewing chat
    LaunchedEffect(conversation?.id, messages.size) {
        if (conversation != null && isConversationActive && prefsStore.isReadReceiptsEnabled()) {
            viewModel.markMessagesAsRead(conversation, messages)
        }
    }

    // Auto-scroll to latest message when new messages arrive
    LaunchedEffect(messages.size, pendingMessages.size) {
        val total = messages.size + pendingMessages.size
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    // Clear typing state when leaving the chat room
    DisposableEffect(conversation?.id) {
        onDispose {
            viewModel.stopTyping(conversation)
        }
    }

    val statusSubtitle = when {
        isOtherTyping -> strings.chatTypingNow
        otherPresence != null && otherPresence!!.onlineStatusVisible && otherPresence!!.online -> strings.chatOnlineNow
        otherPresence != null && otherPresence!!.onlineStatusVisible && otherPresence!!.lastSeenAt != null ->
            "${strings.chatLastSeenPrefix} ${ChatSecurityHelper.formatInboxTime(otherPresence!!.lastSeenAt?.toDate())}"
        else -> strings.chatStatusHidden
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_room_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { if (otherProfile != null) showProfileDialog = true }
                            .padding(vertical = 4.dp)
                    ) {
                        Box {
                            MemberAvatar(
                                displayName = otherName,
                                photoUri = otherPhotoUri,
                                photoVisible = true,
                                colorIndex = abs(otherUserId.hashCode()) % 8,
                                size = 40.dp
                            )
                            if (otherPresence?.online == true && otherPresence?.onlineStatusVisible == true) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(SuccessGreen)
                                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = otherName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (otherProfile?.premiumActive == true) {
                                    PremiumBadgeChip(compact = true)
                                }
                            }
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isOtherTyping -> SaffronGold
                                    otherPresence?.online == true && otherPresence?.onlineStatusVisible == true -> SuccessGreen
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("chat_room_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Chat options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (otherProfile != null) {
                                DropdownMenuItem(
                                    text = { Text(strings.chatMenuViewProfile) },
                                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showProfileDialog = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.chatMenuContactShare) },
                                leadingIcon = { Icon(Icons.Filled.ContactPhone, contentDescription = null, tint = WarmAmber) },
                                onClick = {
                                    showMenu = false
                                    val hasActiveShare = contactShareRequests.any {
                                        it.status == ContactShareStatus.PENDING.code || it.status == ContactShareStatus.APPROVED.code
                                    }
                                    if (!hasActiveShare && !PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.CONTACT_SHARING_REQUEST.id)) {
                                        onOpenLockedFeature(PremiumFeatureId.CONTACT_SHARING_REQUEST)
                                    } else {
                                        showContactShareDialog = true
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isMuted) strings.chatMenuUnmute else strings.chatMenuMute) },
                                leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    viewModel.toggleMute()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.chatMenuClearHistory) },
                                leadingIcon = { Icon(Icons.Filled.CleaningServices, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showClearDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.chatMenuDeleteChat) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showDeleteChatDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.chatMenuReportUser, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    reportedMessageTarget = null
                                    showReportDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.chatMenuBlockUser, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    showBlockDialog = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Privacy Protection Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.chatPrivacyHeaderNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Mutual-Consent Contact Share Banner (if any)
            val activeShare = contactShareRequests.firstOrNull {
                it.status == ContactShareStatus.PENDING.code || it.status == ContactShareStatus.APPROVED.code
            }
            if (activeShare != null) {
                Surface(
                    color = if (activeShare.status == ContactShareStatus.APPROVED.code) {
                        SuccessGreen.copy(alpha = 0.16f)
                    } else {
                        WarmAmber.copy(alpha = 0.16f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showContactShareDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContactPhone,
                                contentDescription = null,
                                tint = if (activeShare.status == ContactShareStatus.APPROVED.code) SuccessGreen else WarmAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (activeShare.status == ContactShareStatus.APPROVED.code) {
                                    "Mutual contact sharing active — tap to view or revoke"
                                } else if (activeShare.requesterUid == currentUid) {
                                    "Contact sharing request pending $otherName's consent"
                                } else {
                                    "$otherName requested mutual contact sharing — tap to respond"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Pending Incoming / Outgoing Request Banner
            if (isPendingIncoming) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$otherName wants to message you privately.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.declinePendingConversation(onBack) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.chatDeclineRequest) }
                            Button(
                                onClick = { viewModel.acceptPendingConversation(currentProfile) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.chatAcceptRequest) }
                        }
                    }
                }
            } else if (isPendingOutgoing) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.chatWaitingApprovalBanner,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Messages List with Pagination + Date Separators
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (messagesState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (messagesState as UiState.Error).message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    is UiState.Success -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("chat_messages_list"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Load Older Messages Cursor Pagination Button
                            if (hasMoreOlder && messages.size >= ChatRepository.DEFAULT_PAGE_SIZE) {
                                item(key = "load_older_header") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (loadingOlder) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        } else {
                                            TextButton(
                                                onClick = { viewModel.loadOlderMessages(messages) },
                                                modifier = Modifier.testTag("chat_load_older_button")
                                            ) {
                                                Text(strings.chatLoadOlderMessages)
                                            }
                                        }
                                    }
                                }
                            }

                            items(
                                count = messages.size,
                                key = { idx ->
                                    val m = messages[idx]
                                    m.messageId.ifBlank { m.id.ifBlank { "msg_$idx" } }
                                }
                            ) { index ->
                                val msg = messages[index]
                                val msgDate = msg.createdAt?.toDate() ?: Date()
                                val prevDate = if (index > 0) messages[index - 1].createdAt?.toDate() else null
                                val showSeparator = index == 0 ||
                                    ChatSecurityHelper.dayBucketKey(msgDate) != ChatSecurityHelper.dayBucketKey(prevDate)

                                if (showSeparator) {
                                    DateSeparatorPill(ChatSecurityHelper.formatDateSeparator(msgDate))
                                }

                                val isMine = msg.senderId == currentUid
                                ChatMessageBubble(
                                    message = msg,
                                    isMine = isMine,
                                    deletedLabel = strings.chatMessageDeletedLabel,
                                    onImageClick = { url -> fullScreenImage = url to msg.text },
                                    onLongPress = {
                                        if (!msg.deletedBySender) {
                                            messageActionTarget = msg
                                        }
                                    }
                                )
                            }

                            // Optimistic Pending / Failed Outgoing Messages with Tap-to-Retry
                            items(pendingMessages, key = { "pending_${it.clientMessageId}" }) { pending ->
                                PendingOutgoingBubble(
                                    pending = pending,
                                    retryLabel = strings.chatRetrySend,
                                    onRetry = {
                                        if (conversation != null) {
                                            if (pending.type == MessageType.IMAGE && pending.localImageUri != null) {
                                                viewModel.sendImageMessage(
                                                    context = context,
                                                    conversation = conversation,
                                                    currentProfile = currentProfile,
                                                    imageUri = Uri.parse(pending.localImageUri),
                                                    caption = pending.text,
                                                    retryClientId = pending.clientMessageId
                                                )
                                            } else {
                                                viewModel.sendTextMessage(
                                                    conversation = conversation,
                                                    currentProfile = currentProfile,
                                                    rawText = pending.text,
                                                    retryClientId = pending.clientMessageId
                                                )
                                            }
                                        }
                                    },
                                    onDismiss = { viewModel.dismissFailedPendingMessage(pending.clientMessageId) }
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Quick Emoji Tray
            if (showEmojiTray && isConversationActive) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(QUICK_EMOJIS) { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable {
                                        messageText += emoji
                                        if (prefsStore.isTypingIndicatorsEnabled()) {
                                            viewModel.onTypingChanged(conversation, messageText.isNotBlank())
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Message Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showEmojiTray = !showEmojiTray },
                        enabled = isConversationActive,
                        modifier = Modifier.testTag("chat_emoji_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEmotions,
                            contentDescription = "Emoji picker",
                            tint = if (showEmojiTray) SaffronGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = isConversationActive,
                        modifier = Modifier.testTag("chat_attach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Share photo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { updated ->
                            messageText = updated.take(ChatSecurityHelper.MAX_MESSAGE_LENGTH)
                            if (prefsStore.isTypingIndicatorsEnabled()) {
                                viewModel.onTypingChanged(conversation, messageText.isNotBlank())
                            }
                        },
                        placeholder = { Text(strings.chatTypeMessageHint) },
                        enabled = isConversationActive,
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    FilledIconButton(
                        onClick = {
                            val toSend = messageText
                            if (conversation != null && toSend.isNotBlank()) {
                                messageText = ""
                                showEmojiTray = false
                                viewModel.stopTyping(conversation)
                                viewModel.sendTextMessage(conversation, currentProfile, toSend)
                            }
                        },
                        enabled = isConversationActive && messageText.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = SaffronGold,
                            contentColor = DeepPlum
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }

    // Message Long-Press Action Dialog (Delete Own Message OR Report Received Message)
    messageActionTarget?.let { targetMsg ->
        val isOwn = targetMsg.senderId == currentUid
        AlertDialog(
            onDismissRequest = { messageActionTarget = null },
            title = { Text(if (isOwn) strings.chatDeleteMyMessage else strings.discoverReportUser) },
            text = {
                Text(
                    if (isOwn) "This will remove your message content from this conversation."
                    else "Report this message to S Friend Group safety moderation?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val msg = targetMsg
                        messageActionTarget = null
                        if (isOwn) {
                            viewModel.deleteOwnMessage(msg.messageId.ifBlank { msg.id })
                        } else {
                            reportedMessageTarget = msg
                            showReportDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        imageVector = if (isOwn) Icons.Filled.Delete else Icons.Filled.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isOwn) strings.chatDeleteMyMessage else strings.discoverReportUser)
                }
            },
            dismissButton = {
                TextButton(onClick = { messageActionTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showProfileDialog && otherProfile != null) {
        ChatMemberQuickProfileDialog(
            profile = otherProfile!!,
            selectedLanguage = selectedLanguage,
            onDismiss = { showProfileDialog = false }
        )
    }

    if (showContactShareDialog) {
        val canInitiateContactShare = PremiumAccessManager.checkFeatureAccess(
            PremiumFeatureId.CONTACT_SHARING_REQUEST.id
        )
        MutualConsentContactShareDialog(
            currentUserId = currentUid,
            isPremium = canInitiateContactShare,
            defaultOwnMobile = privateData?.mobileNumber.orEmpty(),
            activeRequests = contactShareRequests,
            otherName = otherName,
            busy = busy,
            onOpenPremium = {
                showContactShareDialog = false
                onOpenLockedFeature(PremiumFeatureId.CONTACT_SHARING_REQUEST)
            },
            onRequestShare = { field, contact ->
                viewModel.requestContactSharing(currentProfile, field, contact)
            },
            onApproveRequest = { req, ownContact ->
                viewModel.approveContactSharing(req, currentProfile.displayName, ownContact)
            },
            onDeclineRequest = viewModel::declineContactSharing,
            onRevokeRequest = viewModel::revokeContactSharing,
            onDismiss = { showContactShareDialog = false }
        )
    }

    if (showReportDialog) {
        ChatReportDialog(
            memberName = otherName,
            selectedLanguage = selectedLanguage,
            busy = busy,
            onSubmit = { reason, details ->
                viewModel.reportChatOrMessage(
                    reportedDisplayName = otherName,
                    reason = reason,
                    details = details,
                    reportedMessage = reportedMessageTarget
                )
                showReportDialog = false
                reportedMessageTarget = null
            },
            onDismiss = {
                showReportDialog = false
                reportedMessageTarget = null
            }
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text(strings.discoverBlockConfirmTitle) },
            text = { Text(strings.discoverBlockConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockDialog = false
                        viewModel.blockUser(otherName, onBlocked = onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("chat_confirm_block_btn")
                ) { Text(strings.discoverBlockUser) }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(strings.chatMenuClearHistory) },
            text = { Text("Clear all older messages from your view of this conversation?") },
            confirmButton = {
                Button(onClick = {
                    showClearDialog = false
                    viewModel.clearChatHistory()
                }) { Text(strings.chatMenuClearHistory) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDeleteChatDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteChatDialog = false },
            title = { Text(strings.chatMenuDeleteChat) },
            text = { Text("Remove this chat from your inbox and clear history on your side?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteChatDialog = false
                        viewModel.deleteChatFromInbox(onDeleted = onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(strings.chatMenuDeleteChat) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChatDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    fullScreenImage?.let { (url, caption) ->
        FullScreenImageDialog(
            imageUrl = url,
            caption = caption,
            onDismiss = { fullScreenImage = null }
        )
    }
}

@Composable
private fun DateSeparatorPill(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    deletedLabel: String,
    onImageClick: (String) -> Unit,
    onLongPress: () -> Unit
) {
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )
    val bubbleColor = if (isMine) RoyalPlum else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val metaColor = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val timeText = remember(message.createdAt) {
        ChatSecurityHelper.formatChatTime(message.createdAt?.toDate())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleColor,
            tonalElevation = if (isMine) 0.dp else 2.dp,
            modifier = Modifier
                .widthIn(min = 76.dp, max = 290.dp)
                .combinedClickable(
                    onClick = {
                        if (!message.deletedBySender && message.type == MessageType.IMAGE.code && message.mediaUrl.isNotBlank()) {
                            onImageClick(message.mediaUrl)
                        }
                    },
                    onLongClick = onLongPress
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (message.deletedBySender) {
                    Text(
                        text = deletedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = metaColor
                    )
                } else {
                    if (message.type == MessageType.IMAGE.code && message.mediaUrl.isNotBlank()) {
                        AsyncImage(
                            model = message.mediaUrl,
                            contentDescription = message.text.ifBlank { "Shared image" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    if (message.text.isNotBlank()) {
                        val isEmojiOnly = message.type == MessageType.EMOJI.code
                        Text(
                            text = message.text,
                            style = if (isEmojiOnly) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = textColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor,
                        fontSize = 10.sp
                    )
                    if (isMine && !message.deletedBySender) {
                        val delivery = DeliveryStatus.fromCode(message.status)
                        val tickIcon = if (delivery == DeliveryStatus.SENT) Icons.Filled.Done else Icons.Filled.DoneAll
                        val tickTint = if (delivery == DeliveryStatus.READ) Color(0xFF4FC3F7) else metaColor
                        Icon(
                            imageVector = tickIcon,
                            contentDescription = delivery.code,
                            tint = tickTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingOutgoingBubble(
    pending: PendingOutgoingMessage,
    retryLabel: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
            color = if (pending.state == PendingSendState.FAILED) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                RoyalPlum.copy(alpha = 0.72f)
            },
            modifier = Modifier
                .widthIn(min = 90.dp, max = 280.dp)
                .clickable(enabled = pending.state == PendingSendState.FAILED) { onRetry() }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (pending.type == MessageType.IMAGE) {
                    Text(
                        text = if (pending.state == PendingSendState.SENDING) "Uploading photo..." else "Photo upload failed",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pending.state == PendingSendState.FAILED) MaterialTheme.colorScheme.onErrorContainer else Color.White
                    )
                }
                if (pending.text.isNotBlank()) {
                    Text(
                        text = pending.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pending.state == PendingSendState.FAILED) MaterialTheme.colorScheme.onErrorContainer else Color.White
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pending.state == PendingSendState.SENDING) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Sending",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Failed",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = retryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Dismiss",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.clickable { onDismiss() }
                        )
                    }
                }
            }
        }
    }
}
