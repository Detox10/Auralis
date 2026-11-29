# Google OAuth 2.0 Setup Guide (YouTube Likes & Playlists Sync)

Auralis ships with **zero embedded Google OAuth Client IDs or secrets**. To enable **Connect Google Account** and sync your YouTube Likes and Playlists on your own build or custom configuration:

## 1. Create a Google Cloud Project & Enable YouTube Data API v3
1. Open [Google Cloud Console](https://console.cloud.google.com/).
2. Create a new project (e.g., `Auralis Music`).
3. Go to **APIs & Services -> Library**, search for **YouTube Data API v3**, and click **Enable**.

## 2. Configure the OAuth Consent Screen
1. Go to **APIs & Services -> OAuth consent screen**.
2. Choose **External** (or Internal if applicable), enter an app name (`Auralis`), support email, and developer contact email.
3. Add the read-only scope: `https://www.googleapis.com/auth/youtube.readonly`.
4. While in **Testing** publishing status, add your Google account email under **Test users**.

## 3. Create an Android OAuth 2.0 Client ID (PKCE)
1. Go to **APIs & Services -> Credentials -> Create Credentials -> OAuth client ID**.
2. Select **Application type: Android**.
3. Set **Package name**: `com.auralis.music`.
4. Set **SHA-1 certificate fingerprint** from your debug or release keystore:
   ```powershell
   keytool -list -v -keystore <path-to-your-keystore.jks> -alias <your-alias>
   ```
5. Under **Advanced settings**, enable **Custom URI scheme** (`com.auralis.music:/oauth2redirect`).
6. Copy the generated **Client ID** (e.g., `1234567890-abc...apps.googleusercontent.com`).

## 4. Supply the Client ID to Auralis
- **Option A (In-App — Recommended for Prebuilt APKs):**
  Open **Settings -> Google / YouTube Account**, paste your Android OAuth **Client ID**, tap **Save Client ID**, and tap **Connect Google Account**.
- **Option B (Build-Time Injection):**
  Set `AURALIS_GOOGLE_CLIENT_ID=<your-client-id>` in your shell environment or untracked `local.properties` before running Gradle. Never commit your Client ID or keystore to Git.
