package com.dialerrecorder

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import androidx.appcompat.app.AppCompatActivity
import com.dialerrecorder.databinding.ActivityInCallBinding

class InCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInCallBinding
    private var seconds = 0
    private val handler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null

    companion object {
        var currentCall: Call? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateCallInfo()
        startTimer()

        binding.btnHangUp.setOnClickListener {
            currentCall?.disconnect()
            finish()
        }

        binding.btnMute.setOnClickListener {
            // Toggle mute
            val isMuted = binding.btnMute.isSelected
            binding.btnMute.isSelected = !isMuted
            binding.btnMute.text = if (!isMuted) "Unmute" else "Mute"
        }

        binding.btnSpeaker.setOnClickListener {
            val isSpeaker = binding.btnSpeaker.isSelected
            binding.btnSpeaker.isSelected = !isSpeaker
            binding.btnSpeaker.text = if (!isSpeaker) "Earpiece" else "Speaker"
            val audioManager = getSystemService(android.media.AudioManager::class.java)
            audioManager.isSpeakerphoneOn = !isSpeaker
        }
    }

    private fun updateCallInfo() {
        val call = currentCall
        if (call != null) {
            val details = call.details
            val handle = details.handle?.schemeSpecificPart ?: "Unknown"
            binding.tvCallerName.text = handle
            binding.tvCallState.text = when (call.state) {
                Call.STATE_RINGING -> "Incoming call..."
                Call.STATE_DIALING -> "Dialing..."
                Call.STATE_ACTIVE -> "🔴 Recording"
                Call.STATE_HOLDING -> "On Hold"
                else -> "Connecting..."
            }
        }
    }

    private fun startTimer() {
        timerRunnable = object : Runnable {
            override fun run() {
                seconds++
                val mins = seconds / 60
                val secs = seconds % 60
                binding.tvTimer.text = String.format("%02d:%02d", mins, secs)
                handler.postDelayed(this, 1000)
            }
        }
        handler.postDelayed(timerRunnable!!, 1000)
    }

    override fun onDestroy() {
        super.onDestroy()
        timerRunnable?.let { handler.removeCallbacks(it) }
    }
}
