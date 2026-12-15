package ru.focusspace.app

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.focusspace.app.api.DailyQuoteApi
import ru.focusspace.app.auth.LocalAuthManager
import ru.focusspace.app.data.*
import ru.focusspace.app.notifications.ReminderWorker
import ru.focusspace.app.ui.FocusViewModel
import ru.focusspace.app.ui.FocusViewModelFactory
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var vm: FocusViewModel
    private lateinit var auth: LocalAuthManager
    private var currentScreen = "home"
    private var timerSelected = 25
    private var timerSeconds = 25 * 60
    private var timerRunning = false
    private var timerJob: Job? = null
    private var quoteRequested = false
    private val prefs by lazy { getSharedPreferences("focus_settings", Context.MODE_PRIVATE) }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        scheduleReminder()
        auth = LocalAuthManager(this)
        val repository = FocusRepository(FocusDatabase.get(this).focusDao())
        vm = ViewModelProvider(this, FocusViewModelFactory(repository))[FocusViewModel::class.java]
        AppCompatDelegate.setDefaultNightMode(if (prefs.getBoolean("dark_mode", false)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        if (auth.isSignedIn) showScreen("home") else showAuth()
        observeData()
    }

    private fun scheduleReminder() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily_focus_reminder", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.messages.collect { toast(it) } }
                launch { vm.tasks.collect { refreshCurrent() } }
                launch { vm.goals.collect { refreshCurrent() } }
                launch { vm.notes.collect { refreshCurrent() } }
                launch { vm.todayMinutes.collect { refreshCurrent() } }
                launch { vm.todaySessions.collect { refreshCurrent() } }
                launch { vm.completedTasks.collect { refreshCurrent() } }
            }
        }
    }

    private fun showAuth() {
        currentScreen = "auth"
        setContentView(R.layout.activity_auth)
        var registerMode = !auth.hasAccount
        val title = findViewById<TextView>(R.id.tvAuthTitle)
        val email = findViewById<TextInputEditText>(R.id.etEmail)
        val password = findViewById<TextInputEditText>(R.id.etPassword)
        if (auth.hasAccount) email.setText(auth.email)
        val error = findViewById<TextView>(R.id.tvAuthError)
        val action = findViewById<MaterialButton>(R.id.btnAuth)
        val toggle = findViewById<MaterialButton>(R.id.btnSwitchAuth)
        val resetAccount = findViewById<MaterialButton>(R.id.btnResetLocalAccount)
        resetAccount.visibility = if (auth.hasAccount) View.VISIBLE else View.GONE
        resetAccount.setOnClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle("Сбросить локальный аккаунт?")
                .setMessage("Будут удалены только сохранённые email и пароль. Задачи, цели и заметки в базе данных останутся.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сбросить") { _, _ ->
                    auth.resetAccount()
                    showAuth()
                }
                .show()
        }
        fun updateMode() {
            title.text = if (registerMode) "Создать аккаунт" else "Войти"
            action.text = if (registerMode) "Зарегистрироваться" else "Войти"
            toggle.text = if (registerMode) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться"
        }
        updateMode()
        toggle.setOnClickListener {
            registerMode = !registerMode
            error.visibility = View.GONE
            updateMode()
        }
        action.setOnClickListener {
            val result = if (registerMode) auth.register(email.text.toString(), password.text.toString())
                         else auth.signIn(email.text.toString(), password.text.toString())
            result.onSuccess { showScreen("home") }.onFailure { error.text = it.message; error.visibility = View.VISIBLE }
        }
    }

    private fun showScreen(screen: String) {
        currentScreen = screen
        val layout = when (screen) {
            "home" -> R.layout.activity_home
            "tasks" -> R.layout.activity_tasks
            "timer" -> R.layout.activity_timer
            "stats" -> R.layout.activity_stats
            "goals" -> R.layout.activity_goals
            "notes" -> R.layout.activity_notes
            "settings" -> R.layout.activity_settings
            else -> R.layout.activity_about
        }
        setContentView(layout)
        bindBottomNavigation()
        when (screen) {
            "home" -> bindHome()
            "tasks" -> bindTasks()
            "timer" -> bindTimer()
            "stats" -> bindStats()
            "goals" -> bindGoals()
            "notes" -> bindNotes()
            "settings" -> bindSettings()
        }
    }

    private fun bindBottomNavigation() {
        listOf(R.id.navHome to "home", R.id.navTasks to "tasks", R.id.navTimer to "timer", R.id.navStats to "stats", R.id.navSettings to "settings").forEach { (id, route) ->
            findViewById<View>(id)?.setOnClickListener { showScreen(route) }
        }
    }

    private fun refreshCurrent() {
        if (isFinishing || currentScreen == "auth") return
        when (currentScreen) {
            "home" -> bindHome()
            "tasks" -> bindTasks()
            "stats" -> bindStats()
            "goals" -> bindGoals()
            "notes" -> bindNotes()
        }
    }

    private fun bindHome() {
        val tasks = vm.tasks.value
        val pending = tasks.count { !it.isDone }
        findViewById<TextView>(R.id.tvPending).text = "$pending активных задач"
        findViewById<TextView>(R.id.tvFocusMinutes).text = "${vm.todayMinutes.value} минут фокуса"
        findViewById<TextView>(R.id.tvWins).text = "Уже ${vm.completedTasks.value} задач завершено. Продолжай в своём темпе."
        findViewById<View>(R.id.btnStartFocus).setOnClickListener { showScreen("timer") }
        val container = findViewById<LinearLayout>(R.id.containerUpcoming)
        container.removeAllViews()
        tasks.filter { !it.isDone }.take(3).forEach { task ->
            val row = TextView(this).apply {
                text = "• ${task.title}  (${task.priority})"
                textSize = 14f; setTextColor(getColor(R.color.navy)); setPadding(8, 12, 8, 12)
                setOnClickListener { showScreen("tasks") }
            }
            container.addView(row)
        }
        if (!quoteRequested) {
            quoteRequested = true
            lifecycleScope.launch {
                val quote = DailyQuoteApi.load()
                if (currentScreen == "home" && !isFinishing && quote != null) {
                    findViewById<TextView>(R.id.tvQuote)?.text = "“${quote.text}”"
                    findViewById<TextView>(R.id.tvQuoteAuthor)?.text = quote.author
                }
            }
        }
    }

    private fun bindTasks() {
        val search = findViewById<TextInputEditText>(R.id.etSearchTasks)
        val filter = findViewById<Spinner>(R.id.spFilter)
        val sort = findViewById<Spinner>(R.id.spSort)
        val container = findViewById<LinearLayout>(R.id.containerTasks)
        fun render() {
            container.removeAllViews()
            val query = search.text?.toString().orEmpty()
            val mode = filter.selectedItem?.toString() ?: "Все"
            val list = vm.tasks.value.filter { (it.title.contains(query, true) || it.description.contains(query, true)) &&
                (mode == "Все" || (mode == "Активные" && !it.isDone) || (mode == "Готово" && it.isDone)) }
            val sorted = if (sort.selectedItemPosition == 0) vm.sortedTasks(list) else list.sortedByDescending { it.createdAt }
            sorted.forEach { task -> container.addView(createTaskRow(task)) }
            if (sorted.isEmpty()) container.addView(emptyText("Задач пока нет"))
        }
        search.addTextChangedListener(SimpleTextWatcher { render() })
        filter.onItemSelectedListener = simpleSelection { render() }
        sort.onItemSelectedListener = simpleSelection { render() }
        findViewById<View>(R.id.btnAddTask).setOnClickListener { showTaskDialog() }
        render()
    }

    private fun createTaskRow(task: TaskEntity): View {
        val view = LayoutInflater.from(this).inflate(R.layout.item_task, null, false)
        val title = view.findViewById<TextView>(R.id.tvTaskTitle)
        title.text = task.title
        title.paintFlags = if (task.isDone) title.paintFlags or 16 else title.paintFlags and 16.inv()
        view.findViewById<TextView>(R.id.tvTaskMeta).text = listOf(task.category, task.priority, task.dueDate.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" • ")
        view.findViewById<CheckBox>(R.id.checkTaskDone).apply { isChecked = task.isDone; setOnCheckedChangeListener { _, _ -> vm.toggleTask(task) } }
        view.findViewById<View>(R.id.btnEditTask).setOnClickListener { showTaskDialog(task) }
        view.findViewById<View>(R.id.btnDeleteTask).setOnClickListener { vm.removeTask(task) }
        return view
    }

    private fun showTaskDialog(task: TaskEntity? = null) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        fun edit(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText = EditText(this).apply { this.hint = hint; setText(value); inputType = type }
        val title = edit("Название задачи *", task?.title.orEmpty())
        val desc = edit("Описание", task?.description.orEmpty())
        val due = edit("Срок (ГГГГ-ММ-ДД), необязательно", task?.dueDate.orEmpty())
        val category = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Учёба", "Работа", "Личное")); setSelection(listOf("Учёба", "Работа", "Личное").indexOf(task?.category).coerceAtLeast(0)) }
        val priority = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Низкий", "Средний", "Высокий")); setSelection(listOf("Низкий", "Средний", "Высокий").indexOf(task?.priority).coerceAtLeast(0)) }
        box.addView(title); box.addView(desc); box.addView(due); box.addView(TextView(this).apply { text = "Категория" }); box.addView(category); box.addView(TextView(this).apply { text = "Приоритет" }); box.addView(priority)
        AlertDialog.Builder(this).setTitle(if (task == null) "Новая задача" else "Редактировать задачу").setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                if (title.text.isNullOrBlank()) { toast("Введите название задачи"); return@setPositiveButton }
                val dueValue = due.text.toString().trim()
                if (dueValue.isNotBlank() && !dueValue.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    toast("Укажите срок в формате ГГГГ-ММ-ДД или оставьте поле пустым")
                    return@setPositiveButton
                }
                if (task == null) vm.addTask(title.text.toString().trim(), desc.text.toString(), category.selectedItem.toString(), priority.selectedItem.toString(), dueValue)
                else vm.updateTask(task.copy(title = title.text.toString().trim(), description = desc.text.toString(), category = category.selectedItem.toString(), priority = priority.selectedItem.toString(), dueDate = dueValue))
            }.setNegativeButton("Отмена", null).show()
    }

    private fun bindTimer() {
        val display = findViewById<TextView>(R.id.tvTimer)
        val duration = findViewById<Spinner>(R.id.spTimerDuration)
        duration.setSelection(listOf(15, 25, 45).indexOf(timerSelected).coerceAtLeast(0))
        duration.onItemSelectedListener = simpleSelection {
            if (!timerRunning) { timerSelected = listOf(15, 25, 45)[duration.selectedItemPosition]; timerSeconds = timerSelected * 60; updateTimerUi() }
        }
        findViewById<View>(R.id.btnTimerStart).setOnClickListener {
            timerRunning = !timerRunning
            findViewById<TextView>(R.id.tvTimerStatus).text = if (timerRunning) "ИДЁТ ФОКУС-СЕССИЯ" else "ПАУЗА"
            findViewById<TextView>(R.id.tvTimerFinished).visibility = View.GONE
            if (timerRunning) startTimer() else timerJob?.cancel()
            (it as MaterialButton).text = if (timerRunning) "Пауза" else "Продолжить"
        }
        findViewById<View>(R.id.btnTimerReset).setOnClickListener {
            timerRunning = false; timerJob?.cancel(); timerSeconds = timerSelected * 60
            findViewById<MaterialButton>(R.id.btnTimerStart).text = "Начать"; updateTimerUi()
        }
        updateTimerUi()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = lifecycleScope.launch {
            while (timerRunning && timerSeconds > 0) {
                delay(1000); timerSeconds--; updateTimerUi()
            }
            if (timerSeconds == 0) {
                timerRunning = false; vm.saveSession(timerSelected)
                findViewById<MaterialButton>(R.id.btnTimerStart)?.text = "Начать"
                findViewById<TextView>(R.id.tvTimerFinished)?.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvTimerStatus)?.text = "СЕССИЯ ЗАВЕРШЕНА"
            }
        }
    }
    private fun updateTimerUi() { findViewById<TextView>(R.id.tvTimer)?.text = "%02d:%02d".format(timerSeconds / 60, timerSeconds % 60) }

    private fun bindStats() {
        val minutes = vm.todayMinutes.value
        findViewById<TextView>(R.id.tvStatsMinutes).text = "$minutes минут"
        findViewById<TextView>(R.id.tvStatsSessions).text = "${vm.todaySessions.value} сессий"
        findViewById<TextView>(R.id.tvStatsTasks).text = "${vm.completedTasks.value} задач"
        findViewById<ProgressBar>(R.id.progressDaily).progress = minutes.coerceAtMost(120)
        findViewById<TextView>(R.id.tvProgressLabel).text = "${(minutes / 120f * 100).toInt().coerceAtMost(100)}% от дневной цели в 120 минут"
    }

    private fun bindGoals() {
        findViewById<View>(R.id.btnAddGoal).setOnClickListener {
            val title = findViewById<TextInputEditText>(R.id.etGoalTitle).text.toString()
            val target = findViewById<TextInputEditText>(R.id.etGoalTarget).text.toString().toIntOrNull() ?: 1
            if (title.isNotBlank()) { vm.addGoal(title, target); findViewById<TextInputEditText>(R.id.etGoalTitle).setText("") } else toast("Введите название цели")
        }
        val container = findViewById<LinearLayout>(R.id.containerGoals); container.removeAllViews()
        vm.goals.value.forEach { goal ->
            val card = LayoutInflater.from(this).inflate(R.layout.item_goal, container, false)
            card.findViewById<TextView>(R.id.tvGoalTitle).text = goal.title
            card.findViewById<ProgressBar>(R.id.progressGoal).apply { max = goal.target.coerceAtLeast(1); progress = goal.progress }
            card.findViewById<TextView>(R.id.tvGoalProgress).text = "${goal.progress} из ${goal.target} шагов"
            card.findViewById<View>(R.id.btnAdvanceGoal).setOnClickListener { vm.advanceGoal(goal) }
            card.findViewById<View>(R.id.btnDeleteGoal).setOnClickListener { vm.removeGoal(goal) }
            container.addView(card)
        }
    }

    private fun bindNotes() {
        findViewById<View>(R.id.btnAddNote).setOnClickListener {
            val title = findViewById<TextInputEditText>(R.id.etNoteTitle).text.toString()
            val body = findViewById<TextInputEditText>(R.id.etNoteBody).text.toString()
            if (title.isNotBlank() && body.isNotBlank()) { vm.addNote(title, body); findViewById<TextInputEditText>(R.id.etNoteTitle).setText(""); findViewById<TextInputEditText>(R.id.etNoteBody).setText("") }
            else toast("Заполни заголовок и текст заметки")
        }
        val container = findViewById<LinearLayout>(R.id.containerNotes); container.removeAllViews()
        vm.notes.value.forEach { note ->
            val card = LayoutInflater.from(this).inflate(R.layout.item_note, container, false)
            card.findViewById<TextView>(R.id.tvNoteTitle).text = note.title
            card.findViewById<TextView>(R.id.tvNoteBody).text = note.body
            card.findViewById<View>(R.id.btnDeleteNote).setOnClickListener { vm.removeNote(note) }
            container.addView(card)
        }
    }

    private fun bindSettings() {
        val darkSwitch = findViewById<com.google.android.material.switchmaterial.SwitchMaterial>(R.id.switchDarkMode)
        darkSwitch.isChecked = prefs.getBoolean("dark_mode", false)
        darkSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("dark_mode", checked).apply()
            AppCompatDelegate.setDefaultNightMode(if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
        findViewById<View>(R.id.btnOpenGoals).setOnClickListener { showScreen("goals") }
        findViewById<View>(R.id.btnOpenNotes).setOnClickListener { showScreen("notes") }
        findViewById<View>(R.id.btnOpenAbout).setOnClickListener { showScreen("about") }
        findViewById<View>(R.id.btnSignOut).setOnClickListener { auth.signOut(); showAuth() }
    }

    private fun emptyText(text: String) = TextView(this).apply { this.text = text; setPadding(16, 20, 16, 20); setTextColor(getColor(R.color.muted)) }
    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    private fun simpleSelection(action: () -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = action()
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }
    override fun onDestroy() { timerJob?.cancel(); super.onDestroy() }
}
