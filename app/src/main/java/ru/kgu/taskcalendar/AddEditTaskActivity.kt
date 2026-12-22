package ru.kgu.taskcalendar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class AddEditTaskActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()

    private var taskId: Long = -1L
    private var isEditMode = false
    private var isDone = false
    private var selectedDate: LocalDate = LocalDate.now()
    private var selectedTime: LocalTime = LocalTime.now()

    private lateinit var titleLayout: TextInputLayout
    private lateinit var titleEditText: TextInputEditText
    private lateinit var descriptionEditText: TextInputEditText
    private lateinit var dateEditText: TextInputEditText
    private lateinit var timeEditText: TextInputEditText

    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_edit_task)

        // Отступы от системных панелей (статус-бар, вырез камеры, навигация)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        titleLayout = findViewById(R.id.titleLayout)
        titleEditText = findViewById(R.id.titleEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        dateEditText = findViewById(R.id.dateEditText)
        timeEditText = findViewById(R.id.timeEditText)

        taskId = intent.getLongExtra("task_id", -1L)
        isEditMode = taskId != -1L

        intent.getStringExtra("initial_date")?.let {
            selectedDate = runCatching {
                LocalDate.parse(it, dateFormatter)
            }.getOrDefault(LocalDate.now())
        }

        dateEditText.setText(selectedDate.format(dateFormatter))
        timeEditText.setText(selectedTime.format(timeFormatter))

        dateEditText.setOnClickListener { showDatePicker() }
        timeEditText.setOnClickListener { showTimePicker() }

        if (isEditMode) {
            lifecycleScope.launch {
                val task = viewModel.getTaskById(taskId)
                if (task != null) {
                    isDone = task.isDone
                    titleEditText.setText(task.title)
                    descriptionEditText.setText(task.description)

                    selectedDate = runCatching {
                        LocalDate.parse(task.date, dateFormatter)
                    }.getOrDefault(LocalDate.now())

                    selectedTime = runCatching {
                        LocalTime.parse(task.time, timeFormatter)
                    }.getOrDefault(LocalTime.of(0, 0))

                    dateEditText.setText(selectedDate.format(dateFormatter))
                    timeEditText.setText(selectedTime.format(timeFormatter))
                }
            }
        }

        findViewById<MaterialButton>(R.id.saveButton).setOnClickListener {
            saveTask()
        }
    }

    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = LocalDate.of(year, month + 1, day)
                dateEditText.setText(selectedDate.format(dateFormatter))
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).show()
    }

    private fun showTimePicker() {
        TimePickerDialog(
            this,
            { _, hour, minute ->
                selectedTime = LocalTime.of(hour, minute)
                timeEditText.setText(selectedTime.format(timeFormatter))
            },
            selectedTime.hour,
            selectedTime.minute,
            true
        ).show()
    }

    private fun saveTask() {
        val title = titleEditText.text?.toString()?.trim().orEmpty()
        val description = descriptionEditText.text?.toString()?.trim().orEmpty()

        if (title.isEmpty()) {
            titleLayout.error = "Введите название задачи"
            return
        }
        titleLayout.error = null

        val dateStr = dateEditText.text?.toString().orEmpty()
        val timeStr = timeEditText.text?.toString().orEmpty()

        if (isEditMode) {
            val updatedTask = Task(
                id = taskId,
                title = title,
                description = description,
                date = dateStr,
                time = timeStr,
                isDone = isDone
            )
            viewModel.updateTask(updatedTask)
            Toast.makeText(this, "Задача обновлена", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.addTask(
                title = title,
                description = description,
                date = dateStr,
                time = timeStr,
                isDone = false
            )
            Toast.makeText(this, "Задача добавлена", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}