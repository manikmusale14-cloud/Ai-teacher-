package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookStorageHelper
import com.example.data.ChatBubble
import com.example.data.DailyLessonEntity
import com.example.data.DailyTestAnswerRecord
import com.example.data.DeepTeachingFallback
import com.example.data.GauriDailyPlan
import com.example.data.GuruTaiAiService
import com.example.data.GuruTaiDatabase
import com.example.data.GuruTaiRepository
import com.example.data.LocalMarathiTeacher
import com.example.data.NetworkHelper
import com.example.data.NotebookCheckResult
import com.example.data.QuizQuestion
import com.example.data.SmartTvMedia
import com.example.data.SmartTvVisualType
import com.example.data.SpeakLanguage
import com.example.data.StructuredLessonPlan
import com.example.data.StudiedPointEntity
import com.example.data.StudentMemoryEntity
import com.example.data.StudentProfile
import com.example.data.SubjectTextbookEntity
import com.example.data.TeacherGesture
import com.example.data.TestAttemptEntity
import com.example.data.TimetableEntity
import com.example.data.TopicBackgroundTheme
import com.example.data.UploadedBookEntity
import com.example.data.WeeklyTestEntity
import com.example.data.toDomain
import com.example.voice.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

private const val TAG = "MyAiTeacherVM"
private const val PREFS_NAME = "my_ai_teacher_settings"
private const val LEGACY_PREFS_NAME = "gurutai_settings"
private const val KEY_PARENT_PIN = "parent_pin"
private const val KEY_SELECTED_PROFILE = "selected_profile"

@OptIn(ExperimentalCoroutinesApi::class)
class GuruTaiViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GuruTaiDatabase.getDatabase(application)
    private val repository = GuruTaiRepository(database.guruTaiDao())
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val aiService = GuruTaiAiService()
    val voiceController = VoiceController(application)

    private val _aiConnectionStatusLabel = MutableStateFlow(
        "Firebase AI Logic चालू — कोणतीही API Key नको ✅"
    )
    val aiConnectionStatusLabel: StateFlow<String> = _aiConnectionStatusLabel.asStateFlow()

    private val _aiTestMessage = MutableStateFlow<String?>(null)
    val aiTestMessage: StateFlow<String?> = _aiTestMessage.asStateFlow()

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    init {
        migrateLegacyPrefsIfNeeded(application)
    }

    val studentProfiles: StateFlow<List<StudentProfile>> = repository.profiles
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedProfile = MutableStateFlow(StudentProfile.EMPTY)
    val selectedProfile: StateFlow<StudentProfile> = _selectedProfile.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(SpeakLanguage.MARATHI)
    val selectedLanguage: StateFlow<SpeakLanguage> = _selectedLanguage.asStateFlow()

    private val _teacherGesture = MutableStateFlow(TeacherGesture.SPEAKING)
    val teacherGesture: StateFlow<TeacherGesture> = _teacherGesture.asStateFlow()

    // Per-profile isolated classroom state maps
    private val _tvMediaMap = MutableStateFlow<Map<String, SmartTvMedia>>(emptyMap())
    val tvMedia: StateFlow<SmartTvMedia> = combine(_selectedProfile, _tvMediaMap) { profile, map ->
        map[profile.id] ?: welcomeMediaFor(profile)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, welcomeMediaFor(StudentProfile.EMPTY))

    private val _subtitleMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val teacherSubtitle: StateFlow<String> = combine(_selectedProfile, _subtitleMap) { profile, map ->
        map[profile.id] ?: defaultGreetingFor(profile)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, defaultGreetingFor(StudentProfile.EMPTY))

    private val _followUpMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val followUpQuestion: StateFlow<String> = combine(_selectedProfile, _followUpMap) { profile, map ->
        map[profile.id] ?: defaultFollowUpFor(profile)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, defaultFollowUpFor(StudentProfile.EMPTY))

    private val _chatHistoryMap = MutableStateFlow<Map<String, List<ChatBubble>>>(emptyMap())
    val chatHistory: StateFlow<List<ChatBubble>> = combine(_selectedProfile, _chatHistoryMap) { profile, map ->
        map[profile.id].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _lastSourcesMap = MutableStateFlow<Map<String, List<com.example.data.GroundingSource>>>(emptyMap())
    val currentSources: StateFlow<List<com.example.data.GroundingSource>> = combine(_selectedProfile, _lastSourcesMap) { profile, map ->
        map[profile.id].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _lastDeepReasonedMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val isCurrentDeepReasoned: StateFlow<Boolean> = combine(_selectedProfile, _lastDeepReasonedMap) { profile, map ->
        map[profile.id] ?: false
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _isLoadingAi = MutableStateFlow(false)
    val isLoadingAi: StateFlow<Boolean> = _isLoadingAi.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Gauri Daily Auto-Engine & 5-minute Yesterday's Revision
    private val _gauriDailyPlan = MutableStateFlow<GauriDailyPlan?>(null)
    val gauriDailyPlan: StateFlow<GauriDailyPlan?> = _gauriDailyPlan.asStateFlow()

    private val _isGeneratingGauriPlan = MutableStateFlow(false)
    val isGeneratingGauriPlan: StateFlow<Boolean> = _isGeneratingGauriPlan.asStateFlow()

    private val _gauriRevisionDoneIds = MutableStateFlow<Set<String>>(emptySet())
    val gauriRevisionPending: StateFlow<Boolean> = combine(_selectedProfile, _gauriRevisionDoneIds) { profile, doneIds ->
        !profile.isPlaceholder && profile.isYoungKidMode && profile.id !in doneIds
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Per-profile isolated Notebook Vision Checker state
    private val _notebookBitmapMap = MutableStateFlow<Map<String, Bitmap?>>(emptyMap())
    val notebookBitmap: StateFlow<Bitmap?> = combine(_selectedProfile, _notebookBitmapMap) { profile, map ->
        map[profile.id]
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _notebookResultMap = MutableStateFlow<Map<String, NotebookCheckResult?>>(emptyMap())
    val notebookResult: StateFlow<NotebookCheckResult?> = combine(_selectedProfile, _notebookResultMap) { profile, map ->
        map[profile.id]
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isCheckingNotebook = MutableStateFlow(false)
    val isCheckingNotebook: StateFlow<Boolean> = _isCheckingNotebook.asStateFlow()

    // Unlimited Uploaded Books & Page Viewer state
    private val _isUploadingBook = MutableStateFlow(false)
    val isUploadingBook: StateFlow<Boolean> = _isUploadingBook.asStateFlow()

    private val _parsingBookId = MutableStateFlow<Long?>(null)
    val parsingBookId: StateFlow<Long?> = _parsingBookId.asStateFlow()

    private val _activeBookForViewer = MutableStateFlow<UploadedBookEntity?>(null)
    val activeBookForViewer: StateFlow<UploadedBookEntity?> = _activeBookForViewer.asStateFlow()

    private val _viewerPageIndex = MutableStateFlow(0)
    val viewerPageIndex: StateFlow<Int> = _viewerPageIndex.asStateFlow()

    private val _viewerPageBitmap = MutableStateFlow<Bitmap?>(null)
    val viewerPageBitmap: StateFlow<Bitmap?> = _viewerPageBitmap.asStateFlow()

    private val _isLoadingViewerPage = MutableStateFlow(false)
    val isLoadingViewerPage: StateFlow<Boolean> = _isLoadingViewerPage.asStateFlow()

    // Legacy 7-subject chapter parsing state
    private val _parsingSubjectId = MutableStateFlow<String?>(null)
    val parsingSubjectId: StateFlow<String?> = _parsingSubjectId.asStateFlow()

    // Per-profile isolated Weekly Quiz
    private val _quizQuestionsMap = MutableStateFlow<Map<String, List<QuizQuestion>>>(emptyMap())
    val quizQuestions: StateFlow<List<QuizQuestion>> = combine(_selectedProfile, _quizQuestionsMap) { profile, map ->
        map[profile.id].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isLoadingQuiz = MutableStateFlow(false)
    val isLoadingQuiz: StateFlow<Boolean> = _isLoadingQuiz.asStateFlow()

    // Per-profile Eye-Care Timer (seconds elapsed today)
    private val _sessionSecondsMap = MutableStateFlow<Map<String, Int>>(emptyMap())
    val sessionSeconds: StateFlow<Int> = combine(_selectedProfile, _sessionSecondsMap) { profile, map ->
        map[profile.id] ?: 0
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _showBreakDialog = MutableStateFlow(false)
    val showBreakDialog: StateFlow<Boolean> = _showBreakDialog.asStateFlow()

    private val _showDailyLimitDialog = MutableStateFlow(false)
    val showDailyLimitDialog: StateFlow<Boolean> = _showDailyLimitDialog.asStateFlow()

    // Room Flows
    val uploadedBooks: StateFlow<List<UploadedBookEntity>> = repository.uploadedBooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val textbooks: StateFlow<List<SubjectTextbookEntity>> = repository.textbooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMemories: StateFlow<List<StudentMemoryEntity>> = repository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentMemory: StateFlow<StudentMemoryEntity?> = _selectedProfile
        .flatMapLatest { repository.observeMemory(it.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentLessons: StateFlow<List<DailyLessonEntity>> = _selectedProfile
        .flatMapLatest { repository.observeLessons(it.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentTimetable: StateFlow<List<TimetableEntity>> = _selectedProfile
        .flatMapLatest { repository.observeTimetable(it.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTimetable: StateFlow<TimetableEntity?> = currentTimetable
        .map { entries ->
            val today = todayDayOfWeekMon1ToSun7()
            entries.firstOrNull { it.dayOfWeek == today } ?: entries.firstOrNull()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allLessons: StateFlow<List<DailyLessonEntity>> = repository.allLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWeeklyTests: StateFlow<List<WeeklyTestEntity>> = repository.allWeeklyTests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTestAttempts: StateFlow<List<TestAttemptEntity>> = repository.allTestAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudiedPoints: StateFlow<List<StudiedPointEntity>> = repository.allStudiedPoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Smart Ask-a-Question (Step-by-Step Deep Teaching Engine) ---
    private val _askLanguage = MutableStateFlow(SpeakLanguage.MARATHI)
    val askLanguage: StateFlow<SpeakLanguage> = _askLanguage.asStateFlow()

    private val _activeLessonPlan = MutableStateFlow<StructuredLessonPlan?>(null)
    val activeLessonPlan: StateFlow<StructuredLessonPlan?> = _activeLessonPlan.asStateFlow()

    private val _currentPointIndex = MutableStateFlow(0)
    val currentPointIndex: StateFlow<Int> = _currentPointIndex.asStateFlow()

    private val _isLoadingLessonPlan = MutableStateFlow(false)
    val isLoadingLessonPlan: StateFlow<Boolean> = _isLoadingLessonPlan.asStateFlow()

    private val _doubtReply = MutableStateFlow<String?>(null)
    val doubtReply: StateFlow<String?> = _doubtReply.asStateFlow()

    private val _isResolvingDoubt = MutableStateFlow(false)
    val isResolvingDoubt: StateFlow<Boolean> = _isResolvingDoubt.asStateFlow()

    private val _lessonCompleted = MutableStateFlow(false)
    val lessonCompleted: StateFlow<Boolean> = _lessonCompleted.asStateFlow()

    // --- Dedicated Daily Test (10–20 MCQ) ---
    private val _dailyTestQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val dailyTestQuestions: StateFlow<List<QuizQuestion>> = _dailyTestQuestions.asStateFlow()

    private val _dailyTestTopic = MutableStateFlow("आजचा अभ्यास")
    val dailyTestTopic: StateFlow<String> = _dailyTestTopic.asStateFlow()

    private val _dailyTestSubject = MutableStateFlow("दैनिक सराव")
    val dailyTestSubject: StateFlow<String> = _dailyTestSubject.asStateFlow()

    private val _dailyTestLanguage = MutableStateFlow(SpeakLanguage.MARATHI)
    val dailyTestLanguage: StateFlow<SpeakLanguage> = _dailyTestLanguage.asStateFlow()

    private val _isLoadingDailyTest = MutableStateFlow(false)
    val isLoadingDailyTest: StateFlow<Boolean> = _isLoadingDailyTest.asStateFlow()

    private val _lastSavedAttempt = MutableStateFlow<TestAttemptEntity?>(null)
    val lastSavedAttempt: StateFlow<TestAttemptEntity?> = _lastSavedAttempt.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Restore saved custom profile if it exists in Room; otherwise stay empty until user adds one
            val savedProfileId = prefs.getString(KEY_SELECTED_PROFILE, null)
            val savedProfiles = repository.profiles.firstOrNull().orEmpty().map { it.toDomain() }
            val restored = savedProfiles.firstOrNull { it.id == savedProfileId }
                ?: savedProfiles.firstOrNull()
            if (restored != null) {
                _selectedProfile.value = restored
                if (_tvMediaMap.value[restored.id] == null) {
                    setTvMedia(restored.id, welcomeMediaFor(restored))
                }
                if (_subtitleMap.value[restored.id] == null) {
                    setSubtitle(restored.id, defaultGreetingFor(restored))
                }
                if (_followUpMap.value[restored.id] == null) {
                    setFollowUp(restored.id, defaultFollowUpFor(restored))
                }
            } else {
                prefs.edit().remove(KEY_SELECTED_PROFILE).apply()
                _selectedProfile.value = StudentProfile.EMPTY
            }
            // Restore persisted today's minutes into the per-profile session timer so restarts preserve progress
            val todayKey = GuruTaiRepository.currentDateKey()
            val memories = repository.allMemories.firstOrNull().orEmpty()
            val seededSeconds = memories.associate { mem ->
                val secs = if (mem.lastStudyDate == todayKey) mem.todayMinutesStudied * 60 else 0
                mem.studentId to secs
            }
            if (seededSeconds.isNotEmpty()) {
                _sessionSecondsMap.value = seededSeconds
            }
        }
        startEyeCareTimer()
    }

    private fun migrateLegacyPrefsIfNeeded(context: Context) {
        if (!prefs.contains(KEY_PARENT_PIN)) {
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val oldPin = legacy.getString(KEY_PARENT_PIN, null)
            if (oldPin != null) {
                prefs.edit().putString(KEY_PARENT_PIN, oldPin).apply()
            }
        }
    }

    private fun startEyeCareTimer() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val active = _selectedProfile.value
                if (active.isPlaceholder) continue
                val current = _sessionSecondsMap.value[active.id] ?: 0
                val next = current + 1
                _sessionSecondsMap.value = _sessionSecondsMap.value + (active.id to next)
                if (next % 60 == 0) {
                    repository.addStudyMinutes(active.id, 1)
                    val targetSec = active.dailyTargetMinutes * 60
                    if (next == 20 * 60) {
                        _showBreakDialog.value = true
                    } else if (next == targetSec) {
                        _showDailyLimitDialog.value = true
                    }
                }
            }
        }
    }

    private fun setTvMedia(profileId: String, media: SmartTvMedia) {
        _tvMediaMap.value = _tvMediaMap.value + (profileId to media)
    }

    private fun setSubtitle(profileId: String, text: String) {
        _subtitleMap.value = _subtitleMap.value + (profileId to text)
    }

    private fun setFollowUp(profileId: String, text: String) {
        _followUpMap.value = _followUpMap.value + (profileId to text)
    }

    private fun appendChat(profileId: String, bubble: ChatBubble) {
        val current = _chatHistoryMap.value[profileId].orEmpty()
        _chatHistoryMap.value = _chatHistoryMap.value + (profileId to (current + bubble))
    }

    private fun ensureOnline(language: SpeakLanguage = _selectedLanguage.value): Boolean {
        if (!NetworkHelper.isInternetAvailable(getApplication())) {
            _errorMessage.value = when (language) {
                SpeakLanguage.ENGLISH -> "No internet connection. Please check Wi-Fi or mobile data and try again."
                SpeakLanguage.HINDI -> "इंटरनेट कनेक्शन नहीं है। कृपया Wi-Fi या मोबाइल डेटा चालू करके फिर प्रयास करें।"
                SpeakLanguage.MARATHI -> "इंटरनेट बंद आहे. कृपया Wi-Fi किंवा मोबाइल डेटा चालू करून पुन्हा प्रयत्न करा."
            }
            return false
        }
        return true
    }

    fun dismissBreakDialog() {
        _showBreakDialog.value = false
    }

    fun dismissDailyLimitDialog() {
        _showDailyLimitDialog.value = false
    }

    fun resetEyeCareTimer() {
        val id = _selectedProfile.value.id
        _sessionSecondsMap.value = _sessionSecondsMap.value + (id to 0)
        _showBreakDialog.value = false
        _showDailyLimitDialog.value = false
    }

    fun selectProfile(profile: StudentProfile) {
        if (_selectedProfile.value.id == profile.id && _selectedProfile.value == profile) return
        voiceController.stopSpeaking()
        _selectedProfile.value = profile
        prefs.edit().putString(KEY_SELECTED_PROFILE, profile.id).apply()
        _teacherGesture.value = TeacherGesture.SPEAKING
        _errorMessage.value = null

        val greeting = defaultGreetingFor(profile)
        setSubtitle(profile.id, greeting)
        setFollowUp(profile.id, defaultFollowUpFor(profile))
        if (_tvMediaMap.value[profile.id] == null) {
            setTvMedia(profile.id, welcomeMediaFor(profile))
        }
        voiceController.speak(greeting, _selectedLanguage.value)
    }

    fun addStudentProfile(
        name: String,
        grade: String,
        age: Int,
        dailyTargetMinutes: Int,
        avatarEmoji: String,
        isYoungKidMode: Boolean,
        switchImmediately: Boolean = true
    ) {
        if (name.isBlank()) {
            _errorMessage.value = "कृपया विद्यार्थ्याचे नाव टाका."
            return
        }
        viewModelScope.launch {
            val created = repository.addStudentProfile(
                name = name,
                grade = grade,
                age = age,
                dailyTargetMinutes = dailyTargetMinutes,
                avatarEmoji = avatarEmoji,
                isYoungKidMode = isYoungKidMode
            )
            setTvMedia(created.id, welcomeMediaFor(created))
            setSubtitle(created.id, defaultGreetingFor(created))
            setFollowUp(created.id, defaultFollowUpFor(created))
            if (switchImmediately) {
                selectProfile(created)
            }
        }
    }

    fun updateStudentProfile(
        id: String,
        name: String,
        grade: String,
        age: Int,
        dailyTargetMinutes: Int,
        avatarEmoji: String,
        isYoungKidMode: Boolean
    ) {
        if (name.isBlank()) {
            _errorMessage.value = "कृपया विद्यार्थ्याचे नाव टाका."
            return
        }
        viewModelScope.launch {
            val updated = repository.updateStudentProfile(
                id = id,
                name = name,
                grade = grade,
                age = age,
                dailyTargetMinutes = dailyTargetMinutes,
                avatarEmoji = avatarEmoji,
                isYoungKidMode = isYoungKidMode
            ) ?: return@launch
            if (_selectedProfile.value.id == updated.id) {
                _selectedProfile.value = updated
                setSubtitle(updated.id, defaultGreetingFor(updated))
                setFollowUp(updated.id, defaultFollowUpFor(updated))
            }
        }
    }

    fun deleteStudentProfile(id: String) {
        viewModelScope.launch {
            val currentList = studentProfiles.value
            repository.deleteStudentProfile(id)
            _tvMediaMap.value = _tvMediaMap.value - id
            _subtitleMap.value = _subtitleMap.value - id
            _followUpMap.value = _followUpMap.value - id
            _chatHistoryMap.value = _chatHistoryMap.value - id
            _notebookBitmapMap.value = _notebookBitmapMap.value - id
            _notebookResultMap.value = _notebookResultMap.value - id
            _quizQuestionsMap.value = _quizQuestionsMap.value - id
            _sessionSecondsMap.value = _sessionSecondsMap.value - id
            _gauriRevisionDoneIds.value = _gauriRevisionDoneIds.value - id

            if (_selectedProfile.value.id == id) {
                val fallback = currentList.firstOrNull { it.id != id }
                if (fallback != null) {
                    selectProfile(fallback)
                } else {
                    prefs.edit().remove(KEY_SELECTED_PROFILE).apply()
                    _selectedProfile.value = StudentProfile.EMPTY
                    _teacherGesture.value = TeacherGesture.SPEAKING
                }
            }
        }
    }

    fun completeGauriRevision(rememberedCorrectly: Boolean) {
        val active = _selectedProfile.value
        val activeId = active.id
        _gauriRevisionDoneIds.value = _gauriRevisionDoneIds.value + activeId
        val wordEn = currentMemory.value?.lastLearnedWordEn?.ifBlank { "Mango" } ?: "Mango"
        val wordMr = currentMemory.value?.lastLearnedWordMr?.ifBlank { "आंबा" } ?: "आंबा"
        if (rememberedCorrectly) {
            _teacherGesture.value = TeacherGesture.PRAISING
            val praise = "शाब्बास ${active.displayNameMr}! तुला '$wordEn म्हणजे $wordMr' छान लक्षात आहे! तुला +1 बक्षीस तारा मिळाला!"
            setSubtitle(activeId, praise)
            setTvMedia(
                activeId,
                SmartTvMedia(
                    visualType = SmartTvVisualType.FLASHCARD,
                    titleEn = wordEn,
                    titleMr = wordMr,
                    subtitle = "उजळणी पूर्ण! शाब्बास ${active.displayNameMr} ⭐",
                    visualKeyword = wordEn,
                    emojiIcon = "🌟"
                )
            )
            voiceController.speak(praise, SpeakLanguage.MARATHI)
            viewModelScope.launch {
                repository.recordLessonAndReward(
                    studentId = activeId,
                    subject = "Daily Revision",
                    title = "उजळणी: $wordEn = $wordMr",
                    summaryMr = praise,
                    tvKeyword = wordEn,
                    starsEarned = 1,
                    topicCompleted = "उजळणी ($wordEn)",
                    lastWordEn = wordEn,
                    lastWordMr = wordMr
                )
            }
        } else {
            _teacherGesture.value = TeacherGesture.POINTING_TV
            val tip = "काही हरकत नाही बाळा! स्मार्ट टीव्हीवर बघ: $wordEn म्हणजे $wordMr. आता बोल — $wordEn!"
            setSubtitle(activeId, tip)
            setTvMedia(
                activeId,
                SmartTvMedia(
                    visualType = SmartTvVisualType.FLASHCARD,
                    titleEn = wordEn,
                    titleMr = wordMr,
                    subtitle = "लक्षात ठेव: $wordEn = $wordMr",
                    visualKeyword = wordEn,
                    emojiIcon = "🥭"
                )
            )
            voiceController.speak(tip, SpeakLanguage.MARATHI)
        }
    }

    fun selectLanguage(lang: SpeakLanguage) {
        _selectedLanguage.value = lang
        voiceController.previewLanguage(lang)
    }

    fun setSpeechRate(rate: Float) {
        voiceController.setSpeechRate(rate)
    }

    fun replayCurrentSpeech() {
        voiceController.speak(teacherSubtitle.value, _selectedLanguage.value)
    }

    fun stopSpeaking() {
        voiceController.stopSpeaking()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun showError(message: String) {
        _errorMessage.value = message
    }

    fun onListeningStarted() {
        _teacherGesture.value = TeacherGesture.LISTENING
    }

    fun askTeacher(prompt: String, subjectLabel: String = "Interactive Class") {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        val profileSnapshot = _selectedProfile.value
        val languageSnapshot = _selectedLanguage.value

        _errorMessage.value = null
        _isLoadingAi.value = true
        _teacherGesture.value = TeacherGesture.THINKING
        appendChat(profileSnapshot.id, ChatBubble(isStudent = true, text = cleanPrompt))

        viewModelScope.launch {
            try {
                val mem = repository.observeMemory(profileSnapshot.id).firstOrNull()
                val priorBubbles = _chatHistoryMap.value[profileSnapshot.id].orEmpty()
                val historyTurns = priorBubbles.takeLast(8).map {
                    (if (it.isStudent) "user" else "model") to it.text
                }
                val prevTopic = _tvMediaMap.value[profileSnapshot.id]?.titleMr.orEmpty()
                val prevSpeech = _subtitleMap.value[profileSnapshot.id].orEmpty()

                val isOnline = NetworkHelper.isInternetAvailable(getApplication())
                val response = if (isOnline) {
                    try {
                        val recent = priorBubbles.takeLast(6).map {
                            if (it.isStudent) "Student: ${it.text}" else "MY AI TEACHER: ${it.text}"
                        }
                        aiService.askTeacher(
                            profile = profileSnapshot,
                            userPrompt = cleanPrompt,
                            memory = mem,
                            preferredLanguage = languageSnapshot,
                            recentHistory = recent,
                            historyTurns = historyTurns
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live AI unavailable, showing smart Marathi result instead", e)
                        LocalMarathiTeacher.buildTeacherResponse(profileSnapshot, cleanPrompt, prevTopic, prevSpeech)
                    }
                } else {
                    LocalMarathiTeacher.buildTeacherResponse(profileSnapshot, cleanPrompt, prevTopic, prevSpeech)
                }

                setSubtitle(profileSnapshot.id, response.speechText)
                setFollowUp(profileSnapshot.id, response.followUpQuestion)
                setTvMedia(profileSnapshot.id, response.tvMedia)
                _lastSourcesMap.value = _lastSourcesMap.value + (profileSnapshot.id to response.sources)
                _lastDeepReasonedMap.value = _lastDeepReasonedMap.value + (profileSnapshot.id to response.isDeepReasoned)
                if (_selectedProfile.value.id == profileSnapshot.id) {
                    _teacherGesture.value = response.gesture
                }

                appendChat(
                    profileSnapshot.id,
                    ChatBubble(
                        isStudent = false,
                        text = response.speechText,
                        gesture = response.gesture,
                        followUp = response.followUpQuestion,
                        sources = response.sources
                    )
                )

                repository.cacheMediaMetadata(
                    keyword = response.tvMedia.visualKeyword,
                    titleEn = response.tvMedia.titleEn,
                    titleMr = response.tvMedia.titleMr,
                    visualType = response.tvMedia.visualType.wireValue,
                    descriptionMr = response.tvMedia.subtitle
                )

                if (!profileSnapshot.isPlaceholder) {
                    val isFlashcard = response.tvMedia.visualType == SmartTvVisualType.FLASHCARD
                    repository.recordLessonAndReward(
                        studentId = profileSnapshot.id,
                        subject = subjectLabel,
                        title = response.tvMedia.titleMr.ifBlank { response.tvMedia.titleEn },
                        summaryMr = response.speechText,
                        tvKeyword = response.tvMedia.visualKeyword,
                        starsEarned = response.praiseStarsEarned,
                        topicCompleted = response.topicCompleted,
                        lastWordEn = if (isFlashcard) response.tvMedia.titleEn else "",
                        lastWordMr = if (isFlashcard) response.tvMedia.titleMr else ""
                    )
                }

                voiceController.speak(response.speechText, response.language)
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLoadingAi.value = false
            }
        }
    }

    fun generateSmartTvAiImage() {
        val profileSnapshot = _selectedProfile.value
        val languageSnapshot = _selectedLanguage.value
        val currentTv = _tvMediaMap.value[profileSnapshot.id] ?: welcomeMediaFor(profileSnapshot)
        if (!ensureOnline(languageSnapshot)) {
            setTvMedia(
                profileSnapshot.id,
                currentTv.copy(
                    isGeneratingImage = false,
                    imageError = _errorMessage.value
                )
            )
            return
        }
        val prompt = currentTv.imagePrompt.ifBlank {
            "${currentTv.titleEn} ${currentTv.visualKeyword} educational diagram for children"
        }
        setTvMedia(profileSnapshot.id, currentTv.copy(isGeneratingImage = true, imageError = null))
        viewModelScope.launch {
            try {
                val bitmap = aiService.generateSmartTvIllustration(prompt)
                val latest = _tvMediaMap.value[profileSnapshot.id] ?: currentTv
                setTvMedia(
                    profileSnapshot.id,
                    latest.copy(
                        visualType = SmartTvVisualType.AI_IMAGE,
                        aiBitmap = bitmap,
                        isGeneratingImage = false,
                        imageError = null
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                val latest = _tvMediaMap.value[profileSnapshot.id] ?: currentTv
                setTvMedia(
                    profileSnapshot.id,
                    latest.copy(
                        isGeneratingImage = false,
                        imageError = NetworkHelper.friendlyErrorMessage(e, languageSnapshot)
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart TV image generation failed", e)
                val latest = _tvMediaMap.value[profileSnapshot.id] ?: currentTv
                setTvMedia(
                    profileSnapshot.id,
                    latest.copy(
                        isGeneratingImage = false,
                        imageError = NetworkHelper.friendlyErrorMessage(e, languageSnapshot)
                    )
                )
            }
        }
    }

    fun generateGauriTodayLesson() {
        val active = _selectedProfile.value
        if (active.isPlaceholder) {
            _errorMessage.value = "कृपया आधी '+ विद्यार्थी' बटणावर टॅप करून नाव व वर्ग जोडा."
            return
        }
        val activeId = active.id
        _isGeneratingGauriPlan.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val mem = repository.observeMemory(activeId).firstOrNull()
                val plan = if (NetworkHelper.isInternetAvailable(getApplication())) {
                    try {
                        aiService.generateGauriDailyPlan(
                            memory = mem,
                            studentName = active.displayNameEn,
                            gradeLabel = active.gradeMr
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live daily plan unavailable, using Marathi fallback plan", e)
                        LocalMarathiTeacher.buildFallbackDailyPlan(mem)
                    }
                } else {
                    LocalMarathiTeacher.buildFallbackDailyPlan(mem)
                }
                _gauriDailyPlan.value = plan
                val firstWord = plan.todayWords.firstOrNull()
                if (firstWord != null) {
                    setTvMedia(
                        activeId,
                        SmartTvMedia(
                            visualType = SmartTvVisualType.FLASHCARD,
                            titleEn = firstWord.englishWord,
                            titleMr = firstWord.marathiMeaning,
                            subtitle = "उच्चार: ${firstWord.pronunciationMr} • ${firstWord.sampleSentenceEn}",
                            visualKeyword = firstWord.englishWord,
                            emojiIcon = firstWord.emoji,
                            bulletPoints = listOf(
                                "आधी उजळणी: ${plan.revisionWordEn} = ${plan.revisionWordMr}",
                                "गणित खेळ: ${plan.mathProblem}",
                                "चांगली सवय: ${plan.goodHabitMr}"
                            ),
                            backgroundTheme = TopicBackgroundTheme.FLASHCARD_PLAY,
                            stageSteps = listOf("उजळणी", "नवीन शब्द", "गणित खेळ", "चांगली सवय")
                        )
                    )
                    val speech = "${active.displayNameMr}, आधी उजळणी करूया! ${plan.revisionQuestionMr} आजचा पहिला नवीन शब्द आहे ${firstWord.englishWord}, म्हणजे ${firstWord.marathiMeaning}."
                    setSubtitle(activeId, speech)
                    if (_selectedProfile.value.id == activeId) {
                        _teacherGesture.value = TeacherGesture.POINTING_TV
                    }
                    repository.recordLessonAndReward(
                        studentId = activeId,
                        subject = "Daily Lesson",
                        title = "नवीन शब्द: ${firstWord.englishWord}",
                        summaryMr = speech,
                        tvKeyword = firstWord.englishWord,
                        starsEarned = 1,
                        topicCompleted = "दैनिक धडा (${firstWord.englishWord})",
                        lastWordEn = firstWord.englishWord,
                        lastWordMr = firstWord.marathiMeaning
                    )
                    voiceController.speak(speech, SpeakLanguage.MARATHI)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isGeneratingGauriPlan.value = false
            }
        }
    }

    // --- Notebook Photo Vision AI (Strictly separated per profile) ---
    fun setNotebookBitmap(bitmap: Bitmap?) {
        val id = _selectedProfile.value.id
        _notebookBitmapMap.value = _notebookBitmapMap.value + (id to bitmap)
        _notebookResultMap.value = _notebookResultMap.value + (id to null)
        _errorMessage.value = null
    }

    fun checkNotebook(noteHint: String) {
        val profileSnapshot = _selectedProfile.value
        val bitmap = _notebookBitmapMap.value[profileSnapshot.id] ?: return
        if (!ensureOnline(SpeakLanguage.MARATHI)) return
        _isCheckingNotebook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val result = aiService.checkNotebookPhoto(profileSnapshot, bitmap, noteHint)
                _notebookResultMap.value = _notebookResultMap.value + (profileSnapshot.id to result)
                setTvMedia(
                    profileSnapshot.id,
                    SmartTvMedia(
                        visualType = SmartTvVisualType.NOTEBOOK_REVIEW,
                        titleEn = "Notebook Check: ${result.scoreOutOf10}/10",
                        titleMr = result.tvSummaryTitle,
                        subtitle = result.overallPraiseMr,
                        emojiIcon = "📝",
                        bulletPoints = result.handwritingTipsMr.take(3)
                    )
                )
                setSubtitle(profileSnapshot.id, result.overallPraiseMr)
                if (_selectedProfile.value.id == profileSnapshot.id) {
                    _teacherGesture.value = TeacherGesture.PRAISING
                }
                if (!profileSnapshot.isPlaceholder) {
                    repository.recordLessonAndReward(
                        studentId = profileSnapshot.id,
                        subject = "Notebook Check",
                        title = result.tvSummaryTitle,
                        summaryMr = result.overallPraiseMr,
                        tvKeyword = "handwriting",
                        starsEarned = result.starsEarned,
                        topicCompleted = "वही तपासणी (${result.scoreOutOf10}/10)"
                    )
                }
                voiceController.speak(result.overallPraiseMr, SpeakLanguage.MARATHI)
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, SpeakLanguage.MARATHI)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notebook check failed", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, SpeakLanguage.MARATHI)
            } finally {
                _isCheckingNotebook.value = false
            }
        }
    }

    // --- Legacy 7-Subject Textbooks & Auto-Chapter Parser ---
    fun updateTextbookBook(subjectId: String, customName: String, pdfUri: String?, pdfFileName: String?) {
        viewModelScope.launch {
            repository.updateTextbookBook(subjectId, customName, pdfUri, pdfFileName)
        }
    }

    fun deleteTextbookPdf(subjectId: String) {
        viewModelScope.launch {
            repository.deleteTextbookPdf(subjectId)
        }
    }

    fun parseChaptersWithAi(textbook: SubjectTextbookEntity) {
        if (!ensureOnline(SpeakLanguage.MARATHI)) return
        val fileName = textbook.pdfFileName ?: "${textbook.subjectNameEn}_Std4.pdf"
        _parsingSubjectId.value = textbook.subjectId
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val parsed = aiService.parseTextbookChapters(
                    subjectNameMr = textbook.subjectNameMr,
                    subjectNameEn = textbook.subjectNameEn,
                    bookName = textbook.customBookName,
                    pdfFileName = fileName
                )
                repository.saveParsedChapters(textbook.subjectId, parsed.chapters)
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, SpeakLanguage.MARATHI)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chapter parse failed", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, SpeakLanguage.MARATHI)
            } finally {
                _parsingSubjectId.value = null
            }
        }
    }

    fun toggleChapterCompleted(subjectId: String, chapterTitle: String) {
        viewModelScope.launch {
            repository.toggleChapterCompleted(subjectId, chapterTitle)
        }
    }

    // --- Unlimited Books (Any Subject PDFs & Images) ---

    fun addPdfBookFromUri(
        uri: Uri,
        title: String,
        subjectTag: String,
        preferredLang: SpeakLanguage,
        explainImmediatelyOnClassroom: Boolean = false,
        onReadyForClassroom: (() -> Unit)? = null
    ) {
        _isUploadingBook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val saved = BookStorageHelper.copyPdfToInternalStorage(getApplication(), uri)
                repository.addUploadedBook(
                    title = title,
                    subjectTag = subjectTag,
                    savedFile = saved,
                    languageCode = preferredLang.code
                )
                if (explainImmediatelyOnClassroom) {
                    val bmp = BookStorageHelper.renderPageOrImage(saved.absolutePath, saved.mimeType, 0, 1280)
                    if (bmp != null) {
                        onReadyForClassroom?.invoke()
                        explainBitmapInClassroom(
                            bitmap = bmp,
                            title = title.ifBlank { saved.originalFileName.substringBeforeLast('.') },
                            subjectTag = subjectTag,
                            pageLabel = "पान 1 / ${saved.pageCount}",
                            preferredLang = preferredLang,
                            customQuestion = ""
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload PDF book", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, preferredLang)
            } finally {
                _isUploadingBook.value = false
            }
        }
    }

    fun replacePdfBookFromUri(bookId: Long, uri: Uri) {
        _isUploadingBook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val saved = BookStorageHelper.copyPdfToInternalStorage(getApplication(), uri)
                repository.replaceUploadedBookFile(bookId, saved)
                if (_activeBookForViewer.value?.id == bookId) {
                    closeBookViewer()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to replace PDF book", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, _selectedLanguage.value)
            } finally {
                _isUploadingBook.value = false
            }
        }
    }

    fun replaceImageBookFromUri(bookId: Long, uri: Uri) {
        _isUploadingBook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val saved = BookStorageHelper.copyImageUriToInternalStorage(getApplication(), uri)
                repository.replaceUploadedBookFile(bookId, saved)
                if (_activeBookForViewer.value?.id == bookId) {
                    closeBookViewer()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to replace image book", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, _selectedLanguage.value)
            } finally {
                _isUploadingBook.value = false
            }
        }
    }

    fun addImageBookFromUri(
        uri: Uri,
        title: String,
        subjectTag: String,
        preferredLang: SpeakLanguage,
        explainImmediatelyOnClassroom: Boolean = false,
        onReadyForClassroom: (() -> Unit)? = null
    ) {
        _isUploadingBook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val saved = BookStorageHelper.copyImageUriToInternalStorage(getApplication(), uri)
                repository.addUploadedBook(
                    title = title,
                    subjectTag = subjectTag,
                    savedFile = saved,
                    languageCode = preferredLang.code
                )
                if (explainImmediatelyOnClassroom) {
                    val bmp = BookStorageHelper.renderPageOrImage(saved.absolutePath, saved.mimeType, 0, 1280)
                    if (bmp != null) {
                        onReadyForClassroom?.invoke()
                        explainBitmapInClassroom(
                            bitmap = bmp,
                            title = title.ifBlank { saved.originalFileName.substringBeforeLast('.') },
                            subjectTag = subjectTag,
                            pageLabel = "अपलोड केलेला फोटो",
                            preferredLang = preferredLang,
                            customQuestion = ""
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload image book", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, preferredLang)
            } finally {
                _isUploadingBook.value = false
            }
        }
    }

    fun addImageBookFromBitmap(
        bitmap: Bitmap,
        title: String,
        subjectTag: String,
        preferredLang: SpeakLanguage,
        explainImmediatelyOnClassroom: Boolean = false,
        onReadyForClassroom: (() -> Unit)? = null
    ) {
        _isUploadingBook.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val saved = BookStorageHelper.saveBitmapToInternalStorage(
                    context = getApplication(),
                    bitmap = bitmap,
                    displayName = "${title.ifBlank { "page" }}.jpg"
                )
                repository.addUploadedBook(
                    title = title.ifBlank { "कॅमेरा पान" },
                    subjectTag = subjectTag,
                    savedFile = saved,
                    languageCode = preferredLang.code
                )
                if (explainImmediatelyOnClassroom) {
                    onReadyForClassroom?.invoke()
                    explainBitmapInClassroom(
                        bitmap = bitmap,
                        title = title.ifBlank { "कॅमेरा पान" },
                        subjectTag = subjectTag,
                        pageLabel = "अपलोड केलेला फोटो",
                        preferredLang = preferredLang,
                        customQuestion = ""
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save camera image book", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, preferredLang)
            } finally {
                _isUploadingBook.value = false
            }
        }
    }

    fun updateUploadedBookDetails(bookId: Long, title: String, subjectTag: String, lang: SpeakLanguage) {
        viewModelScope.launch {
            repository.updateUploadedBookDetails(bookId, title, subjectTag, lang.code)
        }
    }

    fun deleteUploadedBook(bookId: Long) {
        viewModelScope.launch {
            if (_activeBookForViewer.value?.id == bookId) {
                closeBookViewer()
            }
            repository.deleteUploadedBook(bookId)
        }
    }

    fun parseUploadedBookChapters(book: UploadedBookEntity) {
        val lang = SpeakLanguage.entries.firstOrNull { it.code == book.preferredLanguageCode }
            ?: _selectedLanguage.value
        if (!ensureOnline(lang)) return
        _parsingBookId.value = book.id
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val pages = BookStorageHelper.renderInitialPagesForToc(book.filePath, book.mimeType, maxPages = 3)
                val parsed = if (pages.isNotEmpty()) {
                    aiService.parseChaptersFromPages(
                        pageBitmaps = pages,
                        bookTitle = book.title,
                        subjectTag = book.subjectTag,
                        fileName = book.originalFileName,
                        language = lang
                    )
                } else {
                    aiService.parseTextbookChapters(
                        subjectNameMr = book.subjectTag.ifBlank { book.title },
                        subjectNameEn = book.title,
                        bookName = book.title,
                        pdfFileName = book.originalFileName
                    )
                }
                repository.saveUploadedBookChapters(book.id, parsed.chapters)
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed parsing uploaded book chapters", e)
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, lang)
            } finally {
                _parsingBookId.value = null
            }
        }
    }

    fun toggleUploadedBookChapter(bookId: Long, chapterTitle: String) {
        viewModelScope.launch {
            repository.toggleUploadedBookChapter(bookId, chapterTitle)
        }
    }

    fun openBookInViewer(book: UploadedBookEntity) {
        _activeBookForViewer.value = book
        val startPage = book.lastViewedPage.coerceIn(0, (book.pageCount - 1).coerceAtLeast(0))
        loadViewerPage(book, startPage)
    }

    fun loadViewerPage(book: UploadedBookEntity, pageIndex: Int) {
        val safePage = pageIndex.coerceIn(0, (book.pageCount - 1).coerceAtLeast(0))
        _viewerPageIndex.value = safePage
        _isLoadingViewerPage.value = true
        viewModelScope.launch {
            try {
                val bmp = BookStorageHelper.renderPageOrImage(book.filePath, book.mimeType, safePage, 1280)
                _viewerPageBitmap.value = bmp
                repository.updateUploadedBookLastPage(book.id, safePage)
            } finally {
                _isLoadingViewerPage.value = false
            }
        }
    }

    fun closeBookViewer() {
        _activeBookForViewer.value = null
        _viewerPageBitmap.value = null
        _viewerPageIndex.value = 0
    }

    fun explainCurrentViewerPage(
        preferredLang: SpeakLanguage,
        customQuestion: String = "",
        onOpenClassroom: () -> Unit
    ) {
        val book = _activeBookForViewer.value ?: return
        val bmp = _viewerPageBitmap.value ?: return
        val pageLabel = if (book.mimeType.startsWith("image/")) "फोटो / पान"
        else "पान ${_viewerPageIndex.value + 1} / ${book.pageCount}"
        closeBookViewer()
        onOpenClassroom()
        explainBitmapInClassroom(
            bitmap = bmp,
            title = book.title,
            subjectTag = book.subjectTag,
            pageLabel = pageLabel,
            preferredLang = preferredLang,
            customQuestion = customQuestion
        )
    }

    fun teachUploadedBookChapter(book: UploadedBookEntity, chapter: String, onOpenClassroom: () -> Unit) {
        val lang = SpeakLanguage.entries.firstOrNull { it.code == book.preferredLanguageCode }
            ?: _selectedLanguage.value
        _selectedLanguage.value = lang
        val langInstruction = when (lang) {
            SpeakLanguage.MARATHI -> "अगदी सोप्या मराठीत (लहान मुलांना समजेल असे)"
            SpeakLanguage.HINDI -> "बिल्कुल आसान हिंदी में (छोटे बच्चों को समझ आए)"
            SpeakLanguage.ENGLISH -> "in very simple, easy English for young children"
        }
        onOpenClassroom()
        val strictSubjectLine = if (book.subjectTag.isNotBlank()) {
            "फक्त '${book.subjectTag}' या विषयातील माहितीवरच लक्ष केंद्रित करा. "
        } else ""
        askTeacher(
            prompt = "${strictSubjectLine}पुस्तक '${book.title}' मधील '$chapter' हे प्रकरण $langInstruction समजावून सांगा व स्मार्ट टीव्हीवर मुद्दे दाखवा.",
            subjectLabel = book.subjectTag.ifBlank { book.title }
        )
    }

    private fun explainBitmapInClassroom(
        bitmap: Bitmap,
        title: String,
        subjectTag: String,
        pageLabel: String,
        preferredLang: SpeakLanguage,
        customQuestion: String
    ) {
        val profileSnapshot = _selectedProfile.value
        _selectedLanguage.value = preferredLang
        _errorMessage.value = null
        setTvMedia(
            profileSnapshot.id,
            SmartTvMedia(
                visualType = SmartTvVisualType.UPLOADED_PAGE,
                titleEn = title,
                titleMr = title,
                subtitle = pageLabel,
                aiBitmap = bitmap
            )
        )
        if (!ensureOnline(preferredLang)) return

        _isLoadingAi.value = true
        _teacherGesture.value = TeacherGesture.THINKING
        val studentLine = if (customQuestion.isNotBlank()) {
            "$title ($pageLabel): $customQuestion"
        } else {
            "$title ($pageLabel) सोप्या ${preferredLang.label} भाषेत समजावा."
        }
        appendChat(profileSnapshot.id, ChatBubble(isStudent = true, text = studentLine))

        viewModelScope.launch {
            try {
                val response = aiService.explainUploadedMedia(
                    profile = profileSnapshot,
                    pageBitmap = bitmap,
                    bookTitle = title,
                    subjectTag = subjectTag,
                    pageNumberLabel = pageLabel,
                    preferredLanguage = preferredLang,
                    customQuestion = customQuestion
                )
                setSubtitle(profileSnapshot.id, response.speechText)
                setFollowUp(profileSnapshot.id, response.followUpQuestion)
                setTvMedia(profileSnapshot.id, response.tvMedia)
                if (_selectedProfile.value.id == profileSnapshot.id) {
                    _teacherGesture.value = response.gesture
                }
                appendChat(
                    profileSnapshot.id,
                    ChatBubble(
                        isStudent = false,
                        text = response.speechText,
                        gesture = response.gesture,
                        followUp = response.followUpQuestion
                    )
                )
                if (!profileSnapshot.isPlaceholder) {
                    repository.recordLessonAndReward(
                        studentId = profileSnapshot.id,
                        subject = subjectTag.ifBlank { "Uploaded Book" },
                        title = "$title • $pageLabel",
                        summaryMr = response.speechText,
                        tvKeyword = title,
                        starsEarned = response.praiseStarsEarned,
                        topicCompleted = "$title ($pageLabel)"
                    )
                }
                voiceController.speak(response.speechText, preferredLang)
            } catch (e: TimeoutCancellationException) {
                _teacherGesture.value = TeacherGesture.SPEAKING
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, preferredLang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed explaining uploaded media", e)
                _teacherGesture.value = TeacherGesture.SPEAKING
                _errorMessage.value = NetworkHelper.friendlyErrorMessage(e, preferredLang)
            } finally {
                _isLoadingAi.value = false
            }
        }
    }

    // --- Weekly Quiz (Strictly isolated per profile) ---
    fun loadWeeklyQuiz() {
        val profileSnapshot = _selectedProfile.value
        _isLoadingQuiz.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val mem = repository.observeMemory(profileSnapshot.id).firstOrNull()
                val completed = mem?.let {
                    GuruTaiRepository.fromJsonArray(it.completedTopicsJson)
                }.orEmpty()
                val questions = if (NetworkHelper.isInternetAvailable(getApplication())) {
                    try {
                        aiService.generateWeeklyQuiz(profileSnapshot, completed)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live quiz unavailable, showing Marathi fallback quiz", e)
                        LocalMarathiTeacher.buildFallbackQuiz(profileSnapshot)
                    }
                } else {
                    LocalMarathiTeacher.buildFallbackQuiz(profileSnapshot)
                }
                _quizQuestionsMap.value = _quizQuestionsMap.value + (profileSnapshot.id to questions)
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLoadingQuiz.value = false
            }
        }
    }

    fun submitQuizResult(score: Int, total: Int, weakNote: String) {
        val profileSnapshot = _selectedProfile.value
        if (!profileSnapshot.isPlaceholder) {
            viewModelScope.launch {
                repository.recordQuizResult(
                    studentId = profileSnapshot.id,
                    subject = "Weekly Quiz",
                    score = score,
                    total = total,
                    weakTopicNote = weakNote
                )
            }
        }
        _teacherGesture.value = TeacherGesture.PRAISING
        val praise = "${profileSnapshot.displayNameMr}, तुला $total पैकी $score गुण मिळाले! शाब्बास!"
        setSubtitle(profileSnapshot.id, praise)
        voiceController.speak(praise, SpeakLanguage.MARATHI)
    }

    // --- Smart Ask-a-Question Step-by-Step Deep Teaching ---
    fun setAskLanguage(language: SpeakLanguage) {
        _askLanguage.value = language
    }

    fun startStructuredLesson(topicOrQuestion: String, language: SpeakLanguage = _askLanguage.value) {
        val clean = topicOrQuestion.trim()
        if (clean.isEmpty()) return
        val profileSnapshot = _selectedProfile.value
        _askLanguage.value = language
        _isLoadingLessonPlan.value = true
        _doubtReply.value = null
        _lessonCompleted.value = false
        _currentPointIndex.value = 0
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val plan = if (NetworkHelper.isInternetAvailable(getApplication())) {
                    try {
                        aiService.generateStructuredLessonPlan(profileSnapshot, clean, language)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live structured lesson unavailable, using rich fallback", e)
                        DeepTeachingFallback.buildStructuredLessonPlan(clean, language, profileSnapshot.age)
                    }
                } else {
                    DeepTeachingFallback.buildStructuredLessonPlan(clean, language, profileSnapshot.age)
                }
                _activeLessonPlan.value = plan
                val firstPoint = plan.points.firstOrNull()
                if (firstPoint != null) {
                    val spoken = buildString {
                        if (plan.overview.isNotBlank()) append(plan.overview).append(" ")
                        append(firstPoint.heading).append(". ")
                        firstPoint.bulletPoints.forEach { append(it).append(" ") }
                        if (firstPoint.keynote.isNotBlank()) append(firstPoint.keynote).append(" ")
                        append(firstPoint.notebookInstruction).append(" ")
                        append(firstPoint.doubtPrompt)
                    }
                    voiceController.speak(spoken, language)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLoadingLessonPlan.value = false
            }
        }
    }

    fun speakCurrentLessonPoint() {
        val plan = _activeLessonPlan.value ?: return
        val point = plan.points.getOrNull(_currentPointIndex.value) ?: return
        val spoken = buildString {
            append(point.heading).append(". ")
            point.bulletPoints.forEach { append(it).append(" ") }
            if (point.keynote.isNotBlank()) append(point.keynote).append(" ")
            append(point.notebookInstruction).append(" ")
            append(point.doubtPrompt)
        }
        voiceController.speak(spoken, plan.language)
    }

    fun askPointDoubt(doubtText: String) {
        val clean = doubtText.trim()
        val plan = _activeLessonPlan.value ?: return
        val point = plan.points.getOrNull(_currentPointIndex.value) ?: return
        if (clean.isEmpty()) return

        _isResolvingDoubt.value = true
        val profileSnapshot = _selectedProfile.value
        viewModelScope.launch {
            try {
                val answer = if (NetworkHelper.isInternetAvailable(getApplication())) {
                    try {
                        aiService.answerPointDoubt(profileSnapshot, plan.topicTitle, point, clean, plan.language)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live doubt reply unavailable, using built-in reply", e)
                        DeepTeachingFallback.answerPointDoubt(point, clean, plan.language, profileSnapshot.age)
                    }
                } else {
                    DeepTeachingFallback.answerPointDoubt(point, clean, plan.language, profileSnapshot.age)
                }
                _doubtReply.value = answer
                voiceController.speak(answer, plan.language)
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isResolvingDoubt.value = false
            }
        }
    }

    fun confirmPointUnderstood() {
        val plan = _activeLessonPlan.value ?: return
        val currentIdx = _currentPointIndex.value
        val point = plan.points.getOrNull(currentIdx) ?: return
        val profileSnapshot = _selectedProfile.value

        _doubtReply.value = null
        viewModelScope.launch {
            if (!profileSnapshot.isPlaceholder) {
                repository.recordStudiedPoint(
                    studentId = profileSnapshot.id,
                    subject = plan.subject,
                    topicTitle = plan.topicTitle,
                    point = point,
                    languageCode = plan.language.code
                )
            }
        }

        val nextIdx = currentIdx + 1
        if (nextIdx < plan.points.size) {
            _currentPointIndex.value = nextIdx
            val nextPoint = plan.points[nextIdx]
            val spoken = buildString {
                val ack = when (plan.language) {
                    SpeakLanguage.HINDI -> "बहुत अच्छे! अब अगला बिंदु सीखते हैं।"
                    SpeakLanguage.ENGLISH -> "Great job! Let us move to the next point."
                    SpeakLanguage.MARATHI -> "शाब्बास! आता पुढचा मुद्दा शिकूया."
                }
                append(ack).append(" ")
                append(nextPoint.heading).append(". ")
                nextPoint.bulletPoints.forEach { append(it).append(" ") }
                if (nextPoint.keynote.isNotBlank()) append(nextPoint.keynote).append(" ")
                append(nextPoint.notebookInstruction).append(" ")
                append(nextPoint.doubtPrompt)
            }
            voiceController.speak(spoken, plan.language)
        } else {
            _lessonCompleted.value = true
            viewModelScope.launch {
                if (!profileSnapshot.isPlaceholder) {
                    repository.recordLessonAndReward(
                        studentId = profileSnapshot.id,
                        subject = plan.subject,
                        title = plan.topicTitle,
                        summaryMr = "${plan.topicTitle} (${plan.points.size} मुद्दे पूर्ण)",
                        tvKeyword = plan.topicTitle,
                        starsEarned = 2,
                        topicCompleted = plan.topicTitle
                    )
                }
            }
            val doneSpeech = when (plan.language) {
                SpeakLanguage.HINDI -> "शाबाश! तुमने ${plan.topicTitle} के सभी बिंदु पूरे कर लिए। अब दैनिक टेस्ट देने के लिए तैयार हो!"
                SpeakLanguage.ENGLISH -> "Well done! You completed all points of ${plan.topicTitle}. You are ready for the Daily Test!"
                SpeakLanguage.MARATHI -> "शाब्बास! तू '${plan.topicTitle}' चे सर्व मुद्दे पूर्ण केलेस! आता दैनिक चाचणी देऊन स्वतःची चाचणी घे."
            }
            voiceController.speak(doneSpeech, plan.language)
        }
    }

    fun clearLessonPlan() {
        voiceController.stopSpeaking()
        _activeLessonPlan.value = null
        _currentPointIndex.value = 0
        _doubtReply.value = null
        _lessonCompleted.value = false
    }

    // --- Dedicated Daily Test (10–20 MCQ) ---
    fun generateDailyTest(questionCount: Int, language: SpeakLanguage) {
        val safeCount = questionCount.coerceIn(10, 20)
        val profileSnapshot = _selectedProfile.value
        _dailyTestLanguage.value = language
        _isLoadingDailyTest.value = true
        _lastSavedAttempt.value = null
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val studied = if (profileSnapshot.isPlaceholder) {
                    emptyList()
                } else {
                    repository.getTodayStudiedPoints(profileSnapshot.id)
                }
                val latestStudied = studied.lastOrNull()
                val topicLabel = latestStudied?.topicTitle
                    ?: _activeLessonPlan.value?.topicTitle
                    ?: when (language) {
                        SpeakLanguage.HINDI -> "दैनिक अभ्यास"
                        SpeakLanguage.ENGLISH -> "Daily Practice"
                        SpeakLanguage.MARATHI -> "आजचा अभ्यास"
                    }
                val subjectLabel = latestStudied?.subject
                    ?: _activeLessonPlan.value?.subject
                    ?: "दैनिक सराव"
                _dailyTestTopic.value = topicLabel
                _dailyTestSubject.value = subjectLabel

                val generated = if (NetworkHelper.isInternetAvailable(getApplication())) {
                    try {
                        val aiQs = aiService.generateDailyMcqTest(profileSnapshot, studied, language, safeCount)
                        if (aiQs.size >= safeCount) aiQs.take(safeCount)
                        else aiQs + DeepTeachingFallback.buildDailyTestQuestions(studied, language, safeCount, profileSnapshot.age)
                            .filterNot { fb -> aiQs.any { it.questionMr.equals(fb.questionMr, ignoreCase = true) } }
                            .take(safeCount - aiQs.size)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Live daily MCQ test unavailable, using curated bank", e)
                        DeepTeachingFallback.buildDailyTestQuestions(studied, language, safeCount, profileSnapshot.age)
                    }
                } else {
                    DeepTeachingFallback.buildDailyTestQuestions(studied, language, safeCount, profileSnapshot.age)
                }
                _dailyTestQuestions.value = generated
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLoadingDailyTest.value = false
            }
        }
    }

    fun submitDailyTest(
        questions: List<QuizQuestion>,
        selectedAnswers: Map<Int, Int>,
        language: SpeakLanguage
    ) {
        if (questions.isEmpty()) return
        val profileSnapshot = _selectedProfile.value
        val records = mutableListOf<DailyTestAnswerRecord>()
        val weakPoints = mutableListOf<String>()
        var score = 0

        questions.forEachIndexed { idx, q ->
            val pickedIdx = selectedAnswers[idx]
            val pickedText = pickedIdx?.let { q.options.getOrNull(it) } ?: "—"
            val correctText = q.options.getOrNull(q.correctIndex).orEmpty()
            val ok = pickedIdx == q.correctIndex
            if (ok) {
                score++
            } else {
                val weakTag = q.questionEn.ifBlank { q.visualKeyword }.ifBlank { q.questionMr.take(28) }
                weakPoints.add(weakTag)
            }
            records.add(
                DailyTestAnswerRecord(
                    question = q.questionMr,
                    selectedOption = pickedText,
                    correctOption = correctText,
                    isCorrect = ok
                )
            )
        }

        val percentage = ((score.toFloat() / questions.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val previewAttempt = TestAttemptEntity(
            studentId = profileSnapshot.id,
            dateKey = GuruTaiRepository.currentDateKey(),
            timeLabel = GuruTaiRepository.currentTimeLabel(),
            subject = _dailyTestSubject.value,
            topic = _dailyTestTopic.value,
            totalQuestions = questions.size,
            score = score,
            percentage = percentage,
            languageCode = language.code,
            weakPointsJson = GuruTaiRepository.toJsonArray(weakPoints.distinct().take(6)),
            breakdownJson = DailyTestAnswerRecord.toJson(records)
        )
        _lastSavedAttempt.value = previewAttempt

        if (!profileSnapshot.isPlaceholder) {
            viewModelScope.launch {
                val saved = repository.recordTestAttempt(
                    studentId = profileSnapshot.id,
                    subject = _dailyTestSubject.value,
                    topic = _dailyTestTopic.value,
                    totalQuestions = questions.size,
                    score = score,
                    languageCode = language.code,
                    weakPoints = weakPoints,
                    breakdown = records
                )
                _lastSavedAttempt.value = saved
                repository.recordQuizResult(
                    studentId = profileSnapshot.id,
                    subject = _dailyTestSubject.value,
                    score = score,
                    total = questions.size,
                    weakTopicNote = weakPoints.distinct().take(3).joinToString(", ")
                )
            }
        }

        val feedback = when (language) {
            SpeakLanguage.HINDI -> "शाबाश! तुम्हें ${questions.size} में से $score अंक यानी $percentage प्रतिशत मिले। परिणाम सेव हो गया है।"
            SpeakLanguage.ENGLISH -> "Great work! You scored $score out of ${questions.size}, which is $percentage percent. Your result has been saved."
            SpeakLanguage.MARATHI -> "शाब्बास! तुला ${questions.size} पैकी $score गुण म्हणजे $percentage टक्के मिळाले! हा निकाल पालक रिपोर्टमध्ये कायमचा जतन झाला आहे."
        }
        voiceController.speak(feedback, language)
    }

    fun clearLastTestAttempt() {
        _lastSavedAttempt.value = null
    }

    // --- Parent PIN ---
    fun getParentPin(): String = prefs.getString(KEY_PARENT_PIN, "1234") ?: "1234"

    fun setParentPin(newPin: String) {
        if (newPin.length == 4 && newPin.all { it.isDigit() }) {
            prefs.edit().putString(KEY_PARENT_PIN, newPin).apply()
        }
    }

    // --- Firebase AI Logic Connection Check (No API Key Required) ---
    fun testAiConnection() {
        if (_isTestingAi.value) return
        _isTestingAi.value = true
        _aiTestMessage.value = null
        viewModelScope.launch {
            try {
                val res = aiService.testAiConnection()
                _aiTestMessage.value = res.fold(
                    onSuccess = {
                        _aiConnectionStatusLabel.value = "ऑनलाइन Gemini कनेक्शन यशस्वी ✅"
                        it
                    },
                    onFailure = { err ->
                        _aiConnectionStatusLabel.value = "कनेक्शन तपासणीत अडचण आली"
                        "कनेक्शन अयशस्वी: ${err.message ?: "कृपया इंटरनेट कनेक्शन तपासा."}"
                    }
                )
            } finally {
                _isTestingAi.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }

    companion object {
        internal fun todayDayOfWeekMon1ToSun7(): Int {
            return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
        }

        private fun defaultGreetingFor(profile: StudentProfile): String = when {
            profile.isPlaceholder ->
                "नमस्कार! MY AI TEACHER वर्गात स्वागत. वरच्या '+ विद्यार्थी' बटणावर टॅप करून मुलाचे नाव व वर्ग जोडा!"
            !profile.isYoungKidMode ->
                "नमस्कार ${profile.displayNameMr}! MY AI TEACHER वर्गात स्वागत. आज ${profile.gradeMr} चा कोणता विषय शिकायचा? मला विचार किंवा खालील बटण दाब!"
            else ->
                "अरे वाह ${profile.displayNameMr}! MY AI TEACHER वर्गात स्वागत. आज ${profile.gradeMr} चे नवीन शब्द आणि मजेदार खेळ शिकूया!"
        }

        private fun defaultFollowUpFor(profile: StudentProfile): String = when {
            profile.isPlaceholder ->
                "विद्यार्थी जोडल्यावर अभ्यास प्रगती, तारे आणि वेळापत्रक स्वतंत्रपणे जतन होईल."
            !profile.isYoungKidMode ->
                "आज आपण सूर्यमाला शिकायची की शिवरायांची गोष्ट ऐकायची?"
            else ->
                "Mango म्हणजे काय? सांग बाळा!"
        }

        private fun welcomeMediaFor(profile: StudentProfile): SmartTvMedia = when {
            profile.isPlaceholder -> SmartTvMedia(
                visualType = SmartTvVisualType.LESSON_SUMMARY,
                titleEn = "Welcome to MY AI TEACHER",
                titleMr = "MY AI TEACHER वर्गात स्वागत",
                subtitle = "वरच्या '+ विद्यार्थी' बटणावर टॅप करून मुलाचे नाव व वर्ग जोडा!",
                visualKeyword = "classroom",
                emojiIcon = "🎓",
                bulletPoints = listOf(
                    "अमर्याद विद्यार्थी व वर्ग जोडा",
                    "PDF किंवा फोटो अपलोड करून शिका",
                    "मराठी, हिंदी आणि इंग्रजी आवाज"
                ),
                backgroundTheme = TopicBackgroundTheme.CLASSROOM_WARM,
                stageSteps = listOf("प्रश्न विचारा", "टीव्ही पहा", "मराठीत शिका", "तारे मिळवा")
            )
            !profile.isYoungKidMode -> SmartTvMedia(
                visualType = SmartTvVisualType.HISTORY_SHIVAJI_FORT,
                titleEn = "Chhatrapati Shivaji Maharaj",
                titleMr = "स्वराज्य व रायगड किल्ला",
                subtitle = "${profile.gradeMr} — सूर्यमाला, विज्ञान, गणित आणि इतिहास स्मार्ट टीव्हीवर शिका!",
                visualKeyword = "raigad fort",
                emojiIcon = "🏰",
                bulletPoints = listOf(
                    "सोम: English + गणित (५० मि)",
                    "मंगळ: विज्ञान + मराठी व्याकरण",
                    "बुध: इतिहास + हिंदी वाचन"
                ),
                backgroundTheme = TopicBackgroundTheme.HISTORY_FORT,
                stageSteps = listOf("शिवनेरी", "स्वराज्य", "रायगड", "राज्याभिषेक")
            )
            else -> SmartTvMedia(
                visualType = SmartTvVisualType.FLASHCARD,
                titleEn = "Mango",
                titleMr = "आंबा",
                subtitle = "उच्चार: मॅन्गो • Sweet Yellow Fruit!",
                visualKeyword = "mango",
                emojiIcon = "🥭",
                bulletPoints = listOf(
                    "कालची उजळणी: Mango = आंबा",
                    "रंग: Yellow (पिवळा)"
                ),
                backgroundTheme = TopicBackgroundTheme.FLASHCARD_PLAY,
                stageSteps = listOf("चित्र बघा", "शब्द ऐका", "बोला", "लक्षात ठेवा")
            )
        }
    }
}
