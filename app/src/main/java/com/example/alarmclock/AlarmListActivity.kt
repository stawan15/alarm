package com.example.alarmclock

import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.content.SharedPreferences
import java.util.Locale

class AlarmListActivity : AppCompatActivity() {

    private lateinit var alarmsListView: ListView
    private lateinit var backButton: Button
    private lateinit var studentInfoText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alarm_list)

        // แสดงข้อความใน Logcat
        Log.d("AlarmClockApp", "AlarmListActivity onCreate called")

        // ผูกตัวแปรกับ UI elements
        alarmsListView = findViewById(R.id.alarmsListView)
        backButton = findViewById(R.id.backButton)
        studentInfoText = findViewById(R.id.studentInfoText)

        // แสดงชื่อและรหัสนักศึกษา
        val studentName = "นางสาวอาณดา แก้วประพันธ์"
        val studentId = "6604101401"
        studentInfoText.text = getString(R.string.student_info, studentName, studentId)

        // รับข้อมูลนาฬิกาปลุกจาก Intent
        val alarms: ArrayList<Alarm> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra("alarms", Alarm::class.java) ?: arrayListOf()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra("alarms") ?: arrayListOf()
        }

        // แสดงข้อความใน Logcat
        Log.d("AlarmClockApp", "Received ${alarms.size} alarms")

        // แสดงรายการนาฬิกาปลุก
        displayAlarms(alarms)

        // การทำงานของปุ่มย้อนกลับ
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun displayAlarms(alarms: List<Alarm>) {
        // สร้างรายการสำหรับแสดงผล
        val alarmStrings = mutableListOf<String>()

        // ใช้การวนซ้ำเพื่อแสดงผลรายการนาฬิกาปลุก
        for (i in alarms.indices) {
            val alarm = alarms[i]
            alarmStrings.add("${i + 1}. ${alarm.name} - ${formatTime(alarm.hour, alarm.minute)}")
        }

        // ถ้าไม่มีนาฬิกาปลุกจาก Intent ให้ดึงประวัติจาก SharedPreferences
        if (alarmStrings.isEmpty()) {
            val alarmHistory = loadAlarmHistory()
            if (alarmHistory.isNotEmpty()) {
                alarmStrings.add("ประวัติการปลุก:")
                alarmStrings.addAll(alarmHistory)
            } else {
                alarmStrings.add("ยังไม่มีนาฬิกาปลุก")
            }
        }

        // สร้าง adapter และแสดงผล
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, alarmStrings)
        alarmsListView.adapter = adapter
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    private fun loadAlarmHistory(): List<String> {
        val sharedPref: SharedPreferences = getSharedPreferences("AlarmHistory", MODE_PRIVATE)
        return sharedPref.getStringSet("alarmHistory", mutableSetOf())?.toList() ?: listOf()
    }
}
