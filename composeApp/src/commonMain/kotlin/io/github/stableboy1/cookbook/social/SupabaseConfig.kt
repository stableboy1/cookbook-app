package io.github.stableboy1.cookbook.social

/**
 * The friends-and-feed server (Supabase, Frankfurt). Both values are public by design:
 * what each account may read or write is enforced by the database rules in
 * supabase/migrations. Never put the secret/service_role key in the app.
 */
const val SUPABASE_URL = "https://mffybfrcbfotryaeprvm.supabase.co"
const val SUPABASE_KEY = "sb_publishable_QjioTuTwHXJavUkqpxyEog_ASSdGTZu"

/**
 * Google sign-in: the "Web application" client ID from Google Cloud (public, like the key
 * above). Empty = the Google button is hidden.
 */
const val GOOGLE_WEB_CLIENT_ID = "771557329987-0gmq89inrbk0vj40ddfkhmefbngs3qcj.apps.googleusercontent.com"
