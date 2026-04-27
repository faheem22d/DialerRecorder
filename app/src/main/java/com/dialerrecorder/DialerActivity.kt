package com.dialerrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.dialerrecorder.databinding.ActivityDialerBinding

class DialerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDialerBinding
    private val PERMISSION_CODE = 100

    private val PERMISSIONS = mutableListOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDialerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!allPermissionsGranted()) {
            ActivityCompat.requestPermissions(this, PERMISSIONS, PERMISSION_CODE)
        } else {
            checkDefaultDialer()
        }

        setupDialpad()
        handleDialIntent()
    }

    private fun setupDialpad() {
        val buttons = mapOf(
            binding.btn0 to "0",
            binding.btn1 to "1",
            binding.btn2 to "2",
            binding.btn3 to "3",
            binding.btn4 to "4",
            binding.btn5 to "5",
            binding.btn6 to "6",
            binding.btn7 to "7",
            binding.btn8 to "8",
            binding.btn9 to "9",
            binding.btnStar to "*",
            binding.btnHash to "#"
        )

        buttons.forEach { (button, digit) ->
            button.setOnClickListener {
                binding.tvNumber.append(digit)
            }
            button.setOnLongClickListener {
                binding.tvNumber.append(digit)
                true
            }
        }

        binding.btnDelete.setOnClickListener {
            val text = binding.tvNumber.text.toString()
            if (text.isNotEmpty()) {
                binding.tvNumber.text = text.dropLast(1)
            }
        }

        binding.btnDelete.setOnLongClickListener {
            binding.tvNumber.text = ""
            true
        }

        binding.btnCall.setOnClickListener {
            val number = binding.tvNumber.text.toString().trim()
            if (number.isEmpty()) {
                Toast.makeText(this, "Please enter a number", Toast.LENGTH_SHORT).show()
            } else {
                makeCall(number)
            }
        }

        binding.btnRecordings.setOnClickListener {
            startActivity(Intent(this, RecordingsActivity::class.java))
        }
    }

    private fun makeCall(number: String) {
        if (!allPermissionsGranted()) {
            ActivityCompat.requestPermissions(this, PERMISSIONS, PERMISSION_CODE)
            return
        }
        try {
            val uri = Uri.parse("tel:${Uri.encode(number)}")
            val intent = Intent(Intent.ACTION_CALL, uri)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not make call: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleDialIntent() {
        val data = intent?.data
        if (data?.scheme == "tel") {
            val number = data.schemeSpecificPart
            binding.tvNumber.text = number
        }
    }

    private fun checkDefaultDialer() {
        val telecomManager = getSystemService(TelecomManager::class.java)
        if (telecomManager.defaultDialerPackage != packageName) {
            AlertDialog.Builder(this)
                .setTitle("Set as Default Phone App")
                .setMessage(
                    "To automatically record calls, please set DialerRecorder as your default Phone app.\n\n" +
                    "This gives us the special access needed to record both sides of the call."
                )
                .setPositiveButton("Set Now") { _, _ ->
                    val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    intent.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                    startActivity(intent)
                }
                .setNegativeButton("Later", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        val telecomManager = getSystemService(TelecomManager::class.java)
        if (telecomManager.defaultDialerPackage == packageName) {
            binding.tvStatus.text = "✅ Recording enabled — all calls will be recorded"
        } else {
            binding.tvStatus.text = "⚠️ Tap here to enable auto recording"
            binding.tvStatus.setOnClickListener { checkDefaultDialer() }
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (allPermissionsGranted()) checkDefaultDialer()
        else Toast.makeText(this, "Please grant all permissions for recording to work", Toast.LENGTH_LONG).show()
    }

    private fun allPermissionsGranted() = PERMISSIONS.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }
}
