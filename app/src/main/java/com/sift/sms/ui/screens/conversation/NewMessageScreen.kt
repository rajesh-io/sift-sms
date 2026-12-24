package com.sift.sms.ui.screens.conversation

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.SimInfo
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.sms.ContactsResolver
import com.sift.sms.sms.DeviceContact
import com.sift.sms.sms.SimHelper
import com.sift.sms.ui.components.ContactAvatar
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class NewMessageViewModel @Inject constructor(
    private val repository: SmsRepository,
    val contactsResolver: ContactsResolver,
    private val simHelper: SimHelper,
    preferencesDataSource: PreferencesDataSource
) : ViewModel() {

    private val _activeSims = MutableStateFlow(simHelper.getActiveSims())
    val activeSims: StateFlow<List<SimInfo>> = _activeSims

    private val _hasPhoneStatePermission = MutableStateFlow(simHelper.hasPhoneStatePermission())
    val hasPhoneStatePermission: StateFlow<Boolean> = _hasPhoneStatePermission

    fun refreshSims() {
        _hasPhoneStatePermission.value = simHelper.hasPhoneStatePermission()
        _activeSims.value = simHelper.getActiveSims()
    }

    val defaultSimId: StateFlow<Int> = preferencesDataSource.preferences
        .map { it.defaultSimId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), -1)

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts

    fun searchContacts(query: String) {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                contactsResolver.searchContacts(query)
            }
            _contacts.value = found
        }
    }

    fun sendNewMessage(
        recipient: String,
        body: String,
        subscriptionId: Int,
        onSuccess: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.sendMessage(recipient, body, subscriptionId)
            result.fold(
                onSuccess = { threadId -> onSuccess(threadId) },
                onFailure = { err -> onError(err.localizedMessage ?: "Failed to send message") }
            )
        }
    }
}

@Composable
fun NewMessageScreen(
    initialRecipient: String = "",
    onBack: () -> Unit,
    onThreadCreated: (Long) -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: NewMessageViewModel = hiltViewModel()
) {
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val defaultSimId by viewModel.defaultSimId.collectAsStateWithLifecycle()
    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()
    val hasPhoneStatePermission by viewModel.hasPhoneStatePermission.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf(initialRecipient) }
    var selectedNumber by remember { mutableStateOf(initialRecipient) }
    var selectedDisplayName by remember { mutableStateOf<String?>(null) }
    var body by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var selectedSimIndex by remember { mutableIntStateOf(0) }
    var simInitialized by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val phonePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSims()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSims()
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                viewModel.contactsResolver.resolvePickedPhoneUri(uri)?.let { picked ->
                    selectedNumber = picked.phoneNumber
                    selectedDisplayName = picked.name
                    query = "${picked.name} (${picked.phoneNumber})"
                }
            }
        }
    }

    LaunchedEffect(activeSims, defaultSimId) {
        if (!simInitialized && activeSims.isNotEmpty() && defaultSimId >= 0) {
            val idx = activeSims.indexOfFirst { it.subscriptionId == defaultSimId }
            if (idx >= 0) selectedSimIndex = idx
            simInitialized = true
        }
    }

    LaunchedEffect(query) {
        if (selectedDisplayName == null) {
            viewModel.searchContacts(query)
        }
    }

    val effectiveRecipient = selectedNumber.trim().ifEmpty { query.trim() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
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
            Text(
                text = "New message",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SiftSpacing.md, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "To",
                style = MaterialTheme.typography.labelLarge,
                color = SiftTheme.colors.mutedText
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Name or phone number",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SiftTheme.colors.mutedText
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        selectedDisplayName = null
                        selectedNumber = it
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_PICK).apply {
                    type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
                }
                runCatching { contactPickerLauncher.launch(intent) }
            }) {
                Icon(
                    imageVector = Icons.Rounded.Contacts,
                    contentDescription = "Pick from contacts",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        // Contact suggestions list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (selectedDisplayName == null && contacts.isNotEmpty()) {
                item {
                    Text(
                        text = "CONTACTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiftTheme.colors.mutedText,
                        modifier = Modifier.padding(
                            start = SiftSpacing.md,
                            end = SiftSpacing.md,
                            top = SiftSpacing.sm,
                            bottom = 4.dp
                        )
                    )
                }
                items(contacts, key = { "${it.name}_${it.phoneNumber}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedNumber = contact.phoneNumber
                                selectedDisplayName = contact.name
                                query = "${contact.name} (${contact.phoneNumber})"
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(
                            displayName = contact.name,
                            photoUri = contact.photoUri,
                            category = SmsCategory.PERSONAL,
                            isKnownContact = true,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(SiftSpacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.phoneNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = SiftTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Composer with optional SIM 1 / SIM 2 toggle
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = SiftSpacing.sm, vertical = 8.dp)
        ) {
            if (!hasPhoneStatePermission) {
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
                        text = "Tap to enable SIM 1 / SIM 2 switcher",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else if (activeSims.size > 1) {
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
                    activeSims.forEachIndexed { idx, sim ->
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
                    if (body.isEmpty()) {
                        Text(
                            text = "Text message",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SiftTheme.colors.mutedText
                        )
                    }
                    BasicTextField(
                        value = body,
                        onValueChange = { body = it },
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val canSend = effectiveRecipient.isNotBlank() && body.isNotBlank() && !sending
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .clickable(enabled = canSend) {
                            sending = true
                            val subId = activeSims.getOrNull(selectedSimIndex)?.subscriptionId ?: -1
                            viewModel.sendNewMessage(
                                recipient = effectiveRecipient,
                                body = body.trim(),
                                subscriptionId = subId,
                                onSuccess = { threadId ->
                                    sending = false
                                    onThreadCreated(threadId)
                                },
                                onError = { msg ->
                                    sending = false
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (canSend) Color.White else SiftTheme.colors.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
