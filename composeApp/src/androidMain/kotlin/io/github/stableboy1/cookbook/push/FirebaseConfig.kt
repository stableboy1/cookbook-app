package io.github.stableboy1.cookbook.push

import io.github.stableboy1.cookbook.BuildChannel

/**
 * The Firebase project's public app settings (from google-services.json; not secret).
 * Empty = push notifications are hidden on Android. The server side needs the
 * FIREBASE_SERVICE_ACCOUNT GitHub secret (see .github/workflows/supabase.yml).
 * Yummi Beta is a second Android app in the same Firebase project (its own app id).
 */
internal object FirebaseConfig {
    const val PROJECT_ID = "cookingapp-6d7b5"
    val APP_ID = if (BuildChannel.BETA) "1:234298103887:android:1dd2c57a5eefbbc487323a" else "1:234298103887:android:7b7c03aff45ed0ed87323a"
    const val API_KEY = "AIzaSyAYeaa0J2i3IHtwqZDdeQiPcvFYc1ZZ6PY"  // the project's Android key, shared by both apps
    const val SENDER_ID = "234298103887"
}
