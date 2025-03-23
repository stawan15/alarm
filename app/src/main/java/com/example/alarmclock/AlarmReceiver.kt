package com.example.alarmclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        var mediaPlayer: MediaPlayer? = null
        var vibrator: Vibrator? = null

        // Method to stop alarm from anywhere in the app
        fun stopAlarm() {
            try {
                mediaPlayer?.apply {
                    if (isPlaying) {
                        stop()
                    }
                    reset()
                    release()
                }
                mediaPlayer = null

                vibrator?.cancel()
                vibrator = null

                Log.d("AlarmReceiver", "Alarm stopped successfully")
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Error stopping alarm: ${e.message}")
            }
        }

        // Save alarm history in SharedPreferences
        fun saveAlarmHistory(context: Context, alarmName: String, time: String) {
            val sharedPref = context.getSharedPreferences("AlarmHistory", Context.MODE_PRIVATE)
            val editor = sharedPref.edit()

            // Get current history, if exists
            val alarmHistory = sharedPref.getStringSet("alarmHistory", mutableSetOf()) ?: mutableSetOf()

            // Add new alarm to history
            alarmHistory.add("$alarmName at $time")
            editor.putStringSet("alarmHistory", alarmHistory)
            editor.apply()

            Log.d("AlarmReceiver", "Alarm history saved: $alarmName at $time")
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmName = intent.getStringExtra("alarm_name") ?: "Alarm"
        Toast.makeText(context, "⏰ ปลุก: $alarmName!", Toast.LENGTH_LONG).show()
        Log.d("AlarmReceiver", "Alarm triggered: $alarmName")

        // ใช้ WAKE_LOCK เพื่อปลุกโทรศัพท์
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmClockApp::AlarmWakeLock")
        wakeLock.acquire(1 * 60 * 1000L /* 1 minute */) // ปลุกโทรศัพท์ไว้ 1 นาที

        try {
            // เล่นเสียงเตือนจากระบบแทนการใช้ไฟล์เสียงใน raw
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                mediaPlayer?.setAudioAttributes(audioAttributes)
                mediaPlayer?.setDataSource(context, ringtoneUri)
                mediaPlayer?.isLooping = false  // ปิดการลูปเสียง
                mediaPlayer?.prepare()
            }

            // ตั้งระดับเสียงให้ดังสุด โดยไม่ต้องสนใจระดับเสียงของระบบ
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM), // ปรับเสียงให้ดังสุด
                0
            )

            mediaPlayer?.start()
            Log.d("AlarmReceiver", "System ringtone started successfully")

            // เพิ่มการสั่น
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val vibratePattern = longArrayOf(0, 1000, 1000, 1000, 1000)
                    vibrator?.vibrate(VibrationEffect.createWaveform(vibratePattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 1000, 1000, 1000, 1000), 0)
                }
            }

            // ตรวจสอบว่า MainActivity กำลังเปิดอยู่หรือไม่
            val openAppIntent = Intent(context, MainActivity::class.java)
            openAppIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            context.startActivity(openAppIntent)

            // บันทึกประวัติการปลุก
            val currentTime = Calendar.getInstance().time
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val formattedTime = timeFormat.format(currentTime)
            saveAlarmHistory(context, alarmName, formattedTime)

            // ตั้งเวลาให้หยุดเล่นเสียงและสั่นหลังจาก 1 นาที
            Handler(Looper.getMainLooper()).postDelayed({
                stopAlarm()
                wakeLock.release()  // ปล่อย wakeLock หลังจากหยุดเสียง
                Log.d("AlarmReceiver", "Alarm auto-stopped after 1 minute")
            }, 60 * 1000) // 60 seconds = 1 minute

        } catch (e: Exception) {
            Log.e("AlarmReceiver", "Error playing alarm sound: ${e.message}")
            Toast.makeText(context, "❌ ไม่สามารถเล่นเสียงปลุกได้: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
