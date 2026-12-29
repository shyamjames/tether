/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface UpdateState {
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object CheckFailed : UpdateState
    data class Available(val release: Release, val hasFailed: Boolean = false) : UpdateState
    data class Downloading(val release: Release, val progress: Float) : UpdateState

    /** Android is asking the user to confirm it. */
    data class Installing(val release: Release) : UpdateState
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Checking)
    val state: StateFlow<UpdateState> = mutableState

    init {
        check()
        viewModelScope.launch {
            UpdateInstallReceiver.failures.collect { wasCancelled ->
                val current = mutableState.value
                if (current is UpdateState.Installing) mutableState.value = UpdateState.Available(current.release, hasFailed = !wasCancelled)
            }
        }
    }

    fun check() {
        mutableState.value = UpdateState.Checking
        viewModelScope.launch(Dispatchers.IO) {
            mutableState.value = try {
                UpdateChecker.findUpdate()?.let { UpdateState.Available(it) } ?: UpdateState.UpToDate
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't check for updates", e)
                UpdateState.CheckFailed
            }
        }
    }

    fun install(release: Release) {
        if (mutableState.value !is UpdateState.Available) return
        mutableState.value = UpdateState.Downloading(release, 0f)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                UpdateInstaller.install(getApplication(), release) { progress ->
                    mutableState.value = if (progress < 1f) UpdateState.Downloading(release, progress) else UpdateState.Installing(release)
                }
                mutableState.value = UpdateState.Installing(release)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) { // Android also throws others, for example if there's no space left
                Log.w(TAG, "Couldn't download the update", e)
                mutableState.value = UpdateState.Available(release, hasFailed = true)
            }
        }
    }

    private companion object {
        const val TAG = "UpdateViewModel"
    }
}
