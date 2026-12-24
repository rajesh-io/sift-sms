package com.sift.sms.ui.screens.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.sms.SmsRoleHelper
import com.sift.sms.ui.components.CategoryFilterStrip
import com.sift.sms.ui.components.ConfirmActionDialog
import com.sift.sms.ui.components.ConversationRow
import com.sift.sms.ui.components.EmptyStateView
import com.sift.sms.ui.components.LoadingSkeletonList
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InboxUiState(
    val conversations: List<Conversation> = emptyList(),
    val selectedCategory: SmsCategory? = null,
    val selectedThreadIds: Set<Long> = emptySet(),
    val unreadByCategory: Map<SmsCategory, Int> = emptyMap(),
    val totalUnread: Int = 0,
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val isDefaultSmsApp: Boolean = true,
    val hasReadPermission: Boolean = true
)

@HiltViewModel
class InboxViewModel @Inject constructor(
    private val repository: SmsRepository,
    private val roleHelper: SmsRoleHelper
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<SmsCategory?>(null)
    private val selectedThreadIds = MutableStateFlow<Set<Long>>(emptySet())
    private val isSyncing = MutableStateFlow(false)

    val uiState: StateFlow<InboxUiState> = combine(
        repository.observeInboxConversations(),
        selectedCategory,
        selectedThreadIds,
        isSyncing
    ) { all, cat, selected, syncing ->
        val filtered = if (cat == null) all else all.filter { it.category == cat }
        val unreadByCat = all.filter { it.unreadCount > 0 }.groupingBy { it.category }.eachCount()
        InboxUiState(
            conversations = filtered,
            selectedCategory = cat,
            selectedThreadIds = selected,
            unreadByCategory = unreadByCat,
            totalUnread = all.count { it.unreadCount > 0 },
            isLoading = false,
            isSyncing = syncing,
            isDefaultSmsApp = roleHelper.isDefaultSmsApp(),
            hasReadPermission = roleHelper.hasReadSmsPermission()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InboxUiState())

    fun selectCategory(category: SmsCategory?) {
        selectedCategory.value = category
    }

    fun toggleSelection(threadId: Long) {
        selectedThreadIds.update { current ->
            if (threadId in current) current - threadId else current + threadId
        }
    }

    fun clearSelection() {
        selectedThreadIds.value = emptySet()
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                repository.syncMessages(incremental = true)
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun archiveSelected() {
        val ids = selectedThreadIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.setArchived(ids, true) }
    }

    fun archiveConversation(threadId: Long) {
        viewModelScope.launch { repository.setArchived(listOf(threadId), true) }
    }

    fun restoreConversation(threadId: Long) {
        viewModelScope.launch { repository.setArchived(listOf(threadId), false) }
    }

    fun markSelectedRead() {
        val ids = selectedThreadIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.markConversationsRead(ids) }
    }

    fun deleteSelected() {
        val ids = selectedThreadIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.deleteConversations(ids) }
    }

    fun deleteConversation(threadId: Long) {
        viewModelScope.launch { repository.deleteConversations(listOf(threadId)) }
    }

    fun deleteAllPromotions(onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val count = repository.deleteAllInCategory(SmsCategory.PROMOTIONS)
            onDone(count)
        }
    }

    fun loadSampleMessages() {
        viewModelScope.launch { repository.seedSampleMessagesIfEmpty() }
    }
}

@Composable
fun InboxScreen(
    onOpenConversation: (Long) -> Unit,
    onNewMessage: () -> Unit,
    onOpenArchived: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSpam: () -> Unit,
    onRequestDefaultSms: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: InboxViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var showOverflow by remember { mutableStateOf(false) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var pendingDeleteSingle by remember { mutableStateOf<Conversation?>(null) }
    var confirmDeletePromos by remember { mutableStateOf(false) }

    val inSelectionMode = state.selectedThreadIds.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Header or contextual bulk action bar
        if (inSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::clearSelection) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close selection")
                }
                Text(
                    text = "${state.selectedThreadIds.size}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::markSelectedRead) {
                    Icon(Icons.Rounded.MarkEmailRead, contentDescription = "Mark read")
                }
                IconButton(onClick = viewModel::archiveSelected) {
                    Icon(Icons.Rounded.Archive, contentDescription = "Archive")
                }
                IconButton(onClick = { confirmDeleteSelected = true }) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SiftSpacing.md,
                        end = 8.dp,
                        top = SiftSpacing.md,
                        bottom = SiftSpacing.xs
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "sift",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    if (state.totalUnread > 0) {
                        Text(
                            text = "${state.totalUnread} unread",
                            style = MaterialTheme.typography.bodySmall,
                            color = SiftTheme.colors.mutedText
                        )
                    }
                }

                IconButton(onClick = onNewMessage) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "New message",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box {
                    IconButton(onClick = { showOverflow = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflow,
                        onDismissRequest = { showOverflow = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Starred messages") },
                            leadingIcon = { Icon(Icons.Rounded.Star, null) },
                            onClick = { showOverflow = false; onOpenStarred() }
                        )
                        DropdownMenuItem(
                            text = { Text("Archived") },
                            leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                            onClick = { showOverflow = false; onOpenArchived() }
                        )
                        DropdownMenuItem(
                            text = { Text("Recently deleted") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                            onClick = { showOverflow = false; onOpenTrash() }
                        )
                        DropdownMenuItem(
                            text = { Text("Spam & blocked") },
                            leadingIcon = { Icon(Icons.Rounded.Report, null) },
                            onClick = { showOverflow = false; onOpenSpam() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (state.isSyncing) "Syncing..." else "Sync messages") },
                            leadingIcon = { Icon(Icons.Rounded.Sync, null) },
                            onClick = { showOverflow = false; viewModel.syncNow() }
                        )
                    }
                }
            }
        }

        // Subtle banner if not default SMS app
        AnimatedVisibility(
            visible = !state.isDefaultSmsApp && !inSelectionMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SiftSpacing.md, vertical = 6.dp)
                    .clickable(onClick = onRequestDefaultSms),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Set Sift as default SMS app for full features",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Category Filter Strip
        CategoryFilterStrip(
            selectedCategory = state.selectedCategory,
            onSelectCategory = viewModel::selectCategory,
            unreadByCategory = state.unreadByCategory,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Bulk delete bar when viewing Promotions
        AnimatedVisibility(
            visible = !inSelectionMode &&
                state.selectedCategory == SmsCategory.PROMOTIONS &&
                state.conversations.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SiftSpacing.md, vertical = 4.dp)
                    .clickable { confirmDeletePromos = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${state.conversations.size} promotional conversation(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Delete all",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        when {
            state.isLoading -> LoadingSkeletonList()
            state.conversations.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.Inbox,
                    title = if (state.selectedCategory == null) "Your inbox is clear" else "No ${state.selectedCategory?.displayName?.lowercase()} messages",
                    subtitle = if (state.selectedCategory == null) {
                        "New messages will appear here, sorted automatically on your device."
                    } else {
                        "Try switching to another category or All messages."
                    },
                    actionLabel = if (state.selectedCategory == null) "Load sample messages" else "Show all",
                    onAction = {
                        if (state.selectedCategory == null) viewModel.loadSampleMessages()
                        else viewModel.selectCategory(null)
                    }
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(
                        items = state.conversations,
                        key = { it.threadId }
                    ) { conversation ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        viewModel.archiveConversation(conversation.threadId)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Archived ${conversation.displayName}",
                                                actionLabel = "Undo"
                                            )
                                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                viewModel.restoreConversation(conversation.threadId)
                                            }
                                        }
                                        true
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        pendingDeleteSingle = conversation
                                        false
                                    }
                                    SwipeToDismissBoxValue.Settled -> false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = !inSelectionMode,
                            enableDismissFromEndToStart = !inSelectionMode,
                            backgroundContent = {
                                val direction = dismissState.dismissDirection
                                val bgColor = when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                    SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.background
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(bgColor)
                                        .padding(horizontal = SiftSpacing.lg),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                        Arrangement.Start
                                    } else {
                                        Arrangement.End
                                    }
                                ) {
                                    if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                        Icon(
                                            Icons.Rounded.Archive,
                                            contentDescription = "Archive",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        ) {
                            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                                ConversationRow(
                                    conversation = conversation,
                                    isSelected = conversation.threadId in state.selectedThreadIds,
                                    showCategoryTag = state.selectedCategory == null,
                                    onClick = {
                                        if (inSelectionMode) {
                                            viewModel.toggleSelection(conversation.threadId)
                                        } else {
                                            onOpenConversation(conversation.threadId)
                                        }
                                    },
                                    onLongClick = { viewModel.toggleSelection(conversation.threadId) },
                                    onCopyOtp = { otp ->
                                        clipboard.setText(AnnotatedString(otp))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("OTP $otp copied")
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 74.dp, end = SiftSpacing.md),
                                    thickness = 0.5.dp,
                                    color = SiftTheme.colors.hairline
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (!inSelectionMode) {
        androidx.compose.material3.FloatingActionButton(
            onClick = onNewMessage,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "New message",
                modifier = Modifier.size(24.dp)
            )
        }
    }
    } // end Box

    if (confirmDeleteSelected) {
        ConfirmActionDialog(
            title = "Move ${state.selectedThreadIds.size} conversation(s) to Trash?",
            message = "They will stay in Recently deleted for 30 days before permanent removal.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                confirmDeleteSelected = false
                viewModel.deleteSelected()
            },
            onDismiss = { confirmDeleteSelected = false }
        )
    }

    pendingDeleteSingle?.let { target ->
        ConfirmActionDialog(
            title = "Move conversation to Trash?",
            message = "Messages with ${target.displayName} will stay in Recently deleted for 30 days.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                pendingDeleteSingle = null
                viewModel.deleteConversation(target.threadId)
            },
            onDismiss = { pendingDeleteSingle = null }
        )
    }

    if (confirmDeletePromos) {
        ConfirmActionDialog(
            title = "Move all promotional SMS to Trash?",
            message = "All ${state.conversations.size} promotional conversations will move to Recently deleted for 30 days.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                confirmDeletePromos = false
                viewModel.deleteAllPromotions { deleted ->
                    scope.launch {
                        snackbarHostState.showSnackbar("Moved $deleted promotional conversation(s) to Trash")
                    }
                }
            },
            onDismiss = { confirmDeletePromos = false }
        )
    }
}
