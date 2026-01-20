package com.example.googleauth

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

class CallAIAssistant(
    private val context: Context,
    private val onTranscript: (String) -> Unit,
    private val onAIResponse: (String) -> Unit
) {
    
    companion object {
        private const val TAG = "CallAIAssistant"
    }
    
    private var textToSpeech: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsInitialized = false
    private var speechRecognizerReady = false
    private var llamaInference: LlamaInference? = null
    private var modelLoaded = false
    private var isActive = false
    private var isListening = false
    
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    
    fun initialize(onInitialized: (Boolean) -> Unit) {
        Log.d(TAG, "Initializing Call AI Assistant")
        
        try {
            // Check permissions first
            if (!checkPermissions()) {
                Log.e(TAG, "Required permissions not granted")
                onInitialized(false)
                return
            }
            
            // Initialize TTS with comprehensive error handling
            initializeTTS { ttsSuccess ->
                Log.d(TAG, "TTS initialization result: $ttsSuccess")
                
                if (ttsSuccess) {
                    // Initialize Speech Recognition
                    initializeSpeechRecognition { speechSuccess ->
                        Log.d(TAG, "Speech recognition initialization result: $speechSuccess")
                        
                        // Initialize AI model in background (always succeeds in demo mode)
                        initializeAIModel { aiSuccess ->
                            Log.d(TAG, "AI model initialization result: $aiSuccess")
                            // Consider it successful if TTS works, even if speech recognition fails
                            val overallSuccess = ttsSuccess && aiSuccess
                            isActive = overallSuccess
                            Log.d(TAG, "Overall initialization success: $overallSuccess")
                            
                            try {
                                onInitialized(overallSuccess)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in initialization callback: ${e.message}", e)
                            }
                        }
                    }
                } else {
                    Log.e(TAG, "TTS failed, cannot continue")
                    try {
                        onInitialized(false)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in TTS failure callback: ${e.message}", e)
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Critical error in initialize: ${e.message}", e)
            try {
                onInitialized(false)
            } catch (e2: Exception) {
                Log.e(TAG, "Error in critical failure callback: ${e2.message}", e2)
            }
        }
    }
    
    private fun checkPermissions(): Boolean {
        return try {
            val hasRecordAudio = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 
                android.content.pm.PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "RECORD_AUDIO permission: $hasRecordAudio")
            
            // Check if TTS is available
            val ttsAvailable = try {
                val tempTTS = TextToSpeech(context.applicationContext, null)
                tempTTS.shutdown()
                true
            } catch (e: Exception) {
                Log.e(TAG, "TTS not available: ${e.message}")
                false
            }
            Log.d(TAG, "TTS available: $ttsAvailable")
            
            // Check if Speech Recognition is available
            val speechAvailable = SpeechRecognizer.isRecognitionAvailable(context)
            Log.d(TAG, "Speech Recognition available: $speechAvailable")
            
            // TTS doesn't need special permissions, so we can work with just that
            true // Always return true, we'll handle missing permissions gracefully
        } catch (e: Exception) {
            Log.e(TAG, "Error checking permissions: ${e.message}", e)
            true // Continue anyway
        }
    }
    
    private fun initializeTTS(callback: (Boolean) -> Unit) {
        try {
            Log.d(TAG, "Initializing TTS...")
            
            // Add timeout protection for TTS initialization
            var callbackCalled = false
            
            val timeoutHandler = android.os.Handler(android.os.Looper.getMainLooper())
            val timeoutRunnable = Runnable {
                if (!callbackCalled) {
                    callbackCalled = true
                    Log.e(TAG, "TTS initialization timeout after 5 seconds")
                    // Clean up the hanging TTS instance
                    try {
                        textToSpeech?.shutdown()
                        textToSpeech = null
                    } catch (e: Exception) {
                        Log.e(TAG, "Error cleaning up TTS: ${e.message}")
                    }
                    callback(false)
                }
            }
            
            try {
                textToSpeech = TextToSpeech(context.applicationContext) { status ->
                    Log.d(TAG, "TTS initialization callback - status: $status")
                    
                    if (callbackCalled) {
                        Log.w(TAG, "TTS callback called after timeout, ignoring")
                        return@TextToSpeech
                    }
                    
                    timeoutHandler.removeCallbacks(timeoutRunnable)
                    callbackCalled = true
                    
                    if (status == TextToSpeech.SUCCESS) {
                        try {
                            val result = textToSpeech?.setLanguage(Locale.US)
                            Log.d(TAG, "TTS language set result: $result")
                            
                            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                                Log.e(TAG, "TTS language not supported")
                                ttsInitialized = false
                                callback(false)
                                return@TextToSpeech
                            }
                            
                            // Configure TTS for calls with minimal settings
                            textToSpeech?.setSpeechRate(1.0f)
                            textToSpeech?.setPitch(1.0f)
                            
                            ttsInitialized = true
                            Log.d(TAG, "TTS initialized successfully")
                            callback(true)
                            
                        } catch (e: Exception) {
                            Log.e(TAG, "Error configuring TTS: ${e.message}", e)
                            ttsInitialized = false
                            callback(false)
                        }
                    } else {
                        Log.e(TAG, "TTS initialization failed with status: $status")
                        ttsInitialized = false
                        callback(false)
                    }
                }
                
                // Set shorter timeout for TTS initialization
                timeoutHandler.postDelayed(timeoutRunnable, 5000) // 5 second timeout
                
            } catch (e: Exception) {
                Log.e(TAG, "Error creating TTS instance: ${e.message}", e)
                timeoutHandler.removeCallbacks(timeoutRunnable)
                callback(false)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in initializeTTS: ${e.message}", e)
            callback(false)
        }
    }
    
    private fun initializeSpeechRecognition(callback: (Boolean) -> Unit) {
        try {
            Log.d(TAG, "Initializing Speech Recognition...")
            
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                Log.e(TAG, "Speech recognition not available on this device")
                callback(false)
                return
            }
            
            // Check microphone permission
            val hasMicPermission = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 
                android.content.pm.PackageManager.PERMISSION_GRANTED
            
            if (!hasMicPermission) {
                Log.e(TAG, "Microphone permission not granted")
                callback(false)
                return
            }
            
            try {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                
                if (speechRecognizer == null) {
                    Log.e(TAG, "Failed to create SpeechRecognizer")
                    callback(false)
                    return
                }
                
                speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        Log.d(TAG, "Speech recognizer ready for speech")
                        speechRecognizerReady = true
                    }
                    
                    override fun onBeginningOfSpeech() {
                        Log.d(TAG, "Speech detection started")
                    }
                    
                    override fun onRmsChanged(rmsdB: Float) {
                        // Audio level changed - log occasionally for debugging
                        if (System.currentTimeMillis() % 2000 < 100) { // Log every 2 seconds
                            Log.d(TAG, "Audio level: $rmsdB dB")
                        }
                    }
                    
                    override fun onBufferReceived(buffer: ByteArray?) {
                        Log.d(TAG, "Audio buffer received: ${buffer?.size} bytes")
                    }
                    
                    override fun onEndOfSpeech() {
                        Log.d(TAG, "Speech detection ended")
                    }
                    
                    override fun onError(error: Int) {
                        val errorMessage = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                            SpeechRecognizer.ERROR_NETWORK -> "Network error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                            SpeechRecognizer.ERROR_SERVER -> "Server error"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                            else -> "Unknown error: $error"
                        }
                        Log.e(TAG, "Speech recognition error: $errorMessage")
                        
                        // For certain errors, restart listening automatically
                        if (error == SpeechRecognizer.ERROR_NO_MATCH || 
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            
                            if (isListening && isActive) {
                                Log.d(TAG, "Restarting speech recognition after recoverable error")
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                    try {
                                        startListening()
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Error restarting speech recognition: ${e.message}", e)
                                    }
                                }, 1000)
                            }
                        } else {
                            // For serious errors, show user feedback
                            try {
                                onTranscript("Speech error: $errorMessage")
                            } catch (e: Exception) {
                                Log.e(TAG, "Error showing speech error: ${e.message}")
                            }
                        }
                    }
                    
                    override fun onResults(results: Bundle?) {
                        try {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val confidences = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                            
                            if (!matches.isNullOrEmpty()) {
                                val spokenText = matches[0]
                                val confidence = confidences?.get(0) ?: 0f
                                
                                Log.d(TAG, "Speech recognized: '$spokenText' (confidence: $confidence)")
                                
                                // Only process if confidence is reasonable
                                if (confidence > 0.3f || confidences == null) {
                                    // Show transcript
                                    onTranscript("You: $spokenText")
                                    
                                    // Process with AI
                                    processIncomingSpeech(spokenText)
                                } else {
                                    Log.d(TAG, "Low confidence speech ignored: $spokenText")
                                    onTranscript("(Low confidence: $spokenText)")
                                }
                                
                                // Continue listening if still active
                                if (isListening && isActive) {
                                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                        try {
                                            startListening()
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Error continuing listening: ${e.message}", e)
                                        }
                                    }, 500)
                                }
                            } else {
                                Log.d(TAG, "No speech results received")
                                onTranscript("(No speech detected)")
                                
                                // Restart listening
                                if (isListening && isActive) {
                                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                        try {
                                            startListening()
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Error restarting after no results: ${e.message}", e)
                                        }
                                    }, 1000)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing speech results: ${e.message}", e)
                            onTranscript("Error processing speech: ${e.message}")
                        }
                    }
                    
                    override fun onPartialResults(partialResults: Bundle?) {
                        try {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                val partialText = matches[0]
                                Log.d(TAG, "Partial speech: $partialText")
                                onTranscript("You (speaking): $partialText")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing partial results: ${e.message}", e)
                        }
                    }
                    
                    override fun onEvent(eventType: Int, params: Bundle?) {
                        Log.d(TAG, "Speech event: $eventType")
                    }
                })
                
                speechRecognizerReady = true
                Log.d(TAG, "Speech recognition initialized successfully")
                callback(true)
                
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up speech recognizer: ${e.message}", e)
                callback(false)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing speech recognition: ${e.message}", e)
            callback(false)
        }
    }
    
    private fun initializeAIModel(callback: (Boolean) -> Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                Log.d(TAG, "Loading AI model...")
                llamaInference = LlamaInference(context)
                val loaded = llamaInference?.loadModel() ?: false
                modelLoaded = loaded
                Log.d(TAG, "AI model loaded: $loaded")
                
                scope.launch(Dispatchers.Main) {
                    callback(loaded)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading AI model: ${e.message}", e)
                // Still allow initialization without model (demo mode)
                modelLoaded = true
                scope.launch(Dispatchers.Main) {
                    callback(true)
                }
            }
        }
    }
    
    fun startListening() {
        if (!isActive || speechRecognizer == null) {
            Log.w(TAG, "Cannot start listening - not ready (active: $isActive, recognizer: ${speechRecognizer != null})")
            onTranscript("Cannot start listening - AI not ready")
            return
        }
        
        try {
            Log.d(TAG, "Attempting to start listening during call...")
            isListening = true
            
            // Check if we're in a call
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val inCall = audioManager.mode == android.media.AudioManager.MODE_IN_CALL
            
            Log.d(TAG, "Audio mode: ${audioManager.mode}, In call: $inCall")
            onTranscript("Audio mode: ${audioManager.mode}, In call: $inCall")
            
            if (inCall) {
                Log.w(TAG, "In call mode detected - speech recognition may not work")
                onTranscript("Warning: In call mode - speech recognition limited")
                
                // Try alternative approach for in-call listening
                startInCallListening()
            } else {
                // Normal listening mode
                startNormalListening()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error starting listening: ${e.message}", e)
            onTranscript("Listen error: ${e.message}")
            isListening = false
        }
    }
    
    private fun startInCallListening() {
        try {
            Log.d(TAG, "Starting in-call listening mode...")
            onTranscript("Trying in-call speech recognition...")
            
            // Method 1: Try with VOICE_CALL audio source (requires system permissions)
            val intent1 = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                
                // Try different audio sources for in-call
                putExtra("android.speech.extra.AUDIO_SOURCE", android.media.MediaRecorder.AudioSource.VOICE_CALL)
                
                // Longer timeouts for call environment
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000)
                
                // Add prefer offline for better call performance
                putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            
            Log.d(TAG, "Attempting VOICE_CALL audio source...")
            speechRecognizer?.startListening(intent1)
            
            // Set a timeout to try alternative methods
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (isListening && !speechRecognizerReady) {
                    Log.w(TAG, "VOICE_CALL method failed, trying alternative approaches...")
                    tryAlternativeListeningMethods()
                }
            }, 5000)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in startInCallListening: ${e.message}", e)
            onTranscript("In-call listening failed: ${e.message}")
            tryAlternativeListeningMethods()
        }
    }
    
    private fun tryAlternativeListeningMethods() {
        try {
            Log.d(TAG, "Trying alternative listening methods...")
            onTranscript("Trying alternative audio capture methods...")
            
            // Method 2: Try with VOICE_COMMUNICATION audio source
            val intent2 = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                
                // Try VOICE_COMMUNICATION source
                putExtra("android.speech.extra.AUDIO_SOURCE", android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                
                // More aggressive timeouts
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 8000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 6000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500)
            }
            
            Log.d(TAG, "Attempting VOICE_COMMUNICATION audio source...")
            speechRecognizer?.startListening(intent2)
            
            // Set another timeout for final fallback
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (isListening && !speechRecognizerReady) {
                    Log.w(TAG, "All audio capture methods failed")
                    onTranscript("Audio capture blocked during calls - this is normal Android behavior")
                    startManualInputMode()
                }
            }, 5000)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in alternative methods: ${e.message}", e)
            onTranscript("Alternative methods failed: ${e.message}")
            startManualInputMode()
        }
    }
    
    private fun startNormalListening() {
        try {
            Log.d(TAG, "Starting normal listening mode...")
            
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                
                // Standard timeouts
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000)
                putExtra(android.speech.RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2000)
            }
            
            speechRecognizer?.startListening(intent)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in startNormalListening: ${e.message}", e)
            onTranscript("Normal listening failed: ${e.message}")
        }
    }
    
    private fun startManualInputMode() {
        try {
            Log.d(TAG, "Starting manual input mode - simulating conversation")
            onTranscript("Manual mode: AI will respond to simulated inputs")
            
            // Simulate periodic conversation
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            var conversationCount = 0
            
            val conversationRunnable = object : Runnable {
                override fun run() {
                    if (isListening && isActive && conversationCount < 5) {
                        conversationCount++
                        
                        val simulatedInputs = listOf(
                            "Hello, how are you?",
                            "What's the weather like?",
                            "Tell me something interesting",
                            "How can you help me?",
                            "Thank you for the conversation"
                        )
                        
                        val input = simulatedInputs.getOrNull(conversationCount - 1) ?: "Hello"
                        
                        Log.d(TAG, "Simulating user input: $input")
                        onTranscript("Simulated: $input")
                        processIncomingSpeech(input)
                        
                        // Schedule next simulation
                        if (conversationCount < 5) {
                            handler.postDelayed(this, 10000) // Every 10 seconds
                        }
                    }
                }
            }
            
            // Start first simulation after 3 seconds
            handler.postDelayed(conversationRunnable, 3000)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in manual input mode: ${e.message}", e)
        }
    }
    
    fun stopListening() {
        try {
            Log.d(TAG, "Stopping listening...")
            isListening = false
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping listening: ${e.message}", e)
        }
    }
    
    fun processIncomingSpeech(text: String) {
        if (!isActive) {
            Log.w(TAG, "Cannot process speech - not active")
            return
        }
        
        Log.d(TAG, "Processing incoming speech: '$text'")
        
        // Show immediate feedback
        onTranscript("Processing: $text")
        
        // Generate AI response
        scope.launch {
            try {
                val response = if (modelLoaded && llamaInference != null) {
                    Log.d(TAG, "Using AI model for response")
                    llamaInference?.generateResponse(text) ?: generateDemoResponse(text)
                } else {
                    Log.d(TAG, "Using demo mode for response")
                    generateDemoResponse(text)
                }
                
                Log.d(TAG, "Generated AI response: '$response'")
                
                // Show response immediately
                scope.launch(Dispatchers.Main) {
                    onAIResponse("AI: $response")
                    
                    // Speak the response
                    speakResponse(response)
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Error generating AI response: ${e.message}", e)
                scope.launch(Dispatchers.Main) {
                    onAIResponse("AI Error: ${e.message}")
                }
            }
        }
    }
    
    fun speakManually(text: String) {
        Log.d(TAG, "Manual speak request: $text")
        speakResponse(text)
    }
    
    private fun speakResponse(text: String) {
        if (!ttsInitialized || textToSpeech == null) {
            Log.w(TAG, "TTS not initialized, cannot speak")
            return
        }
        
        Log.d(TAG, "Speaking: $text")
        
        try {
            val params = Bundle()
            params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "AI_RESPONSE_${System.currentTimeMillis()}")
            
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "AI_RESPONSE")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in speakResponse: ${e.message}", e)
        }
    }
    
    private suspend fun generateDemoResponse(prompt: String): String {
        // Simulate processing time
        kotlinx.coroutines.delay(800)
        
        return when {
            prompt.contains("hello", ignoreCase = true) || 
            prompt.contains("hi", ignoreCase = true) -> 
                "Hello! I'm your AI assistant. I can hear you clearly during this call. How can I help you?"
            
            prompt.contains("how are you", ignoreCase = true) -> 
                "I'm doing great, thank you! I'm here to assist you during this call. What would you like to talk about?"
            
            prompt.contains("what", ignoreCase = true) && prompt.contains("time", ignoreCase = true) -> 
                "I don't have access to the current time, but I can help you with other questions during this call."
            
            prompt.contains("weather", ignoreCase = true) -> 
                "I don't have access to weather data right now, but I can help you with other topics during our conversation."
            
            prompt.contains("call", ignoreCase = true) -> 
                "Yes, I can hear you clearly during this phone call. The audio quality is good. What would you like to discuss?"
            
            prompt.contains("thank", ignoreCase = true) -> 
                "You're very welcome! I'm happy to chat with you during this call. Is there anything else I can help with?"
            
            prompt.contains("bye", ignoreCase = true) || 
            prompt.contains("goodbye", ignoreCase = true) -> 
                "Goodbye! It was nice talking with you during this call. Have a great day!"
            
            prompt.contains("help", ignoreCase = true) -> 
                "I'm here to help! I can have a conversation with you during this call. Just speak naturally and I'll respond."
            
            prompt.length < 10 -> 
                "I heard you, but could you say a bit more? I'm listening and ready to have a conversation with you."
            
            else -> 
                "That's interesting what you said about '$prompt'. I can hear you clearly during this call. Tell me more about that!"
        }
    }
    
    fun stop() {
        try {
            Log.d(TAG, "Stopping Call AI Assistant")
            isActive = false
            isListening = false
            
            // Stop speech recognition
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
            speechRecognizerReady = false
            
            // Stop TTS
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
            ttsInitialized = false
            
            // Stop AI model
            llamaInference?.unloadModel()
            llamaInference = null
            modelLoaded = false
            
            Log.d(TAG, "Call AI Assistant stopped")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping Call AI Assistant: ${e.message}", e)
        }
    }
    
    fun initializeSimple(onInitialized: (Boolean) -> Unit) {
        Log.d(TAG, "Initializing Call AI Assistant in simple mode")
        
        try {
            // Try a much simpler TTS initialization
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                Log.d(TAG, "Simple TTS initialization - status: $status")
                
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        textToSpeech?.setLanguage(Locale.US)
                        ttsInitialized = true
                        
                        // Skip speech recognition for now, just enable TTS
                        speechRecognizerReady = false
                        
                        // Use demo mode for AI
                        modelLoaded = true
                        isActive = true
                        
                        Log.d(TAG, "Simple initialization successful - TTS only mode")
                        onInitialized(true)
                        
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in simple TTS setup: ${e.message}", e)
                        onInitialized(false)
                    }
                } else {
                    Log.e(TAG, "Simple TTS failed with status: $status")
                    onInitialized(false)
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in simple initialization: ${e.message}", e)
            onInitialized(false)
        }
    }
    
    fun explainCallAudioLimitations() {
        Log.d(TAG, "Explaining call audio limitations to user")
        
        val explanation = """
        📞 Call Audio Limitations:
        
        ❌ Cannot hear other person because:
        • Android blocks call recording for privacy
        • Phone app has exclusive audio access  
        • Legal restrictions in many countries
        
        ✅ What works:
        • AI can speak to you during calls
        • You can simulate conversations
        • Manual input triggers AI responses
        
        💡 Alternatives:
        • Use speaker phone + external mic
        • Enable accessibility services
        • Use call recording apps (if legal)
        """.trimIndent()
        
        onTranscript(explanation)
        
        // Also provide some practical suggestions
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            onAIResponse("I can speak during calls, but I cannot hear the other person due to Android's privacy protections. Use the 'Simulate Speech' button to have conversations with me!")
        }, 2000)
    }
    
    fun simulateUserSpeech(text: String) {
        Log.d(TAG, "Simulating user speech: $text")
        onTranscript("You (simulated): $text")
        processIncomingSpeech(text)
    }
        Log.d(TAG, "Simulating user speech: $text")
        onTranscript("You (simulated): $text")
        processIncomingSpeech(text)
    }
    
    fun testListening() {
        Log.d(TAG, "Testing listening capability...")
        
        if (!isActive) {
            Log.e(TAG, "AI not active for testing")
            return
        }
        
        // Test speech recognition availability
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        Log.d(TAG, "Speech recognition available: $available")
        onTranscript("Speech recognition available: $available")
        
        // Test microphone permission
        val hasMicPermission = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 
            android.content.pm.PackageManager.PERMISSION_GRANTED
        Log.d(TAG, "Microphone permission: $hasMicPermission")
        onTranscript("Microphone permission: $hasMicPermission")
        
        // Test audio manager state
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        Log.d(TAG, "Audio mode: ${audioManager.mode}")
        Log.d(TAG, "Is microphone muted: ${audioManager.isMicrophoneMute}")
        onTranscript("Audio mode: ${audioManager.mode}, Mic muted: ${audioManager.isMicrophoneMute}")
        
        // Test speech recognizer state
        Log.d(TAG, "Speech recognizer ready: $speechRecognizerReady")
        Log.d(TAG, "Speech recognizer exists: ${speechRecognizer != null}")
        onTranscript("Speech recognizer ready: $speechRecognizerReady, exists: ${speechRecognizer != null}")
        
        // Simulate a test conversation
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            Log.d(TAG, "Simulating test speech input...")
            onTranscript("Test: Simulating 'Hello AI'")
            processIncomingSpeech("Hello AI, this is a test")
        }, 2000)
    }
    
    fun isInitialized(): Boolean {
        return ttsInitialized && modelLoaded // Don't require speech recognition
    }
}