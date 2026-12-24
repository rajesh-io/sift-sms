package com.sift.sms.ui.screens.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.sms.ContactsResolver
import com.sift.sms.ui.components.ConfirmActionDialog
import com.sift.sms.ui.components.ContactAvatar
import com.sift.sms.ui.components.SettingsRow
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.components.categoryIcon
import com.sift.sms.ui.theme.SenderIdTextStyle
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SmsRepository,
    val contactsResolver: ContactsResolver
) : ViewModel() {
    val threadId: Long = savedStateHandle["threadId"] ?: -1L

    val conversation: StateFlow<Conversation?> = repository.observeConversation(threadId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun changeCategory(category: SmsCategory) {
        viewModelScope.launch { repository.changeConversationCategory(threadId, category) }
    }

    fun toggleArchive(archived: Boolean) {
        viewModelScope.launch { repository.setArchived(listOf(threadId), archived) }
    }

    fun toggleBlock(address: String, displayName: String, block: Boolean) {
        viewModelScope.launch {
            if (block) repository.blockSender(address, displayName)
            else repository.unblockSender(address)
        }
    }

    fun deleteConversation() {
        viewModelScope.launch { repository.deleteConversations(listOf(threadId)) }
    }
}

@Composable
fun ContactDetailsScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: ContactDetailsViewModel = hiltViewModel()
) {
    val conv by viewModel.conversation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCategorySheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Details", style = MaterialTheme.typography.titleLarge)
        }

        val c = conv ?: return@Column

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = SiftSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ContactAvatar(
                displayName = c.displayName,
                photoUri = c.contactPhotoUri,
                category = c.category,
                isKnownContact = c.isKnownContact,
                size = 78.dp
            )
            Spacer(modifier = Modifier.height(SiftSpacing.md))
            Text(
                text = c.displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = c.address,
                style = SenderIdTextStyle,
                color = SiftTheme.colors.mutedText
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        SettingsSectionHeader(title = "Organization")
        SettingsRow(
            icon = Icons.AutoMirrored.Rounded.Label,
            title = "Category",
            subtitle = c.category.displayName,
            onClick = { showCategorySheet = true }
        )
        SettingsRow(
            icon = if (c.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
            title = if (c.isArchived) "Unarchive conversation" else "Archive conversation",
            subtitle = "Archived threads stay out of your inbox",
            onClick = { viewModel.toggleArchive(!c.isArchived) }
        )

        if (!c.isKnownContact) {
            SettingsSectionHeader(title = "Contacts")
            SettingsRow(
                icon = Icons.Rounded.PersonAdd,
                title = "Add to contacts",
                subtitle = "Save ${c.address} to your device contacts",
                onClick = {
                    runCatching {
                        context.startActivity(viewModel.contactsResolver.buildAddToContactIntent(c.address))
                    }
                }
            )
        }

        SettingsSectionHeader(title = "Safety")
        SettingsRow(
            icon = Icons.Rounded.Block,
            title = if (c.isBlocked) "Unblock sender" else "Block sender",
            subtitle = if (c.isBlocked) "Resume showing notifications from this sender" else "Silence and move future messages to Spam & blocked",
            onClick = { viewModel.toggleBlock(c.address, c.displayName, !c.isBlocked) }
        )
        SettingsRow(
            icon = Icons.Rounded.DeleteOutline,
            title = "Delete conversation",
            subtitle = "${c.messageCount} messages",
            iconTint = MaterialTheme.colorScheme.error,
            onClick = { confirmDelete = true }
        )
    }

    if (showCategorySheet && conv != null) {
        ModalBottomSheet(onDismissRequest = { showCategorySheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = "Assign category",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                SmsCategory.entries.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeCategory(cat)
                                showCategorySheet = false
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(categoryIcon(cat), null, tint = SiftTheme.colors.categoryColor(cat))
                        Spacer(modifier = Modifier.width(SiftSpacing.md))
                        Text(
                            text = cat.displayName,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (conv?.category == cat) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (conv?.category == cat) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmActionDialog(
            title = "Delete conversation?",
            message = "This permanently removes all messages with ${conv?.displayName}.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                confirmDelete = false
                viewModel.deleteConversation()
                onDeleted()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
