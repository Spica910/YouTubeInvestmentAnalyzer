package com.yourinvestment.analyzer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

// DataStore extension property for Context
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")