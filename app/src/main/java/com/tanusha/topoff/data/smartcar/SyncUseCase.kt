package com.tanusha.topoff.data.smartcar

import android.content.Context
import com.tanusha.topoff.data.FillUpRepository
import com.tanusha.topoff.data.SettingsStore
import com.tanusha.topoff.data.db.TopOffDatabase
import com.tanusha.topoff.model.FillUp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One sync = read the car, compare with last time, save a fill-up if the tank jumped.
 * Used by both the "Sync now" button (HomeViewModel) and the background job (SyncWorker),
 * so the two can never disagree about what counts as a fill-up.
 */
class SyncUseCase(context: Context) {

    sealed class Outcome {
        abstract val status: VehicleStatus
        /** A new fill-up was saved (with its database id, so a notification can point at it). */
        data class FillUpSaved(override val status: VehicleStatus, val fillUp: FillUp) : Outcome()
        data class FirstReading(override val status: VehicleStatus) : Outcome()
        data class NoChange(override val status: VehicleStatus) : Outcome()
        /** The car sent no fuel level; nothing was saved and the baseline is unchanged. */
        data class NoReading(override val status: VehicleStatus) : Outcome()
    }

    private val app = context.applicationContext
    private val tokens = TokenStore(app)
    private val smartcar = SmartcarClient(tokens)
    private val detector = FillUpDetector(app, tokens, SettingsStore(app))
    private val repository = FillUpRepository(TopOffDatabase.get(app).fillUpDao())

    /** Runs on a background thread: the GPS-to-address lookup is a network call and must not freeze the screen. */
    suspend fun run(): Outcome = withContext(Dispatchers.IO) { lock.withLock {
        val status = smartcar.fetchStatus()
        when (val r = detector.check(status)) {
            is FillUpDetector.Result.Detected -> {
                val id = repository.add(r.fillUp)
                detector.commit(status)      // only after the save worked
                Outcome.FillUpSaved(status, r.fillUp.copy(id = id))
            }
            FillUpDetector.Result.FirstReading -> { detector.commit(status); Outcome.FirstReading(status) }
            FillUpDetector.Result.NoChange -> { detector.commit(status); Outcome.NoChange(status) }
            FillUpDetector.Result.NoReading -> Outcome.NoReading(status)
        }
    } }

    companion object {
        /**
         * If the button and the background job run at the same moment, both could see the same
         * fuel jump and save the fill-up twice. This lock makes them take turns.
         */
        private val lock = Mutex()
    }
}
