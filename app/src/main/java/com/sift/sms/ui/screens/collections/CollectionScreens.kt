package com.sift.sms.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.R
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.BlockedSender
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.SmsMessage
import com.sift.sms.sms.ContactsResolver
import com.sift.sms.ui.components.ConfirmActionDialog
import com.sift.sms.ui.components.ConversationRow
import com.sift.sms.ui.components.DateFormatters
import com.sift.sms.ui.components.EmptyStateView
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val repository: SmsRepository,
    val contactsResolver: ContactsResolver
) : ViewModel() {
    val starred: StateFlow<List<SmsMessage>> = repository.observeStarredMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archived: StateFlow<List<Conversation>> = repository.observeArchivedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val spam: StateFlow<List<Conversation>> = repository.observeSpamConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blocked: StateFlow<List<BlockedSender>> = repository.observeBlockedSenders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashed: StateFlow<List<Conversation>> = repository.observeTrashedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedMessages: StateFlow<List<SmsMessage>> = repository.observeTrashedMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { repository.purgeExpiredTrash() }
    }

    fun resolveDisplayName(address: String): String =
        contactsResolver.resolve(address).displayName

    fun unstar(id: Long) {
        viewModelScope.launch { repository.toggleStar(id, false) }
    }

    fun restoreArchived(threadId: Long) {
        viewModelScope.launch { repository.setArchived(listOf(threadId), false) }
    }

    fun restoreFromTrash(threadId: Long) {
        viewModelScope.launch { repository.restoreConversationsFromTrash(listOf(threadId)) }
    }

    fun restoreMessageFromTrash(messageId: Long) {
        viewModelScope.launch { repository.restoreMessagesFromTrash(listOf(messageId)) }
    }

    fun permanentlyDelete(threadId: Long) {
        viewModelScope.launch { repository.permanentlyDeleteConversations(listOf(threadId)) }
    }

    fun permanentlyDeleteMessage(messageId: Long) {
        viewModelScope.launch { repository.permanentlyDeleteMessages(listOf(messageId)) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    fun markNotSpam(threadId: Long, address: String) {
        viewModelScope.launch {
            repository.setSpam(listOf(threadId), false)
            repository.unblockSender(address)
        }
    }

    fun unblock(address: String) {
        viewModelScope.launch { repository.unblockSender(address) }
    }
}

@Composable
private fun CollectionTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back)
            )
        }
        Text(text = title, style = MaterialTheme.typography.titleLarge)
    }
    HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)
}

@Composable
fun StarredMessagesScreen(
    onBack: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val messages by viewModel.starred.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CollectionTopBar(title = stringResource(R.string.collection_starred_title), onBack = onBack)
        if (messages.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Star,
                title = stringResource(R.string.starred_empty_title),
                subtitle = stringResource(R.string.starred_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenConversation(msg.threadId) }
                            .padding(horizontal = SiftSpacing.md, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg.address,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = DateFormatters.formatConversationTime(msg.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SiftTheme.colors.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.unstar(msg.id) }) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = stringResource(R.string.cd_unstar_message),
                                tint = SiftTheme.colors.warning
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = SiftSpacing.md),
                        thickness = 0.5.dp,
                        color = SiftTheme.colors.hairline
                    )
                }
            }
        }
    }
}

@Composable
fun ArchivedScreen(
    onBack: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val items by viewModel.archived.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CollectionTopBar(title = stringResource(R.string.collection_archived_title), onBack = onBack)
        if (items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Archive,
                title = stringResource(R.string.archived_empty_title),
                subtitle = stringResource(R.string.archived_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items, key = { it.threadId }) { conv ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConversationRow(
                            conversation = conv,
                            onClick = { onOpenConversation(conv.threadId) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.restoreArchived(conv.threadId) },
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Unarchive,
                                contentDescription = stringResource(R.string.cd_restore_conversation)
                            )
                        }
                    }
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

@Composable
fun SpamScreen(
    onBack: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val items by viewModel.spam.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CollectionTopBar(title = stringResource(R.string.collection_spam_title), onBack = onBack)
        if (items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Report,
                title = stringResource(R.string.spam_empty_title),
                subtitle = stringResource(R.string.spam_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items, key = { it.threadId }) { conv ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConversationRow(
                            conversation = conv,
                            onClick = { onOpenConversation(conv.threadId) },
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.markNotSpam(conv.threadId, conv.address) }) {
                            Text(stringResource(R.string.action_restore))
                        }
                    }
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

@Composable
fun BlockedSendersScreen(
    onBack: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val senders by viewModel.blocked.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CollectionTopBar(title = stringResource(R.string.blocked_title), onBack = onBack)
        if (senders.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Block,
                title = stringResource(R.string.blocked_empty_title),
                subtitle = stringResource(R.string.blocked_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(senders, key = { it.address }) { sender ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sender.displayName ?: sender.address,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = sender.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = SiftTheme.colors.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { viewModel.unblock(sender.address) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_unblock_sender)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = SiftSpacing.md),
                        thickness = 0.5.dp,
                        color = SiftTheme.colors.hairline
                    )
                }
            }
        }
    }
}

@Composable
fun TrashScreen(
    onBack: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val conversations by viewModel.trashed.collectAsStateWithLifecycle()
    val allTrashedMsgs by viewModel.trashedMessages.collectAsStateWithLifecycle()
    val trashedThreadIds = remember(conversations) {
        conversations.map { it.threadId }.toSet()
    }
    // Show individually deleted messages only when their parent conversation isn't already listed above.
    val individualMsgs = remember(allTrashedMsgs, trashedThreadIds) {
        allTrashedMsgs.filter { it.threadId !in trashedThreadIds }
    }
    val totalCount = conversations.size + individualMsgs.size

    var confirmEmpty by remember { mutableStateOf(false) }
    var pendingDeleteForever by remember { mutableStateOf<Conversation?>(null) }
    var pendingDeleteMsgForever by remember { mutableStateOf<SmsMessage?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Text(
                text = stringResource(R.string.collection_trash_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (totalCount > 0) {
                TextButton(onClick = { confirmEmpty = true }) {
                    Text(
                        text = stringResource(R.string.trash_empty_action),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        if (totalCount == 0) {
            EmptyStateView(
                icon = Icons.Rounded.DeleteOutline,
                title = stringResource(R.string.trash_empty_title),
                subtitle = stringResource(R.string.trash_empty_subtitle)
            )
        } else {
            Text(
                text = stringResource(R.string.trash_retention_note),
                style = MaterialTheme.typography.bodySmall,
                color = SiftTheme.colors.mutedText,
                modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = 10.dp)
            )
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (conversations.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.trash_section_conversations, conversations.size)
                        )
                    }
                    items(conversations, key = { "c_${it.threadId}" }) { conv ->
                        val daysElapsed = ((System.currentTimeMillis() - (conv.deletedAt ?: System.currentTimeMillis())) /
                            (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
                        val daysLeft = (30L - daysElapsed).coerceAtLeast(1L).toInt()

                        TrashItemRow(
                            title = conv.displayName,
                            snippet = conv.snippet.replace('\n', ' '),
                            daysLeft = daysLeft,
                            onRestore = { viewModel.restoreFromTrash(conv.threadId) },
                            onDeleteForever = { pendingDeleteForever = conv }
                        )
                    }
                }

                if (individualMsgs.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.trash_section_messages, individualMsgs.size)
                        )
                    }
                    items(individualMsgs, key = { "m_${it.id}" }) { msg ->
                        val daysElapsed = ((System.currentTimeMillis() - (msg.deletedAt ?: System.currentTimeMillis())) /
                            (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
                        val daysLeft = (30L - daysElapsed).coerceAtLeast(1L).toInt()
                        val name = remember(msg.address) {
                            viewModel.resolveDisplayName(msg.address)
                        }

                        TrashItemRow(
                            title = name,
                            snippet = msg.body.replace('\n', ' '),
                            daysLeft = daysLeft,
                            onRestore = { viewModel.restoreMessageFromTrash(msg.id) },
                            onDeleteForever = { pendingDeleteMsgForever = msg }
                        )
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        ConfirmActionDialog(
            title = stringResource(R.string.trash_empty_confirm_title),
            message = pluralStringResource(R.plurals.trash_empty_confirm_message, totalCount, totalCount),
            confirmLabel = stringResource(R.string.trash_empty_confirm_button),
            isDestructive = true,
            onConfirm = {
                confirmEmpty = false
                viewModel.emptyTrash()
            },
            onDismiss = { confirmEmpty = false }
        )
    }

    pendingDeleteForever?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.trash_delete_forever_title),
            message = stringResource(R.string.trash_delete_forever_message, target.displayName),
            confirmLabel = stringResource(R.string.action_delete_forever),
            isDestructive = true,
            onConfirm = {
                pendingDeleteForever = null
                viewModel.permanentlyDelete(target.threadId)
            },
            onDismiss = { pendingDeleteForever = null }
        )
    }

    pendingDeleteMsgForever?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.trash_delete_message_forever_title),
            message = stringResource(R.string.trash_delete_message_forever_message),
            confirmLabel = stringResource(R.string.action_delete_forever),
            isDestructive = true,
            onConfirm = {
                pendingDeleteMsgForever = null
                viewModel.permanentlyDeleteMessage(target.id)
            },
            onDismiss = { pendingDeleteMsgForever = null }
        )
    }
}

@Composable
private fun TrashItemRow(
    title: String,
    snippet: String,
    daysLeft: Int,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SiftSpacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pluralStringResource(R.plurals.trash_days_left, daysLeft, daysLeft),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onRestore) {
                Icon(
                    Icons.Rounded.Unarchive,
                    contentDescription = stringResource(R.string.cd_restore_conversation),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onDeleteForever) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_forever),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = SiftSpacing.md),
            thickness = 0.5.dp,
            color = SiftTheme.colors.hairline
        )
    }
}
