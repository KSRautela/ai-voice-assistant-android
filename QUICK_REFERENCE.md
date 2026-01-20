# Voice AI Assistant - Quick Reference

## 🚀 Quick Start

1. **Sign in** → Download model → Tap "Voice AI Assistant"
2. **Grant mic permission** → Tap "Start Listening" → Speak
3. **Get response** → AI speaks back → Continue conversation

## 📦 What You Have

✅ **Real AI** - Phi-3 model with llama.cpp
✅ **Voice I/O** - Speak and listen
✅ **Offline** - Works without internet
✅ **Private** - All on-device

## ⚙️ Key Files

```
LlamaInference.kt      → AI inference engine
VoiceAIActivity.kt     → Voice UI & logic
MainActivity.kt        → Login & model check
CompleteActivity.kt    → Model management
```

## 🔧 Configuration

### Model Parameters (in LlamaInference.kt)
```kotlin
.setNThreads(4)           // CPU threads (2-8)
.setNGpuLayers(0)         // GPU layers (0=CPU only)
.setContinuousBatching(true)
```

### Inference Parameters
```kotlin
.setTemperature(0.7f)     // Creativity (0.0-2.0)
.setNPredict(256)         // Max tokens (128-512)
.setStopStrings("<|end|>") // Stop sequences
```

## 📊 Performance

| Device Type | Load Time | Response Time |
|------------|-----------|---------------|
| Modern (2020+) | 5-15s | 1-3s |
| Mid-range | 10-20s | 2-5s |
| Older | 15-30s | 3-8s |

**Requirements**: 4GB+ RAM, ARM processor, Android 7.0+

## 🎯 Optimization

### For Speed
```kotlin
.setNThreads(2)          // Fewer threads
.setNPredict(128)        // Fewer tokens
.setTemperature(0.3f)    // Less creative
```

### For Quality
```kotlin
.setNThreads(6)          // More threads
.setNPredict(512)        // More tokens
.setTemperature(0.8f)    // More creative
```

## 🐛 Troubleshooting

| Issue | Solution |
|-------|----------|
| Model not found | Download from app first |
| Out of memory | Close other apps, reduce threads |
| Slow responses | Reduce nPredict, use fewer threads |
| Crashes | Check device has 4GB+ RAM |
| No voice input | Grant microphone permission |

## 📱 Build Commands

```bash
# Clean
./gradlew clean

# Compile
./gradlew app:compileDebugKotlin

# Build APK
./gradlew app:assembleDebug
```

## 🔐 Permissions

- `RECORD_AUDIO` - Voice input
- `INTERNET` - Model download, sign-in

## 📚 Documentation

- `QUICK_START.md` - User guide
- `LLAMA_CPP_INTEGRATION.md` - Technical details
- `IMPLEMENTATION_SUMMARY.md` - Complete overview

## 💡 Tips

1. **First use takes longer** - Model loading is one-time
2. **Close apps** - Free RAM for better performance
3. **Shorter prompts** - Faster responses
4. **Test offline** - Works without internet after download
5. **Monitor LogCat** - See detailed inference logs

## 🎤 Example Prompts

- "What is artificial intelligence?"
- "Write a haiku about coding"
- "Explain quantum computing simply"
- "Tell me a joke"
- "What's 15 times 23?"

## 🔄 App Flow

```
Login → Check Model → Download (if needed) → Complete Screen
                                                    ↓
                                            Voice AI Button
                                                    ↓
                                            Voice AI Activity
                                                    ↓
                                        Speak → AI → Response
```

## ⚡ Quick Facts

- **Model**: Phi-3 Mini 4K Instruct Q4
- **Size**: ~2 GB
- **Library**: llama.cpp via java-llama.cpp
- **Architecture**: ARM64, ARMv7
- **Context**: 4096 tokens
- **Quantization**: Q4 (4-bit)

---

**Ready to use!** Build, install, and start talking to your AI! 🎉
