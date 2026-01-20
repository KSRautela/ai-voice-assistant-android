# AI Voice Assistant & Call Manager 🤖📞

An advanced Android app that combines **real-time AI conversation** with **voice-activated calling** and **AI assistance during phone calls**.

## 🌟 Key Features

### 🤖 **AI Voice Assistant**
- **Offline AI Model**: Microsoft Phi-3 Mini (2GB) running entirely on-device
- **Natural Conversations**: Ask questions, get creative writing, solve math problems
- **Voice Interface**: Speak naturally, AI responds with voice
- **Complete Privacy**: No data sent to cloud, 100% offline after setup

### 📞 **Voice-Activated Calling**
- **"Call [Name]"**: Voice commands to call contacts
- **Smart Contact Search**: Fuzzy matching finds contacts even with partial names
- **Hands-Free Operation**: Perfect for driving or accessibility needs

### 🎯 **AI During Phone Calls** ⭐ *Unique Feature*
- **Real-Time AI Conversation**: AI listens and responds during active phone calls
- **Continuous Listening**: AI maintains conversation throughout the call
- **Call Enhancement**: Get AI assistance while talking to others
- **Custom Call Interface**: Enhanced call screen with AI controls

## 🚀 Quick Start

### Prerequisites
- Android 7.0+ (API 24+)
- 4GB+ RAM recommended
- 3GB+ free storage (for AI model)
- Microphone and speaker/headphones

### Installation
1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/ai-voice-assistant.git
   cd ai-voice-assistant
   ```

2. **Open in Android Studio**
   - Import the project
   - Sync Gradle files
   - Build the project

3. **Setup Firebase** (Optional - for user authentication)
   - Add your `google-services.json` to `app/` directory
   - Configure Firebase Authentication

4. **Install and Run**
   - Connect Android device or start emulator
   - Run the app
   - Follow in-app setup process

## 📱 How to Use

### First Time Setup
1. **Sign in** with Google account
2. **Download AI Model** (~2GB, one-time download)
3. **Grant Permissions**:
   - Microphone (for voice input)
   - Contacts (for calling features)
   - Phone (for making calls)

### Voice Assistant
1. Open app → Tap **"Voice AI Assistant"**
2. Tap **"Start Listening"**
3. Speak your question or request
4. AI responds with voice

**Example Commands:**
- "What is quantum physics?"
- "Write a poem about nature"
- "Calculate 25 times 17"
- "Explain machine learning"

### Voice Calling
1. From Voice AI screen, say: **"Call [contact name]"**
2. App finds contact and initiates call
3. Or use the dialer with voice commands

### AI During Calls
1. **Make or receive a phone call**
2. **Tap "🤖 Enable AI"** on the call screen
3. **Tap "🎤 Start Listening"** to begin AI conversation
4. **Speak naturally** - AI responds in real-time during the call

## 🏗️ Architecture

### Core Components
```
├── MainActivity.kt          # Authentication & setup
├── HomeActivity.kt          # Model download management
├── CompleteActivity.kt      # Main hub
├── VoiceAIActivity.kt       # Voice assistant interface
├── DialerActivity.kt        # Voice-activated calling
├── CallControlActivity.kt   # In-call AI features
├── CustomInCallService.kt   # Call management service
├── CallAIAssistant.kt       # Real-time AI during calls
├── LlamaInference.kt        # AI model integration
└── ContactsHelper.kt        # Contact search & calling
```

### AI Pipeline
```
Voice Input → Speech Recognition → AI Processing → Text-to-Speech → Voice Output
```

### Call Integration
```
Phone Call → Custom Call Screen → AI Assistant → Real-time Conversation
```

## 🔧 Technical Details

### AI Engine
- **Model**: Microsoft Phi-3 Mini 4K Instruct (Q4 quantized)
- **Size**: ~2GB
- **Runtime**: llama.cpp for Android
- **Performance**: 1-5 seconds per response on modern devices
- **Privacy**: 100% on-device processing

### Voice System
- **Speech-to-Text**: Android SpeechRecognizer
- **Text-to-Speech**: Android TextToSpeech
- **Real-time Processing**: Continuous conversation loops
- **Language**: English (expandable)

### Call Management
- **Service**: Custom InCallService implementation
- **Audio**: Integrated with system call audio
- **Controls**: Custom call interface with AI features
- **Compatibility**: Works with all Android phone apps

## 📋 Permissions

| Permission | Purpose | When Used |
|------------|---------|-----------|
| `RECORD_AUDIO` | Voice input for AI | Every voice interaction |
| `READ_CONTACTS` | Find contacts to call | Only for calling features |
| `CALL_PHONE` | Make phone calls | Only when calling |
| `INTERNET` | Download AI model, authentication | Setup only |
| `BIND_INCALL_SERVICE` | Custom call interface | During phone calls |
| `CONTROL_INCALL_EXPERIENCE` | Enhanced call features | During phone calls |

## 🎯 Use Cases

### Personal Assistant
- **Research**: "Explain blockchain technology"
- **Creative**: "Write a story about space exploration"
- **Math**: "What's 15% of 250?"
- **Conversation**: Natural back-and-forth dialogue

### Hands-Free Communication
- **Driving**: Voice-activated calling without touching phone
- **Accessibility**: Full voice control for users with mobility limitations
- **Multitasking**: Make calls while cooking, working, etc.

### Enhanced Calling
- **Information Lookup**: Get AI help during business calls
- **Language Support**: AI assistance during international calls
- **Note Taking**: AI can help remember important call details
- **Real-time Assistance**: Get answers while on the phone

## 🔒 Privacy & Security

### Data Protection
- **On-Device AI**: All AI processing happens locally
- **No Cloud Dependency**: Works completely offline after setup
- **Contact Privacy**: Contact data never leaves your device
- **Conversation Privacy**: AI conversations are not stored or transmitted

### Permissions
- **Minimal Permissions**: Only requests what's necessary
- **User Control**: All features can be disabled
- **Transparent**: Clear explanation of why each permission is needed

## 🚧 Current Limitations

### Speech Recognition During Calls
- **Android Restriction**: Cannot hear other person's voice during calls
- **Privacy Protection**: Android blocks call recording for security
- **Workaround**: "Simulate Speech" button for AI interaction during calls

### Performance
- **Device Requirements**: Needs 4GB+ RAM for optimal performance
- **Battery Usage**: AI processing is intensive
- **Storage**: Requires 3GB+ free space for AI model

### Language Support
- **English Only**: Currently optimized for English
- **Expandable**: Architecture supports multiple languages

## 🛠️ Development

### Build Requirements
- Android Studio Arctic Fox or newer
- Android SDK 24+ (Android 7.0+)
- NDK for native libraries
- 8GB+ RAM for development machine

### Dependencies
```kotlin
// AI Engine
implementation("de.kherud:llama:3.3.0")

// Firebase (Optional)
implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
implementation("com.google.firebase:firebase-auth-ktx")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
```

### Building
```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test
```

## 🤝 Contributing

1. **Fork the repository**
2. **Create feature branch**: `git checkout -b feature/amazing-feature`
3. **Commit changes**: `git commit -m 'Add amazing feature'`
4. **Push to branch**: `git push origin feature/amazing-feature`
5. **Open Pull Request**

### Development Guidelines
- Follow Android development best practices
- Add tests for new features
- Update documentation
- Ensure privacy and security standards

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- **Microsoft** - Phi-3 language model
- **llama.cpp team** - AI inference engine
- **Android Open Source Project** - Platform APIs
- **Firebase** - Authentication services

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/yourusername/ai-voice-assistant/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yourusername/ai-voice-assistant/discussions)
- **Documentation**: See `/docs` folder for detailed guides

## 🔮 Roadmap

### Planned Features
- [ ] Multi-language support
- [ ] Conversation history
- [ ] Custom AI model support
- [ ] Integration with messaging apps
- [ ] Voice commands for device control
- [ ] Accessibility enhancements

### Performance Improvements
- [ ] Model optimization for lower-end devices
- [ ] Streaming AI responses
- [ ] Battery usage optimization
- [ ] Faster model loading

---

**Built with ❤️ for the future of AI-powered communication**

*This app represents a new category of AI-enhanced communication tools, where artificial intelligence becomes an active participant in your daily conversations and phone calls.*