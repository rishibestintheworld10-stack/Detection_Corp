package com.example.detectioncorp.auth

import android.content.Context
import android.util.Base64
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.GmailScopes
import com.google.api.services.gmail.model.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Properties
import javax.mail.Session
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

class GmailAlertSender(private val context: Context) {

    /**
     * Sends the fire alert email.
     */
    suspend fun sendFireAlert(userEmail: String, recipientEmail: String, fireDetails: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Using the GoogleAccountCredential from the 'google-api-client-android' library
            val credential = GoogleAccountCredential.usingOAuth2(
                context,
                listOf(GmailScopes.GMAIL_SEND)
            )
            credential.selectedAccountName = userEmail

            val service = Gmail.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential
            ).setApplicationName("Detection Corp").build()

            // Construct the email
            val props = Properties()
            val session = Session.getDefaultInstance(props, null)
            val email = MimeMessage(session).apply {
                setFrom(InternetAddress(userEmail))
                addRecipient(javax.mail.Message.RecipientType.TO, InternetAddress(recipientEmail))
                subject = "EMERGENCY: Fire Detected"
                setText(fireDetails)
            }

            // Encode to Base64
            val buffer = ByteArrayOutputStream()
            email.writeTo(buffer)
            val encodedEmail = Base64.encodeToString(buffer.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP)

            val message = Message().apply {
                raw = encodedEmail
            }

            // Execute the send command
            service.users().messages().send("me", message).execute()

            true
        } catch (e: Exception) {
            Log.e("GmailAlertSender", "Error: ${e.message}")
            false
        }
    }
}