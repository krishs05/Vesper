package com.assistant.data.datasource

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.domain.model.ContextSource
import com.assistant.domain.repository.EmbeddingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data source for accessing contacts
 */
@Singleton
class ContactsDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val embeddingGenerator: EmbeddingGenerator,
    private val embeddingRepository: EmbeddingRepository
) {
    companion object {
        private const val TAG = "ContactsDataSource"
    }
    
    /**
     * Retrieve all contacts
     */
    suspend fun getContacts(): List<Contact> = withContext(Dispatchers.IO) {
        val contacts = mutableListOf<Contact>()
        
        try {
            val projection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
            )
            
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.Contacts.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
                val hasPhoneColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                
                while (cursor.moveToNext()) {
                    val contactId = cursor.getString(idColumn)
                    val name = cursor.getString(nameColumn)
                    val hasPhone = cursor.getInt(hasPhoneColumn) > 0
                    
                    val phoneNumbers = if (hasPhone) getPhoneNumbers(contactId) else emptyList()
                    val emailAddresses = getEmailAddresses(contactId)
                    
                    contacts.add(
                        Contact(
                            id = contactId,
                            name = name,
                            phoneNumbers = phoneNumbers,
                            emailAddresses = emailAddresses
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Contacts permission not granted", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error querying contacts", e)
        }
        
        contacts
    }
    
    /**
     * Search contacts by name
     */
    suspend fun searchContacts(query: String): List<Contact> = withContext(Dispatchers.IO) {
        val contacts = getContacts()
        contacts.filter { it.name.contains(query, ignoreCase = true) }
    }
    
    /**
     * Index contacts for semantic search
     */
    suspend fun indexContacts() = withContext(Dispatchers.IO) {
        try {
            val contacts = getContacts()
            
            for (contact in contacts) {
                val content = buildContactContent(contact)
                val embeddingResult = embeddingGenerator.generateEmbedding(content)
                
                embeddingResult.onSuccess { embedding ->
                    embeddingRepository.storeEmbedding(
                        sourceType = ContextSource.CONTACTS,
                        sourceId = contact.id,
                        content = content,
                        embedding = embedding,
                        metadata = mapOf(
                            "name" to contact.name,
                            "phoneCount" to contact.phoneNumbers.size.toString()
                        )
                    )
                }
            }
            
            Log.d(TAG, "Indexed ${contacts.size} contacts")
        } catch (e: Exception) {
            Log.e(TAG, "Error indexing contacts", e)
        }
    }
    
    private fun getPhoneNumbers(contactId: String): List<String> {
        val phoneNumbers = mutableListOf<String>()
        
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { cursor ->
                val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    phoneNumbers.add(cursor.getString(numberColumn))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting phone numbers", e)
        }
        
        return phoneNumbers
    }
    
    private fun getEmailAddresses(contactId: String): List<String> {
        val emails = mutableListOf<String>()
        
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { cursor ->
                val emailColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (cursor.moveToNext()) {
                    emails.add(cursor.getString(emailColumn))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting email addresses", e)
        }
        
        return emails
    }
    
    private fun buildContactContent(contact: Contact): String {
        return buildString {
            append("Contact: ${contact.name}")
            if (contact.phoneNumbers.isNotEmpty()) {
                append(". Phone: ${contact.phoneNumbers.joinToString()}")
            }
            if (contact.emailAddresses.isNotEmpty()) {
                append(". Email: ${contact.emailAddresses.joinToString()}")
            }
        }
    }
}

/**
 * Data class representing a contact
 */
data class Contact(
    val id: String,
    val name: String,
    val phoneNumbers: List<String>,
    val emailAddresses: List<String>
)

