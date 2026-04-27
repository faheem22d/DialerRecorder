package com.dialerrecorder

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class CallHandlerService : InCallService() {

    private var currentCall: Call? = null

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            when (state) {
                Call.STATE_ACTIVE -> {
                    // Call answered — start recording
                    startRecording()
                    showInCallUI(call)
                }
                Call.STATE_DISCONNECTED -> {
                    // Call ended — stop recording
                    stopRecording()
                }
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall = call
        call.registerCallback(callCallback)
        InCallActivity.currentCall = call

        // Show in-call screen
        val intent = Intent(this, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)

        // If already active (outgoing connected), start recording
        if (call.state == Call.STATE_ACTIVE) {
            startRecording()
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        currentCall = null
        InCallActivity.currentCall = null
        stopRecording()
    }

    private fun showInCallUI(call: Call) {
        val intent = Intent(this, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    private fun startRecording() {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_START
        }
        startForegroundService(intent)
    }

    private fun stopRecording() {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP
        }
        startService(intent)
    }
}
