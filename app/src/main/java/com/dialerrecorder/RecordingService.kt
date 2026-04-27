package com.dialerrecorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordingService : Service() {

    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private var outputFile: File? = null

    companion object {
        const val ACTION_START = "START"
        const val ACTION_STOP = "STOP"
        private const val CHANNEL_ID = "recording_channel"
        private const val NOTIF_ID = 2001
        private const val TAG = "RecordingService"

        fun getRecordingsDir(context: android.content.Context): File {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "DialerRecordings")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("📞 Call Recorder ready"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (!isRecording) startRecording()
            ACTION_STOP -> {
                stopRecording()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startRecording() {
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            outputFile = File(getRecordingsDir(this), "call_$timestamp.m4a")

            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder!!.apply {
                // VOICE_COMMUNICATION works best as default dialer on most devices
                setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outputFile!!.absolutePath)
                prepare()
                start()
            }

            isRecording = true
            startForeground(NOTIF_ID, buildNotification("🔴 Recording call..."))
            Log.d(TAG, "Recording started: ${outputFile?.name}")

        } catch (e: Exception) {
            Log.e(TAG, "Recording failed: ${e.message}")
            // Fallback to MIC source
            try {
                recorder?.release()
                recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(this)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                recorder!!.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(128000)
                    setAudioSamplingRate(44100)
                    setOutputFile(outputFile!!.absolutePath)
                    prepare()
                    start()
                }
                isRecording = true
                startForeground(NOTIF_ID, buildNotification("🔴 Recording call..."))
            } catch (e2: Exception) {
                Log.e(TAG, "Fallback also failed: ${e2.message}")
                isRecording = false
                stopSelf()
            }
        }
    }

    private fun stopRecording() {
        try {
            if (isRecording) {
                recorder?.stop()
            }
            recorder?.release()
            recorder = null
            isRecording = false
            Log.d(TAG, "Recording saved: ${outputFile?.name}")
        } catch (e: Exception) {
            Log.e(TAG, "Stop error: ${e.message}")
            outputFile?.delete()
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DialerRecorder")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Call Recording", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        if (isRecording) stopRecording()
    }
}
