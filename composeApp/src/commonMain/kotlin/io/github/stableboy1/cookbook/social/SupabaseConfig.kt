package io.github.stableboy1.cookbook.social

import io.github.stableboy1.cookbook.BuildChannel

/**
 * The friends-and-feed server (Supabase, Frankfurt). Both values are public by design:
 * what each account may read or write is enforced by the database rules in
 * supabase/migrations. Never put the secret/service_role key in the app.
 */
private const val PROD_SUPABASE_URL = "https://mffybfrcbfotryaeprvm.supabase.co"
private const val PROD_SUPABASE_KEY = "sb_publishable_QjioTuTwHXJavUkqpxyEog_ASSdGTZu"

/** Yummi Beta's own server (a second Supabase project), so beta tests never touch real data. */
private const val BETA_SUPABASE_URL = "https://qikjrlomkxblustvobyz.supabase.co"
private const val BETA_SUPABASE_KEY = "sb_publishable_qPT5S-NtxoGR2_RUVAYK-Q_thYDjGbF"

val SUPABASE_URL = if (BuildChannel.BETA) BETA_SUPABASE_URL else PROD_SUPABASE_URL
val SUPABASE_KEY = if (BuildChannel.BETA) BETA_SUPABASE_KEY else PROD_SUPABASE_KEY

/**
 * Google sign-in: the "Web application" client ID from Google Cloud (public, like the key
 * above). Empty = the Google button is hidden.
 */
const val GOOGLE_WEB_CLIENT_ID = "771557329987-0gmq89inrbk0vj40ddfkhmefbngs3qcj.apps.googleusercontent.com"
