# AI Voice During Calls - Implementation Plan

## Current Status

✅ **CustomInCallService** - Registered and ready
✅ **CallControlActivity** - Custom call screen
✅ **Basic controls** - Speaker, Mute, End Call (need fixing)
⏳ **AI voice integration** - Ready to implement

## Setup Required

### 1. Set Your App as Default Phone App

**CRITICAL:** Your app must be the default calling app for InCallService to work.

**Steps:**
1. Install the app
2. Go to **Settings** → **Apps** → **Default apps** → **Phone app**
3. Select **your app** from the list
4. Grant all permissions

OR when you first make a call:
- Android will ask "Which app to use?"
- Select your app
- Tap "Always"

## What We Have Now

### CustomInCallService
```kotlin
- Intercepts all calls
- Provides Call object with full control
- Monitors call state
- Launches CallControlActivity
```

### CallControlActivity
```kotlin
- Custom UI for calls
- Speaker/Mute/End Call buttons
- Call timer
- Contact info display
```

## Next Steps for AI Voice

### Phase 1: Fix Current Buttons ✅
- Make speaker button work reliably
- Make end call button work
- Fix call state detection
- Improve UI layout

### Phase 2: Audio Access 🔄
```kotlin
// Get call audio stream
val call = CustomInCallService.currentCall
val audioState = call?.details?.audioState

// Route audio through app
audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
audioManager.startBluetoothSco() // If using bluetooth
```

### Phase 3: Voice Recognition During Call
```kotlin
// Capture call audio
val audioRecord = AudioRecord(
    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
    sampleRate,
    channelConfig,
    audioFormat,
    bufferSize
)

// Convert to text
speechRecognizer.startListening(intent)

// Send to AI
val aiResponse = llamaInference.generateResponse(userSpeech)
```

### Phase 4: AI Voice Injection
```kotlin
// Convert AI response to speech
textToSpeech.speak(aiResponse, ...)

// Inject into call audio
val audioTrack = AudioTrack(
    AudioManager.STREAM_VOICE_CALL,
    sampleRate,
    channelConfig,
    audioFormat,
    bufferSize,
    AudioTrack.MODE_STREAM
)

audioTrack.write(audioData, 0, audioData.size)
```

### Phase 5: Real-time Processing
```kotlin
// Continuous loop during call
while (callActive) {
    // 1. Listen to call audio
    val audio = captureAudio()
    
    // 2. Detect speech
    if (isSpeech(audio)) {
        val text = speechToText(audio)
        
        // 3. Get AI response
        val response = aiAssistant.respond(text)
        
        // 4. Speak response
        speakIntoCall(response)
    }
}
```

## Features We Can Add

### Basic AI Assistant
- ✅ Transcribe what other person says
- ✅ AI suggests responses
- ✅ AI speaks responses into call
- ✅ Real-time translation
- ✅ Call summarization

### Advanced Features
- 🔮 AI takes notes during call
- 🔮 AI answers questions for you
- 🔮 AI handles parts of conversation
- 🔮 Voice cloning (speak in your voice)
- 🔮 Emotion detection
- 🔮 Background noise removal

## Technical Requirements

### Permissions Needed
```xml
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
<uses-permission android:name="android.permission.CALL_PHONE" />
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.ANSWER_PHONE_CALLS" />
<uses-permission android:name="android.permission.BIND_INCALL_SERVICE" />
```

### Audio Processing
- **AudioRecord** - Capture call audio
- **AudioTrack** - Play audio into call
- **AudioManager** - Control audio routing
- **SpeechRecognizer** - Voice to text
- **TextToSpeech** - Text to voice

### AI Integration
- **LlamaInference** - Already have this!
- **Real-time processing** - Need to optimize for speed
- **Context management** - Remember conversation
- **Audio mixing** - Mix AI voice with your voice

## Challenges & Solutions

### Challenge 1: Audio Latency
**Problem:** AI response takes 1-5 seconds
**Solution:** 
- Pre-generate common responses
- Use faster model for real-time
- Buffer and predict next response

### Challenge 2: Audio Quality
**Problem:** Call audio is compressed
**Solution:**
- Use noise cancellation
- Echo cancellation
- Audio enhancement filters

### Challenge 3: Conversation Flow
**Problem:** AI might interrupt
**Solution:**
- Voice activity detection
- Wait for pauses
- Detect when to speak

### Challenge 4: Privacy
**Problem:** Recording calls
**Solution:**
- Notify other party
- Store locally only
- Option to disable recording

## Implementation Timeline

### Week 1: Fix Current System
- ✅ Make all buttons work
- ✅ Fix call state detection
- ✅ Improve UI
- ✅ Test on multiple devices

### Week 2: Audio Access
- 🔄 Capture call audio
- 🔄 Play audio into call
- 🔄 Test audio quality
- 🔄 Handle audio routing

### Week 3: Voice Processing
- 🔄 Real-time speech recognition
- 🔄 Text-to-speech during call
- 🔄 Audio mixing
- 🔄 Latency optimization

### Week 4: AI Integration
- 🔄 Connect AI to call audio
- 🔄 Context management
- 🔄 Response generation
- 🔄 Full testing

## Example Use Cases

### Use Case 1: Call Assistant
**Scenario:** Business call
**AI Does:**
- Transcribes conversation
- Takes notes
- Suggests responses
- Reminds you of key points

### Use Case 2: Language Translation
**Scenario:** International call
**AI Does:**
- Translates other person's speech
- Translates your speech
- Speaks in their language
- Real-time interpretation

### Use Case 3: AI Receptionist
**Scenario:** Incoming call
**AI Does:**
- Answers the call
- Asks who's calling
- Takes a message
- Transfers to you if needed

### Use Case 4: Call Coaching
**Scenario:** Sales call
**AI Does:**
- Listens to conversation
- Suggests what to say
- Provides information
- Helps close the deal

## Current Files

- `CustomInCallService.kt` - Call interception ✅
- `CallControlActivity.kt` - Call UI ✅
- `ContactsHelper.kt` - Call initiation ✅
- `LlamaInference.kt` - AI engine ✅

## Next Files to Create

- `CallAudioManager.kt` - Audio capture/playback
- `CallTranscriber.kt` - Speech-to-text during call
- `CallAIAssistant.kt` - AI integration for calls
- `AudioMixer.kt` - Mix AI voice with user voice

## Testing Checklist

- [ ] App set as default phone app
- [ ] Custom call screen appears
- [ ] All buttons work
- [ ] Call state updates correctly
- [ ] Audio can be captured
- [ ] Audio can be played into call
- [ ] Speech recognition works during call
- [ ] TTS works during call
- [ ] AI responds in real-time
- [ ] No audio feedback/echo
- [ ] Works on different devices
- [ ] Battery usage acceptable

## Resources

- [Android InCallService Docs](https://developer.android.com/reference/android/telecom/InCallService)
- [AudioRecord API](https://developer.android.com/reference/android/media/AudioRecord)
- [AudioTrack API](https://developer.android.com/reference/android/media/AudioTrack)
- [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer)

---

**Status:** Custom InCallService restored and ready for AI voice integration!

**Next Step:** Fix buttons and call state detection, then we can add AI voice features.
