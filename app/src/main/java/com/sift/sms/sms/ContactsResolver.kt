package com.sift.sms.sms

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import com.sift.sms.domain.classifier.SenderNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class ContactInfo(
    val displayName: String,
    val photoUri: String? = null,
    val lookupUri: String? = null,
    val isKnownContact: Boolean = false
)

/**
 * Resolves phone numbers against Android's existing Contacts provider without duplicating it.
 * Degrades gracefully when READ_CONTACTS permission is denied.
 */
@Singleton
class ContactsResolver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    private val cache = LruCache<String, ContactInfo>(512)

    fun resolve(address: String): ContactInfo {
        val clean = address.trim()
        if (clean.isEmpty()) return ContactInfo(displayName = "Unknown")

        // Alphanumeric sender headers (e.g. AD-HDFCBK) are rarely personal contacts
        if (SenderNormalizer.isAlphanumericSender(clean)) {
            return ContactInfo(displayName = clean, isKnownContact = false)
        }

        if (!roleHelper.hasContactsPermission()) {
            return ContactInfo(displayName = clean, isKnownContact = false)
        }

        cache.get(clean)?.let { return it }

        val result = queryPhoneLookup(clean) ?: ContactInfo(displayName = clean, isKnownContact = false)
        cache.put(clean, result)
        return result
    }

    fun clearCache() {
        cache.evictAll()
    }

    fun buildAddToContactIntent(phoneNumber: String): Intent =
        Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildViewContactIntent(lookupUri: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun queryPhoneLookup(phoneNumber: String): ContactInfo? {
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
                ContactsContract.PhoneLookup.LOOKUP_KEY,
                ContactsContract.PhoneLookup._ID
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0) ?: phoneNumber
                    val photoUri = cursor.getString(1)
                    val lookupKey = cursor.getString(2)
                    val id = cursor.getLong(3)
                    val lookupUri = if (!lookupKey.isNullOrBlank()) {
                        ContactsContract.Contacts.getLookupUri(id, lookupKey)?.toString()
                    } else null
                    ContactInfo(
                        displayName = name,
                        photoUri = photoUri,
                        lookupUri = lookupUri,
                        isKnownContact = true
                    )
                } else null
            }
        }.getOrNull()
    }
}
