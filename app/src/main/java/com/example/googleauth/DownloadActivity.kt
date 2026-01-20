package com.example.googleauth

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import com.example.googleauth.databinding.ActivityDownloadBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

class DownloadActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDownloadBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var isDownloading = false
    
    companion object {
        private const val TAG = "DownloadActivity"
        private const val DOWNLOAD_URL_KEY = "downloadUrl"
        private const val PERMISSION_REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDownloadBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        
        val user = auth.currentUser
        if (user == null) {
            navigateToLogin()
            return
        }
        
        binding.tvUserEmail.text = "Logged in as: ${user.email}"
        
        // Check if file already exists
        val fileName = "Phi-3-mini-4k-instruct-q4.gguf"
        val file = java.io.File(filesDir, fileName)
        
        if (file.exists()) {
            Log.d(TAG, "File already exists, navigating to CompleteActivity")
            navigateToComplete()
            return
        }
        
        // Request permissions first
        requestPermissions()
        
        // Fetch download URL from Firestore
        fetchDownloadUrl(user.uid)
        
        binding.btnDownload.setOnClickListener {
            if (!isDownloading) {
                downloadFile()
            }
        }
        
        binding.btnSignOut.setOnClickListener {
            signOut()
        }
    }
    
    private fun requestPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ uses READ_MEDIA_IMAGES instead
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
                    PERMISSION_REQUEST_CODE
                )
            }
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            // Android 11-12
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    PERMISSION_REQUEST_CODE
                )
            }
        } else {
            // Android 10 and below
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE),
                    PERMISSION_REQUEST_CODE
                )
            }
        }
    }
    
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Storage permissions granted")
                Toast.makeText(this, "Storage permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Log.w(TAG, "Storage permissions denied")
                Toast.makeText(this, "Storage permission denied - download may fail", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun fetchDownloadUrl(userId: String) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                val downloadUrl = document.getString(DOWNLOAD_URL_KEY)
                Log.d(TAG, "Fetched download URL: $downloadUrl")
                if (!downloadUrl.isNullOrEmpty()) {
                    binding.tvDownloadUrl.text = "Phi-3 Mini AI Model Ready"
                    binding.btnDownload.isEnabled = true
                } else {
                    binding.tvDownloadUrl.text = "No file available for download"
                    binding.btnDownload.isEnabled = false
                    Log.w(TAG, "Download URL is empty or null")
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Error fetching download URL", e)
                binding.tvDownloadUrl.text = "Error loading file: ${e.message}"
            }
    }
    
    private fun downloadFile() {
        isDownloading = true
        binding.btnDownload.isEnabled = false
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.tvProgress.visibility = android.view.View.VISIBLE
        
        // Hugging Face direct download URL
        val downloadUrl = "https://huggingface.co/Ksr13/Phi-3-mini-4k-instruct-q4/resolve/main/Phi-3-mini-4k-instruct-q4.gguf?download=true"
        
        thread {
            try {
                Log.d(TAG, "Starting download from Hugging Face...")
                
                val client = OkHttpClient.Builder()
                    .connectTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .writeTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .build()
                    
                val request = Request.Builder()
                    .url(downloadUrl)
                    .header("User-Agent", "Mozilla/5.0")
                    .build()
                
                val response = client.newCall(request).execute()
                Log.d(TAG, "Response code: ${response.code}")
                
                if (!response.isSuccessful) {
                    runOnUiThread {
                        Toast.makeText(this, "Download failed: ${response.code}", Toast.LENGTH_SHORT).show()
                        resetDownloadUI()
                    }
                    response.close()
                    return@thread
                }
                
                val body = response.body ?: return@thread
                val contentLength = body.contentLength()
                
                Log.d(TAG, "Starting file download, size: $contentLength bytes")
                
                // Save to app-specific internal storage
                val fileName = "Phi-3-mini-4k-instruct-q4.gguf"
                val file = File(filesDir, fileName)
                
                val inputStream = body.byteStream()
                val outputStream = FileOutputStream(file)
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalBytesRead = 0L
                
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalBytesRead += bytesRead
                    
                    val progress = if (contentLength > 0) {
                        ((totalBytesRead * 100) / contentLength).toInt()
                    } else {
                        0
                    }
                    
                    val mbDownloaded = totalBytesRead / (1024 * 1024)
                    
                    runOnUiThread {
                        if (contentLength > 0) {
                            binding.progressBar.progress = progress
                            binding.tvProgress.text = "$progress% ($mbDownloaded MB)"
                        } else {
                            binding.tvProgress.text = "$mbDownloaded MB"
                        }
                    }
                }
                
                inputStream.close()
                outputStream.close()
                response.close()
                
                val fileSizeMB = totalBytesRead / (1024 * 1024)
                Log.d(TAG, "Download complete! Size: $fileSizeMB MB, Path: ${file.absolutePath}")
                
                runOnUiThread {
                    Toast.makeText(this, "Model downloaded! ($fileSizeMB MB)", Toast.LENGTH_LONG).show()
                    navigateToComplete()
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Download error: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(this, "Download error: ${e.message}", Toast.LENGTH_SHORT).show()
                    resetDownloadUI()
                }
            }
        }
    }
    
    private fun resetDownloadUI() {
        isDownloading = false
        binding.btnDownload.isEnabled = true
        binding.progressBar.visibility = android.view.View.GONE
        binding.tvProgress.visibility = android.view.View.GONE
        binding.progressBar.progress = 0
    }
    
    private fun navigateToComplete() {
        startActivity(Intent(this, CompleteActivity::class.java))
        finish()
    }
    
    private fun signOut() {
        auth.signOut()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
    
    private fun navigateToLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
