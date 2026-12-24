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

data class DeviceContact(
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null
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

    fun hasPermission(): Boolean = roleHelper.hasContactsPermission()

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

        val cacheKey = SenderNormalizer.normalizeForKey(clean)
        cache.get(cacheKey)?.let { return it }

        val result = queryPhoneLookup(clean)
        if (result != null && result.isKnownContact) {
            cache.put(cacheKey, result)
            return result
        }
        return ContactInfo(displayName = clean, isKnownContact = false)
    }

    /**
     * Queries device contacts matching [query] by display name or phone number.
     * Used in NewMessageScreen so users can pick a contact without typing a raw number.
     */
    fun searchContacts(query: String, limit: Int = 40): List<DeviceContact> {
        if (!roleHelper.hasContactsPermission()) return emptyList()
        val trimmed = query.trim()
        val results = ArrayList<DeviceContact>()
        val seenNumbers = HashSet<String>()

        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
            )
            val selection = if (trimmed.isNotEmpty()) {
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
            } else null
            val args = if (trimmed.isNotEmpty()) {
                arrayOf("%$trimmed%", "%$trimmed%")
            } else null
            val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                sortOrder
            )?.use { cursor ->
                while (cursor.moveToNext() && results.size < limit) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    val rawNumber = cursor.getString(1)?.trim().orEmpty()
                    val photoUri = cursor.getString(2)
                    if (rawNumber.isEmpty()) continue
                    val key = SenderNormalizer.normalizeForKey(rawNumber)
                    if (!seenNumbers.add(key)) continue
                    results.add(
                        DeviceContact(
                            name = name.ifEmpty { rawNumber },
                            phoneNumber = rawNumber,
                            photoUri = photoUri
                        )
                    )
                }
            }
        }
        return results
    }

    /** Resolves a phone number returned by Android's native ACTION_PICK contact picker. */
    fun resolvePickedPhoneUri(uri: Uri): DeviceContact? {
        return runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    val number = cursor.getString(1)?.trim().orEmpty()
                    val photo = cursor.getString(2)
                    if (number.isNotEmpty()) DeviceContact(name.ifEmpty { number }, number, photo) else null
                } else null
            }
        }.getOrNull()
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
