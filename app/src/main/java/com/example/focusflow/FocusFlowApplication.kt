package com.example.focusflow

import android.app.Application
import com.example.focusflow.focus.FocusTimerController
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FocusFlowApplication : Application() {

    @Inject lateinit var focusTimer: FocusTimerController

    override fun onCreate() {
        super.onCreate()
        // Credit a focus session cut off by the process dying (retried when the Focus tab opens).
        focusTimer.recoverInterrupted()
    }
}
