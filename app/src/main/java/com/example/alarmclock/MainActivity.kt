package com.example.alarmclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var nameEditText: EditText
    private lateinit var hourEditText: EditText
    private lateinit var minuteEditText: EditText
    private lateinit var setAlarmButton: Button
    private lateinit var viewAlarmsButton: Button
    private lateinit var exitButton: Button
    private lateinit var studentInfoText: TextView

    private val alarms = mutableListOf<Alarm>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)



        Log.d("AlarmClockApp", "MainActivity onCreate called")

        nameEditText = findViewById(R.id.nameEditText)
        hourEditText = findViewById(R.id.hourEditText)
        minuteEditText = findViewById(R.id.minuteEditText)
        setAlarmButton = findViewById(R.id.setAlarmButton)
        viewAlarmsButton = findViewById(R.id.viewAlarmsButton)
        exitButton = findViewById(R.id.exitButton)
        studentInfoText = findViewById(R.id.studentInfoText)

        // แก้ไข InputType ให้รองรับภาษาไทย
        nameEditText.inputType = InputType.TYPE_CLASS_TEXT

        val studentName = "นางสาวอาณดา แก้วประพันธ์"
        val studentId = "6604101401"
        studentInfoText.text = getString(R.string.student_info, studentName, studentId)

        setAlarmButton.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                checkAndRequestAlarmPermission()
            }
            setAlarm()
        }

        viewAlarmsButton.setOnClickListener {
            viewAlarms()
        }

        exitButton.setOnClickListener {
            finish()
        }
    }

    private fun checkAndRequestAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                Toast.makeText(this, "โปรดอนุญาตให้แอปตั้งปลุก", Toast.LENGTH_LONG).show()
                return
            }
        }
    }

    private fun setAlarm() {
        if (nameEditText.text.isEmpty() || hourEditText.text.isEmpty() || minuteEditText.text.isEmpty()) {
            Toast.makeText(this, "กรุณาป้อนข้อมูลให้ครบถ้วน", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val alarmName = nameEditText.text.toString()
            val hour = hourEditText.text.toString().toInt()
            val minute = minuteEditText.text.toString().toInt()

            if (hour !in 0..23 || minute !in 0..59) {
                Toast.makeText(this, "กรุณาป้อนเวลาที่ถูกต้อง", Toast.LENGTH_SHORT).show()
                return
            }

            val alarm = Alarm(generateUniqueId(), alarmName, hour, minute)
            alarms.add(alarm)

            setAlarmUsingAlarmManager(alarm)

            Toast.makeText(this, "ตั้งนาฬิกาปลุกเรียบร้อยแล้ว: ${formatTime(hour, minute)}", Toast.LENGTH_SHORT).show()
            nameEditText.text.clear()
            hourEditText.text.clear()
            minuteEditText.text.clear()

        } catch (e: NumberFormatException) {
            Toast.makeText(this, "กรุณาป้อนตัวเลขที่ถูกต้อง", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setAlarmUsingAlarmManager(alarm: Alarm) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("alarm_name", alarm.name)
        }

        val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.getBroadcast(
                this,
                alarm.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getBroadcast(
                this,
                alarm.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
        }

        // ถ้าเวลาผ่านไปแล้ว ให้เพิ่มอีก 1 วัน
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        Log.d("AlarmClockApp", "Setting alarm for: ${formatTime(alarm.hour, alarm.minute)} at time: ${calendar.timeInMillis}")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } else {
                Toast.makeText(this, "ต้องเปิดสิทธิ์ตั้งปลุกใน Settings", Toast.LENGTH_LONG).show()
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                startActivity(intent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
    }

    private fun viewAlarms() {
        val intent = Intent(this, AlarmListActivity::class.java)
        intent.putParcelableArrayListExtra("alarms", ArrayList(alarms))
        startActivity(intent)
    }

    private fun generateUniqueId(): Int {
        return (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format("%02d:%02d", hour, minute)
    }
}