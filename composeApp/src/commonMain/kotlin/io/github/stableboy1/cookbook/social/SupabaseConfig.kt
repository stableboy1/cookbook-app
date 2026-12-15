package io.github.stableboy1.cookbook.social

/**
 * The friends-and-feed server (Supabase, Frankfurt). Both values are public by design:
 * what each account may read or write is enforced by the database rules in
 * supabase/migrations. Never put the secret/service_role key in the app.
 */
const val SUPABASE_URL = "https://mffybfrcbfotryaeprvm.supabase.co"
const val SUPABASE_KEY = "sb_publishable_QjioTuTwHXJavUkqpxyEog_ASSdGTZu"
