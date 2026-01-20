package com.example.googleauth

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Wrapper for LLM inference using llama.cpp
 * Falls back to demo mode if llama.cpp fails to load
 */
class LlamaInference(private val context: Context) {
    
    companion object {
        private const val TAG = "LlamaInference"
        private const val MODEL_FILE = "Phi-3-mini-4k-instruct-q4.gguf"
    }
    
    private var model: Any? = null // Using Any to avoid import issues
    private var isModelLoaded = false
    private var useDemoMode = false
    
    fun loadModel(): Boolean {
        try {
            val modelFile = File(context.filesDir, MODEL_FILE)
            
            Log.d(TAG, "Looking for model at: ${modelFile.absolutePath}")
            Log.d(TAG, "Model file exists: ${modelFile.exists()}")
            
            if (!modelFile.exists()) {
                Log.w(TAG, "Model file not found: ${modelFile.absolutePath}")
                Log.w(TAG, "Files in directory: ${context.filesDir.listFiles()?.map { it.name }}")
                Log.w(TAG, "Using demo mode - AI will work with pre-programmed responses")
                useDemoMode = true
                isModelLoaded = true
                return true
            }
            
            Log.d(TAG, "Loading model from: ${modelFile.absolutePath}, Size: ${modelFile.length() / (1024 * 1024)} MB")
            
            try {
                // Try to load with llama.cpp
                val modelParams = de.kherud.llama.ModelParameters()
                    .setModelFilePath(modelFile.absolutePath)
                    .setNGpuLayers(0) // CPU only for now
                    .setNThreads(4) // Use 4 threads
                    .setContinuousBatching(true)
                
                model = de.kherud.llama.LlamaModel(modelParams)
                isModelLoaded = true
                useDemoMode = false
                
                Log.d(TAG, "Model loaded successfully with llama.cpp!")
                return true
                
            } catch (e: UnsatisfiedLinkError) {
                Log.w(TAG, "llama.cpp native library not available, using demo mode: ${e.message}")
                useDemoMode = true
                isModelLoaded = true
                return true
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load model: ${e.message}", e)
                
                // Try demo mode as fallback
                Log.w(TAG, "Falling back to demo mode")
                useDemoMode = true
                isModelLoaded = true
                return true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Critical error in loadModel: ${e.message}", e)
            useDemoMode = true
            isModelLoaded = true
            return true
        }
    }
    
    fun isLoaded(): Boolean = isModelLoaded
    
    /**
     * Generate a response from the model
     */
    suspend fun generateResponse(prompt: String): String {
        if (!isModelLoaded) {
            return "Error: Model not loaded"
        }
        
        Log.d(TAG, "Generating response for: $prompt (Demo mode: $useDemoMode)")
        
        // If in demo mode, use simple responses
        if (useDemoMode) {
            return generateDemoResponse(prompt)
        }
        
        // Try real inference
        return try {
            val llamaModel = model as? de.kherud.llama.LlamaModel
            if (llamaModel == null) {
                return generateDemoResponse(prompt)
            }
            
            // Format prompt for Phi-3
            val formattedPrompt = "<|user|>\n$prompt<|end|>\n<|assistant|>\n"
            
            val inferParams = de.kherud.llama.InferenceParameters(formattedPrompt)
                .setTemperature(0.7f)
                .setNPredict(256) // Max tokens to generate
                .setPenalizeNl(false)
                .setStopStrings("<|end|>", "<|user|>")
            
            val response = StringBuilder()
            
            // Stream the response
            for (output in llamaModel.generate(inferParams)) {
                response.append(output)
            }
            
            val result = response.toString().trim()
            Log.d(TAG, "Generated response: $result")
            
            if (result.isEmpty()) {
                "I'm sorry, I couldn't generate a response. Please try again."
            } else {
                result
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error generating response, falling back to demo: ${e.message}", e)
            generateDemoResponse(prompt)
        }
    }
    
    private suspend fun generateDemoResponse(prompt: String): String {
        // Simulate processing time
        kotlinx.coroutines.delay(800)
        
        return when {
            prompt.contains("hello", ignoreCase = true) || 
            prompt.contains("hi", ignoreCase = true) -> 
                "Hello! I'm your AI assistant running in demo mode. The full AI model will be available once llama.cpp native libraries are properly loaded."
            
            prompt.contains("how are you", ignoreCase = true) -> 
                "I'm doing well, thank you! I'm currently running in demo mode with pre-programmed responses."
            
            prompt.contains("weather", ignoreCase = true) -> 
                "I don't have access to real-time weather data, but I can help you with other questions!"
            
            prompt.contains("name", ignoreCase = true) -> 
                "I'm Phi-3, a language model. Currently running in demo mode."
            
            prompt.contains("bye", ignoreCase = true) || 
            prompt.contains("goodbye", ignoreCase = true) -> 
                "Goodbye! Feel free to come back anytime you need assistance."
            
            prompt.contains("what", ignoreCase = true) || 
            prompt.contains("who", ignoreCase = true) ||
            prompt.contains("where", ignoreCase = true) ||
            prompt.contains("when", ignoreCase = true) ||
            prompt.contains("why", ignoreCase = true) ||
            prompt.contains("how", ignoreCase = true) -> 
                "That's an interesting question about: '$prompt'. I'm currently in demo mode with limited responses. The full AI will provide detailed answers once properly configured."
            
            else -> 
                "I heard you say: '$prompt'. I'm running in demo mode right now. The full AI model with llama.cpp will provide much better responses once the native libraries are available."
        }
    }
    
    fun unloadModel() {
        try {
            if (!useDemoMode && model != null) {
                (model as? de.kherud.llama.LlamaModel)?.close()
            }
            model = null
            isModelLoaded = false
            Log.d(TAG, "Model unloaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error unloading model: ${e.message}", e)
        }
    }
}
