package com.aparna.knitrowcounter

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.aparna.knitrowcounter.ravelry.RavelryClient
import com.aparna.knitrowcounter.ui.App
import kotlinx.coroutines.launch

private const val RAVELRY_TAG = "RavelryProofOfLife"

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op: toggle in Settings reflects actual state on next observe */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as KnitApplication

        setContent {
            App(
                repository = app.repository,
                themeStore = app.themeStore,
                activeProjectStore = app.activeProjectStore,
                notificationPreferenceStore = app.notificationPreferenceStore,
                onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                ravelrySettingsStore = app.ravelrySettingsStore,
                patternFileStore = app.patternFileStore,
            )
        }

        // Proof-of-life only: confirms credentials -> network -> parsed response works end to
        // end. Not part of the real feature — see docs/ravelry-api.md.
        if (BuildConfig.RAVELRY_USERNAME.isNotBlank()) {
            val client = RavelryClient(BuildConfig.RAVELRY_USERNAME, BuildConfig.RAVELRY_PASSWORD)
            lifecycleScope.launch {
                runCatching { client.currentUser() }
                    .onSuccess { response ->
                        Log.i(RAVELRY_TAG, "Success: logged in as ${response.user.username}")
                        Toast.makeText(
                            this@MainActivity,
                            "Ravelry OK: ${response.user.username}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    .onFailure { error ->
                        Log.e(RAVELRY_TAG, "Failed", error)
                        Toast.makeText(
                            this@MainActivity,
                            "Ravelry call failed: ${error.message}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                client.close()
            }
        } else {
            Log.w(RAVELRY_TAG, "No credentials in local.properties — skipping proof-of-life call")
        }
    }

    /** Called when the user turns on the Settings "lock screen counter" toggle (API 33+ only). */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
