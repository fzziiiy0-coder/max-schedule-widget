package com.maxschedule.widget

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvPreviewHint: TextView
    private lateinit var tvPreview: TextView
    private lateinit var btnSize4x3: Button
    private lateinit var btnSize2x2: Button
    private lateinit var etPackage: EditText
    private lateinit var etSenderFilter: EditText
    private lateinit var etManualInput: EditText

    private var previewCompact = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tv_status)
        tvPreviewHint = findViewById(R.id.tv_preview_hint)
        tvPreview = findViewById(R.id.tv_preview)
        btnSize4x3 = findViewById(R.id.btn_size_4x3)
        btnSize2x2 = findViewById(R.id.btn_size_2x2)
        etPackage = findViewById(R.id.et_package)
        etSenderFilter = findViewById(R.id.et_sender_filter)
        etManualInput = findViewById(R.id.et_manual_input)

        etPackage.setText(ScheduleStore.getTargetPackage(this))
        etSenderFilter.setText(ScheduleStore.getSenderFilter(this))

        findViewById<Button>(R.id.btn_open_notification_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnSize4x3.setOnClickListener {
            previewCompact = false
            refreshUi()
        }

        btnSize2x2.setOnClickListener {
            previewCompact = true
            refreshUi()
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
        Toast.makeText(this, "Виджеты обновлены", Toast.LENGTH_SHORT).show()
    }

    private fun refreshUi() {
        val enabled = isNotificationAccessEnabled()
        val accessLine = if (enabled) {
            "Доступ к уведомлениям: ВКЛЮЧЁН"
        } else {
            "Доступ к уведомлениям: ВЫКЛЮЧЕН"
        }
        val debugLine = ScheduleStore.getLastDebug(this)
        tvStatus.text = "$accessLine\nПоследнее событие: $debugLine"

        if (previewCompact) {
            btnSize4x3.setBackgroundResource(R.drawable.glass_button_secondary)
            btnSize4x3.setTextColor(Color.parseColor("#CBD5E1"))
            btnSize2x2.setBackgroundResource(R.drawable.glass_button_primary)
            btnSize2x2.setTextColor(Color.parseColor("#F8FAFC"))
            tvPreviewHint.text = "Предпросмотр 2×2 (компактный, ищи «Расписание MAX (2×2)»):"
        } else {
            btnSize4x3.setBackgroundResource(R.drawable.glass_button_primary)
            btnSize4x3.setTextColor(Color.parseColor("#F8FAFC"))
            btnSize2x2.setBackgroundResource(R.drawable.glass_button_secondary)
            btnSize2x2.setTextColor(Color.parseColor("#CBD5E1"))
            tvPreviewHint.text = "Предпросмотр 4×3 (полный, ищи «Расписание MAX (4×3)»):"
        }

        val parsed = ScheduleStore.getParsedSchedule(this)
        tvPreview.text = if (parsed == null) {
            "Пока пусто. Нажми «Тест с примером» или перешли сообщение из MAX."
        } else if (previewCompact) {
            val shortHeader = parsed.header
                .replace("Расписание ", "", ignoreCase = true)
                .trim()
                .ifEmpty { parsed.header }
            buildString {
                appendLine(shortHeader)
                for (lesson in parsed.lessons) {
                    val dot = if (lesson.isOnline) " ●" else ""
                    appendLine("${lesson.number}. ${lesson.subject}$dot")
                }
            }.trim()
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
