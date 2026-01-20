package com.example.googleauth

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.telecom.Call
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.googleauth.databinding.ActivityCallControlBinding
import java.util.Locale

class CallControlActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityCallControlBinding
    private lateinit var audioManager: AudioManager
    
    private var isSpeakerOn = false
    private var isMuted = false
    private var callStartTime = 0L
    private var isCallActive = false
    private var currentCall: Call? = null
    private var aiAssistant: CallAIAssistant? = null
    private var isAIEnabled = false
    private var isListening = false
    
    // Global exception handler to prevent crashes
    private val originalExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
    private val crashProtectionHandler = Thread.UncaughtExceptionHandler { thread, exception ->
        Log.e(TAG, "Uncaught exception in CallControlActivity: ${exception.message}", exception)
        
        try {
            // Try to handle the crash gracefully
            runOnUiThread {
                try {
                    if (::binding.isInitialized) {
                        Toast.makeText(this, "Error occurred, but call continues", Toast.LENGTH_LONG).show()
                        
                        // Reset AI state if it was the cause
                        if (isAIEnabled) {
                            Log.d(TAG, "Resetting AI due to crash")
                            disableAI()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in crash handler UI update: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in crash protection handler: ${e.message}")
            // Fall back to original handler
            originalExceptionHandler?.uncaughtException(thread, exception)
        }
    }
    
    companion object {
        private const val TAG = "CallControlActivity"
        const val EXTRA_CONTACT_NAME = "contact_name"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        
        fun start(context: Context, contactName: String, phoneNumber: String) {
            val intent = Intent(context, CallControlActivity::class.java).apply {
                putExtra(EXTRA_CONTACT_NAME, contactName)
                putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            context.startActivity(intent)
        }
    }
    
    private val callStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val state = intent?.getIntExtra("CALL_STATE", -1) ?: return
            handleCallStateChange(state)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Set up crash protection first
        Thread.setDefaultUncaughtExceptionHandler(crashProtectionHandler)
        
        super.onCreate(savedInstanceState)
        
        try {
            Log.d(TAG, "CallControlActivity onCreate started")
            
            // Keep screen on and show over everything - CRITICAL for staying in front
            try {
                window.addFlags(
                    android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN
                )
                Log.d(TAG, "Window flags set successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error setting window flags: ${e.message}", e)
                // Continue without window flags
            }
            
            // Make this activity stay on top
            try {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            } catch (e: Exception) {
                Log.e(TAG, "Error setting lock screen flags: ${e.message}", e)
            }
            
            // Initialize view binding
            try {
                binding = ActivityCallControlBinding.inflate(layoutInflater)
                setContentView(binding.root)
                Log.d(TAG, "View binding initialized successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Critical error with view binding: ${e.message}", e)
                // Try to continue with basic layout
                setContentView(android.widget.TextView(this).apply {
                    text = "Call Control Error\nCall is still active"
                    textSize = 18f
                    setPadding(32, 32, 32, 32)
                })
                return
            }
            
            // Get contact info from intent
            val contactName = intent.getStringExtra(EXTRA_CONTACT_NAME) ?: "Unknown"
            val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: ""
            
            Log.d(TAG, "CallControlActivity created for: $contactName ($phoneNumber)")
            
            // Initialize managers
            try {
                audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.mode = AudioManager.MODE_IN_CALL
                Log.d(TAG, "Audio manager initialized")
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing audio manager: ${e.message}", e)
            }
            
            currentCall = CustomInCallService.currentCall
            
            // Setup UI
            try {
                binding.tvContactName.text = contactName
                binding.tvPhoneNumber.text = phoneNumber
                updateCallStatus("Calling...")
                Log.d(TAG, "UI setup completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up UI: ${e.message}", e)
            }
            
            // Register broadcast receiver for call state changes
            try {
                val filter = IntentFilter("CALL_STATE_CHANGED")
                registerReceiver(callStateReceiver, filter, RECEIVER_NOT_EXPORTED)
                Log.d(TAG, "Broadcast receiver registered")
            } catch (e: Exception) {
                Log.e(TAG, "Error registering broadcast receiver: ${e.message}", e)
            }
            
            // Check initial call state
            try {
                currentCall?.let {
                    handleCallStateChange(it.state)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking initial call state: ${e.message}", e)
            }
            
            // Start monitoring call state
            try {
                monitorCallState()
                Log.d(TAG, "Call state monitoring started")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting call state monitoring: ${e.message}", e)
            }
            
            // Setup buttons
            try {
                setupButtons()
                Log.d(TAG, "Buttons setup completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up buttons: ${e.message}", e)
            }
            
            // Keep bringing this activity to front
            try {
                keepActivityInFront()
                Log.d(TAG, "Activity front-keeping started")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting activity front-keeping: ${e.message}", e)
            }
            
            Log.d(TAG, "CallControlActivity onCreate completed successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Critical error in onCreate: ${e.message}", e)
            
            // Try to show error but keep activity alive
            try {
                Toast.makeText(this, "Call control error, but call continues", Toast.LENGTH_LONG).show()
            } catch (e2: Exception) {
                Log.e(TAG, "Could not show error toast: ${e2.message}")
            }
        }
    }
    
    private fun keepActivityInFront() {
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                // Bring to front every 500ms while call is active
                if (!isFinishing && currentCall != null) {
                    try {
                        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        handler.postDelayed(this, 500)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error keeping activity in front: ${e.message}")
                    }
                }
            }
        }
        handler.post(runnable)
    }
    
    private fun monitorCallState() {
        // Poll call state every 500ms
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                currentCall = CustomInCallService.currentCall
                currentCall?.let {
                    handleCallStateChange(it.state)
                }
                handler.postDelayed(this, 500)
            }
        }
        handler.post(runnable)
    }
    
    private fun setupButtons() {
        // Speaker button
        binding.btnSpeaker.setOnClickListener {
            Log.d(TAG, "Speaker button clicked")
            toggleSpeaker()
        }
        
        // Mute button
        binding.btnMute.setOnClickListener {
            Log.d(TAG, "Mute button clicked")
            toggleMute()
        }
        
        // AI Assistant button
        binding.btnAIAssistant.setOnClickListener {
            Log.d(TAG, "AI Assistant button clicked")
            toggleAIAssistant()
        }
        
        // Listen button
        binding.btnListen.setOnClickListener {
            Log.d(TAG, "Listen button clicked")
            toggleListening()
        }
        
        // Simulate Speech button (for when speech recognition doesn't work)
        binding.btnTestAI.setOnClickListener {
            Log.d(TAG, "Test/Simulate button clicked")
            if (isAIEnabled && aiAssistant != null) {
                if (isListening) {
                    // If listening is active, explain limitations
                    aiAssistant?.explainCallAudioLimitations()
                } else {
                    // Otherwise simulate speech
                    simulateSpeechInput()
                }
            } else {
                testAIVoice()
            }
        }
        
        // End call button
        binding.btnEndCall.setOnClickListener {
            Log.d(TAG, "End call button clicked")
            endCall()
        }
    }
    
    private fun toggleAIAssistant() {
        try {
            Log.d(TAG, "toggleAIAssistant called, current state: $isAIEnabled")
            
            if (!::binding.isInitialized || isFinishing) {
                Log.w(TAG, "Activity not ready for AI toggle")
                return
            }
            
            isAIEnabled = !isAIEnabled
            
            if (isAIEnabled) {
                // Enable AI with ultra-safe initialization
                Log.d(TAG, "Starting safe AI initialization...")
                
                binding.btnAIAssistant.text = "🤖 Starting..."
                binding.btnAIAssistant.isEnabled = false
                Toast.makeText(this, "Initializing AI safely...", Toast.LENGTH_SHORT).show()
                
                // Use a very conservative approach with multiple safety checks
                val initHandler = android.os.Handler(android.os.Looper.getMainLooper())
                var initializationAborted = false
                
                // Set up abort mechanism if activity becomes unstable
                val abortRunnable = Runnable {
                    if (!initializationAborted) {
                        Log.e(TAG, "AI initialization taking too long, aborting for safety")
                        initializationAborted = true
                        runOnUiThread {
                            handleAIInitializationFailure("Initialization timeout - try again or check device TTS settings")
                        }
                    }
                }
                initHandler.postDelayed(abortRunnable, 12000) // 12 second timeout (increased)
                
                // Initialize AI in a completely isolated way
                Thread {
                    try {
                        Log.d(TAG, "AI initialization thread started")
                        
                        if (initializationAborted || isFinishing) {
                            Log.w(TAG, "Initialization aborted early")
                            return@Thread
                        }
                        
                        // Step 1: Create AI assistant with minimal footprint
                        val tempAIAssistant = try {
                            Log.d(TAG, "Creating lightweight AI assistant...")
                            
                            CallAIAssistant(
                                context = applicationContext, // Use application context for stability
                                onTranscript = { text ->
                                    if (!initializationAborted && !isFinishing) {
                                        try {
                                            runOnUiThread {
                                                if (::binding.isInitialized) {
                                                    binding.tvCallStatus.text = text
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Safe transcript update failed: ${e.message}")
                                        }
                                    }
                                },
                                onAIResponse = { response ->
                                    if (!initializationAborted && !isFinishing) {
                                        try {
                                            runOnUiThread {
                                                if (::binding.isInitialized) {
                                                    binding.tvCallStatus.text = response
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Safe response update failed: ${e.message}")
                                        }
                                    }
                                }
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to create AI assistant: ${e.message}", e)
                            null
                        }
                        
                        if (tempAIAssistant == null || initializationAborted || isFinishing) {
                            Log.e(TAG, "AI creation failed or aborted")
                            if (!initializationAborted) {
                                runOnUiThread {
                                    handleAIInitializationFailure("Failed to create AI - call remains stable")
                                }
                            }
                            return@Thread
                        }
                        
                        Log.d(TAG, "AI assistant created, trying simple initialization first...")
                        
                        // Step 2a: Try simple initialization first
                        var callbackReceived = false
                        
                        tempAIAssistant.initializeSimple { simpleSuccess ->
                            Log.d(TAG, "Simple AI initialization result: $simpleSuccess")
                            
                            if (callbackReceived || initializationAborted) {
                                Log.w(TAG, "Duplicate or aborted callback, ignoring")
                                return@initializeSimple
                            }
                            callbackReceived = true
                            
                            // Cancel the abort timer
                            initHandler.removeCallbacks(abortRunnable)
                            
                            if (simpleSuccess) {
                                // Simple initialization worked
                                try {
                                    runOnUiThread {
                                        if (isFinishing || !::binding.isInitialized) {
                                            Log.w(TAG, "Activity not ready for callback")
                                            try {
                                                tempAIAssistant.stop()
                                            } catch (e: Exception) {
                                                Log.e(TAG, "Error stopping AI during cleanup: ${e.message}")
                                            }
                                            return@runOnUiThread
                                        }
                                        
                                        binding.btnAIAssistant.isEnabled = true
                                        
                                        // Success - AI is ready in simple mode
                                        Log.d(TAG, "Simple AI initialization successful")
                                        aiAssistant = tempAIAssistant
                                        binding.btnAIAssistant.text = "🤖 AI Ready (Simple)"
                                        binding.btnAIAssistant.strokeColor = getColorStateList(android.R.color.holo_green_light)
                                        
                                        // Show only test button for simple mode
                                        binding.btnTestAI.visibility = android.view.View.VISIBLE
                                        binding.btnTestAI.text = "💬 Simulate Speech"
                                        binding.btnListen.visibility = android.view.View.GONE // No speech recognition in simple mode
                                        
                                        Toast.makeText(this@CallControlActivity, "AI Ready in Simple Mode! Voice output only.", Toast.LENGTH_LONG).show()
                                        
                                        // Test with a simple greeting
                                        initHandler.postDelayed({
                                            try {
                                                if (!isFinishing && aiAssistant != null) {
                                                    Log.d(TAG, "Testing simple AI...")
                                                    aiAssistant?.speakManually("AI ready in simple mode.")
                                                }
                                            } catch (e: Exception) {
                                                Log.e(TAG, "Error in simple test: ${e.message}")
                                            }
                                        }, 1000)
                                    }
                                } catch (e: Exception) {
                                    Log.e(TAG, "Error in simple success callback: ${e.message}", e)
                                    runOnUiThread {
                                        handleAIInitializationFailure("Simple mode setup error")
                                    }
                                }
                            } else {
                                // Simple initialization failed, try full initialization
                                Log.d(TAG, "Simple initialization failed, trying full initialization...")
                                
                                callbackReceived = false // Reset for full initialization
                                
                                // Restart abort timer for full initialization
                                val fullAbortRunnable = Runnable {
                                    if (!callbackReceived && !initializationAborted) {
                                        Log.e(TAG, "Full AI initialization timeout")
                                        initializationAborted = true
                                        runOnUiThread {
                                            handleAIInitializationFailure("Full initialization timeout - TTS may not be available")
                                        }
                                    }
                                }
                                initHandler.postDelayed(fullAbortRunnable, 8000)
                                
                                // Step 2b: Try full initialization
                                tempAIAssistant.initialize { fullSuccess ->
                                    Log.d(TAG, "Full AI initialization result: $fullSuccess")
                                    
                                    if (callbackReceived || initializationAborted) {
                                        Log.w(TAG, "Duplicate or aborted full callback, ignoring")
                                        return@initialize
                                    }
                                    callbackReceived = true
                                    
                                    initHandler.removeCallbacks(fullAbortRunnable)
                                    
                                    try {
                                        runOnUiThread {
                                            if (isFinishing || !::binding.isInitialized) {
                                                Log.w(TAG, "Activity not ready for full callback")
                                                try {
                                                    tempAIAssistant.stop()
                                                } catch (e: Exception) {
                                                    Log.e(TAG, "Error stopping AI during full cleanup: ${e.message}")
                                                }
                                                return@runOnUiThread
                                            }
                                            
                                            binding.btnAIAssistant.isEnabled = true
                                            
                                            if (fullSuccess) {
                                                // Full initialization worked
                                                Log.d(TAG, "Full AI initialization successful")
                                                aiAssistant = tempAIAssistant
                                                binding.btnAIAssistant.text = "🤖 AI Ready (Full)"
                                                binding.btnAIAssistant.strokeColor = getColorStateList(android.R.color.holo_green_light)
                                                
                                                // Show all control buttons
                                                binding.btnListen.visibility = android.view.View.VISIBLE
                                                binding.btnTestAI.visibility = android.view.View.VISIBLE
                                                binding.btnTestAI.text = "💬 Simulate Speech"
                                                
                                                Toast.makeText(this@CallControlActivity, "AI Ready! Full features available.", Toast.LENGTH_LONG).show()
                                                
                                            } else {
                                                // Both failed
                                                Log.e(TAG, "Both simple and full AI initialization failed")
                                                handleAIInitializationFailure("Both simple and full initialization failed - check TTS settings")
                                                try {
                                                    tempAIAssistant.stop()
                                                } catch (e: Exception) {
                                                    Log.e(TAG, "Error stopping failed full AI: ${e.message}")
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Error in full initialization callback: ${e.message}", e)
                                        runOnUiThread {
                                            handleAIInitializationFailure("Full callback error")
                                        }
                                    }
                                }
                            }
                        }
                        
                    } catch (e: Exception) {
                        Log.e(TAG, "Critical error in AI initialization thread: ${e.message}", e)
                        
                        if (!initializationAborted) {
                            initHandler.removeCallbacks(abortRunnable)
                            runOnUiThread {
                                handleAIInitializationFailure("Thread error: ${e.message} - call remains stable")
                            }
                        }
                    }
                }.apply {
                    // Set thread properties for stability
                    name = "AI-Init-Thread"
                    priority = Thread.MIN_PRIORITY // Low priority to not interfere with call
                    start()
                }
                
            } else {
                // Disable AI safely
                Log.d(TAG, "Disabling AI Assistant safely")
                disableAI()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Critical error in toggleAIAssistant: ${e.message}", e)
            
            // Ensure we don't crash the call
            try {
                if (::binding.isInitialized) {
                    binding.btnAIAssistant.isEnabled = true
                    binding.btnAIAssistant.text = "🤖 Enable AI"
                    Toast.makeText(this, "AI error, but call is stable: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } catch (e2: Exception) {
                Log.e(TAG, "Error in error handler: ${e2.message}")
            }
        }
    }
    
    private fun handleAIInitializationFailure(errorMessage: String) {
        try {
            Log.e(TAG, "AI initialization failed: $errorMessage")
            
            if (!::binding.isInitialized || isFinishing) {
                return
            }
            
            isAIEnabled = false
            aiAssistant = null
            
            binding.btnAIAssistant.text = "🤖 Enable AI"
            binding.btnAIAssistant.strokeColor = getColorStateList(android.R.color.white)
            binding.btnAIAssistant.isEnabled = true
            
            // Hide control buttons
            binding.btnListen.visibility = android.view.View.GONE
            binding.btnTestAI.visibility = android.view.View.GONE
            isListening = false
            
            // Show more helpful error message
            val helpfulMessage = when {
                errorMessage.contains("timeout") -> "AI initialization timed out. Try again or check device performance."
                errorMessage.contains("TTS") -> "Text-to-Speech failed. Check device TTS settings."
                errorMessage.contains("permission") -> "Missing permissions. Check microphone access."
                errorMessage.contains("model") -> "AI model not found. Using demo mode instead."
                else -> "AI initialization failed: $errorMessage"
            }
            
            Toast.makeText(this, helpfulMessage, Toast.LENGTH_LONG).show()
            updateCallStatus("Call active - AI failed to initialize")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in handleAIInitializationFailure: ${e.message}", e)
        }
    }
    
    private fun disableAI() {
        try {
            Log.d(TAG, "Disabling AI Assistant")
            
            if (!::binding.isInitialized) {
                return
            }
            
            binding.btnAIAssistant.text = "🤖 Enable AI"
            binding.btnAIAssistant.strokeColor = getColorStateList(android.R.color.white)
            Toast.makeText(this, "AI Disabled", Toast.LENGTH_SHORT).show()
            
            // Hide control buttons
            binding.btnListen.visibility = android.view.View.GONE
            binding.btnTestAI.visibility = android.view.View.GONE
            isListening = false
            
            // Stop AI assistant
            try {
                aiAssistant?.stop()
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping AI: ${e.message}", e)
            }
            aiAssistant = null
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in disableAI: ${e.message}", e)
        }
    }
    
    private fun toggleListening() {
        try {
            if (!isAIEnabled || aiAssistant == null) {
                Toast.makeText(this, "Enable AI Assistant first", Toast.LENGTH_SHORT).show()
                return
            }
            
            isListening = !isListening
            
            if (isListening) {
                // Start listening
                binding.btnListen.text = "🎤 Listening..."
                binding.btnListen.strokeColor = getColorStateList(android.R.color.holo_red_light)
                Toast.makeText(this, "Attempting to listen... (may not work during calls)", Toast.LENGTH_LONG).show()
                Log.d(TAG, "Starting to listen")
                
                // Test listening capability first
                aiAssistant?.testListening()
                
                // Start actual listening after a delay
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try {
                        aiAssistant?.startListening()
                        updateCallStatus("AI listening... (use Simulate Speech if not working)")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error starting listening: ${e.message}", e)
                        Toast.makeText(this@CallControlActivity, "Listen failed: ${e.message}", Toast.LENGTH_LONG).show()
                        updateCallStatus("Listening failed - use Simulate Speech button")
                    }
                }, 2000)
                
            } else {
                // Stop listening
                binding.btnListen.text = "🎤 Start Listening"
                binding.btnListen.strokeColor = getColorStateList(android.R.color.white)
                Toast.makeText(this, "Stopped listening", Toast.LENGTH_SHORT).show()
                Log.d(TAG, "Stopped listening")
                
                aiAssistant?.stopListening()
                updateCallStatus("AI ready - use buttons to interact")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in toggleListening: ${e.message}", e)
            Toast.makeText(this, "Listen toggle error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun simulateSpeechInput() {
        try {
            if (!isAIEnabled || aiAssistant == null) {
                Toast.makeText(this, "Enable AI Assistant first", Toast.LENGTH_SHORT).show()
                return
            }
            
            Log.d(TAG, "Simulating speech input for conversation")
            
            val speechInputs = listOf(
                "Hello AI, how are you today?",
                "What can you tell me about the weather?",
                "Can you help me with something?",
                "Tell me an interesting fact",
                "What time is it?",
                "How does this AI system work?",
                "Thank you for your help",
                "What else can you do?",
                "This is a test conversation",
                "Goodbye for now"
            )
            
            // Pick a random input or cycle through them
            val randomInput = speechInputs.random()
            
            Log.d(TAG, "Simulating user speech: $randomInput")
            Toast.makeText(this, "Simulating: \"$randomInput\"", Toast.LENGTH_SHORT).show()
            
            // Update UI to show the simulated input
            updateCallStatus("Simulating: $randomInput")
            
            // Process the simulated speech
            aiAssistant?.simulateUserSpeech(randomInput)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in simulateSpeechInput: ${e.message}", e)
            Toast.makeText(this, "Simulation error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun testAIVoice() {
        try {
            if (!isAIEnabled || aiAssistant == null) {
                Toast.makeText(this, "Enable AI Assistant first", Toast.LENGTH_SHORT).show()
                return
            }
            
            Log.d(TAG, "Testing AI voice and conversation")
            Toast.makeText(this, "Testing AI - multiple tests starting...", Toast.LENGTH_SHORT).show()
            
            // Test 1: Direct TTS test
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    Log.d(TAG, "Test 1: Direct TTS")
                    updateCallStatus("Test 1: Testing TTS...")
                    aiAssistant?.speakManually("Test one: Text to speech is working.")
                } catch (e: Exception) {
                    Log.e(TAG, "Error in TTS test: ${e.message}", e)
                    Toast.makeText(this@CallControlActivity, "TTS test failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }, 1000)
            
            // Test 2: AI conversation simulation
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    Log.d(TAG, "Test 2: AI conversation")
                    updateCallStatus("Test 2: Testing AI conversation...")
                    aiAssistant?.processIncomingSpeech("Hello AI, can you hear me?")
                } catch (e: Exception) {
                    Log.e(TAG, "Error in conversation test: ${e.message}", e)
                    Toast.makeText(this@CallControlActivity, "Conversation test failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }, 4000)
            
            // Test 3: Listening capability test
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    Log.d(TAG, "Test 3: Listening capability")
                    updateCallStatus("Test 3: Testing listening capability...")
                    aiAssistant?.testListening()
                } catch (e: Exception) {
                    Log.e(TAG, "Error in listening test: ${e.message}", e)
                    Toast.makeText(this@CallControlActivity, "Listening test failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }, 8000)
            
            // Test 4: Final status
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                updateCallStatus("AI tests completed - check logs for details")
                Toast.makeText(this@CallControlActivity, "AI tests completed. Check call status for results.", Toast.LENGTH_LONG).show()
            }, 12000)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in testAIVoice: ${e.message}", e)
            Toast.makeText(this, "Test error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun handleCallStateChange(state: Int) {
        when (state) {
            Call.STATE_DIALING -> {
                Log.d(TAG, "Call dialing")
                updateCallStatus("Calling...")
                binding.tvCallDuration.visibility = android.view.View.INVISIBLE
            }
            Call.STATE_RINGING -> {
                Log.d(TAG, "Call ringing")
                updateCallStatus("Ringing...")
                binding.tvCallDuration.visibility = android.view.View.INVISIBLE
            }
            Call.STATE_ACTIVE -> {
                Log.d(TAG, "Call active")
                updateCallStatus("Connected")
                binding.tvCallDuration.visibility = android.view.View.VISIBLE
                if (!isCallActive) {
                    isCallActive = true
                    callStartTime = SystemClock.elapsedRealtime()
                    startCallTimer()
                }
            }
            Call.STATE_DISCONNECTED -> {
                Log.d(TAG, "Call disconnected")
                updateCallStatus("Call Ended")
                isCallActive = false
                binding.tvCallDuration.visibility = android.view.View.INVISIBLE
                // Close activity after a short delay
                binding.root.postDelayed({
                    finish()
                }, 2000)
            }
        }
    }
    
    private fun toggleSpeaker() {
        try {
            isSpeakerOn = !isSpeakerOn
            
            Log.d(TAG, "Toggling speaker to: $isSpeakerOn")
            
            // Set audio mode and speaker
            audioManager.mode = AudioManager.MODE_IN_CALL
            audioManager.isSpeakerphoneOn = isSpeakerOn
            
            // Update UI
            if (isSpeakerOn) {
                binding.btnSpeaker.text = "Speaker ON"
                binding.btnSpeaker.strokeColor = getColorStateList(android.R.color.holo_green_light)
                Toast.makeText(this, "Speaker ON", Toast.LENGTH_SHORT).show()
            } else {
                binding.btnSpeaker.text = "Speaker"
                binding.btnSpeaker.strokeColor = getColorStateList(android.R.color.white)
                Toast.makeText(this, "Speaker OFF", Toast.LENGTH_SHORT).show()
            }
            
            Log.d(TAG, "Speaker state: ${audioManager.isSpeakerphoneOn}")
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling speaker: ${e.message}", e)
            Toast.makeText(this, "Speaker error", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun toggleMute() {
        try {
            isMuted = !isMuted
            
            Log.d(TAG, "Toggling mute to: $isMuted")
            
            audioManager.isMicrophoneMute = isMuted
            
            // Update UI
            if (isMuted) {
                binding.btnMute.text = "Unmute"
                binding.btnMute.strokeColor = getColorStateList(android.R.color.holo_red_light)
                Toast.makeText(this, "Microphone Muted", Toast.LENGTH_SHORT).show()
            } else {
                binding.btnMute.text = "Mute"
                binding.btnMute.strokeColor = getColorStateList(android.R.color.white)
                Toast.makeText(this, "Microphone Active", Toast.LENGTH_SHORT).show()
            }
            
            Log.d(TAG, "Mute state: ${audioManager.isMicrophoneMute}")
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling mute: ${e.message}", e)
            Toast.makeText(this, "Mute error", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun endCall() {
        try {
            Log.d(TAG, "Ending call")
            
            val call = CustomInCallService.currentCall
            if (call != null) {
                call.disconnect()
                Log.d(TAG, "Call disconnected via Call object")
            } else {
                Log.w(TAG, "No current call to disconnect")
            }
            
            Toast.makeText(this, "Call ended", Toast.LENGTH_SHORT).show()
            
            // Close activity after short delay
            binding.root.postDelayed({
                finish()
            }, 500)
        } catch (e: Exception) {
            Log.e(TAG, "Error ending call: ${e.message}", e)
            Toast.makeText(this, "Error ending call", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    
    private fun updateCallStatus(status: String) {
        binding.tvCallStatus.text = status
        Log.d(TAG, "Call status: $status")
    }
    
    private fun startCallTimer() {
        val runnable = object : Runnable {
            override fun run() {
                if (isCallActive && callStartTime > 0) {
                    val elapsed = SystemClock.elapsedRealtime() - callStartTime
                    val seconds = (elapsed / 1000).toInt()
                    val minutes = seconds / 60
                    val secs = seconds % 60
                    
                    binding.tvCallDuration.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
                    
                    // Update every second
                    binding.root.postDelayed(this, 1000)
                }
            }
        }
        
        binding.root.post(runnable)
    }
    
    override fun onResume() {
        super.onResume()
        Log.d(TAG, "Activity resumed")
        // Keep this activity in front
        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }
    
    override fun onPause() {
        super.onPause()
        Log.d(TAG, "Activity paused")
        // Don't let the activity be paused during a call
        if (currentCall != null && !isFinishing) {
            // Bring back to front
            val intent = Intent(this, CallControlActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
        }
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        Log.d(TAG, "New intent received")
        setIntent(intent)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Stop AI assistant
        aiAssistant?.stop()
        
        // Unregister receiver
        try {
            unregisterReceiver(callStateReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receiver: ${e.message}")
        }
        
        // Reset audio settings
        if (isSpeakerOn) {
            audioManager.isSpeakerphoneOn = false
        }
        if (isMuted) {
            audioManager.isMicrophoneMute = false
        }
    }
}
