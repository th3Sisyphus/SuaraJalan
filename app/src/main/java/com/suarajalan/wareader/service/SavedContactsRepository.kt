package com.suarajalan.wareader.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.suarajalan.wareader.domain.MessageFilterEngine

class SavedContactsRepository(private val context: Context) {

    private val lock = Any()
    private var cachedEntries: Set<String> = emptySet()
    private var lastLoadedAtMs: Long = 0L

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun invalidateCache() {
        synchronized(lock) {
            lastLoadedAtMs = 0L
        }
    }

    fun isCallerSaved(callerNameOrNumber: String): Boolean {
        val candidate = callerNameOrNumber.trim()
        if (candidate.isEmpty()) return false
        if (!hasPermission()) return false

        val entries = getSavedEntries()
        return entries.any { saved ->
            MessageFilterEngine.matchesContactOrPhone(candidate, saved)
        }
    }

    private fun getSavedEntries(): Set<String> {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            if (cachedEntries.isNotEmpty() && (now - lastLoadedAtMs) < CACHE_TTL_MS) {
                return cachedEntries
            }
        }

        val loaded = LinkedHashSet<String>()
        try {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)?.trim()
                    if (!name.isNullOrEmpty()) loaded.add(name)
                }
            }

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val number = cursor.getString(0)?.trim()
                    if (!number.isNullOrEmpty()) loaded.add(number)
                }
            }
        } catch (_: Exception) {
            // Keep previously cached entries if query fails
        }

        synchronized(lock) {
            if (loaded.isNotEmpty()) {
                cachedEntries = loaded
            }
            lastLoadedAtMs = now
            return cachedEntries
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 5 * 60_000L
    }
}
