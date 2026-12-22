package ru.kgu.taskcalendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = TaskRepository(database.taskDao())

    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    // Выбранный день в календаре (по умолчанию — сегодня)
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    // Отображаемый месяц (для стрелок «назад/вперёд»)
    private val _displayedMonth = MutableStateFlow(YearMonth.from(LocalDate.now()))
    val displayedMonth: StateFlow<YearMonth> = _displayedMonth.asStateFlow()

    // Все задачи (если где-то ещё используется)
    val allTasks: StateFlow<List<Task>> = repository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Задачи только на выбранный день
    val tasksForSelectedDate: StateFlow<List<Task>> = _selectedDate
        .flatMapLatest { date ->
            repository.getTasksByDate(date.format(dateFormatter))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Даты, в которых есть хотя бы одна задача (для точек в календаре)
    val datesWithTasks: StateFlow<Set<LocalDate>> = repository.getDatesWithTasks()
        .map { strings ->
            strings.mapNotNull { str ->
                runCatching { LocalDate.parse(str, dateFormatter) }.getOrNull()
            }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _displayedMonth.value = YearMonth.from(date)
    }

    fun previousMonth() {
        _displayedMonth.value = _displayedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        _displayedMonth.value = _displayedMonth.value.plusMonths(1)
    }

    fun addTask(
        title: String,
        description: String,
        date: String,
        time: String = "",
        isDone: Boolean = false
    ) {
        viewModelScope.launch {
            val newTask = Task(
                title = title,
                description = description,
                date = date,
                time = time,
                isDone = isDone
            )
            val id = repository.insertTask(newTask)
            val saved = newTask.copy(id = id)
            if (!saved.isDone) {
                ReminderScheduler.schedule(getApplication(), saved)
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
            if (task.isDone) {
                ReminderScheduler.cancel(getApplication(), task.id)
            } else {
                ReminderScheduler.schedule(getApplication(), task)
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), task.id)
            repository.deleteTask(task)
        }
    }

    suspend fun getTaskById(taskId: Long): Task? = repository.getTaskById(taskId)
}