package io.github.stableboy1.cookbook.push

/**
 * The Firebase project's public app settings (from google-services.json; not secret).
 * Empty = push notifications are hidden on Android. The server side needs the
 * FIREBASE_SERVICE_ACCOUNT GitHub secret (see .github/workflows/supabase.yml).
 */
internal object FirebaseConfig {
    const val PROJECT_ID = "cookingapp-6d7b5"
    const val APP_ID = "1:234298103887:android:7b7c03aff45ed0ed87323a"
    const val API_KEY = "AIzaSyAYeaa0J2i3IHtwqZDdeQiPcvFYc1ZZ6PY"
    const val SENDER_ID = "234298103887"
}
