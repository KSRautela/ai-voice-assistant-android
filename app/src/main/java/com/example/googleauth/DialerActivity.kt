package com.example.googleauth

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.googleauth.databinding.ActivityDialerBinding

class DialerActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDialerBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDialerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Handle incoming dial intent
        handleIntent(intent)
        
        binding.btnCall.setOnClickListener {
            val number = binding.etPhoneNumber.text.toString()
            if (number.isNotEmpty()) {
                makeCall(number)
            } else {
                Toast.makeText(this, "Enter a phone number", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnBack.setOnClickListener {
            finish()
        }
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIntent(it) }
    }
    
    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_DIAL -> {
                val number = intent.data?.schemeSpecificPart
                binding.etPhoneNumber.setText(number)
            }
            Intent.ACTION_VIEW -> {
                val number = intent.data?.schemeSpecificPart
                binding.etPhoneNumber.setText(number)
            }
        }
    }
    
    private fun makeCall(number: String) {
        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$number")
        }
        startActivity(intent)
        finish()
    }
}
