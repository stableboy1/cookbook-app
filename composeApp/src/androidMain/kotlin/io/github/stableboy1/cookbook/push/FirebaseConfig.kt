package io.github.stableboy1.cookbook.push

/**
 * The Firebase project's public app settings (from google-services.json; not secret).
 * Empty = push notifications are hidden on Android. The server side needs the
 * FIREBASE_SERVICE_ACCOUNT GitHub secret (see .github/workflows/supabase.yml).
 */
internal object FirebaseConfig {
    const val PROJECT_ID = ""
    const val APP_ID = ""          // mobilesdk_app_id
    const val API_KEY = ""         // api_key.current_key
    const val SENDER_ID = ""       // project_number
}
