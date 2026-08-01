package com.aparna.knitrowcounter.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import okio.Path.Companion.toOkioPath

actual class DataStoreFactory(private val context: Context) {
    actual fun create(): DataStore<Preferences> =
        PreferenceDataStoreFactory.createWithPath {
            context.applicationContext.preferencesDataStoreFile("knit_prefs").toOkioPath()
        }
}
