package com.example.googleauth

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat

data class Contact(
    val name: String,
    val phoneNumber: String
)

class ContactsHelper(private val context: Context) {
    
    companion object {
        private const val TAG = "ContactsHelper"
    }
    
    /**
     * Check if we have contacts permission
     */
    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Check if we have call permission
     */
    fun hasCallPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Get all contacts from the device
     */
    fun getAllContacts(): List<Contact> {
        if (!hasContactsPermission()) {
            Log.w(TAG, "No contacts permission")
            return emptyList()
        }
        
        val contacts = mutableListOf<Contact>()
        
        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )
            
            cursor?.use {
                val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                
                while (it.moveToNext()) {
                    val name = it.getString(nameIndex) ?: continue
                    val number = it.getString(numberIndex) ?: continue
                    
                    contacts.add(Contact(name, number))
                }
            }
            
            Log.d(TAG, "Found ${contacts.size} contacts")
        } catch (e: Exception) {
            Log.e(TAG, "Error reading contacts: ${e.message}", e)
        }
        
        return contacts
    }
    
    /**
     * Search for a contact by name (fuzzy matching)
     */
    fun findContactByName(name: String): Contact? {
        val allContacts = getAllContacts()
        val searchName = name.lowercase().trim()
        
        // Exact match first
        var match = allContacts.find { it.name.lowercase() == searchName }
        if (match != null) return match
        
        // Contains match
        match = allContacts.find { it.name.lowercase().contains(searchName) }
        if (match != null) return match
        
        // Starts with match
        match = allContacts.find { it.name.lowercase().startsWith(searchName) }
        if (match != null) return match
        
        // Word match (any word in the name)
        match = allContacts.find { contact ->
            contact.name.lowercase().split(" ").any { it.startsWith(searchName) }
        }
        
        return match
    }
    
    /**
     * Make a phone call using custom InCallService
     */
    fun makeCall(phoneNumber: String, contactName: String = "Unknown"): Boolean {
        if (!hasCallPermission()) {
            Log.w(TAG, "No call permission")
            return false
        }
        
        try {
            Log.d(TAG, "Initiating regular call to $contactName ($phoneNumber)")
            
            // Store contact info for when InCallService picks up the call
            val prefs = context.getSharedPreferences("call_prefs", Context.MODE_PRIVATE)
            prefs.edit().apply {
                putString("pending_contact_name", contactName)
                putString("pending_phone_number", phoneNumber)
                apply()
            }
            
            // Initiate the call - InCallService will handle the UI
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:${phoneNumber.replace(" ", "")}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error making call: ${e.message}", e)
            return false
        }
    }
    
    /**
     * Extract contact name from a voice command
     * Examples: "call john", "phone mom", "dial sarah"
     */
    fun extractContactNameFromCommand(command: String): String? {
        val lowerCommand = command.lowercase().trim()
        
        // Remove common call-related words
        val callWords = listOf("call", "phone", "dial", "ring", "contact")
        var name = lowerCommand
        
        for (word in callWords) {
            name = name.replace(word, "").trim()
        }
        
        // Remove common articles and prepositions
        name = name.replace(Regex("\\b(the|a|an|to|my)\\b"), "").trim()
        
        return if (name.isNotEmpty()) name else null
    }
}
