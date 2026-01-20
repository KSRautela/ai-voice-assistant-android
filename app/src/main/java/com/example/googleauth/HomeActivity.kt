package com.example.googleauth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.googleauth.databinding.ActivityHomeBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHomeBinding
    private lateinit var auth: FirebaseAuth
    
    companion object {
        private const val TAG = "HomeActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        
        // If no user is logged in, redirect to login
        if (user == null) {
            navigateToLogin()
            return
        }
        
        // Display user info
        binding.tvWelcome.text = "Welcome, ${user.displayName ?: user.email}"
        binding.tvEmail.text = "Email: ${user.email}"
        
        binding.btnSignOut.setOnClickListener {
            signOut()
        }
        
        binding.btnDownload.setOnClickListener {
            navigateToDownload()
        }
    }
    
    private fun signOut() {
        // Sign out from Firebase
        auth.signOut()
        
        // Sign out from Google
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        
        val googleSignInClient = GoogleSignIn.getClient(this, gso)
        googleSignInClient.signOut().addOnCompleteListener {
            Log.d(TAG, "User signed out successfully")
            Toast.makeText(this, "Signed out successfully", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }
    
    private fun navigateToLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
    
    private fun navigateToDownload() {
        startActivity(Intent(this, DownloadActivity::class.java))
    }
    
    override fun onBackPressed() {
        // Prevent going back to login screen
        super.onBackPressed()
    }
}
