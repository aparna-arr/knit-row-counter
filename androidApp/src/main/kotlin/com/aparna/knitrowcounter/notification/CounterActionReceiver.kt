package com.aparna.knitrowcounter.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aparna.knitrowcounter.KnitApplication
import kotlinx.coroutines.launch

/**
 * Manifest-registered (not dynamically registered) so `+`/`-` taps work even if the app process
 * isn't currently running. Only mutates the DB; the notification itself is re-rendered by
 * [LockScreenCounterController]'s Flow collector reacting to that DB change, not by this receiver.
 */
class CounterActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val counterId = intent.getLongExtra(EXTRA_COUNTER_ID, -1L)
        val delta = intent.getIntExtra(EXTRA_DELTA, 0)
        if (counterId < 0 || delta == 0) return

        val app = context.applicationContext as KnitApplication
        val pendingResult = goAsync()
        app.applicationScope.launch {
            try {
                app.repository.incrementClamped(counterId, delta)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
