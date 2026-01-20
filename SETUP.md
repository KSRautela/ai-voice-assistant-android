# Google Authentication with Firebase Setup

## Firebase Configuration Steps

1. **Create Firebase Project**
   - Go to [Firebase Console](https://console.firebase.google.com/)
   - Click "Add project" and follow the setup wizard

2. **Add Android App to Firebase**
   - In Firebase Console, click "Add app" and select Android
   - Register your app with package name: `com.example.googleauth`
   - Download `google-services.json` and place it in `app/` directory

3. **Enable Google Sign-In**
   - In Firebase Console, go to Authentication > Sign-in method
   - Enable "Google" as a sign-in provider
   - Copy the Web client ID

4. **Update Configuration**
   - Open `app/src/main/res/values/strings.xml`
   - Replace `YOUR_WEB_CLIENT_ID_HERE` with your Web client ID from Firebase

5. **Enable Firestore**
   - In Firebase Console, go to Firestore Database
   - Click "Create database"
   - Start in test mode (or configure security rules as needed)

## Project Structure

- `MainActivity.kt` - Handles Google Sign-In authentication
- `HomeActivity.kt` - Displays user info after successful login
- User data is stored in Firestore under `users` collection with UID as document ID

## Data Stored in Firestore

Each user document contains:
- `uid` - Firebase user ID
- `email` - User email
- `displayName` - User display name
- `photoUrl` - Profile photo URL
- `lastLogin` - Timestamp of last login

## Run the App

1. Add `google-services.json` to `app/` directory
2. Update the Web client ID in `strings.xml`
3. Sync Gradle and run the app
