package com.sift.sms.ui.screens.search

import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.R
import com.sift.sms.data.repository.SearchResults
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.SmsMessage
import com.sift.sms.ui.components.ConversationRow
import com.sift.sms.ui.components.DateFormatters
import com.sift.sms.ui.components.EmptyStateView
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DateFilter(@StringRes val labelRes: Int, val windowMs: Long) {
    ALL(R.string.search_filter_all, 0L),
    TODAY(R.string.search_filter_today, 24 * 60 * 60 * 1000L),
    WEEK(R.string.search_filter_week, 7 * 24 * 60 * 60 * 1000L),
    MONTH(R.string.search_filter_month, 30L * 24 * 60 * 60 * 1000L)
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SmsRepository
) : ViewModel() {
    val query = MutableStateFlow("")
    val dateFilter = MutableStateFlow(DateFilter.ALL)

    val history: StateFlow<List<String>> = repository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(FlowPreview::class)
    val results: StateFlow<SearchResults> = combine(
        query.debounce(180L),
        dateFilter
    ) { q, filter -> q to filter }
        .flatMapLatest { (q, filter) ->
            flow {
                val minTs = if (filter.windowMs == 0L) 0L else System.currentTimeMillis() - filter.windowMs
                emit(repository.search(q, minTs))
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SearchResults(emptyList(), emptyList())
        )

    fun updateQuery(value: String) {
        query.value = value
    }

    fun selectDateFilter(filter: DateFilter) {
        dateFilter.value = filter
    }

    fun submitSearch() {
        val q = query.value.trim()
        if (q.isNotEmpty()) {
            viewModelScope.launch { repository.saveSearchQuery(q) }
        }
    }

    fun removeHistory(q: String) {
        viewModelScope.launch { repository.deleteSearchQuery(q) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }
}

@Composable
fun SearchScreen(
    onOpenConversation: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = stringResource(R.string.search_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                start = SiftSpacing.md,
                end = SiftSpacing.md,
                top = SiftSpacing.md,
                bottom = SiftSpacing.sm
            )
        )

        // Minimalist search input field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SiftSpacing.md)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, SiftTheme.colors.hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = SiftTheme.colors.mutedText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SiftTheme.colors.mutedText
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { viewModel.updateQuery("") }
                )
            }
        }

        // Date filter strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = SiftSpacing.md, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DateFilter.entries) { filter ->
                val selected = dateFilter == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .clickable { viewModel.selectDateFilter(filter) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(filter.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.background
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (query.isBlank()) {
            val suggestions = listOf("OTP", "debited", "delivered", "UPI", "invoice")
            SettingsSectionHeader(title = stringResource(R.string.search_section_quick_filters))
            LazyRow(
                contentPadding = PaddingValues(horizontal = SiftSpacing.md, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions) { term ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, SiftTheme.colors.hairline, RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.updateQuery(term)
                                viewModel.submitSearch()
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = term,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SiftSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsSectionHeader(title = stringResource(R.string.search_section_recent))
                    TextButton(
                        onClick = viewModel::clearHistory,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            stringResource(R.string.action_clear),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(history, key = { it }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateQuery(item)
                                    viewModel.submitSearch()
                                }
                                .padding(horizontal = SiftSpacing.md, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = SiftTheme.colors.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(SiftSpacing.sm))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.removeHistory(item) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_remove_search_history),
                                    tint = SiftTheme.colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (results.conversations.isEmpty() && results.messages.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Search,
                title = stringResource(R.string.search_empty_title),
                subtitle = stringResource(R.string.search_empty_subtitle, query)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (results.conversations.isNotEmpty()) {
                    item { SettingsSectionHeader(title = stringResource(R.string.search_section_conversations)) }
                    items(results.conversations, key = { "c_${it.threadId}" }) { conv ->
                        ConversationRow(
                            conversation = conv,
                            showCategoryTag = true,
                            onClick = {
                                viewModel.submitSearch()
                                onOpenConversation(conv.threadId)
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 74.dp, end = SiftSpacing.md),
                            thickness = 0.5.dp,
                            color = SiftTheme.colors.hairline
                        )
                    }
                }

                if (results.messages.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.search_section_messages, results.messages.size)
                        )
                    }
                    items(results.messages, key = { "m_${it.id}" }) { msg ->
                        SearchMessageRow(
                            message = msg,
                            query = query,
                            onClick = {
                                viewModel.submitSearch()
                                onOpenConversation(msg.threadId)
                            }
                        )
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
}

@Composable
private fun SearchMessageRow(
    message: SmsMessage,
    query: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SiftSpacing.md, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message.address,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = DateFormatters.formatConversationTime(message.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = SiftTheme.colors.mutedText
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = highlightMatches(
                text = message.body.replace('\n', ' '),
                query = query,
                highlightColor = MaterialTheme.colorScheme.primary
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun highlightMatches(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString = buildAnnotatedString {
    append(text)
    val q = query.trim()
    if (q.isEmpty()) return@buildAnnotatedString
    var startIndex = text.indexOf(q, ignoreCase = true)
    while (startIndex >= 0) {
        addStyle(
            style = SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.SemiBold
            ),
            start = startIndex,
            end = startIndex + q.length
        )
        startIndex = text.indexOf(q, startIndex = startIndex + q.length, ignoreCase = true)
    }
}
