package com.example.pddapp.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class User(
    val email: String,
    val fullName: String,
    val password: String = ""
)

data class Subject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val progressPercentage: Int,
    val completed: Int,
    val remaining: Int,
    val goalHoursPerWeek: Int
)

data class DailyGoal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val duration: String,
    val isCompleted: Boolean,
    val isGreenTag: Boolean
)

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timestamp: String,
    val duration: String,
    val durationMinutes: Int,
    val status: String,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

data class UserSettings(
    val dailyGoalHours: Float = 5.0f,
    val alertsEnabled: Boolean = true,
    val reminderEnabled: Boolean = true,
    val theme: String = "Light"
)

data class DeepWorkSettings(
    val isEnabled: Boolean = false,
    val blockedApps: List<String> = listOf("Instagram", "YouTube", "Facebook", "WhatsApp")
)

data class AiPlannerData(
    val selectedSubject: String = "",
    val targetDate: String = "",
    val targetHours: String = "2",
    val recommendationText: String = "",
    val targets: List<Pair<String, String>> = emptyList()
)

class AppRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("pdd_app_prefs", Context.MODE_PRIVATE)

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // Current User
    private val _currentUser = MutableStateFlow<User?>(loadCurrentUser())
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Registered Users
    private val _registeredUsers = MutableStateFlow<List<User>>(loadRegisteredUsers())
    val registeredUsers: StateFlow<List<User>> = _registeredUsers.asStateFlow()

    // Subjects List
    private val _subjects = MutableStateFlow<List<Subject>>(loadSubjects())
    val subjects: StateFlow<List<Subject>> = _subjects.asStateFlow()

    // Daily Goals
    private val _dailyGoals = MutableStateFlow<List<DailyGoal>>(loadDailyGoals())
    val dailyGoals: StateFlow<List<DailyGoal>> = _dailyGoals.asStateFlow()

    // Study History
    private val _studyHistory = MutableStateFlow<List<HistoryEntry>>(loadStudyHistory())
    val studyHistory: StateFlow<List<HistoryEntry>> = _studyHistory.asStateFlow()

    // User Settings
    private val _userSettings = MutableStateFlow<UserSettings>(loadUserSettings())
    val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    // AI Planner Data
    private val _aiPlannerData = MutableStateFlow<AiPlannerData>(loadAiPlannerData())
    val aiPlannerData: StateFlow<AiPlannerData> = _aiPlannerData.asStateFlow()

    // Deep Work Settings
    private val _deepWorkSettings = MutableStateFlow<DeepWorkSettings>(loadDeepWorkSettings())
    val deepWorkSettings: StateFlow<DeepWorkSettings> = _deepWorkSettings.asStateFlow()

    init {
        auth.currentUser?.let { fbUser ->
            val email = fbUser.email.orEmpty()
            val name = fbUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
            if (email.isNotBlank()) {
                val user = User(email = email, fullName = name)
                _currentUser.value = user
                saveCurrentUser(user)
            }
            syncFromFirestore(fbUser.uid)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppRepository? = null

        fun getInstance(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppRepository(context).also { INSTANCE = it }
            }
        }
    }

    // --- AUTHENTICATION METHODS ---

    fun isFirebaseSignedIn(): Boolean = auth.currentUser != null

    fun currentFirebaseEmail(): String? = auth.currentUser?.email

    fun loginWithFirebase(
        email: String,
        password: String,
        onResult: (Result<User>) -> Unit
    ) {
        val cleanEmail = email.trim()
        auth.signInWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { result ->
                val fbUser = result.user
                val resolvedEmail = fbUser?.email ?: cleanEmail
                val resolvedName = fbUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: resolvedEmail.substringBefore("@")
                        .split(".", "_", "-")
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                        .ifBlank { "Student" }
                val user = User(email = resolvedEmail, fullName = resolvedName)
                _currentUser.value = user
                saveCurrentUser(user)
                fbUser?.uid?.let { syncFromFirestore(it) }
                onResult(Result.success(user))
            }
            .addOnFailureListener { e ->
                onResult(Result.failure(e))
            }
    }

    fun signupWithFirebase(
        fullName: String,
        email: String,
        password: String,
        onResult: (Result<User>) -> Unit
    ) {
        val cleanEmail = email.trim()
        val cleanName = fullName.trim()
        auth.createUserWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { result ->
                val fbUser = result.user
                if (fbUser != null) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    fbUser.updateProfile(profileUpdates)
                }
                val newUser = User(email = cleanEmail, fullName = cleanName)
                _currentUser.value = newUser
                saveCurrentUser(newUser)
                fbUser?.uid?.let { seedUserToFirestore(it, newUser) }
                onResult(Result.success(newUser))
            }
            .addOnFailureListener { e ->
                onResult(Result.failure(e))
            }
    }

    fun sendPasswordReset(
        email: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    fun login(email: String, password: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val found = _registeredUsers.value.find { it.email.lowercase() == cleanEmail && (it.password.isEmpty() || it.password == password) }
        val userToLogin = found ?: User(email = email.trim(), fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() })
        _currentUser.value = userToLogin
        saveCurrentUser(userToLogin)
        return true
    }

    fun signup(fullName: String, email: String, password: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val exists = _registeredUsers.value.any { it.email.lowercase() == cleanEmail }
        if (exists) return false

        val newUser = User(email = email.trim(), fullName = fullName.trim(), password = password)
        val updated = _registeredUsers.value + newUser
        _registeredUsers.value = updated
        saveRegisteredUsers(updated)

        _currentUser.value = newUser
        saveCurrentUser(newUser)
        return true
    }

    fun logout() {
        auth.signOut()
        _currentUser.value = null
        _subjects.value = emptyList()
        _dailyGoals.value = emptyList()
        _studyHistory.value = emptyList()
        _userSettings.value = UserSettings()
        _aiPlannerData.value = AiPlannerData()
        _deepWorkSettings.value = DeepWorkSettings()
        prefs.edit()
            .remove("current_user")
            .remove("subjects_list")
            .remove("daily_goals")
            .remove("study_history")
            .remove("user_settings")
            .remove("ai_planner_data")
            .remove("deep_work_settings")
            .apply()
    }

    // --- SUBJECT METHODS ---

    fun addSubject(title: String, goalHoursPerWeek: Int) {
        val newSub = Subject(
            title = title,
            progressPercentage = 0,
            completed = 0,
            remaining = 5,
            goalHoursPerWeek = goalHoursPerWeek
        )
        val updated = _subjects.value + newSub
        _subjects.value = updated
        saveSubjects(updated)
        saveSubjectToFirestore(newSub)
    }

    // --- DAILY GOAL METHODS ---

    fun addDailyGoal(title: String, durationMinutes: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val newGoal = DailyGoal(
            title = cleanTitle,
            duration = "${durationMinutes}m",
            isCompleted = false,
            isGreenTag = false
        )
        val updated = _dailyGoals.value + newGoal
        _dailyGoals.value = updated
        saveDailyGoals(updated)
        saveDailyGoalToFirestore(newGoal)
    }

    fun deleteDailyGoal(goalId: String) {
        val updated = _dailyGoals.value.filterNot { it.id == goalId }
        _dailyGoals.value = updated
        saveDailyGoals(updated)
        auth.currentUser?.uid?.let { uid ->
            userDocRef(uid).collection("dailyGoals").document(goalId).delete()
        }
    }

    fun toggleGoalCompletion(goalId: String) {
        var toggledGoal: DailyGoal? = null
        val updated = _dailyGoals.value.map { goal ->
            if (goal.id == goalId) {
                goal.copy(isCompleted = !goal.isCompleted).also { toggledGoal = it }
            } else {
                goal
            }
        }
        _dailyGoals.value = updated
        saveDailyGoals(updated)
        toggledGoal?.let { saveDailyGoalToFirestore(it) }
    }

    // --- FOCUS SESSION / STUDY HISTORY METHODS ---

    fun recordFocusSession(subjectTitle: String, durationMinutes: Int, isCompleted: Boolean) {
        val sdf = SimpleDateFormat("a hh:mm", Locale.US)
        val timeStr = if (isToday(Date())) "Today, ${sdf.format(Date())}" else SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date())
        val statusStr = if (isCompleted) "Completed" else "Interrupted"
        val durationStr = "${durationMinutes}m"

        val newEntry = HistoryEntry(
            title = subjectTitle,
            timestamp = timeStr,
            duration = durationStr,
            durationMinutes = durationMinutes,
            status = statusStr
        )

        val updatedHistory = listOf(newEntry) + _studyHistory.value
        _studyHistory.value = updatedHistory
        saveStudyHistory(updatedHistory)
        saveHistoryEntryToFirestore(newEntry)

        // Update progress for subject
        val updatedSubjects = _subjects.value.map { sub ->
            if (sub.title.equals(subjectTitle, ignoreCase = true)) {
                val newCompleted = if (isCompleted) sub.completed + 1 else sub.completed
                val newRemaining = (sub.remaining - 1).coerceAtLeast(0)
                val totalTasks = newCompleted + newRemaining
                val newPercent = if (totalTasks > 0) ((newCompleted.toFloat() / totalTasks.toFloat()) * 100).toInt() else 0
                sub.copy(completed = newCompleted, remaining = newRemaining, progressPercentage = newPercent).also {
                    saveSubjectToFirestore(it)
                }
            } else {
                sub
            }
        }
        _subjects.value = updatedSubjects
        saveSubjects(updatedSubjects)
    }

    private fun isToday(date: Date): Boolean {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return sdf.format(date) == sdf.format(Date())
    }

    // --- USER SETTINGS METHODS ---

    fun updateDailyGoalHours(hours: Float) {
        val updated = _userSettings.value.copy(dailyGoalHours = hours)
        _userSettings.value = updated
        saveUserSettings(updated)
        saveSettingsToFirestore(updated)
    }

    fun toggleAlerts(enabled: Boolean) {
        val updated = _userSettings.value.copy(alertsEnabled = enabled)
        _userSettings.value = updated
        saveUserSettings(updated)
        saveSettingsToFirestore(updated)
    }

    fun toggleReminder(enabled: Boolean) {
        val updated = _userSettings.value.copy(reminderEnabled = enabled)
        _userSettings.value = updated
        saveUserSettings(updated)
        saveSettingsToFirestore(updated)
    }

    // --- AI PLANNER METHODS ---

    fun updateAiPlan(subject: String, date: String, hours: String) {
        val dailyHours = hours.toFloatOrNull()?.coerceIn(0.5f, 16f) ?: 2f
        val totalMinutes = (dailyHours * 60).toInt()
        val coreMinutes = (totalMinutes * 0.6f).toInt().coerceAtLeast(25)
        val practiceMinutes = (totalMinutes - coreMinutes).coerceAtLeast(15)
        val recText = "Allocate ${coreMinutes}m/day to core concepts in $subject and ${practiceMinutes}m/day to active practice until $date."
        val newTargets = listOf(
            "$subject: Core Concept Study" to "${coreMinutes}m",
            "$subject: Practice & Review" to "${practiceMinutes}m"
        )
        val newData = AiPlannerData(
            selectedSubject = subject,
            targetDate = date,
            targetHours = hours,
            recommendationText = recText,
            targets = newTargets
        )
        _aiPlannerData.value = newData
        saveAiPlannerData(newData)
        saveAiPlannerToFirestore(newData)
    }

    // --- DEEP WORK METHODS ---

    fun updateDeepWork(isEnabled: Boolean, blockedApps: List<String>) {
        val updated = DeepWorkSettings(isEnabled = isEnabled, blockedApps = blockedApps)
        _deepWorkSettings.value = updated
        saveDeepWorkSettings(updated)
        saveDeepWorkToFirestore(updated)
    }

    // --- COMPUTED STATS HELPERS ---

    fun computeTodayMinutes(): Int {
        val todayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return _studyHistory.value
            .filter { entry ->
                sdf.format(Date(entry.recordedAtMillis)) == todayKey || entry.timestamp.startsWith("Today")
            }
            .sumOf { it.durationMinutes }
    }

    fun computeStreakDays(): Int {
        val history = _studyHistory.value
        if (history.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val activeDays = history.map { sdf.format(Date(it.recordedAtMillis)) }.toSet()
        val cal = java.util.Calendar.getInstance()
        var streak = 0
        if (!activeDays.contains(sdf.format(cal.time))) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        while (activeDays.contains(sdf.format(cal.time))) {
            streak++
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun computeDisciplinePercent(): Int {
        val history = _studyHistory.value
        val goals = _dailyGoals.value
        if (history.isEmpty() && goals.isEmpty()) return 0
        val completedSessions = history.count { it.status == "Completed" }
        val completedGoals = goals.count { it.isCompleted }
        val total = history.size + goals.size
        return if (total > 0) (((completedSessions + completedGoals).toFloat() / total.toFloat()) * 100).toInt().coerceIn(0, 100) else 0
    }

    // --- PREFERENCE PERSISTENCE HELPERS ---

    private fun loadCurrentUser(): User? {
        val str = prefs.getString("current_user", null) ?: return null
        return try {
            val json = JSONObject(str)
            User(email = json.getString("email"), fullName = json.getString("fullName"))
        } catch (e: Exception) {
            null
        }
    }

    private fun saveCurrentUser(user: User) {
        val json = JSONObject().apply {
            put("email", user.email)
            put("fullName", user.fullName)
        }
        prefs.edit().putString("current_user", json.toString()).apply()
    }

    private fun loadRegisteredUsers(): List<User> {
        val str = prefs.getString("registered_users", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<User>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(User(obj.getString("email"), obj.getString("fullName"), obj.optString("password", "")))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveRegisteredUsers(users: List<User>) {
        val arr = JSONArray()
        users.forEach { user ->
            val obj = JSONObject().apply {
                put("email", user.email)
                put("fullName", user.fullName)
                put("password", user.password)
            }
            arr.put(obj)
        }
        prefs.edit().putString("registered_users", arr.toString()).apply()
    }

    private fun loadSubjects(): List<Subject> {
        val str = prefs.getString("subjects_list", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<Subject>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    Subject(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.getString("title"),
                        progressPercentage = obj.getInt("progressPercentage"),
                        completed = obj.getInt("completed"),
                        remaining = obj.getInt("remaining"),
                        goalHoursPerWeek = obj.getInt("goalHoursPerWeek")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveSubjects(subjects: List<Subject>) {
        val arr = JSONArray()
        subjects.forEach { sub ->
            val obj = JSONObject().apply {
                put("id", sub.id)
                put("title", sub.title)
                put("progressPercentage", sub.progressPercentage)
                put("completed", sub.completed)
                put("remaining", sub.remaining)
                put("goalHoursPerWeek", sub.goalHoursPerWeek)
            }
            arr.put(obj)
        }
        prefs.edit().putString("subjects_list", arr.toString()).apply()
    }

    private fun loadDailyGoals(): List<DailyGoal> {
        val str = prefs.getString("daily_goals", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<DailyGoal>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    DailyGoal(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.getString("title"),
                        duration = obj.getString("duration"),
                        isCompleted = obj.getBoolean("isCompleted"),
                        isGreenTag = obj.getBoolean("isGreenTag")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveDailyGoals(goals: List<DailyGoal>) {
        val arr = JSONArray()
        goals.forEach { goal ->
            val obj = JSONObject().apply {
                put("id", goal.id)
                put("title", goal.title)
                put("duration", goal.duration)
                put("isCompleted", goal.isCompleted)
                put("isGreenTag", goal.isGreenTag)
            }
            arr.put(obj)
        }
        prefs.edit().putString("daily_goals", arr.toString()).apply()
    }

    private fun loadStudyHistory(): List<HistoryEntry> {
        val str = prefs.getString("study_history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<HistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    HistoryEntry(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.getString("title"),
                        timestamp = obj.getString("timestamp"),
                        duration = obj.getString("duration"),
                        durationMinutes = obj.optInt("durationMinutes", 30),
                        status = obj.getString("status"),
                        recordedAtMillis = obj.optLong("recordedAtMillis", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveStudyHistory(history: List<HistoryEntry>) {
        val arr = JSONArray()
        history.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("timestamp", item.timestamp)
                put("duration", item.duration)
                put("durationMinutes", item.durationMinutes)
                put("status", item.status)
                put("recordedAtMillis", item.recordedAtMillis)
            }
            arr.put(obj)
        }
        prefs.edit().putString("study_history", arr.toString()).apply()
    }

    private fun loadUserSettings(): UserSettings {
        val str = prefs.getString("user_settings", null) ?: return UserSettings()
        return try {
            val json = JSONObject(str)
            UserSettings(
                dailyGoalHours = json.optDouble("dailyGoalHours", 5.0).toFloat(),
                alertsEnabled = json.optBoolean("alertsEnabled", true),
                reminderEnabled = json.optBoolean("reminderEnabled", true),
                theme = json.optString("theme", "Light")
            )
        } catch (e: Exception) {
            UserSettings()
        }
    }

    private fun saveUserSettings(settings: UserSettings) {
        val json = JSONObject().apply {
            put("dailyGoalHours", settings.dailyGoalHours)
            put("alertsEnabled", settings.alertsEnabled)
            put("reminderEnabled", settings.reminderEnabled)
            put("theme", settings.theme)
        }
        prefs.edit().putString("user_settings", json.toString()).apply()
    }

    private fun loadAiPlannerData(): AiPlannerData {
        val str = prefs.getString("ai_planner_data", null) ?: return AiPlannerData()
        return try {
            val json = JSONObject(str)
            val arr = json.getJSONArray("targets")
            val targetsList = mutableListOf<Pair<String, String>>()
            for (i in 0 until arr.length()) {
                val tObj = arr.getJSONObject(i)
                targetsList.add(tObj.getString("title") to tObj.getString("duration"))
            }
            AiPlannerData(
                selectedSubject = json.getString("selectedSubject"),
                targetDate = json.getString("targetDate"),
                targetHours = json.getString("targetHours"),
                recommendationText = json.getString("recommendationText"),
                targets = targetsList
            )
        } catch (e: Exception) {
            AiPlannerData()
        }
    }

    private fun loadDeepWorkSettings(): DeepWorkSettings {
        val str = prefs.getString("deep_work_settings", null) ?: return DeepWorkSettings()
        return try {
            val json = JSONObject(str)
            val arr = json.optJSONArray("blockedApps")
            val apps = mutableListOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    apps.add(arr.getString(i))
                }
            } else {
                apps.addAll(DeepWorkSettings().blockedApps)
            }
            DeepWorkSettings(
                isEnabled = json.optBoolean("isEnabled", false),
                blockedApps = apps
            )
        } catch (e: Exception) {
            DeepWorkSettings()
        }
    }

    private fun saveDeepWorkSettings(settings: DeepWorkSettings) {
        val arr = JSONArray()
        settings.blockedApps.forEach { arr.put(it) }
        val json = JSONObject().apply {
            put("isEnabled", settings.isEnabled)
            put("blockedApps", arr)
        }
        prefs.edit().putString("deep_work_settings", json.toString()).apply()
    }

    private fun saveAiPlannerData(data: AiPlannerData) {
        val json = JSONObject().apply {
            put("selectedSubject", data.selectedSubject)
            put("targetDate", data.targetDate)
            put("targetHours", data.targetHours)
            put("recommendationText", data.recommendationText)
            val arr = JSONArray()
            data.targets.forEach { (t, d) ->
                arr.put(JSONObject().apply {
                    put("title", t)
                    put("duration", d)
                })
            }
            put("targets", arr)
        }
        prefs.edit().putString("ai_planner_data", json.toString()).apply()
    }

    // --- CLOUD FIRESTORE SYNC HELPERS ---

    private fun userDocRef(uid: String) = firestore.collection("users").document(uid)

    private fun seedUserToFirestore(uid: String, user: User) {
        val docRef = userDocRef(uid)
        val profileData = mapOf(
            "email" to user.email,
            "fullName" to user.fullName,
            "settings" to mapOf(
                "dailyGoalHours" to _userSettings.value.dailyGoalHours.toDouble(),
                "alertsEnabled" to _userSettings.value.alertsEnabled,
                "reminderEnabled" to _userSettings.value.reminderEnabled,
                "theme" to _userSettings.value.theme
            ),
            "aiPlanner" to mapOf(
                "selectedSubject" to _aiPlannerData.value.selectedSubject,
                "targetDate" to _aiPlannerData.value.targetDate,
                "targetHours" to _aiPlannerData.value.targetHours,
                "recommendationText" to _aiPlannerData.value.recommendationText,
                "targets" to _aiPlannerData.value.targets.map { mapOf("title" to it.first, "duration" to it.second) }
            )
        )
        docRef.set(profileData, SetOptions.merge())
            .addOnFailureListener { e -> Log.w("AppRepository", "Failed to seed user doc", e) }

        _subjects.value.forEach { saveSubjectToFirestore(it, uid) }
        _dailyGoals.value.forEach { saveDailyGoalToFirestore(it, uid) }
        _studyHistory.value.forEach { saveHistoryEntryToFirestore(it, uid) }
    }

    private fun syncFromFirestore(uid: String) {
        val docRef = userDocRef(uid)
        docRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                val user = _currentUser.value ?: return@addOnSuccessListener
                seedUserToFirestore(uid, user)
                return@addOnSuccessListener
            }

            val email = snapshot.getString("email")
            val fullName = snapshot.getString("fullName")
            if (!email.isNullOrBlank() && !fullName.isNullOrBlank()) {
                val syncedUser = User(email = email, fullName = fullName)
                _currentUser.value = syncedUser
                saveCurrentUser(syncedUser)
            }

            @Suppress("UNCHECKED_CAST")
            val settingsMap = snapshot.get("settings") as? Map<String, Any?>
            if (settingsMap != null) {
                val syncedSettings = UserSettings(
                    dailyGoalHours = (settingsMap["dailyGoalHours"] as? Number)?.toFloat() ?: 5.0f,
                    alertsEnabled = settingsMap["alertsEnabled"] as? Boolean ?: true,
                    reminderEnabled = settingsMap["reminderEnabled"] as? Boolean ?: true,
                    theme = settingsMap["theme"] as? String ?: "Light"
                )
                _userSettings.value = syncedSettings
                saveUserSettings(syncedSettings)
            }

            @Suppress("UNCHECKED_CAST")
            val plannerMap = snapshot.get("aiPlanner") as? Map<String, Any?>
            if (plannerMap != null) {
                val targetsRaw = plannerMap["targets"] as? List<Map<String, Any?>>
                val targetsList = targetsRaw?.mapNotNull { t ->
                    val title = t["title"] as? String
                    val duration = t["duration"] as? String
                    if (title != null && duration != null) title to duration else null
                } ?: _aiPlannerData.value.targets
                val syncedPlanner = AiPlannerData(
                    selectedSubject = plannerMap["selectedSubject"] as? String ?: _aiPlannerData.value.selectedSubject,
                    targetDate = plannerMap["targetDate"] as? String ?: _aiPlannerData.value.targetDate,
                    targetHours = plannerMap["targetHours"] as? String ?: _aiPlannerData.value.targetHours,
                    recommendationText = plannerMap["recommendationText"] as? String ?: _aiPlannerData.value.recommendationText,
                    targets = targetsList
                )
                _aiPlannerData.value = syncedPlanner
                saveAiPlannerData(syncedPlanner)
            }
        }.addOnFailureListener { e -> Log.w("AppRepository", "Failed to sync user doc", e) }

        docRef.collection("subjects").get().addOnSuccessListener { qs ->
            if (!qs.isEmpty) {
                val list = qs.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    Subject(
                        id = doc.getString("id") ?: doc.id,
                        title = title,
                        progressPercentage = (doc.getLong("progressPercentage") ?: 0L).toInt(),
                        completed = (doc.getLong("completed") ?: 0L).toInt(),
                        remaining = (doc.getLong("remaining") ?: 0L).toInt(),
                        goalHoursPerWeek = (doc.getLong("goalHoursPerWeek") ?: 0L).toInt()
                    )
                }
                if (list.isNotEmpty()) {
                    _subjects.value = list
                    saveSubjects(list)
                }
            }
        }.addOnFailureListener { e -> Log.w("AppRepository", "Failed to sync subjects", e) }

        docRef.collection("dailyGoals").get().addOnSuccessListener { qs ->
            if (!qs.isEmpty) {
                val list = qs.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    DailyGoal(
                        id = doc.getString("id") ?: doc.id,
                        title = title,
                        duration = doc.getString("duration") ?: "25m",
                        isCompleted = doc.getBoolean("isCompleted") ?: false,
                        isGreenTag = doc.getBoolean("isGreenTag") ?: false
                    )
                }
                if (list.isNotEmpty()) {
                    _dailyGoals.value = list
                    saveDailyGoals(list)
                }
            }
        }.addOnFailureListener { e -> Log.w("AppRepository", "Failed to sync dailyGoals", e) }

        docRef.collection("studyHistory").get().addOnSuccessListener { qs ->
            if (!qs.isEmpty) {
                val list = qs.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    HistoryEntry(
                        id = doc.getString("id") ?: doc.id,
                        title = title,
                        timestamp = doc.getString("timestamp") ?: "",
                        duration = doc.getString("duration") ?: "25m",
                        durationMinutes = (doc.getLong("durationMinutes") ?: 25L).toInt(),
                        status = doc.getString("status") ?: "Completed",
                        recordedAtMillis = doc.getLong("recordedAtMillis") ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    _studyHistory.value = list.sortedByDescending { it.recordedAtMillis }
                    saveStudyHistory(_studyHistory.value)
                }
            }
        }.addOnFailureListener { e -> Log.w("AppRepository", "Failed to sync studyHistory", e) }
    }

    private fun saveSubjectToFirestore(subject: Subject, uidOverride: String? = auth.currentUser?.uid) {
        val uid = uidOverride ?: return
        val data = mapOf(
            "id" to subject.id,
            "title" to subject.title,
            "progressPercentage" to subject.progressPercentage,
            "completed" to subject.completed,
            "remaining" to subject.remaining,
            "goalHoursPerWeek" to subject.goalHoursPerWeek
        )
        userDocRef(uid).collection("subjects").document(subject.id).set(data, SetOptions.merge())
    }

    private fun saveDailyGoalToFirestore(goal: DailyGoal, uidOverride: String? = auth.currentUser?.uid) {
        val uid = uidOverride ?: return
        val data = mapOf(
            "id" to goal.id,
            "title" to goal.title,
            "duration" to goal.duration,
            "isCompleted" to goal.isCompleted,
            "isGreenTag" to goal.isGreenTag
        )
        userDocRef(uid).collection("dailyGoals").document(goal.id).set(data, SetOptions.merge())
    }

    private fun saveHistoryEntryToFirestore(entry: HistoryEntry, uidOverride: String? = auth.currentUser?.uid) {
        val uid = uidOverride ?: return
        val data = mapOf(
            "id" to entry.id,
            "title" to entry.title,
            "timestamp" to entry.timestamp,
            "duration" to entry.duration,
            "durationMinutes" to entry.durationMinutes,
            "status" to entry.status,
            "recordedAtMillis" to entry.recordedAtMillis
        )
        userDocRef(uid).collection("studyHistory").document(entry.id).set(data, SetOptions.merge())
    }

    private fun saveDeepWorkToFirestore(settings: DeepWorkSettings) {
        val uid = auth.currentUser?.uid ?: return
        val data = mapOf(
            "deepWork" to mapOf(
                "isEnabled" to settings.isEnabled,
                "blockedApps" to settings.blockedApps
            )
        )
        userDocRef(uid).set(data, SetOptions.merge())
    }

    private fun saveSettingsToFirestore(settings: UserSettings) {
        val uid = auth.currentUser?.uid ?: return
        val data = mapOf(
            "settings" to mapOf(
                "dailyGoalHours" to settings.dailyGoalHours.toDouble(),
                "alertsEnabled" to settings.alertsEnabled,
                "reminderEnabled" to settings.reminderEnabled,
                "theme" to settings.theme
            )
        )
        userDocRef(uid).set(data, SetOptions.merge())
    }

    private fun saveAiPlannerToFirestore(planner: AiPlannerData) {
        val uid = auth.currentUser?.uid ?: return
        val data = mapOf(
            "aiPlanner" to mapOf(
                "selectedSubject" to planner.selectedSubject,
                "targetDate" to planner.targetDate,
                "targetHours" to planner.targetHours,
                "recommendationText" to planner.recommendationText,
                "targets" to planner.targets.map { mapOf("title" to it.first, "duration" to it.second) }
            )
        )
        userDocRef(uid).set(data, SetOptions.merge())
    }
}
