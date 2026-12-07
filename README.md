# Castellano Diario — Android Spanish Learning App & AI Marking Backend

A personal upper-A2 to B1 Castilian Spanish tutor (focused on everyday Spanish in Spain / Barcelona) consisting of:
1. **Native Android app (`/android`)**: Kotlin, Jetpack Compose, Material 3, Room local persistence, DataStore preferences, Retrofit/OkHttp, portrait layout sized for Redmi Note 12 Pro+ without horizontal scrolling.
2. **Secure AI Marking Backend (`/server.ts`, `/server/*`)**: Node.js + Express backend calling the **OpenAI Responses API** (`https://api.openai.com/v1/responses`) with strict structured JSON outputs. The OpenAI API key stays exclusively on the backend.
3. **GitHub Actions APK workflow (`/.github/workflows/build-apk.yml`)**: Automatically runs Android unit tests and builds `app-debug.apk`.
4. **Live Web Companion (`/src`)**: Lets you test the 5-question daily lesson flow, AI marking, and progress tracking directly in your browser against the same backend.

---

## Backend Configuration (Environment Variables)

Create a `.env` file (or configure Secrets in your hosting provider / AI Studio):

- `OPENAI_API_KEY` (**required**): Your OpenAI API key. Never place this in the Android app or commit it to Git.
- `OPENAI_MODEL` (optional, default `gpt-4.1-mini`): Any OpenAI model supporting the Responses API with structured JSON outputs (for example `gpt-4.1-mini`, `gpt-4.1`, or `gpt-4o-mini`).
- `BACKEND_AUTH_TOKEN` (optional): If set, all `/api/lesson/*` endpoints require `Authorization: Bearer <token>`. Enter the same token in the Android app's **Settings** screen.
- `PORT` (optional, default `3000`): Port for the Express server.

Run the backend locally:
```bash
npm install
npm run build
npm start
```

---

## Android App Setup & Building the Debug APK

### Option A: GitHub Actions (Automatic APK Build)
1. Push this repository to GitHub (`main` or `master` branch).
2. Open the **Actions** tab in GitHub and select **Build Android Debug APK** (or trigger it via `workflow_dispatch`).
3. Download the `castellano-diario-debug-apk` artifact containing `app-debug.apk`.
4. Install `app-debug.apk` on your Redmi Note 12 Pro+.

### Option B: Android Studio
1. Open the `/android` folder in **Android Studio** (Ladybug / Meerkat or newer with JDK 17).
2. Wait for Gradle Sync to complete.
3. Connect your Redmi Note 12 Pro+ via USB debugging (or start an emulator) and press **Run**.

### Connecting the Android App to the Backend
1. Open the **Settings** tab inside the Android app.
2. Set **Backend URL** to your deployed HTTPS backend URL (for example your Cloud Run / AI Studio Shared App URL, or `http://10.0.2.2:3000/` when using the Android Emulator against a local server).
3. If you configured `BACKEND_AUTH_TOKEN` on the backend, enter it in **Optional backend access token**.
4. Tap **Save & check connection** to confirm the backend is reachable and `OPENAI_API_KEY` is active.
