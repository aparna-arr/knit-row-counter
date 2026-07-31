package com.aparna.knitrowcounter

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.buildDatabase
import com.aparna.knitrowcounter.ravelry.RavelryClient
import com.aparna.knitrowcounter.ui.App
import com.aparna.knitrowcounter.ui.RowCounterViewModel
import kotlinx.coroutines.launch

private const val RAVELRY_TAG = "RavelryProofOfLife"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = CounterRepository(DatabaseBuilderFactory(applicationContext).buildDatabase())
        val factory = viewModelFactory {
            initializer { RowCounterViewModel(repository) }
        }

        setContent {
            App(viewModel(factory = factory))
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
}
