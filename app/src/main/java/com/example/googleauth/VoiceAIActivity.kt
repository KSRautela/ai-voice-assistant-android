package com.example.googleauth

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.googleauth.databinding.ActivityVoiceAiBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.util.Locale

class VoiceAIActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    
    private lateinit var binding: ActivityVoiceAiBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var textToSpeech: TextToSpeech
    private lateinit var llamaInference: LlamaInference
    private lateinit var contactsHelper: ContactsHelper
    
    private var isListening = false
    private var isSpeaking = false
    private var ttsInitialized = false
    
    companion object {
        private const val TAG = "VoiceAIActivity"
        private const val PERMISSION_REQUEST_CODE = 101
        private const val CONTACTS_PERMISSION_REQUEST_CODE = 102
        private const val CALL_PERMISSION_REQUEST_CODE = 103
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVoiceAiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        
        if (user == null) {
            navigateToLogin()
            return
        }
        
        binding.tvUserEmail.text = "Logged in as: ${user.email}"
        
        // Initialize components
        initializeSpeechRecognizer()
        initializeTextToSpeech()
        initializeLlamaModel()
        contactsHelper = ContactsHelper(this)
        
        // Request microphone permission (needed for voice input)
        requestMicrophonePermission()
        
        // Don't request contacts/call permissions until needed
        // They'll be requested when user tries to make a call
        
        setupButtons()
    }
    
    private fun setupButtons() {
        binding.btnStartListening.setOnClickListener {
            if (!isListening) {
                startListening()
            } else {
                stopListening()
            }
        }
        
        binding.btnGrantPermissions.setOnClickListener {
            requestContactsPermission()
            requestCallPermission()
            requestDefaultDialerPermission()
            Toast.makeText(this, "Requesting permissions...", Toast.LENGTH_SHORT).show()
        }
        
        binding.btnStopSpeaking.setOnClickListener {
            stopSpeaking()
        }
        
        binding.btnBack.setOnClickListener {
            finish()
        }
    }
    
    private fun initializeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "Ready for speech")
                updateStatus("Listening...")
            }
            
            override fun onBeginningOfSpeech() {
                Log.d(TAG, "Speech started")
            }
            
            override fun onRmsChanged(rmsdB: Float) {}
            
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                Log.d(TAG, "Speech ended")
                updateStatus("Processing...")
            }
            
            override fun onError(error: Int) {
                Log.e(TAG, "Speech recognition error: $error")
                isListening = false
                updateStatus("Error: ${getErrorText(error)}")
                binding.btnStartListening.text = "Start Listening"
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0]
                    Log.d(TAG, "Recognized: $spokenText")
                    onSpeechRecognized(spokenText)
                }
                isListening = false
                binding.btnStartListening.text = "Start Listening"
            }
            
            override fun onPartialResults(partialResults: Bundle?) {}
            
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }
    
    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this, this)
    }
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e(TAG, "TTS language not supported")
                Toast.makeText(this, "TTS language not supported", Toast.LENGTH_SHORT).show()
            } else {
                ttsInitialized = true
                Log.d(TAG, "TTS initialized successfully")
            }
        } else {
            Log.e(TAG, "TTS initialization failed")
            Toast.makeText(this, "Text-to-Speech initialization failed", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun initializeLlamaModel() {
        updateStatus("Loading AI model...")
        binding.btnStartListening.isEnabled = false
        
        lifecycleScope.launch {
            try {
                llamaInference = LlamaInference(this@VoiceAIActivity)
                val loaded = llamaInference.loadModel()
                
                if (loaded) {
                    updateStatus("AI model ready. Tap to start.")
                    binding.btnStartListening.isEnabled = true
                    Toast.makeText(this@VoiceAIActivity, "AI model loaded", Toast.LENGTH_SHORT).show()
                } else {
                    updateStatus("Failed to load AI model")
                    Toast.makeText(this@VoiceAIActivity, "Model not found. Please download it first.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing model: ${e.message}", e)
                updateStatus("Error loading model: ${e.message}")
                Toast.makeText(this@VoiceAIActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                
                // Don't crash, just disable AI features
                binding.btnStartListening.isEnabled = false
            }
        }
    }

    
    private fun requestMicrophonePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSION_REQUEST_CODE
            )
        }
    }
    
    private fun requestContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_CONTACTS),
                CONTACTS_PERMISSION_REQUEST_CODE
            )
        }
    }
    
    private fun requestCallPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CALL_PHONE),
                CALL_PERMISSION_REQUEST_CODE
            )
        }
    }
    
    private fun requestDefaultDialerPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val telecomManager = getSystemService(Context.TELECOM_SERVICE) as android.telecom.TelecomManager
            
            if (telecomManager.defaultDialerPackage != packageName) {
                val intent = Intent(android.telecom.TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                intent.putExtra(android.telecom.TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                
                try {
                    startActivity(intent)
                    Toast.makeText(this, "Please select this app as default phone app", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Log.e(TAG, "Error requesting default dialer: ${e.message}", e)
                    Toast.makeText(this, "Please set as default phone app in Settings", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "Already set as default phone app!", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "Microphone permission granted")
                    Toast.makeText(this, "Microphone permission granted", Toast.LENGTH_SHORT).show()
                } else {
                    Log.w(TAG, "Microphone permission denied")
                    Toast.makeText(this, "Microphone permission required for voice input", Toast.LENGTH_LONG).show()
                }
            }
            CONTACTS_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "Contacts permission granted")
                    Toast.makeText(this, "Contacts permission granted", Toast.LENGTH_SHORT).show()
                } else {
                    Log.w(TAG, "Contacts permission denied")
                    Toast.makeText(this, "Contacts permission needed to make calls", Toast.LENGTH_LONG).show()
                }
            }
            CALL_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "Call permission granted")
                    Toast.makeText(this, "Call permission granted", Toast.LENGTH_SHORT).show()
                } else {
                    Log.w(TAG, "Call permission denied")
                    Toast.makeText(this, "Call permission needed to make calls", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Microphone permission required", Toast.LENGTH_SHORT).show()
            requestMicrophonePermission()
            return
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        
        isListening = true
        binding.btnStartListening.text = "Listening..."
        speechRecognizer.startListening(intent)
    }
    
    private fun stopListening() {
        speechRecognizer.stopListening()
        isListening = false
        binding.btnStartListening.text = "Start Listening"
        updateStatus("Stopped listening")
    }
    
    private fun onSpeechRecognized(text: String) {
        binding.tvUserInput.text = "You: $text"
        updateStatus("Thinking...")
        
        // Check if this is a call command
        if (isCallCommand(text)) {
            handleCallCommand(text)
            return
        }
        
        // Generate AI response
        lifecycleScope.launch {
            try {
                val response = llamaInference.generateResponse(text)
                binding.tvAiResponse.text = "AI: $response"
                updateStatus("Speaking response...")
                speak(response)
            } catch (e: Exception) {
                Log.e(TAG, "Error generating response", e)
                updateStatus("Error generating response")
                Toast.makeText(this@VoiceAIActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun isCallCommand(text: String): Boolean {
        val lowerText = text.lowercase()
        return lowerText.contains("call") || 
               lowerText.contains("phone") || 
               lowerText.contains("dial") ||
               lowerText.contains("ring")
    }
    
    private fun handleCallCommand(text: String) {
        // Check permissions
        if (!contactsHelper.hasContactsPermission()) {
            binding.tvAiResponse.text = "AI: Requesting contacts permission..."
            speak("I need contacts permission to make calls.")
            requestContactsPermission()
            // Store the command to retry after permission is granted
            binding.tvUserInput.text = "You: $text (waiting for permission)"
            return
        }
        
        if (!contactsHelper.hasCallPermission()) {
            binding.tvAiResponse.text = "AI: Requesting call permission..."
            speak("I need call permission to make calls.")
            requestCallPermission()
            // Store the command to retry after permission is granted
            binding.tvUserInput.text = "You: $text (waiting for permission)"
            return
        }
        
        // Extract contact name
        val contactName = contactsHelper.extractContactNameFromCommand(text)
        
        if (contactName == null) {
            speak("I couldn't understand who you want to call. Please say 'call' followed by a name.")
            binding.tvAiResponse.text = "AI: Please specify who to call"
            return
        }
        
        // Find contact
        updateStatus("Searching for $contactName...")
        val contact = contactsHelper.findContactByName(contactName)
        
        if (contact == null) {
            speak("I couldn't find $contactName in your contacts.")
            binding.tvAiResponse.text = "AI: Contact not found: $contactName"
            return
        }
        
        // Confirm and make call
        val message = "Calling ${contact.name}"
        binding.tvAiResponse.text = "AI: $message"
        speak(message)
        
        // Make the regular call after a short delay
        lifecycleScope.launch {
            kotlinx.coroutines.delay(1500) // Wait for TTS to finish
            val success = contactsHelper.makeCall(contact.phoneNumber, contact.name)
            if (!success) {
                speak("Sorry, I couldn't make the call.")
            }
        }
    }
    
    private fun speak(text: String) {
        if (!ttsInitialized) {
            Toast.makeText(this, "Text-to-Speech not ready", Toast.LENGTH_SHORT).show()
            return
        }
        
        isSpeaking = true
        binding.btnStopSpeaking.isEnabled = true
        
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "AI_RESPONSE")
        
        // Monitor TTS completion
        textToSpeech.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                runOnUiThread {
                    updateStatus("Speaking...")
                }
            }
            
            override fun onDone(utteranceId: String?) {
                runOnUiThread {
                    isSpeaking = false
                    binding.btnStopSpeaking.isEnabled = false
                    updateStatus("Ready. Tap to speak.")
                }
            }
            
            override fun onError(utteranceId: String?) {
                runOnUiThread {
                    isSpeaking = false
                    binding.btnStopSpeaking.isEnabled = false
                    updateStatus("TTS error")
                }
            }
        })
    }
    
    private fun stopSpeaking() {
        if (isSpeaking) {
            textToSpeech.stop()
            isSpeaking = false
            binding.btnStopSpeaking.isEnabled = false
            updateStatus("Stopped speaking")
        }
    }
    
    private fun updateStatus(status: String) {
        binding.tvStatus.text = status
        Log.d(TAG, "Status: $status")
    }
    
    private fun getErrorText(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Unknown error"
        }
    }
    
    private fun navigateToLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer.destroy()
        textToSpeech.shutdown()
        llamaInference.unloadModel()
    }
}
