package com.example.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.data.model.ChatInboxItem
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.ChatRepository
import com.example.domain.ChatSecurityHelper
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.abs

@Composable
fun ChatInboxScreen(
    currentProfile: PublicProfile,
    onOpenConversation: (conversationId: String, otherUid: String) -> Unit,
    onNavigateToDiscover: () -> Unit
) {
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUid = currentProfile.userId.ifBlank { currentProfile.id }
    val myDisplayId = currentProfile.displayUserId.ifBlank { AppConstants.generateDisplayUserId(currentUid) }

    val viewModel: ChatInboxViewModel = viewModel(
        key = "chat_inbox_$currentUid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ChatInboxViewModel(
                    repository = ChatRepository(db),
                    currentUserId = currentUid
                )
            }
        }
    )

    val inboxState by viewModel.inboxState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val unreadOnly by viewModel.unreadOnly.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val foundMember by viewModel.foundMemberById.collectAsStateWithLifecycle()
    val idLookupError by viewModel.idLookupError.collectAsStateWithLifecycle()
    val isLookingUpId by viewModel.isLookingUpId.collectAsStateWithLifecycle()

    var showFindByIdDialog by remember { mutableStateOf(false) }

    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it.message)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top Header with S Friend Group ID & Find-by-ID Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.chatInboxTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${strings.chatMySfgIdLabel}: $myDisplayId",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        viewModel.clearIdLookup()
                        showFindByIdDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("chat_find_by_id_button")
                ) {
                    Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.chatFindByIdAction, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Search Bar & All/Unread Filter Chips
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text(strings.chatSearchPlaceholder) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("chat_inbox_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { viewModel.setUnreadOnly(false) },
                        label = { Text(strings.chatFilterAll) },
                        modifier = Modifier.testTag("chat_filter_all")
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { viewModel.setUnreadOnly(true) },
                        label = { Text(strings.chatFilterUnread) },
                        modifier = Modifier.testTag("chat_filter_unread")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "No Phone Exposed",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            when (val state = inboxState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is UiState.Success -> {
                    val allItems = state.data
                    val incomingRequests = allItems.filter { it.isIncomingRequest }
                    val regularChats = allItems.filterNot { it.isIncomingRequest }

                    if (allItems.isEmpty()) {
                        EmptyChatInboxState(
                            onDiscoverClick = onNavigateToDiscover,
                            onFindByIdClick = {
                                viewModel.clearIdLookup()
                                showFindByIdDialog = true
                            }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (incomingRequests.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "${strings.chatPendingRequestsTitle} (${incomingRequests.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SaffronGold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }
                                items(
                                    incomingRequests,
                                    key = { "req_${it.conversation.conversationId.ifBlank { it.conversation.id }}" }
                                ) { reqItem ->
                                    IncomingChatRequestCard(
                                        item = reqItem,
                                        busy = busy,
                                        onAccept = {
                                            viewModel.acceptRequest(reqItem, currentProfile) { cid ->
                                                onOpenConversation(cid, reqItem.otherUid)
                                            }
                                        },
                                        onDecline = { viewModel.declineRequest(reqItem) }
                                    )
                                }
                            }

                            items(
                                regularChats,
                                key = { it.conversation.conversationId.ifBlank { it.conversation.id } }
                            ) { item ->
                                ConversationInboxRow(
                                    item = item,
                                    onClick = {
                                        val cid = item.conversation.conversationId.ifBlank { item.conversation.id }
                                        onOpenConversation(cid, item.otherUid)
                                    }
                                )
                            }

                            item { Spacer(Modifier.height(14.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showFindByIdDialog) {
        FindMemberByIdDialog(
            myDisplayId = myDisplayId,
            isSearching = isLookingUpId,
            foundMember = foundMember,
            errorMessage = idLookupError,
            busy = busy,
            onSearch = viewModel::searchBySfgId,
            onStartChat = { member ->
                viewModel.openConversationWithMember(currentProfile, member) { conv ->
                    showFindByIdDialog = false
                    val cid = conv.conversationId.ifBlank { conv.id }
                    onOpenConversation(cid, member.userId.ifBlank { member.id })
                }
            },
            onDismiss = { showFindByIdDialog = false }
        )
    }
}

@Composable
private fun IncomingChatRequestCard(
    item: ChatInboxItem,
    busy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatar(
                    displayName = item.otherName,
                    photoUri = item.otherPhotoUri,
                    photoVisible = true,
                    colorIndex = abs(item.otherUid.hashCode()) % 8,
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.otherName}, ${item.otherAge}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.otherCity} • ${item.otherDisplayId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDecline,
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_req_decline_${item.otherUid}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.chatDeclineRequest)
                }
                Button(
                    onClick = onAccept,
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_req_accept_${item.otherUid}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.chatAcceptRequest, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ConversationInboxRow(
    item: ChatInboxItem,
    onClick: () -> Unit
) {
    val timeText = remember(item.conversation.lastMessageAt, item.conversation.updatedAt) {
        val date = (item.conversation.lastMessageAt ?: item.conversation.updatedAt)?.toDate()
        ChatSecurityHelper.formatInboxTime(date)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_inbox_row_${item.otherUid}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                MemberAvatar(
                    displayName = item.otherName,
                    photoUri = item.otherPhotoUri,
                    photoVisible = true,
                    colorIndex = abs(item.otherUid.hashCode()) % 8,
                    size = 54.dp
                )
                if (item.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.otherName}, ${item.otherAge}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (item.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.unreadCount > 0) SaffronGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (item.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOf(item.otherCity, item.otherDisplayId).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (item.isOutgoingRequest) {
                            "Pending chat request..."
                        } else {
                            item.conversation.lastMessagePreview.ifBlank { "Start messaging..." }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.unreadCount > 0) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (item.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.isMuted) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = "Muted",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (item.unreadCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = SaffronGold
                            ) {
                                Text(
                                    text = if (item.unreadCount > 99) "99+" else item.unreadCount.toString(),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1F1229),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatInboxState(
    onDiscoverClick: () -> Unit,
    onFindByIdClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ChatBubbleOutline,
                    contentDescription = null,
                    tint = SaffronGold,
                    modifier = Modifier.size(54.dp)
                )
                Text(
                    text = strings.chatEmptyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.chatEmptyBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onFindByIdClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.chatFindByIdAction)
                    }
                    Button(
                        onClick = onDiscoverClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.navDiscover)
                    }
                }
            }
        }
    }
}
