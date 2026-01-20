package com.example.googleauth

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log

class CustomInCallService : InCallService() {
    
    companion object {
        private const val TAG = "CustomInCallService"
        var currentCall: Call? = null
        var instance: CustomInCallService? = null
    }
    
    private val mainHandler = Handler(Looper.getMainLooper())
    private var keepAliveRunnable: Runnable? = null
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.d(TAG, "Service created")
        
        // Start keep-alive mechanism to maintain service priority
        startKeepAlive()
    }
    
    private fun startKeepAlive() {
        keepAliveRunnable = object : Runnable {
            override fun run() {
                try {
                    // Maintain service priority and prevent system takeover
                    if (currentCall != null) {
                        Log.d(TAG, "Maintaining service priority")
                        requestShowInCallUi()
                    }
                    mainHandler.postDelayed(this, 2000) // Every 2 seconds
                } catch (e: Exception) {
                    Log.e(TAG, "Error in keep-alive: ${e.message}")
                }
            }
        }
        mainHandler.post(keepAliveRunnable!!)
    }
    
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        Log.d(TAG, "Call added - State: ${call.state}")
        
        currentCall = call
        
        // Immediately assert control over the call
        try {
            requestShowInCallUi()
            setAudioRoute(CallAudioState.ROUTE_EARPIECE)
        } catch (e: Exception) {
            Log.e(TAG, "Error asserting call control: ${e.message}")
        }
        
        // Get call details safely
        val contactName = try {
            call.details?.handle?.schemeSpecificPart ?: "Unknown"
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact name: ${e.message}")
            "Unknown"
        }
        
        val phoneNumber = try {
            call.details?.handle?.schemeSpecificPart ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting phone number: ${e.message}")
            ""
        }
        
        Log.d(TAG, "Launching CallControlActivity for: $contactName")
        
        // Launch our custom call UI with maximum priority flags
        val intent = Intent(this, CallControlActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT
            putExtra(CallControlActivity.EXTRA_CONTACT_NAME, contactName)
            putExtra(CallControlActivity.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra("CALL_STATE", call.state)
            putExtra("SERVICE_PRIORITY", true) // Mark as high priority
        }
        
        try {
            startActivity(intent)
            Log.d(TAG, "CallControlActivity started successfully")
            
            // Double-check that we maintain control
            mainHandler.postDelayed({
                try {
                    requestShowInCallUi()
                    Log.d(TAG, "Re-asserted UI control after activity launch")
                } catch (e: Exception) {
                    Log.e(TAG, "Error re-asserting control: ${e.message}")
                }
            }, 500)
            
        } catch (e: Exception) {
            Log.e(TAG, "Critical error starting CallControlActivity: ${e.message}", e)
            
            // Fallback: try to maintain some control even if UI fails
            try {
                requestShowInCallUi()
            } catch (e2: Exception) {
                Log.e(TAG, "Fallback control failed: ${e2.message}")
            }
        }
        
        // Add callback to monitor call state with error protection
        try {
            call.registerCallback(callCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Error registering call callback: ${e.message}")
        }
        
        // Aggressively request to show our UI
        try {
            requestShowInCallUi()
            Log.d(TAG, "Requested InCall UI control")
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting UI control: ${e.message}")
        }
    }
    
    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call removed")
        
        if (currentCall == call) {
            currentCall = null
        }
        
        try {
            call.unregisterCallback(callCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering callback: ${e.message}")
        }
        
        // Stop keep-alive when no calls
        if (currentCall == null) {
            stopKeepAlive()
        }
    }
    
    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            Log.d(TAG, "Call state changed: $state")
            
            try {
                // Maintain control during all call states
                when (state) {
                    Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_RINGING -> {
                        // Aggressively maintain UI control during active states
                        requestShowInCallUi()
                        setAudioRoute(CallAudioState.ROUTE_EARPIECE)
                        
                        // Send multiple requests to ensure we stay in control
                        mainHandler.postDelayed({
                            try {
                                requestShowInCallUi()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in delayed UI request: ${e.message}")
                            }
                        }, 100)
                        
                        mainHandler.postDelayed({
                            try {
                                requestShowInCallUi()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in second delayed UI request: ${e.message}")
                            }
                        }, 500)
                    }
                    Call.STATE_DISCONNECTED -> {
                        Log.d(TAG, "Call disconnected, releasing control")
                    }
                }
                
                // Notify the UI activity about state change
                val intent = Intent("CALL_STATE_CHANGED").apply {
                    putExtra("CALL_STATE", state)
                    putExtra("MAINTAIN_CONTROL", true)
                }
                sendBroadcast(intent)
                
            } catch (e: Exception) {
                Log.e(TAG, "Error in state change handling: ${e.message}")
            }
        }
        
        override fun onDetailsChanged(call: Call, details: Call.Details) {
            Log.d(TAG, "Call details changed")
            
            // Maintain control when details change
            try {
                requestShowInCallUi()
            } catch (e: Exception) {
                Log.e(TAG, "Error maintaining control on details change: ${e.message}")
            }
        }
    }
    
    private fun requestShowInCallUi() {
        try {
            // Multiple approaches to maintain UI control
            
            // Method 1: Set audio route (this often triggers UI control)
            setAudioRoute(CallAudioState.ROUTE_EARPIECE)
            
            // Method 2: Request audio focus
            requestAudioFocus()
            
            Log.d(TAG, "Requested to show InCall UI with multiple methods")
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting InCall UI: ${e.message}")
        }
    }
    
    private fun requestAudioFocus() {
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
            audioManager.mode = android.media.AudioManager.MODE_IN_CALL
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting audio focus: ${e.message}")
        }
    }
    
    private fun stopKeepAlive() {
        try {
            keepAliveRunnable?.let { runnable ->
                mainHandler.removeCallbacks(runnable)
                keepAliveRunnable = null
            }
            Log.d(TAG, "Keep-alive stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping keep-alive: ${e.message}")
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        stopKeepAlive()
        instance = null
        currentCall = null
        
        Log.d(TAG, "Service destroyed")
    }
    
    // Note: onCanAddCall() was removed in newer Android API levels
    // If you need to handle multiple calls, use onCallAdded() instead
    
    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        Log.d(TAG, "onBringToForeground called - maintaining control")
        
        // Ensure our activity stays in front
        try {
            val intent = Intent(this, CallControlActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error bringing to foreground: ${e.message}")
        }
    }
    
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        Log.d(TAG, "Audio state changed: ${audioState?.route}")
        
        // Maintain control when audio state changes
        try {
            requestShowInCallUi()
        } catch (e: Exception) {
            Log.e(TAG, "Error maintaining control on audio change: ${e.message}")
        }
    }
}
