package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ErpRepository
import com.example.data.SessionManager
import com.example.data.Student
import com.example.data.TimetableEntry
import com.example.data.EventPoster
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AppScreen {
    object Splash : AppScreen()
    object Login : AppScreen()
    object Main : AppScreen()
}

enum class MainTab {
    Dashboard,
    Attendance,
    CieMarks,
    Timetable,
    SemesterResults,
    Profile,
    Search,
    Settings,
    Notifications
}

class ErpViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ErpRepository()
    private val sessionManager = SessionManager(application)

    private val _isDarkMode = MutableStateFlow(sessionManager.isDarkMode())
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        sessionManager.setDarkMode(next)
    }

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Splash)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _currentTab = MutableStateFlow<MainTab>(MainTab.Dashboard)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val students: StateFlow<List<Student>> = _students.asStateFlow()

    private val _timetable = MutableStateFlow<List<TimetableEntry>>(emptyList())
    val timetable: StateFlow<List<TimetableEntry>> = _timetable.asStateFlow()

    private val _eventPosters = MutableStateFlow<List<EventPoster>>(emptyList())
    val eventPosters: StateFlow<List<EventPoster>> = _eventPosters.asStateFlow()

    private val _currentUser = MutableStateFlow<Student?>(null)
    val currentUser: StateFlow<Student?> = _currentUser.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _syncFailed = MutableStateFlow(false)
    val syncFailed: StateFlow<Boolean> = _syncFailed.asStateFlow()

    init {
        initializeData()
    }

    private fun initializeData() {
        // Automatically logout on app start to require login every time the app is opened
        sessionManager.logout()

        viewModelScope.launch {
            _isLoading.value = true
            _syncFailed.value = false
            
            var studentLoaded = false
            var timetableLoaded = false
            var postersLoaded = false
            
            val jobStudents = launch { 
                val (loadedStudents, success) = repository.loadStudents(getApplication())
                _students.value = loadedStudents
                studentLoaded = success
                
                // If already logged in, restore user
                val savedUsn = sessionManager.getLoggedUserUsn()
                if (sessionManager.isLoggedIn() && savedUsn != null) {
                    val matched = loadedStudents.find { it.usn.equals(savedUsn, ignoreCase = true) }
                    if (matched != null) {
                        _currentUser.value = matched
                    }
                }
            }
            val jobTimetable = launch {
                jobStudents.join()
                val (loadedTimetable, success) = repository.loadTimetable(getApplication())
                _timetable.value = loadedTimetable
                timetableLoaded = success
            }
            val jobPosters = launch {
                val (loadedPosters, success) = repository.loadEventPosters(getApplication())
                _eventPosters.value = loadedPosters
                postersLoaded = success
            }
            
            // Wait for both to complete
            jobStudents.join()
            jobTimetable.join()
            jobPosters.join()
            
            _isOffline.value = !(studentLoaded && timetableLoaded)

            
            // If we have no student data (failed to load both network and cache)
            if (_students.value.isEmpty()) {
                _syncFailed.value = true
            }
            
            // Wait for Splash screen minimum of 2 seconds for smooth branding
            delay(2000)
            _isLoading.value = false
            
            // Check session to navigate
            if (sessionManager.isLoggedIn() && _currentUser.value != null) {
                _currentScreen.value = AppScreen.Main
            } else {
                _currentScreen.value = AppScreen.Login
            }
        }
    }

    private fun normalizeDate(dateStr: String): String {
        val cleaned = dateStr.trim().replace("-", "/").replace(".", "/")
        val parts = cleaned.split("/")
        if (parts.size == 3) {
            val p0 = parts[0]
            val p1 = parts[1]
            val p2 = parts[2]
            if (p0.length == 4) {
                val year = p0
                val month = p1.padStart(2, '0')
                val day = p2.padStart(2, '0')
                return "$year/$month/$day"
            } else if (p2.length == 4) {
                val year = p2
                val month = p1.padStart(2, '0')
                val day = p0.padStart(2, '0')
                return "$year/$month/$day"
            }
        }
        return cleaned
    }

    fun attemptLogin(usn: String, dob: String) {
        if (usn.isBlank() || dob.isBlank()) {
            _loginError.value = "Please fill in all fields."
            return
        }

        viewModelScope.launch {
            _isVerifying.value = true
            _loginError.value = null
            
            // Automatically sync/re-fetch latest students
            val (latestStudents, success) = repository.loadStudents(getApplication())
            _isOffline.value = !success
            if (latestStudents.isNotEmpty()) {
                _students.value = latestStudents
            }
            
            val matchedStudent = _students.value.find { 
                it.usn.equals(usn.trim(), ignoreCase = true) && 
                (it.dob.trim() == dob.trim() || normalizeDate(it.dob) == normalizeDate(dob))
            }

            if (matchedStudent != null) {
                sessionManager.login(matchedStudent.usn)
                _currentUser.value = matchedStudent
                _currentScreen.value = AppScreen.Main
                _currentTab.value = MainTab.Dashboard
            } else {
                _loginError.value = "Invalid USN or Date of Birth."
            }
            _isVerifying.value = false
        }
    }

    fun logout() {
        sessionManager.logout()
        _currentUser.value = null
        _currentScreen.value = AppScreen.Login
        _currentTab.value = MainTab.Dashboard
    }

    fun refreshData() {
        viewModelScope.launch {
            _isLoading.value = true
            _syncFailed.value = false
            
            val (loadedStudents, studentSuccess) = repository.loadStudents(getApplication())
            _students.value = loadedStudents
            
            val (loadedTimetable, timetableSuccess) = repository.loadTimetable(getApplication())
            _timetable.value = loadedTimetable

            val (loadedPosters, postersSuccess) = repository.loadEventPosters(getApplication())
            _eventPosters.value = loadedPosters

            _isOffline.value = !(studentSuccess && timetableSuccess)

            
            if (loadedStudents.isEmpty()) {
                _syncFailed.value = true
            }

            // Refresh current student's data too
            val currentUsn = _currentUser.value?.usn
            if (currentUsn != null) {
                val updated = loadedStudents.find { it.usn.equals(currentUsn, ignoreCase = true) }
                if (updated != null) {
                    _currentUser.value = updated
                }
            }
            _isLoading.value = false
        }
    }

    fun setTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    // Dynamic detailed academic records helper - exactly 6 subjects!
    fun getSubjectRecords(): List<SubjectRecord> {
        val student = _currentUser.value ?: return emptyList()
        return student.subjectMarks.map { m ->
            SubjectRecord(
                name = m.subjectName,
                code = m.subjectCode,
                attendance = m.attendance,
                ia1 = m.ia1,
                ia2 = m.ia2,
                ia3 = m.ia3,
                cta = m.cta,
                cieTotalFromSheet = m.cieTotal
            )
        }
    }
}

data class SubjectRecord(
    val name: String,
    val code: String,
    val attendance: Int,
    val ia1: Int, // -1 means Absent
    val ia2: Int, // -1 means Absent
    val ia3: Int, // -1 means Absent
    val cta: Int,
    val maxCie: Int = 50,
    val cieTotalFromSheet: Int? = null
) {
    val bestTwoIa: Int
        get() {
            val scores = listOf(ia1, ia2, ia3).map { if (it < 0) 0 else it }.sortedDescending()
            return scores.take(2).sum()
        }

    val cie: Int
        get() = cieTotalFromSheet ?: (bestTwoIa + cta)
}
