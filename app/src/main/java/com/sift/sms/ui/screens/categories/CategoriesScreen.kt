package com.sift.sms.ui.screens.categories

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.R
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.CategorySummary
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.ui.components.ConfirmActionDialog
import com.sift.sms.ui.components.ConversationRow
import com.sift.sms.ui.components.EmptyStateView
import com.sift.sms.ui.components.SettingsRow
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.components.categoryIcon
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    repository: SmsRepository
) : ViewModel() {
    val summaries: StateFlow<List<CategorySummary>> = repository.observeCategorySummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun CategoriesScreen(
    onOpenCategory: (SmsCategory) -> Unit,
    onOpenTravel: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenArchived: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSpam: () -> Unit,
    viewModel: CategoriesViewModel = hiltViewModel()
) {
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.md)
            ) {
                Text(
                    text = stringResource(R.string.categories_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.categories_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = SiftTheme.colors.mutedText
                )
            }
        }

        items(summaries, key = { it.category.id }) { summary ->
            val accent = SiftTheme.colors.categoryColor(summary.category)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCategory(summary.category) }
                    .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(summary.category),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(SiftSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.category.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.category_conversation_count,
                            summary.conversationCount,
                            summary.conversationCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SiftTheme.colors.mutedText
                    )
                }
                if (summary.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = summary.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = SiftTheme.colors.mutedText
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 76.dp, end = SiftSpacing.md),
                thickness = 0.5.dp,
                color = SiftTheme.colors.hairline
            )
        }

        item {
            SettingsSectionHeader(title = stringResource(R.string.categories_section_collections))
            SettingsRow(
                icon = Icons.Rounded.Luggage,
                title = stringResource(R.string.collection_travel_title),
                subtitle = stringResource(R.string.collection_travel_subtitle),
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenTravel
            )
            SettingsRow(
                icon = Icons.Rounded.Star,
                title = stringResource(R.string.collection_starred_title),
                subtitle = stringResource(R.string.collection_starred_subtitle),
                iconTint = SiftTheme.colors.warning,
                onClick = onOpenStarred
            )
            SettingsRow(
                icon = Icons.Rounded.Archive,
                title = stringResource(R.string.collection_archived_title),
                subtitle = stringResource(R.string.collection_archived_subtitle),
                onClick = onOpenArchived
            )
            SettingsRow(
                icon = Icons.Rounded.DeleteOutline,
                title = stringResource(R.string.collection_trash_title),
                subtitle = stringResource(R.string.collection_trash_subtitle),
                onClick = onOpenTrash
            )
            SettingsRow(
                icon = Icons.Rounded.Report,
                title = stringResource(R.string.collection_spam_title),
                subtitle = stringResource(R.string.collection_spam_subtitle),
                iconTint = MaterialTheme.colorScheme.error,
                onClick = onOpenSpam
            )
        }
    }
}

@HiltViewModel
class CategoryInboxViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SmsRepository
) : ViewModel() {
    val category: SmsCategory = SmsCategory.fromId(savedStateHandle["categoryId"])
    val conversations: StateFlow<List<Conversation>> = repository
        .observeConversationsByCategory(category)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteAllInCategory() {
        viewModelScope.launch {
            repository.deleteAllInCategory(category)
        }
    }
}

@Composable
fun CategoryInboxScreen(
    onBack: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    viewModel: CategoryInboxViewModel = hiltViewModel()
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    var confirmDeleteAll by remember { mutableStateOf(false) }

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
                text = viewModel.category.displayName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (viewModel.category == SmsCategory.PROMOTIONS && conversations.isNotEmpty()) {
                TextButton(onClick = { confirmDeleteAll = true }) {
                    Text(
                        text = stringResource(R.string.action_delete_all),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        if (conversations.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Inbox,
                title = stringResource(R.string.category_empty_title),
                subtitle = stringResource(R.string.category_empty_subtitle, viewModel.category.displayName)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top
            ) {
                items(conversations, key = { it.threadId }) { conv ->
                    ConversationRow(
                        conversation = conv,
                        onClick = { onOpenConversation(conv.threadId) }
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

    if (confirmDeleteAll) {
        ConfirmActionDialog(
            title = stringResource(R.string.inbox_delete_promos_title),
            message = pluralStringResource(
                R.plurals.inbox_delete_promos_message,
                conversations.size,
                conversations.size
            ),
            confirmLabel = stringResource(R.string.action_move_to_trash),
            isDestructive = true,
            onConfirm = {
                confirmDeleteAll = false
                viewModel.deleteAllInCategory()
            },
            onDismiss = { confirmDeleteAll = false }
        )
    }
}
