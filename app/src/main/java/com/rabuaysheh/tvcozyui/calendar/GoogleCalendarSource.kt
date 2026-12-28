package com.rabuaysheh.tvcozyui.calendar

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.os.BundleCompat
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 0.10.0: reads the family's calendars straight from Google with the Google account signed in on the TV.
 *
 * No password and no Google login of our own: Android's AccountManager hands us a short-lived,
 * **read-only** calendar pass (scope `calendar.readonly`) for the account Rasheed picks once. The pass
 * lives in memory only; Android keeps the account. Google matches the app by package name + signing
 * key (the Android client in Rasheed's Google Cloud project), so no client id or secret is in the code.
 * Every call here blocks: run it on Dispatchers.IO.
 */
class GoogleCalendarSource(context: Context) {
    private val accounts = AccountManager.get(context.applicationContext)

    /** The Google account Rasheed picked, once picked. Android only shows us accounts we were given. */
    fun account(): Account? = accounts.getAccountsByType(GOOGLE).firstOrNull()

    /** Android's own account picker, Google accounts only (one tap on the TV account). */
    fun chooseAccountIntent(): Intent =
        AccountManager.newChooseAccountIntent(null, null, arrayOf(GOOGLE), null, null, null, null)

    /** A pass, or the Allow screen Google wants shown first. */
    sealed interface Pass {
        data class Token(val value: String) : Pass
        data class NeedsAllow(val intent: Intent) : Pass
    }

    fun pass(account: Account): Pass {
        val result = accounts.getAuthToken(account, SCOPE, null, false, null, null).result
        result.getString(AccountManager.KEY_AUTHTOKEN)?.let { return Pass.Token(it) }
        val allow = BundleCompat.getParcelable(result, AccountManager.KEY_INTENT, Intent::class.java)
            ?: throw IOException("Google gave no calendar pass")
        return Pass.NeedsAllow(allow)
    }

    /** Throws away a pass Google refused (expired), so the next [pass] gets a fresh one. */
    fun forget(token: String) = accounts.invalidateAuthToken(GOOGLE, token)

    /** The calendars to show: everything shared with the TV account, minus its own empty one and Google's extras. */
    fun calendars(token: String): List<FamilyCalendar> {
        val json = get(
            "$API/users/me/calendarList?minAccessRole=reader&maxResults=250" +
                "&fields=" + enc("items(id,summary,summaryOverride,backgroundColor,primary,deleted)"),
            token,
        )
        val items = json.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).map { items.getJSONObject(it) }
            .filter { !it.optBoolean("primary") && !it.optBoolean("deleted") }
            .filter { o -> SKIP.none { o.optString("id").contains(it) } }
            .map { o ->
                FamilyCalendar(
                    id = o.getString("id"),
                    name = o.optString("summaryOverride").ifEmpty { o.optString("summary") }.ifEmpty { "Calendar" },
                    color = parseColor(o.optString("backgroundColor")),
                )
            }
    }

    /** One calendar's events from [from] to [to] (both inclusive), repeats already expanded by Google. */
    fun events(token: String, calendarId: String, from: LocalDate, to: LocalDate): List<RawEvent> {
        val out = mutableListOf<RawEvent>()
        var page: String? = null
        var pages = 0
        do {
            val url = buildString {
                append("$API/calendars/").append(enc(calendarId)).append("/events")
                append("?singleEvents=true&orderBy=startTime&maxResults=2500")
                append("&timeZone=").append(enc(FamilyRules.ZONE.id))
                append("&timeMin=").append(enc(from.atStartOfDay(FamilyRules.ZONE).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)))
                append("&timeMax=").append(enc(to.plusDays(1).atStartOfDay(FamilyRules.ZONE).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)))
                append("&fields=").append(enc("items(id,status,summary,start,end),nextPageToken"))
                page?.let { append("&pageToken=").append(enc(it)) }
            }
            val json = get(url, token)
            val items = json.optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val o = items.getJSONObject(i)
                    val start = o.optJSONObject("start")
                    val end = o.optJSONObject("end")
                    out += RawEvent(
                        id = o.optString("id"),
                        calendarId = calendarId,
                        title = o.optString("summary"),
                        startDate = start?.optString("date")?.ifEmpty { null },
                        endDate = end?.optString("date")?.ifEmpty { null },
                        startDateTime = start?.optString("dateTime")?.ifEmpty { null },
                        endDateTime = end?.optString("dateTime")?.ifEmpty { null },
                        cancelled = o.optString("status") == "cancelled",
                    )
                }
            }
            page = json.optString("nextPageToken").ifEmpty { null }
            pages++
        } while (page != null && pages < MAX_PAGES)
        return out
    }

    /** Google said no to the pass (expired or taken away). */
    class Unauthorized : IOException("Google calendar pass refused")

    /** Google answered with an error that a retry won't fix (for example the Calendar API isn't turned on). */
    class Refused(val code: Int, message: String) : IOException(message)

    private fun get(url: String, token: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = TIMEOUT_MS
            c.readTimeout = TIMEOUT_MS
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("Accept", "application/json")
            val code = c.responseCode
            if (code == 401) throw Unauthorized()
            if (code !in 200..299) {
                val body = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
                val reason = runCatching { JSONObject(body).getJSONObject("error").optString("message") }.getOrNull().orEmpty()
                Log.w("CozyHome", "Calendar: Google answered $code $reason")
                throw Refused(code, reason.ifEmpty { "Google answered $code" })
            }
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private companion object {
        const val GOOGLE = "com.google"
        const val SCOPE = "oauth2:https://www.googleapis.com/auth/calendar.readonly"
        const val API = "https://www.googleapis.com/calendar/v3"
        const val TIMEOUT_MS = 15_000
        const val MAX_PAGES = 10

        /** Google's public extras (holidays, contacts' birthdays, week numbers), not family calendars. */
        val SKIP = listOf("#holiday@", "#contacts@", "#weeknum@")

        /** "#9fe1e7" → 0xFF9FE1E7; anything odd → a calm blue. */
        fun parseColor(hex: String): Long =
            hex.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { 0xFF000000L or it } ?: 0xFF6FA8FFL
    }
}
