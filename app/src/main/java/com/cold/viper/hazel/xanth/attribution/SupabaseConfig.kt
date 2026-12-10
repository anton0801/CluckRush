package com.cold.viper.hazel.xanth.attribution

/** Where the app reports its install so the push backend can start the lifecycle for the device. */
object SupabaseConfig {
    private const val URL = "https://vyaxsgbuqxhazawbicnv.supabase.co"

    /** Public anon key — safe to ship in the app; the `event` function accepts it as the bearer. */
    const val ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZ5YXhzZ2J1cXhoYXphd2JpY252Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY2NjQxOTYsImV4cCI6MjExMjI0MDE5Nn0.2c-TsN2SKeUofih5vRvwxfPqJtL090E2zv7OVAmzdKI"

    /** The install-event Edge Function. */
    const val EVENT_URL = "$URL/functions/v1/event"
}
