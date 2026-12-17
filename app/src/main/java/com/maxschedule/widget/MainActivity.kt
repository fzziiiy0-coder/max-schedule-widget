package com.maxschedule.widget

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvPreview: TextView
    private lateinit var etPackage: EditText
    private lateinit var etSenderFilter: EditText
    private lateinit var etManualInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tv_status)
        tvPreview = findViewById(R.id.tv_preview)
        etPackage = findViewById(R.id.et_package)
        etSenderFilter = findViewById(R.id.et_sender_filter)
        etManualInput = findViewById(R.id.et_manual_input)

        etPackage.setText(ScheduleStore.getTargetPackage(this))
        etSenderFilter.setText(ScheduleStore.getSenderFilter(this))

        findViewById<Button>(R.id.btn_open_notification_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        findViewById<Button>(R.id.btn_save_filters).setOnClickListener {
            ScheduleStore.setTargetPackage(this, etPackage.text.toString())
            ScheduleStore.setSenderFilter(this, etSenderFilter.text.toString())
            Toast.makeText(this, "Фильтры сохранены", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_apply_manual).setOnClickListener {
            val text = etManualInput.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "Вставь текст расписания", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            applyScheduleText(text)
        }

        findViewById<Button>(R.id.btn_load_demo).setOnClickListener {
            val demo = """
                📅 Расписание 8Д — Четверг 17.12.2026:
                1. Биология 🖥️ онлайн
                2. Химия 🖥️ онлайн
                3. Физическая культура
                4. Геометрия 🖥️ онлайн
                5. Литература 🖥️ онлайн
                6. География
                7. Курс "Россия мои горизонты"
            """.trimIndent()
            etManualInput.setText(demo)
            applyScheduleText(demo)
        }

        handleShareIntent(intent)
        refreshUi()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            if (!sharedText.isNullOrEmpty()) {
                etManualInput.setText(sharedText)
                applyScheduleText(sharedText)
            }
        }
    }

    private fun applyScheduleText(text: String) {
        ScheduleStore.saveSchedule(this, text)
        ScheduleWidgetProvider.updateAllWidgets(this)
        refreshUi()
        Toast.makeText(this, "Виджет обновлён", Toast.LENGTH_SHORT).show()
    }

    private fun refreshUi() {
        val enabled = isNotificationAccessEnabled()
        val accessLine = if (enabled) {
            "Доступ к уведомлениям: ВКЛЮЧЁН"
        } else {
            "Доступ к уведомлениям: ВЫКЛЮЧЕН (виджет сам не поймает пуши)"
        }
        val debugLine = ScheduleStore.getLastDebug(this)
        tvStatus.text = "$accessLine\nПоследнее событие: $debugLine"

        val parsed = ScheduleStore.getParsedSchedule(this)
        tvPreview.text = if (parsed == null) {
            "Пока пусто. Нажми «Тест с примером» или перешли сообщение из MAX."
        } else {
            buildString {
                appendLine(parsed.header)
                appendLine("Обновлено: ${ScheduleStore.getUpdatedAt(this@MainActivity)}")
                appendLine()
                for (lesson in parsed.lessons) {
                    val badge = if (lesson.isOnline) " [ОНЛАЙН]" else ""
                    appendLine("${lesson.number}. ${lesson.subject}$badge")
                }
            }.trim()
        }
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?: return false
        val expected = ComponentName(this, MaxNotificationListener::class.java).flattenToString()
        return flat.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
