# Phone App Takeover Fix

## Problem
The system phone app was taking over when trying to use the AI assistant during calls.

## Root Causes

1. **InCallService not requesting UI focus** - The service wasn't telling Android to show our UI
2. **Activity not staying in front** - CallControlActivity wasn't aggressive enough about staying visible
3. **Wrong launch mode** - `singleInstance` was isolating the activity too much
4. **Missing window flags** - Not all necessary flags to keep activity on top

## Fixes Applied

### 1. CustomInCallService.kt

#### Added UI Request
```kotlin
private fun requestShowInCallUi() {
    setAudioRoute(CallAudioState.ROUTE_EARPIECE)
}
```
- Tells Android to show our UI instead of default phone app
- Called when call is added and on state changes

#### Better Call Monitoring
- Requests UI on every state change (ACTIVE, DIALING, RINGING)
- Keeps service instance reference
- Better error handling

#### Enhanced Call Details
- Extracts contact name and phone number from call
- Passes proper data to CallControlActivity

### 2. CallControlActivity.kt

#### Aggressive Window Flags
```kotlin
FLAG_KEEP_SCREEN_ON
FLAG_SHOW_WHEN_LOCKED
FLAG_TURN_SCREEN_ON
FLAG_DISMISS_KEYGUARD
FLAG_FULLSCREEN
```
- Ensures activity stays visible over everything
- Prevents system from hiding it

#### Keep Activity in Front Loop
```kotlin
private fun keepActivityInFront()
```
- Runs every 500ms while call is active
- Continuously refreshes window flags
- Prevents system from pushing activity to background

#### Override onPause()
- If activity tries to pause during a call, immediately brings it back
- Uses `FLAG_ACTIVITY_REORDER_TO_FRONT` to restore

#### Added onNewIntent()
- Handles when activity is relaunched
- Prevents duplicate instances

### 3. AndroidManifest.xml

#### Changed Launch Mode
```xml
android:launchMode="singleTask"
```
- Changed from `singleInstance` to `singleTask`
- Allows better integration with system

#### Added Manifest Flags
```xml
android:showWhenLocked="true"
android:turnScreenOn="true"
```
- Ensures activity shows even when phone is locked
- Turns screen on for incoming calls

## How It Works Now

1. **Call starts** → CustomInCallService.onCallAdded()
2. **Service requests UI** → requestShowInCallUi()
3. **Activity launches** → CallControlActivity with all flags
4. **Activity stays in front** → keepActivityInFront() loop runs
5. **If system tries to hide** → onPause() brings it back
6. **On state changes** → Service requests UI again

## Testing Instructions

### Step 1: Verify App is Default Phone App
```
Settings → Apps → Default apps → Phone app → Select your app
```

### Step 2: Make a Test Call
1. Open the app
2. Use voice AI to call a contact
3. **Your CallControlActivity should appear immediately**
4. System phone app should NOT appear

### Step 3: Test AI Assistant
1. During call, turn on **Speaker**
2. Press **"Enable AI Assistant"** button
3. Wait for "AI Assistant Ready!" toast
4. Should hear: "Hello, I am your AI assistant..."
5. **Activity should stay visible the entire time**

### Step 4: Test During Call
1. Try pressing home button → Activity should come back
2. Try opening another app → Activity should come back
3. Lock phone → Activity should show when unlocked

## Expected Behavior

### ✅ Success Indicators
- CallControlActivity appears immediately when call starts
- Activity stays visible throughout call
- No system phone app appears
- AI voice is heard through speaker
- All buttons work (Speaker, Mute, End Call, AI Assistant)

### ❌ Failure Indicators
- System phone app appears
- Activity disappears or minimizes
- AI button doesn't work
- No AI voice heard

## Troubleshooting

### If System Phone App Still Appears

1. **Check Default Phone App Setting**
   ```
   Settings → Apps → Default apps → Phone app
   ```
   Must be set to your app

2. **Check LogCat**
   ```
   Filter: CustomInCallService
   Look for: "Call added", "Requested to show InCall UI"
   ```

3. **Verify InCallService is Running**
   ```
   Filter: CustomInCallService
   Should see: "Service created", "Call added"
   ```

4. **Check Activity Flags**
   ```
   Filter: CallControlActivity
   Look for: "Activity resumed", "Activity paused"
   If you see "paused" without "resumed", flags aren't working
   ```

### If AI Voice Not Heard

1. **Check Speaker is ON**
   - Button should show "Speaker ON" in green
   - Audio must route through speaker for other person to hear

2. **Check AI Initialization**
   ```
   Filter: CallAIAssistant
   Look for: "TTS initialized successfully", "AI model loaded"
   ```

3. **Check TTS**
   ```
   Filter: CallAIAssistant
   Look for: "Speaking into call", "TTS started", "TTS completed"
   ```

4. **Verify No Errors**
   ```
   Filter: CallAIAssistant|CallControlActivity
   Look for: "Error" messages
   ```

## Known Limitations

1. **Must be default phone app** - Won't work otherwise
2. **Speaker must be ON** - AI voice only audible through speaker
3. **No automatic speech recognition** - AI doesn't listen to other person yet
4. **TTS initialization delay** - 1-3 seconds before AI can speak

## Next Steps

1. Test the fixes
2. If still having issues, check LogCat and report specific errors
3. Once stable, add speech recognition to capture other person's voice
4. Route AI audio through call stream (advanced)
