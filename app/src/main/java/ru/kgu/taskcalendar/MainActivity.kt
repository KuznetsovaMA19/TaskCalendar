package ru.kgu.taskcalendar

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    private val viewModel: TaskViewModel by viewModels()

    private lateinit var taskAdapter: TaskAdapter
    private lateinit var calendarAdapter: CalendarAdapter
    private var currentTasks: List<Task> = emptyList()

    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ReminderScheduler.createNotificationChannel(this)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        val rvTasks = findViewById<RecyclerView>(R.id.recyclerView)
        val rvCalendar = findViewById<RecyclerView>(R.id.rvCalendar)
        val tvMonthYear = findViewById<TextView>(R.id.tvMonthYear)
        val tvSelectedDate = findViewById<TextView>(R.id.tvSelectedDate)
        val btnPrev = findViewById<MaterialButton>(R.id.btnPrevMonth)
        val btnNext = findViewById<MaterialButton>(R.id.btnNextMonth)
        val fab = findViewById<FloatingActionButton>(R.id.fabAdd)

        taskAdapter = TaskAdapter(
            tasks = emptyList(),
            onItemClick = { task ->
                val intent = Intent(this, AddEditTaskActivity::class.java)
                intent.putExtra("task_id", task.id)
                startActivity(intent)
            },
            onDoneChange = { task, isDone ->
                viewModel.updateTask(task.copy(isDone = isDone))
            }
        )
        rvTasks.layoutManager = LinearLayoutManager(this)
        rvTasks.adapter = taskAdapter

        // Календарь (7 колонок)
        calendarAdapter = CalendarAdapter(emptyList()) { date ->
            viewModel.selectDate(date)
        }
        rvCalendar.layoutManager = GridLayoutManager(this, 7)
        rvCalendar.adapter = calendarAdapter

        // Переключение месяцев
        btnPrev.setOnClickListener { viewModel.previousMonth() }
        btnNext.setOnClickListener { viewModel.nextMonth() }

        // Заголовок выбранного дня
        lifecycleScope.launch {
            viewModel.selectedDate.collect { date ->
                tvSelectedDate.text = "Задачи на ${date.format(dateFormatter)}"
            }
        }

        // Список задач на выбранный день
        lifecycleScope.launch {
            viewModel.tasksForSelectedDate.collect { tasks ->
                currentTasks = tasks
                taskAdapter.submitList(tasks)
            }
        }

        // Перестраиваем сетку календаря при смене месяца, дня или списка дат с задачами
        lifecycleScope.launch {
            combine(
                viewModel.displayedMonth,
                viewModel.selectedDate,
                viewModel.datesWithTasks
            ) { month, selected, withTasks ->
                Triple(month, selected, withTasks)
            }.collect { (month, selected, withTasks) ->
                buildAndSubmitCalendar(month, selected, withTasks, tvMonthYear)
            }
        }

        // Первичное заполнение тестовыми задачами на текущую дату
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("is_first_launch", true)) {
            val today = LocalDate.now()
            viewModel.addTask("Сделать уроки", "русский, математика", today.format(dateFormatter), "10:00")
            viewModel.addTask("Погулять с собакой", "поводок в шкафу", today.format(dateFormatter), "18:00")
            viewModel.addTask("Сходить в магазин", "купить хлеб", today.plusDays(1).format(dateFormatter), "12:00")
            viewModel.addTask("Убраться", "помыть посуду", today.plusDays(2).format(dateFormatter), "15:00")
            prefs.edit { putBoolean("is_first_launch", false) }
        }

        // FAB -> создание задачи на выбранную в календаре дату
        fab.setOnClickListener {
            val intent = Intent(this, AddEditTaskActivity::class.java)
            intent.putExtra("initial_date", viewModel.selectedDate.value.format(dateFormatter))
            startActivity(intent)
        }

        // Свайп для удаления задачи
        attachSwipeToDelete(rvTasks)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun buildAndSubmitCalendar(
        month: YearMonth,
        selected: LocalDate,
        datesWithTasks: Set<LocalDate>,
        tvMonthYear: TextView
    ) {
        val monthName = month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale("ru"))
        tvMonthYear.text = "${monthName.replaceFirstChar { it.uppercase() }} ${month.year}"

        val firstDay = month.atDay(1)
        val leadingEmpty = firstDay.dayOfWeek.value - 1 // Пн = 1
        val daysInMonth = month.lengthOfMonth()

        val days = mutableListOf<CalendarDay>()
        repeat(leadingEmpty) { days.add(CalendarDay(date = null)) }

        for (d in 1..daysInMonth) {
            val date = month.atDay(d)
            days.add(
                CalendarDay(
                    date = date,
                    dayOfMonth = d,
                    hasTasks = datesWithTasks.contains(date),
                    isSelected = date == selected
                )
            )
        }

        while (days.size % 7 != 0) {
            days.add(CalendarDay(date = null))
        }

        calendarAdapter.submitList(days)
    }

    private fun attachSwipeToDelete(recyclerView: RecyclerView) {
        val swipeCallback = object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                if (position !in currentTasks.indices) return

                val task = currentTasks[position]

                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Удалить задачу?")
                    .setMessage("Удалить «${task.title}»?")
                    .setPositiveButton("Удалить") { _, _ ->
                        viewModel.deleteTask(task)
                    }
                    .setNegativeButton("Отмена") { _, _ ->
                        taskAdapter.notifyItemChanged(position)
                    }
                    .setOnCancelListener {
                        taskAdapter.notifyItemChanged(position)
                    }
                    .show()
            }
        }
        ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView)
    }
}