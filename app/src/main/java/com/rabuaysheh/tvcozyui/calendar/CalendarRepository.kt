package com.rabuaysheh.tvcozyui.calendar

import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** Where the Google connection stands, for the calendar's status line. */
sealed interface SyncState {
    /** No Google account picked yet: the calendar shows "Connect Google Calendar". */
    data object NotConnected : SyncState
    /** Google wants its one-time Allow screen shown on the TV. */
    data class NeedsAllow(val intent: Intent) : SyncState
    data object Syncing : SyncState
    data object Ok : SyncState
    /** No internet (or Google unreachable): showing the last good copy. */
    data object Offline : SyncState
    /** Google refused (for example the Calendar API isn't on in the Cloud project). */
    data class Failed(val reason: String) : SyncState
}

/**
 * 0.10.0: the family's events. Keeps the last good copy in the app's own storage, so the calendar
 * and the Home chip still show events when the internet or Google is down. Refreshes only while Home
 * or the calendar is on screen (HomeScreen drives [refresh]); nothing runs in the background.
 */
class CalendarRepository(context: Context) {
    private val app = context.applicationContext
    private val source = GoogleCalendarSource(app)
    private val file = File(app.filesDir, "calendar-cache.txt")
    private val lock = Mutex()

    private val _snapshot = MutableStateFlow(CalendarSnapshot.EMPTY)
    val snapshot: StateFlow<CalendarSnapshot> = _snapshot.asStateFlow()

    private val _state = MutableStateFlow<SyncState>(SyncState.Syncing)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    /** Months browsed outside the saved window (years back), fetched on demand and kept in memory only. */
    private val _extra = MutableStateFlow<Map<YearMonth, List<DayEvent>>>(emptyMap())
    val extra: StateFlow<Map<YearMonth, List<DayEvent>>> = _extra.asStateFlow()

    private var loaded = false

    /** The saved copy, read once (a few KB). */
    suspend fun load() = withContext(Dispatchers.IO) {
        lock.withLock {
            if (loaded) return@withLock
            loaded = true
            val saved = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull()?.let(SnapshotCodec::decode)
            if (saved != null) _snapshot.value = saved
        }
    }

    fun chooseAccountIntent(): Intent = source.chooseAccountIntent()

    /** Fetches the saved window (90 days back, a year ahead) from Google. Safe to call often. */
    suspend fun refresh(today: LocalDate) = withContext(Dispatchers.IO) {
        load()
        lock.withLock {
            val account = source.account()
            if (account == null) {
                _state.value = SyncState.NotConnected
                return@withLock
            }
            if (_state.value !is SyncState.Ok) _state.value = SyncState.Syncing
            _state.value = try {
                val from = today.minusDays(WINDOW_BACK_DAYS)
                val to = today.plusDays(WINDOW_AHEAD_DAYS)
                val fresh = withPass(account) { token ->
                    val calendars = source.calendars(token)
                    val events = calendars.flatMap { source.events(token, it.id, from, to) }
                    CalendarSnapshot(Instant.now(), calendars, EventDays.expandAll(events))
                }
                if (fresh == null) {
                    _state.value
                } else {
                    _snapshot.value = fresh
                    runCatching { file.writeText(SnapshotCodec.encode(fresh)) }
                        .onFailure { Log.w("CozyHome", "Calendar: couldn't save the copy: $it") }
                    SyncState.Ok
                }
            } catch (e: GoogleCalendarSource.Unauthorized) {
                SyncState.Failed("Google refused the calendar pass")
            } catch (e: GoogleCalendarSource.Refused) {
                SyncState.Failed(e.message ?: "Google said no")
            } catch (e: IOException) {
                Log.w("CozyHome", "Calendar: offline: $e")
                SyncState.Offline
            } catch (e: Exception) {
                // AccountManager's OperationCanceled / AuthenticatorException, or bad JSON: keep the copy.
                Log.w("CozyHome", "Calendar: refresh failed: $e")
                SyncState.Offline
            }
        }
    }

    /** Events of a month outside the saved window, for browsing far back or ahead (online only). */
    suspend fun ensureMonth(month: YearMonth, today: LocalDate) = withContext(Dispatchers.IO) {
        val from = today.minusDays(WINDOW_BACK_DAYS)
        val to = today.plusDays(WINDOW_AHEAD_DAYS)
        if (!month.atEndOfMonth().isBefore(from) && !month.atDay(1).isAfter(to)) return@withContext
        if (month in _extra.value) return@withContext
        val account = source.account() ?: return@withContext
        lock.withLock {
            runCatching {
                withPass(account) { token ->
                    val calendars = _snapshot.value.calendars.ifEmpty { source.calendars(token) }
                    val events = calendars.flatMap { source.events(token, it.id, month.atDay(1), month.atEndOfMonth()) }
                    EventDays.expandAll(events).filter { YearMonth.from(it.date) == month }
                }
            }.getOrNull()?.let { events ->
                // Keep only the last few browsed months, so far-back browsing can't grow memory.
                val kept = (_extra.value + (month to events)).entries.toList().takeLast(EXTRA_MONTHS)
                _extra.value = kept.associate { it.key to it.value }
            }
        }
    }

    /** Events of one day, from the saved window or a browsed month. */
    fun on(date: LocalDate, snapshot: CalendarSnapshot, extra: Map<YearMonth, List<DayEvent>>): List<DayEvent> {
        val month = YearMonth.from(date)
        val more = extra[month]
        return if (more != null) {
            more.filter { it.date == date }.sortedWith(CalendarSnapshot.EVENT_ORDER)
        } else {
            snapshot.on(date)
        }
    }

    /** Runs [block] with a pass; one retry with a fresh pass if Google calls it expired. Null = needs Allow. */
    private fun <T> withPass(account: android.accounts.Account, block: (String) -> T): T? {
        repeat(2) { attempt ->
            when (val pass = source.pass(account)) {
                is GoogleCalendarSource.Pass.NeedsAllow -> {
                    _state.value = SyncState.NeedsAllow(pass.intent)
                    return null
                }
                is GoogleCalendarSource.Pass.Token -> try {
                    return block(pass.value)
                } catch (e: GoogleCalendarSource.Unauthorized) {
                    source.forget(pass.value)
                    if (attempt == 1) throw e
                }
            }
        }
        return null
    }

    companion object {
        /** How often the TV asks Google while Home or the calendar is on screen. */
        const val REFRESH_MS = 5 * 60_000L
        const val WINDOW_BACK_DAYS = 90L
        const val WINDOW_AHEAD_DAYS = 366L
        private const val EXTRA_MONTHS = 6
    }
}
