package com.aparna.knitrowcounter

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.aparna.knitrowcounter.data.PatternAssetKind
import com.aparna.knitrowcounter.ravelry.RavelryClient
import com.aparna.knitrowcounter.ui.App
import kotlinx.coroutines.launch

private const val RAVELRY_TAG = "RavelryProofOfLife"

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op: toggle in Settings reflects actual state on next observe */ }

    private var pendingChartImportProjectId: Long? = null
    private var pendingChartImportCallback: ((assetId: Long) -> Unit)? = null

    private val pickChartImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            handlePickedChartImage(uri)
        }

    private var pendingPdfImportProjectId: Long? = null
    private var pendingPdfImportCallback: ((assetId: Long) -> Unit)? = null

    private val pickPatternPdf =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            handlePickedPatternPdf(uri)
        }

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
                onPickChartImage = { projectId, onAdded ->
                    pendingChartImportProjectId = projectId
                    pendingChartImportCallback = onAdded
                    pickChartImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickPatternPdf = { projectId, onAdded ->
                    pendingPdfImportProjectId = projectId
                    pendingPdfImportCallback = onAdded
                    pickPatternPdf.launch(arrayOf("application/pdf"))
                },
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

    /** Reads the picked photo/screenshot into app storage and registers it as a chart
     * [PatternAssetKind.IMAGE] asset (Phase D5), then hands the new asset id back to whichever
     * Compose screen requested the pick, to navigate into calibration. */
    private fun handlePickedChartImage(uri: Uri?) {
        val projectId = pendingChartImportProjectId
        val callback = pendingChartImportCallback
        pendingChartImportProjectId = null
        pendingChartImportCallback = null
        if (uri == null || projectId == null) return

        val app = application as KnitApplication
        lifecycleScope.launch {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@launch
            val path = app.patternFileStore.save(bytes, "chart-${System.currentTimeMillis()}.png")
            val assetId = app.repository.addPatternAsset(projectId, PatternAssetKind.IMAGE, path, pageCount = 1)
            callback?.invoke(assetId)
        }
    }

    /** Manual PDF import (Ravelry-independent) - lets a user without a Ravelry account, or with a
     * pattern sourced elsewhere (their own PDF, a purchase from another site), still get row
     * tracking / chart detection on it. Registers as a [PatternAssetKind.PDF] asset exactly like
     * a Ravelry download does; pageCount is filled in later by PatternViewerViewModel once
     * pdfium actually opens the file, same as the Ravelry download path. */
    private fun handlePickedPatternPdf(uri: Uri?) {
        val projectId = pendingPdfImportProjectId
        val callback = pendingPdfImportCallback
        pendingPdfImportProjectId = null
        pendingPdfImportCallback = null
        if (uri == null || projectId == null) return

        val app = application as KnitApplication
        lifecycleScope.launch {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@launch
            val path = app.patternFileStore.save(bytes, "imported-${System.currentTimeMillis()}.pdf")
            val assetId = app.repository.addPatternAsset(projectId, PatternAssetKind.PDF, path, pageCount = 0)
            callback?.invoke(assetId)
        }
    }
}
