package com.example.detectioncorp.auth

import android.app.Activity
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.gmail.GmailScopes

class GoogleAuthManager(private val activity: Activity) {

    // Requesting GMAIL_SEND scope specifically for automated alerts
    private val gmailScope = Scope(GmailScopes.GMAIL_SEND)

    private val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestEmail()
        .requestScopes(gmailScope)
        .build()

    private val googleSignInClient: GoogleSignInClient = GoogleSignIn.getClient(activity, gso)

    /**
     * Checks if a user is already signed in and has the Gmail Send permission.
     */
    fun isAuthorized(): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(activity)
        return account != null && GoogleSignIn.hasPermissions(account, gmailScope)
    }

    /**
     * Gets the current signed-in account.
     */
    fun getAccount(): GoogleSignInAccount? {
        return GoogleSignIn.getLastSignedInAccount(activity)
    }

    /**
     * Returns the intent to launch the Google Sign-In activity.
     */
    fun getSignInIntent(): Intent {
        return googleSignInClient.signInIntent
    }

    fun signOut(onComplete: () -> Unit) {
        googleSignInClient.signOut().addOnCompleteListener { onComplete() }
    }
}