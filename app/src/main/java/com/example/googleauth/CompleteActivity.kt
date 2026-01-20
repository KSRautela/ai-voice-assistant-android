package com.example.googleauth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.googleauth.databinding.ActivityCompleteBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import java.io.File

class CompleteActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityCompleteBinding
    private lateinit var auth: FirebaseAuth
    
    companion object {
        private const val TAG = "CompleteActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompleteBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        
        if (user == null) {
            navigateToLogin()
            return
        }
        
        binding.tvSuccess.text = "Download Complete!"
        binding.tvMessage.text = "AI Model downloaded successfully!"
        binding.tvUserInfo.text = "User: ${user.email}"
        
        // Display file info
        displayFileInfo()
        
        binding.btnHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        
        binding.btnVoiceAI.setOnClickListener {
            startActivity(Intent(this, VoiceAIActivity::class.java))
        }
        
        binding.btnUninstall.setOnClickListener {
            uninstallModel()
        }
        
        binding.btnSignOut.setOnClickListener {
            signOut()
        }
    }
    
    private fun displayFileInfo() {
        val fileName = "Phi-3-mini-4k-instruct-q4.gguf"
        val file = File(filesDir, fileName)
        
        if (file.exists()) {
            val fileSizeMB = file.length() / (1024 * 1024)
            Log.d(TAG, "Model file exists: ${file.absolutePath}, Size: $fileSizeMB MB")
            binding.tvFileSize.text = "Size: $fileSizeMB MB"
        } else {
            Log.w(TAG, "Model file not found at expected location")
            binding.tvFileSize.text = "Size: Unknown"
        }
    }
    
    private fun uninstallModel() {
        val fileName = "Phi-3-mini-4k-instruct-q4.gguf"
        val file = File(filesDir, fileName)
        
        // Check if file exists before showing dialog
        if (!file.exists()) {
            Log.w(TAG, "AI model file not found at: ${file.absolutePath}")
            Toast.makeText(this, "Model file not found", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }
        
        val fileSizeMB = file.length() / (1024 * 1024)
        
        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Uninstall AI Model")
            .setMessage("Are you sure you want to uninstall the AI model?\n\nFile: $fileName\nSize: $fileSizeMB MB\n\nYou can re-download it later.")
            .setPositiveButton("Uninstall") { _, _ ->
                performUninstall(file, fileSizeMB)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performUninstall(file: File, fileSizeMB: Long) {
        Log.d(TAG, "Attempting to delete file: ${file.absolutePath}")
        
        // Verify file exists before deletion
        if (!file.exists()) {
            Log.e(TAG, "File disappeared before deletion")
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }
        
        try {
            val deleted = file.delete()
            
            // Verify deletion was successful
            val stillExists = file.exists()
            
            if (deleted && !stillExists) {
                Log.d(TAG, "AI model deleted successfully. Size freed: $fileSizeMB MB")
                Toast.makeText(this, "AI model uninstalled ($fileSizeMB MB freed)", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            } else {
                Log.e(TAG, "Failed to delete AI model. Deleted: $deleted, Still exists: $stillExists")
                Toast.makeText(this, "Failed to uninstall model. Please try again.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception while deleting file: ${e.message}", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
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
}
