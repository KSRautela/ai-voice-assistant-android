# Quick Setup Check

## Before Testing - Verify These

### 1. App is Default Phone App
```
Settings → Apps → Default apps → Phone app → [Your App Name]
```
**Status:** ⬜ Not checked yet

### 2. Permissions Granted
- ✅ Phone (Call Phone)
- ✅ Contacts (Read Contacts)
- ✅ Microphone (Record Audio)
- ✅ Display over other apps (if prompted)

**Status:** ⬜ Not checked yet

### 3. AI Model Downloaded
- Open app → Should show "File Downloaded" screen
- Model file: Phi-3-mini-4k-instruct-q4.gguf (~2GB)

**Status:** ⬜ Not checked yet

## Testing Checklist

### Test 1: Basic Call
1. ⬜ Open app
2. ⬜ Say "Call [contact name]"
3. ⬜ CallControlActivity appears (NOT system phone app)
4. ⬜ Can see contact name and number
5. ⬜ Call status shows "Calling..." then "Connected"
6. ⬜ Timer appears after connected

**Result:** ⬜ Pass / ⬜ Fail

### Test 2: Call Controls
1. ⬜ Press Speaker button → Shows "Speaker ON" (green)
2. ⬜ Press Mute button → Shows "Unmute" (red)
3. ⬜ Press Mute again → Shows "Mute" (white)
4. ⬜ Press End Call → Call ends, activity closes

**Result:** ⬜ Pass / ⬜ Fail

### Test 3: AI Assistant
1. ⬜ Make a call
2. ⬜ Turn Speaker ON (must be on to hear AI)
3. ⬜ Press "Enable AI Assistant" button
4. ⬜ Button shows "🤖 Initializing..."
5. ⬜ Wait 2-3 seconds
6. ⬜ Button shows "🤖 AI Active" (green)
7. ⬜ Toast: "AI Assistant Ready!"
8. ⬜ Hear AI say: "Hello, I am your AI assistant..."

**Result:** ⬜ Pass / ⬜ Fail

### Test 4: Activity Stays in Front
1. ⬜ During call, press Home button
2. ⬜ CallControlActivity comes back to front
3. ⬜ Try opening another app
4. ⬜ CallControlActivity stays visible

**Result:** ⬜ Pass / ⬜ Fail

## If Tests Fail

### Test 1 Failed (System Phone App Appears)
**Problem:** App not set as default phone app OR InCallService not working

**Fix:**
1. Go to Settings → Apps → Default apps → Phone app
2. Select your app
3. Restart app and try again

**Check LogCat:**
```
Filter: CustomInCallService
Expected: "Service created", "Call added", "Requested to show InCall UI"
```

### Test 2 Failed (Buttons Don't Work)
**Problem:** Call object not accessible OR audio manager issues

**Check LogCat:**
```
Filter: CallControlActivity
Look for: "Speaker button clicked", "Mute button clicked"
Also look for: "Error" messages
```

### Test 3 Failed (No AI Voice)
**Problem:** TTS not initializing OR model not loading OR speaker not on

**Check:**
1. Is speaker ON? (Button must be green)
2. Is volume up?
3. Check LogCat:
```
Filter: CallAIAssistant
Expected: "TTS initialized successfully", "AI model loaded", "Speaking into call"
```

**Common Issues:**
- TTS initialization failed → Check LogCat for TTS errors
- Model not loaded → Check if model file exists
- Speaker not on → AI voice only audible through speaker

### Test 4 Failed (Activity Disappears)
**Problem:** Window flags not working OR launch mode issue

**Check LogCat:**
```
Filter: CallControlActivity
Look for: "Activity paused" without "Activity resumed"
```

**Try:**
1. Rebuild and reinstall app
2. Clear app data
3. Restart phone

## LogCat Commands

### View All Relevant Logs
```
adb logcat -s CustomInCallService:D CallControlActivity:D CallAIAssistant:D
```

### View Only Errors
```
adb logcat -s CustomInCallService:E CallControlActivity:E CallAIAssistant:E
```

### Clear and Start Fresh
```
adb logcat -c
adb logcat -s CustomInCallService:D CallControlActivity:D CallAIAssistant:D
```

## Quick Fixes

### Reset Default Phone App
```
Settings → Apps → Default apps → Phone app → System Phone
Settings → Apps → Default apps → Phone app → [Your App]
```

### Clear App Data
```
Settings → Apps → [Your App] → Storage → Clear Data
```
⚠️ Will need to re-download AI model

### Reinstall App
```
adb uninstall com.example.googleauth
adb install app-debug.apk
```

## Report Issues

If tests still fail, provide:
1. Which test failed
2. LogCat output (filtered as above)
3. Android version
4. Phone model
5. What you see vs what you expect
