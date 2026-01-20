# AI Button Causing Phone App Switch - FIX

## Problem
When clicking the "Enable AI Assistant" button during a call, the system phone app takes over and your custom CallControlActivity disappears.

## Root Cause
The AI initialization was changing audio modes and creating new contexts that triggered Android to switch to the system phone app.

## Fixes Applied

### 1. CallAIAssistant.kt - Audio Mode Changes

#### Removed Audio Mode Change on Init
```kotlin
// BEFORE:
audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION

// AFTER:
// Don't change audio mode - keep it as set by CallControlActivity
```
**Why:** Changing audio mode during a call can trigger Android to switch apps

#### Added TTS Audio Attributes
```kotlin
textToSpeech?.setAudioAttributes(
    android.media.AudioAttributes.Builder()
        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
        .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
        .build()
)
```
**Why:** Tells TTS to use voice communication stream without changing global audio mode

#### Removed Audio Mode Reset on Stop
```kotlin
// BEFORE:
audioManager?.mode = AudioManager.MODE_NORMAL

// AFTER:
// Don't reset audio mode - let CallControlActivity handle it
```
**Why:** Let the activity manage audio mode lifecycle

### 2. CallControlActivity.kt - Context and Focus

#### Use ApplicationContext for AI
```kotlin
// BEFORE:
aiAssistant = CallAIAssistant(context = this, ...)

// AFTER:
aiAssistant = CallAIAssistant(context = applicationContext, ...)
```
**Why:** Using activity context can cause issues when TTS initializes. ApplicationContext is more stable.

#### Keep Window Flags During Init
```kotlin
window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
```
**Why:** Ensures activity stays visible during AI initialization

#### Re-assert Window Flags After Init
```kotlin
window.addFlags(
    android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
    android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
)
```
**Why:** Brings activity back to front after TTS initialization completes

#### Added isFinishing Checks
```kotlin
if (!isFinishing) {
    // Update UI
}
```
**Why:** Prevents crashes if activity is destroyed during initialization

### 3. ContactsHelper.kt - Call Initiation

#### Store Contact Info in SharedPreferences
```kotlin
val prefs = context.getSharedPreferences("call_prefs", Context.MODE_PRIVATE)
prefs.edit().apply {
    putString("pending_contact_name", contactName)
    putString("pending_phone_number", phoneNumber)
    apply()
}
```
**Why:** Let InCallService retrieve contact info when call starts, instead of launching activity prematurely

## How It Works Now

### Call Flow
1. User says "Call John"
2. ContactsHelper stores "John" in SharedPreferences
3. ContactsHelper initiates call with ACTION_CALL
4. CustomInCallService detects call
5. CustomInCallService launches CallControlActivity
6. CallControlActivity appears and stays in front

### AI Button Flow
1. User presses "Enable AI Assistant"
2. Button disabled, shows "Initializing..."
3. Window flags asserted to keep activity visible
4. CallAIAssistant created with applicationContext
5. TTS initializes (doesn't change audio mode)
6. AI model loads in background
7. When both ready, callback fires
8. Window flags re-asserted
9. Button shows "AI Active" (green)
10. AI speaks greeting
11. **Activity stays visible throughout**

## Testing Instructions

### Test 1: Make a Call
1. Open app
2. Say "Call [contact]"
3. ✅ CallControlActivity should appear
4. ✅ System phone app should NOT appear

### Test 2: Enable AI During Call
1. During call, turn Speaker ON
2. Press "Enable AI Assistant"
3. ✅ Button shows "Initializing..."
4. ✅ Activity stays visible (doesn't switch to phone app)
5. ✅ After 2-3 seconds: "AI Assistant Ready!"
6. ✅ Hear: "Hello, I am your AI assistant..."
7. ✅ Button shows "AI Active" (green)
8. ✅ Activity still visible

### Test 3: Verify No Switch
1. Make call
2. Enable AI
3. Watch carefully during initialization
4. ✅ Should see NO flash of system phone app
5. ✅ CallControlActivity stays on screen entire time

## Expected Behavior

### ✅ Success
- CallControlActivity appears when call starts
- Activity stays visible when AI button pressed
- No system phone app appears at any point
- AI voice heard through speaker
- Button shows proper states

### ❌ Still Failing
If system phone app still appears when pressing AI button:

1. **Check LogCat for audio mode changes:**
   ```
   Filter: AudioManager
   Look for: "setMode" calls
   ```

2. **Check for context issues:**
   ```
   Filter: CallAIAssistant
   Look for: "Error" messages during initialization
   ```

3. **Verify TTS isn't causing switch:**
   ```
   Filter: TextToSpeech
   Look for: initialization messages
   ```

4. **Check window flags:**
   ```
   Filter: CallControlActivity
   Look for: "Activity paused" during AI init
   ```

## Additional Notes

### Why ApplicationContext?
Using `applicationContext` instead of activity context for TTS prevents issues where TTS initialization might trigger activity lifecycle events that cause the system to switch apps.

### Why Not Change Audio Mode?
The CallControlActivity already sets audio mode to `MODE_IN_CALL`. Changing it again during AI initialization can trigger Android's telephony system to re-evaluate which app should handle the call UI, potentially switching to the system phone app.

### TTS Audio Attributes
By setting audio attributes on TTS instead of changing global audio mode, we tell TTS how to route audio without affecting the overall call state.

## Troubleshooting

### If Activity Still Switches

Try this diagnostic:
1. Comment out the entire AI initialization
2. Just make the button show "AI Active" without actually initializing
3. If activity stays visible → Problem is in AI initialization
4. If activity still switches → Problem is in button click handler or window flags

### If TTS Doesn't Work

The audio attributes might need adjustment:
```kotlin
// Try this if voice not heard:
.setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
// Or this:
.setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
```

### If Model Loading Causes Issues

Model loading happens in background thread, so it shouldn't cause switches. But if it does:
```kotlin
// In CallControlActivity, delay model loading:
android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
    aiAssistant?.initialize { success -> ... }
}, 500) // Wait 500ms before starting
```
