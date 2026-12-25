package com.sift.sms.ui.screens.conversation

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.classifier.SenderNormalizer
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.MessageDirection
import com.sift.sms.domain.model.MessageStatus
import com.sift.sms.domain.model.SimInfo
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.domain.model.SmsMessage
import com.sift.sms.sms.SimHelper
import com.sift.sms.ui.components.CategoryDotLabel
import com.sift.sms.ui.components.ConfirmActionDialog
import com.sift.sms.ui.components.ContactAvatar
import com.sift.sms.ui.components.DateFormatters
import com.sift.sms.ui.components.OtpCopyPill
import com.sift.sms.ui.components.categoryIcon
import com.sift.sms.ui.theme.OtpCodeTextStyle
import com.sift.sms.ui.theme.SenderIdTextStyle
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

data class ConversationUiState(
    val conversation: Conversation? = null,
    val messages: List<SmsMessage> = emptyList(),
    val selectedMessageIds: Set<Long> = emptySet(),
    val activeSims: List<SimInfo> = emptyList(),
    val hasPhoneStatePermission: Boolean = true,
    val defaultSimId: Int = -1,
    val linkCopyWarningEnabled: Boolean = true,
    val isSending: Boolean = false
)

@HiltViewModel
class ConversationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SmsRepository,
    private val preferencesDataSource: PreferencesDataSource,
    private val simHelper: SimHelper
) : ViewModel() {

    val threadId: Long = savedStateHandle["threadId"] ?: -1L
    private val selectedMessageIds = MutableStateFlow<Set<Long>>(emptySet())
    private val isSending = MutableStateFlow(false)
    private val activeSimsFlow = MutableStateFlow(simHelper.getActiveSims())
    private val phonePermFlow = MutableStateFlow(simHelper.hasPhoneStatePermission())

    val uiState: StateFlow<ConversationUiState> = combine(
        repository.observeConversation(threadId),
        repository.observeMessages(threadId),
        selectedMessageIds,
        isSending,
        combine(activeSimsFlow, phonePermFlow, preferencesDataSource.preferences) { s, p, prefs ->
            Triple(s, p, prefs)
        }
    ) { conv, msgs, selected, sending, (sims, hasPerm, prefs) ->
        ConversationUiState(
            conversation = conv,
            messages = msgs,
            selectedMessageIds = selected,
            activeSims = sims,
            hasPhoneStatePermission = hasPerm,
            defaultSimId = prefs.defaultSimId,
            linkCopyWarningEnabled = prefs.linkCopyWarningEnabled,
            isSending = sending
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ConversationUiState(
            activeSims = simHelper.getActiveSims(),
            hasPhoneStatePermission = simHelper.hasPhoneStatePermission()
        )
    )

    fun refreshSims() {
        phonePermFlow.value = simHelper.hasPhoneStatePermission()
        activeSimsFlow.value = simHelper.getActiveSims()
    }

    fun resolveSimLabel(subscriptionId: Int, sims: List<SimInfo>): String? =
        simHelper.resolveSimLabel(subscriptionId, sims)

    init {
        if (threadId > 0L) {
            viewModelScope.launch { repository.markConversationsRead(listOf(threadId)) }
        }
    }

    fun send(text: String, subscriptionId: Int, onResult: (String?) -> Unit) {
        val address = uiState.value.conversation?.address ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            isSending.value = true
            val result = repository.sendMessage(address, text, subscriptionId)
            isSending.value = false
            onResult(result.exceptionOrNull()?.localizedMessage)
        }
    }

    fun disableLinkCopyWarning() {
        viewModelScope.launch { preferencesDataSource.setLinkCopyWarningEnabled(false) }
    }

    fun toggleMessageSelection(id: Long) {
        selectedMessageIds.update { if (id in it) it - id else it + id }
    }

    fun clearSelection() {
        selectedMessageIds.value = emptySet()
    }

    fun starSelected() {
        val selected = uiState.value.messages.filter { it.id in selectedMessageIds.value }
        val shouldStar = selected.any { !it.isStarred }
        clearSelection()
        viewModelScope.launch {
            selected.forEach { repository.toggleStar(it.id, shouldStar) }
        }
    }

    fun deleteSelected() {
        val ids = selectedMessageIds.value.toList()
        clearSelection()
        viewModelScope.launch { repository.deleteMessages(ids) }
    }

    fun changeCategory(category: SmsCategory) {
        viewModelScope.launch { repository.changeConversationCategory(threadId, category) }
    }

    fun archiveConversation() {
        viewModelScope.launch { repository.setArchived(listOf(threadId), true) }
    }

    fun markUnread() {
        viewModelScope.launch { repository.markConversationUnread(threadId) }
    }

    fun deleteConversation() {
        viewModelScope.launch { repository.deleteConversations(listOf(threadId)) }
    }
}

private fun simLabelForSubscription(subscriptionId: Int, sims: List<SimInfo>): String? {
    if (subscriptionId < 0) return null
    val match = sims.firstOrNull { it.subscriptionId == subscriptionId }
    return match?.let { "SIM ${it.slotIndex + 1}" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConversationScreen(
    onBack: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: ConversationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draftText by remember { mutableStateOf("") }
    var selectedSimIndex by remember { mutableIntStateOf(0) }
    var simInitialized by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var inspectMessage by remember { mutableStateOf<SmsMessage?>(null) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var confirmDeleteThread by remember { mutableStateOf(false) }
    var pendingCopyLink by remember { mutableStateOf<String?>(null) }
    var dontWarnAgain by remember { mutableStateOf(false) }

    val phonePermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSims()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSims()
    }

    val inSelectionMode = state.selectedMessageIds.isNotEmpty()
    val conversation = state.conversation
    val canReply = conversation?.let { SenderNormalizer.canReplyToSender(it.address) } ?: true

    // Initialize SIM selector from default SIM preference or last message's SIM
    LaunchedEffect(state.activeSims, state.defaultSimId, state.conversation?.subscriptionId) {
        if (!simInitialized && state.activeSims.isNotEmpty()) {
            val preferredSubId = when {
                state.defaultSimId >= 0 -> state.defaultSimId
                (state.conversation?.subscriptionId ?: -1) >= 0 -> state.conversation!!.subscriptionId
                else -> -1
            }
            val idx = state.activeSims.indexOfFirst { it.subscriptionId == preferredSubId }
            if (idx >= 0) selectedSimIndex = idx
            simInitialized = true
        }
    }

    // Scroll to bottom when new messages arrive
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    fun requestCopyLink(url: String) {
        if (state.linkCopyWarningEnabled) {
            dontWarnAgain = false
            pendingCopyLink = url
        } else {
            clipboard.setText(AnnotatedString(url))
            scope.launch { snackbarHostState.showSnackbar("Link copied") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header or selection bar
        if (inSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::clearSelection) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close selection")
                }
                Text(
                    text = "${state.selectedMessageIds.size}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val text = state.messages
                        .filter { it.id in state.selectedMessageIds }
                        .joinToString("\n\n") { it.body }
                    clipboard.setText(AnnotatedString(text))
                    viewModel.clearSelection()
                    scope.launch { snackbarHostState.showSnackbar("Copied") }
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                }
                IconButton(onClick = viewModel::starSelected) {
                    Icon(Icons.Rounded.Star, contentDescription = "Star")
                }
                if (state.selectedMessageIds.size == 1) {
                    val single = state.messages.firstOrNull { it.id in state.selectedMessageIds }
                    IconButton(onClick = {
                        if (single != null) inspectMessage = single
                        viewModel.clearSelection()
                    }) {
                        Icon(Icons.Rounded.Info, contentDescription = "Message details")
                    }
                    IconButton(onClick = {
                        if (single != null) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, single.body)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share message"))
                        }
                        viewModel.clearSelection()
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share")
                    }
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
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                if (conversation != null) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenDetails(conversation.threadId) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(
                            displayName = conversation.displayName,
                            photoUri = conversation.contactPhotoUri,
                            category = conversation.category,
                            isKnownContact = conversation.isKnownContact,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = conversation.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CategoryDotLabel(category = conversation.category)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Conversation menu")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Change category") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, null) },
                            onClick = { showMenu = false; showCategorySheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Details & options") },
                            leadingIcon = { Icon(Icons.Rounded.Person, null) },
                            onClick = {
                                showMenu = false
                                conversation?.let { onOpenDetails(it.threadId) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mark as unread") },
                            leadingIcon = { Icon(Icons.Rounded.MarkEmailUnread, null) },
                            onClick = {
                                showMenu = false
                                viewModel.markUnread()
                                onBack()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Archive") },
                            leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                            onClick = {
                                showMenu = false
                                viewModel.archiveConversation()
                                onBack()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete conversation", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = { showMenu = false; confirmDeleteThread = true }
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        // Sticky OTP quick-copy banner when the latest incoming message contains an OTP
        val latestOtp = conversation?.lastOtpCode
        AnimatedVisibility(visible = !latestOtp.isNullOrBlank()) {
            if (!latestOtp.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = SiftSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "VERIFICATION CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = latestOtp,
                            style = OtpCodeTextStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OtpCopyPill(
                        code = latestOtp,
                        onClick = {
                            clipboard.setText(AnnotatedString(latestOtp))
                            scope.launch { snackbarHostState.showSnackbar("OTP $latestOtp copied") }
                        }
                    )
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(
                items = state.messages,
                key = { _, msg -> msg.id }
            ) { index, message ->
                val prev = state.messages.getOrNull(index - 1)
                val showDate = prev == null || !DateFormatters.isSameDay(prev.timestamp, message.timestamp)
                val isSelected = message.id in state.selectedMessageIds
                val simLabel = simLabelForSubscription(message.subscriptionId, state.activeSims)
                val links = remember(message.body) { SenderNormalizer.extractLinks(message.body) }

                if (showDate) {
                    DateSeparator(label = DateFormatters.formatDateSeparator(message.timestamp))
                }

                MessageBubble(
                    message = message,
                    simLabel = simLabel,
                    links = links,
                    isSelected = isSelected,
                    onCopyLink = { url -> requestCopyLink(url) },
                    onClick = {
                        if (inSelectionMode) {
                            viewModel.toggleMessageSelection(message.id)
                        } else {
                            inspectMessage = message
                        }
                    },
                    onLongClick = { viewModel.toggleMessageSelection(message.id) }
                )
            }
        }

        // Composer OR Google Messages-style "can't reply" banner
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)
        if (!canReply && conversation != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = SiftTheme.colors.mutedText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "You can't reply to this sender. Messages from ${conversation.address} are sent from an automated number.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = SiftSpacing.sm, vertical = 8.dp)
            ) {
                if (!state.hasPhoneStatePermission) {
                    Row(
                        modifier = Modifier
                            .padding(start = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, SiftTheme.colors.hairline, RoundedCornerShape(999.dp))
                            .clickable {
                                phonePermLauncher.launch(android.Manifest.permission.READ_PHONE_STATE)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.SimCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Tap to enable SIM 1 / SIM 2 info & switcher",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (state.activeSims.size > 1) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Send via",
                            style = MaterialTheme.typography.labelSmall,
                            color = SiftTheme.colors.mutedText
                        )
                        state.activeSims.forEachIndexed { idx, sim ->
                            val active = selectedSimIndex == idx
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) Color.Transparent else SiftTheme.colors.hairline,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { selectedSimIndex = idx }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.background
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "SIM ${sim.slotIndex + 1}" +
                                        if (sim.carrierName.isNotBlank()) " · ${sim.carrierName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.background
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, SiftTheme.colors.hairline, RoundedCornerShape(24.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "Text message",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SiftTheme.colors.mutedText
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val canSend = draftText.isNotBlank() && !state.isSending
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .clickable(enabled = canSend) {
                                val toSend = draftText.trim()
                                draftText = ""
                                val subId = state.activeSims.getOrNull(selectedSimIndex)?.subscriptionId ?: -1
                                viewModel.send(toSend, subId) { error ->
                                    if (error != null) {
                                        scope.launch { snackbarHostState.showSnackbar(error) }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send SMS",
                            tint = if (canSend) Color.White else SiftTheme.colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    // Link copy security warning dialog
    pendingCopyLink?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingCopyLink = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = SiftTheme.colors.warning
                )
            },
            title = {
                Text("Copy link from SMS?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Links in SMS messages can sometimes lead to phishing or unsafe sites. Make sure you trust the sender before opening this link.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = url,
                            style = SenderIdTextStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dontWarnAgain = !dontWarnAgain }
                    ) {
                        Checkbox(
                            checked = dontWarnAgain,
                            onCheckedChange = { dontWarnAgain = it }
                        )
                        Text(
                            text = "Don't show this warning again",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (dontWarnAgain) {
                        viewModel.disableLinkCopyWarning()
                    }
                    clipboard.setText(AnnotatedString(url))
                    pendingCopyLink = null
                    scope.launch { snackbarHostState.showSnackbar("Link copied") }
                }) {
                    Text(
                        text = "Copy link",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCopyLink = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Category reassignment bottom sheet
    if (showCategorySheet && conversation != null) {
        ModalBottomSheet(onDismissRequest = { showCategorySheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = "Move conversation to",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                SmsCategory.entries.forEach { cat ->
                    val active = conversation.category == cat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeCategory(cat)
                                showCategorySheet = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Moved to ${cat.displayName}")
                                }
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = categoryIcon(cat),
                            contentDescription = null,
                            tint = SiftTheme.colors.categoryColor(cat)
                        )
                        Spacer(modifier = Modifier.width(SiftSpacing.md))
                        Text(
                            text = cat.displayName,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Message details bottom sheet
    inspectMessage?.let { msg ->
        val simLabel = simLabelForSubscription(msg.subscriptionId, state.activeSims)
        val links = remember(msg.body) { SenderNormalizer.extractLinks(msg.body) }

        ModalBottomSheet(onDismissRequest = { inspectMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SiftSpacing.md, end = SiftSpacing.md, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Message details", style = MaterialTheme.typography.titleLarge)
                DetailLine("From", msg.address, mono = true)
                DetailLine("Time", DateFormatters.formatFullTimestamp(msg.timestamp))
                DetailLine("Category", msg.category.displayName)
                DetailLine("Status", msg.status.name.lowercase().replaceFirstChar { it.uppercase() })
                if (simLabel != null) {
                    DetailLine(
                        if (msg.direction == MessageDirection.INCOMING) "Received on" else "Sent via",
                        simLabel
                    )
                }
                if (!msg.otpCode.isNullOrBlank()) {
                    DetailLine("Detected OTP", msg.otpCode, mono = true)
                }
                if (links.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Links",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        links.forEach { link ->
                            LinkCopyChip(
                                url = link,
                                onClick = {
                                    inspectMessage = null
                                    requestCopyLink(link)
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                clipboard.setText(AnnotatedString(msg.body))
                                inspectMessage = null
                                scope.launch { snackbarHostState.showSnackbar("Message copied") }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg.body)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Forward message"))
                                inspectMessage = null
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Forward", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteSelected) {
        ConfirmActionDialog(
            title = "Move ${state.selectedMessageIds.size} message(s) to Trash?",
            message = "Deleted messages stay in Recently deleted for 30 days before permanent removal.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                confirmDeleteSelected = false
                viewModel.deleteSelected()
            },
            onDismiss = { confirmDeleteSelected = false }
        )
    }

    if (confirmDeleteThread) {
        ConfirmActionDialog(
            title = "Move conversation to Trash?",
            message = "It will stay in Recently deleted for 30 days before permanent removal.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                confirmDeleteThread = false
                viewModel.deleteConversation()
                onBack()
            },
            onDismiss = { confirmDeleteThread = false }
        )
    }
}

@Composable
private fun DateSeparator(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SiftTheme.colors.mutedText,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    message: SmsMessage,
    simLabel: String?,
    links: List<String>,
    isSelected: Boolean,
    onCopyLink: (String) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isOutgoing = message.direction == MessageDirection.OUTGOING
    val bubbleColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isOutgoing -> SiftTheme.colors.outgoingBubble
        else -> SiftTheme.colors.incomingBubble
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onSurface
        isOutgoing -> SiftTheme.colors.outgoingBubbleText
        else -> SiftTheme.colors.incomingBubbleText
    }
    val shape = if (isOutgoing) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(bubbleColor)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.body,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor
            )
        }

        if (links.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                links.forEach { url ->
                    LinkCopyChip(url = url, onClick = { onCopyLink(url) })
                }
                if (links.size > 1) {
                    LinkCopyChip(
                        url = links.joinToString("\n"),
                        customLabel = "Copy all (${links.size})",
                        onClick = { onCopyLink(links.joinToString("\n")) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            if (message.isStarred) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Starred",
                    tint = SiftTheme.colors.warning,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = DateFormatters.formatMessageTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = SiftTheme.colors.mutedText
            )
            if (simLabel != null) {
                Text(
                    text = "· $simLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = SiftTheme.colors.mutedText
                )
            }
            if (isOutgoing) {
                val (icon, tint) = when (message.status) {
                    MessageStatus.SENDING -> Icons.Rounded.Schedule to SiftTheme.colors.mutedText
                    MessageStatus.SENT -> Icons.Rounded.Check to SiftTheme.colors.mutedText
                    MessageStatus.DELIVERED -> Icons.Rounded.DoneAll to MaterialTheme.colorScheme.primary
                    MessageStatus.FAILED -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
                    MessageStatus.RECEIVED -> Icons.Rounded.Check to SiftTheme.colors.mutedText
                }
                Icon(
                    imageVector = icon,
                    contentDescription = message.status.name,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun LinkCopyChip(
    url: String,
    customLabel: String? = null,
    onClick: () -> Unit
) {
    val label = remember(url, customLabel) {
        if (customLabel != null) {
            customLabel
        } else {
            val stripped = url
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
            if (stripped.length > 26) stripped.take(24) + "…" else stripped
        }
    }
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .border(0.8.dp, SiftTheme.colors.hairline, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (customLabel != null) label else "Copy $label",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (mono) SenderIdTextStyle else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
