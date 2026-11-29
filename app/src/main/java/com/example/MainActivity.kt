package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.AppPreferences
import com.example.core.AppStrings
import com.example.core.UserPrefs
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AietRepository
import com.example.data.UserRole
import com.example.ui.screens.AdminAndTeacherConsoleScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AssignmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.CourseCatalogScreen
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MyLearningScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnlineExaminationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.VideoLearningScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.AietTheme
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.AietViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object AietRoutes {
    const val HOME = "home"
    const val CATALOG = "catalog?categoryId={categoryId}"
    const val LEARNING = "learning"
    const val AI_TUTOR = "ai_tutor"
    const val PROFILE = "profile"
    const val STUDIO = "studio"
    const val ADMIN = "admin"
    const val COURSE_DETAIL = "course/{courseId}"
    const val VIDEO_PLAYER = "video/{courseId}"
    const val MATERIALS = "materials"
    const val EXAMS = "exams?courseId={courseId}"
    const val ASSIGNMENTS = "assignments?courseId={courseId}"
    const val CERTIFICATES = "certificates"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"

    fun catalog(categoryId: String? = null): String =
        if (categoryId.isNullOrBlank()) "catalog" else "catalog?categoryId=$categoryId"

    fun courseDetail(courseId: String): String = "course/$courseId"
    fun videoPlayer(courseId: String): String = "video/$courseId"
    fun exams(courseId: String? = null): String =
        if (courseId.isNullOrBlank()) "exams" else "exams?courseId=$courseId"

    fun assignments(courseId: String? = null): String =
        if (courseId.isNullOrBlank()) "assignments" else "assignments?courseId=$courseId"
}

private data class NavTabItem(
    val route: String,
    val matchPrefix: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            val context = LocalContext.current
            val appPrefs = remember(context) { AppPreferences(context.applicationContext) }
            val prefs by appPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            var showSplash by rememberSaveable { mutableStateOf(true) }
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            AietTheme(darkTheme = prefs.darkMode) {
                when {
                    showSplash -> {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                    !prefs.onboardingCompleted -> {
                        OnboardingScreen(
                            onComplete = {
                                scope.launch { appPrefs.setOnboardingCompleted(true) }
                            }
                        )
                    }
                    currentUser == null -> {
                        AuthScreen(onAuthSuccess = { /* authStateFlow automatically transitions */ })
                    }
                    else -> {
                        val uid = currentUser!!.uid
                        key(uid) {
                            AuthenticatedAietApp(
                                currentUserId = uid,
                                prefs = prefs,
                                onToggleDarkMode = { enabled ->
                                    scope.launch { appPrefs.setDarkMode(enabled) }
                                },
                                onChangeLanguage = { code ->
                                    scope.launch { appPrefs.setLanguage(code) }
                                },
                                onToggleNotifications = { enabled ->
                                    scope.launch { appPrefs.setNotificationsEnabled(enabled) }
                                },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAietApp(
    currentUserId: String,
    prefs: UserPrefs,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val aietViewModel: AietViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    ?: error("Application context unavailable for AietViewModel")
                AietViewModel(
                    repository = AietRepository(app),
                    currentUserId = currentUserId
                )
            }
        }
    )
    val aiViewModel: AiAssistantViewModel = viewModel(key = "ai_$currentUserId")

    val profile by aietViewModel.userProfile.collectAsStateWithLifecycle()
    val resolvedRole by aietViewModel.resolvedRole.collectAsStateWithLifecycle()
    val activeWorkspace by aietViewModel.activeWorkspace.collectAsStateWithLifecycle()
    val categories by aietViewModel.categories.collectAsStateWithLifecycle()
    val courses by aietViewModel.courses.collectAsStateWithLifecycle()
    val lessons by aietViewModel.lessons.collectAsStateWithLifecycle()
    val materials by aietViewModel.materials.collectAsStateWithLifecycle()
    val assignments by aietViewModel.assignments.collectAsStateWithLifecycle()
    val submissions by aietViewModel.submissions.collectAsStateWithLifecycle()
    val examQuestions by aietViewModel.examQuestions.collectAsStateWithLifecycle()
    val examResults by aietViewModel.examResults.collectAsStateWithLifecycle()
    val enrollments by aietViewModel.enrollments.collectAsStateWithLifecycle()
    val certificates by aietViewModel.certificates.collectAsStateWithLifecycle()
    val payments by aietViewModel.payments.collectAsStateWithLifecycle()
    val announcements by aietViewModel.announcements.collectAsStateWithLifecycle()
    val messages by aietViewModel.messages.collectAsStateWithLifecycle()
    val allUsers by aietViewModel.allUsers.collectAsStateWithLifecycle()
    val instituteSettings by aietViewModel.instituteSettings.collectAsStateWithLifecycle()
    val certVerifyState by aietViewModel.certVerifyState.collectAsStateWithLifecycle()
    val isBusy by aietViewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMessage by aietViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val errorBanner by aietViewModel.errorBanner.collectAsStateWithLifecycle()

    val myEnrollments = remember(enrollments, currentUserId) {
        enrollments.filter { it.userId == currentUserId }
    }
    val mySubmissions = remember(submissions, currentUserId) {
        submissions.filter { it.userId == currentUserId }
    }
    val myExamResults = remember(examResults, currentUserId) {
        examResults.filter { it.userId == currentUserId }
    }
    val myCertificates = remember(certificates, currentUserId) {
        certificates.filter { it.userId == currentUserId }
    }
    val myMessages = remember(messages, currentUserId) {
        messages.filter { it.studentId == currentUserId }
    }

    val effectiveRole = resolvedRole ?: UserRole.STUDENT
    val lang = prefs.language

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            aietViewModel.clearSnackbar()
        }
    }

    val navTabs = remember(activeWorkspace, lang) {
        when (activeWorkspace) {
            UserRole.ADMIN -> listOf(
                NavTabItem(AietRoutes.HOME, "home", AppStrings.navHome(lang), Icons.Default.Home, "nav_home"),
                NavTabItem(AietRoutes.ADMIN, "admin", AppStrings.navAdmin(lang), Icons.Default.AdminPanelSettings, "nav_admin"),
                NavTabItem(AietRoutes.catalog(), "catalog", AppStrings.navCatalog(lang), Icons.Default.Explore, "nav_catalog"),
                NavTabItem(AietRoutes.AI_TUTOR, "ai_tutor", AppStrings.navAiTutor(lang), Icons.Default.AutoAwesome, "nav_ai"),
                NavTabItem(AietRoutes.PROFILE, "profile", AppStrings.navProfile(lang), Icons.Default.Person, "nav_profile")
            )
            UserRole.TEACHER -> listOf(
                NavTabItem(AietRoutes.HOME, "home", AppStrings.navHome(lang), Icons.Default.Home, "nav_home"),
                NavTabItem(AietRoutes.STUDIO, "studio", AppStrings.navStudio(lang), Icons.Default.Workspaces, "nav_studio"),
                NavTabItem(AietRoutes.catalog(), "catalog", AppStrings.navCatalog(lang), Icons.Default.Explore, "nav_catalog"),
                NavTabItem(AietRoutes.AI_TUTOR, "ai_tutor", AppStrings.navAiTutor(lang), Icons.Default.AutoAwesome, "nav_ai"),
                NavTabItem(AietRoutes.PROFILE, "profile", AppStrings.navProfile(lang), Icons.Default.Person, "nav_profile")
            )
            UserRole.STUDENT -> listOf(
                NavTabItem(AietRoutes.HOME, "home", AppStrings.navHome(lang), Icons.Default.Home, "nav_home"),
                NavTabItem(AietRoutes.catalog(), "catalog", AppStrings.navCatalog(lang), Icons.Default.Explore, "nav_catalog"),
                NavTabItem(AietRoutes.LEARNING, "learning", AppStrings.navLearning(lang), Icons.Default.School, "nav_learning"),
                NavTabItem(AietRoutes.AI_TUTOR, "ai_tutor", AppStrings.navAiTutor(lang), Icons.Default.AutoAwesome, "nav_ai"),
                NavTabItem(AietRoutes.PROFILE, "profile", AppStrings.navProfile(lang), Icons.Default.Person, "nav_profile")
            )
        }
    }

    val isTopLevelRoute = currentRoute == null || navTabs.any { tab ->
        currentRoute == tab.route || currentRoute.startsWith(tab.matchPrefix)
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = isTopLevelRoute && maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentRoute?.startsWith(tab.matchPrefix) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = if (isTopLevelRoute) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (isTopLevelRoute && !useNavRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            navTabs.forEach { tab ->
                                val selected = currentRoute?.startsWith(tab.matchPrefix) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (errorBanner != null && isTopLevelRoute) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = errorBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { aietViewModel.clearErrorBanner() }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Dismiss error",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = AietRoutes.HOME
                        ) {
                            composable(AietRoutes.HOME) {
                                HomeDashboardScreen(
                                    lang = lang,
                                    profile = profile,
                                    resolvedRole = effectiveRole,
                                    activeWorkspace = activeWorkspace,
                                    categories = categories,
                                    courses = courses,
                                    myEnrollments = myEnrollments,
                                    announcements = announcements,
                                    isBusy = isBusy,
                                    onSwitchWorkspace = { target ->
                                        aietViewModel.switchWorkspace(target)
                                        when (target) {
                                            UserRole.ADMIN -> navigateTopTab(AietRoutes.ADMIN)
                                            UserRole.TEACHER -> navigateTopTab(AietRoutes.STUDIO)
                                            UserRole.STUDENT -> navigateTopTab(AietRoutes.HOME)
                                        }
                                    },
                                    onSeedCurriculum = { aietViewModel.seedOfficialCurriculum() },
                                    onOpenCourse = { courseId ->
                                        navController.navigate(AietRoutes.courseDetail(courseId))
                                    },
                                    onOpenCategory = { catId ->
                                        navController.navigate(AietRoutes.catalog(catId))
                                    },
                                    onOpenVideoPlayer = { courseId ->
                                        navController.navigate(AietRoutes.videoPlayer(courseId))
                                    },
                                    onOpenMaterials = {
                                        navController.navigate(AietRoutes.MATERIALS)
                                    },
                                    onOpenExams = {
                                        navController.navigate(AietRoutes.exams())
                                    },
                                    onOpenAssignments = {
                                        navController.navigate(AietRoutes.assignments())
                                    },
                                    onOpenCertificates = {
                                        navController.navigate(AietRoutes.CERTIFICATES)
                                    },
                                    onOpenNotifications = {
                                        navController.navigate(AietRoutes.NOTIFICATIONS)
                                    },
                                    onOpenAiTutor = {
                                        navigateTopTab(AietRoutes.AI_TUTOR)
                                    },
                                    onOpenCatalog = {
                                        navigateTopTab(AietRoutes.catalog())
                                    }
                                )
                            }

                            composable(
                                route = AietRoutes.CATALOG,
                                arguments = listOf(
                                    navArgument("categoryId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val categoryId = entry.arguments?.getString("categoryId")
                                CourseCatalogScreen(
                                    lang = lang,
                                    initialCategoryId = categoryId,
                                    categories = categories,
                                    courses = courses,
                                    myEnrollments = myEnrollments,
                                    onOpenCourse = { courseId ->
                                        navController.navigate(AietRoutes.courseDetail(courseId))
                                    }
                                )
                            }

                            composable(AietRoutes.LEARNING) {
                                MyLearningScreen(
                                    lang = lang,
                                    enrollments = myEnrollments,
                                    courses = courses,
                                    onOpenVideoPlayer = { courseId ->
                                        navController.navigate(AietRoutes.videoPlayer(courseId))
                                    },
                                    onOpenCourse = { courseId ->
                                        navController.navigate(AietRoutes.courseDetail(courseId))
                                    },
                                    onClaimCertificate = { course ->
                                        aietViewModel.claimCertificate(course)
                                    },
                                    onBrowseCatalog = {
                                        navigateTopTab(AietRoutes.catalog())
                                    }
                                )
                            }

                            composable(AietRoutes.AI_TUTOR) {
                                AiAssistantScreen(viewModel = aiViewModel)
                            }

                            composable(AietRoutes.PROFILE) {
                                StudentProfileScreen(
                                    lang = lang,
                                    profile = profile,
                                    resolvedRole = effectiveRole,
                                    myEnrollments = myEnrollments,
                                    myResults = myExamResults,
                                    myCertificates = myCertificates,
                                    onSaveProfile = { name, phone, bio, prefLang ->
                                        aietViewModel.updateProfile(name, phone, bio, prefLang)
                                    },
                                    onOpenCertificates = {
                                        navController.navigate(AietRoutes.CERTIFICATES)
                                    },
                                    onOpenSettings = {
                                        navController.navigate(AietRoutes.SETTINGS)
                                    },
                                    onOpenMyLearning = {
                                        navigateTopTab(AietRoutes.LEARNING)
                                    }
                                )
                            }

                            composable(AietRoutes.STUDIO) {
                                AdminAndTeacherConsoleScreen(
                                    isAdminMode = false,
                                    viewModel = aietViewModel,
                                    categories = categories,
                                    courses = courses,
                                    users = allUsers,
                                    enrollments = enrollments,
                                    submissions = submissions,
                                    examResults = examResults,
                                    certificates = certificates,
                                    payments = payments,
                                    messages = messages,
                                    instituteSettings = instituteSettings,
                                    isBusy = isBusy
                                )
                            }

                            composable(AietRoutes.ADMIN) {
                                AdminAndTeacherConsoleScreen(
                                    isAdminMode = true,
                                    viewModel = aietViewModel,
                                    categories = categories,
                                    courses = courses,
                                    users = allUsers,
                                    enrollments = enrollments,
                                    submissions = submissions,
                                    examResults = examResults,
                                    certificates = certificates,
                                    payments = payments,
                                    messages = messages,
                                    instituteSettings = instituteSettings,
                                    isBusy = isBusy
                                )
                            }

                            composable(
                                route = AietRoutes.COURSE_DETAIL,
                                arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                            ) { entry ->
                                val courseId = entry.arguments?.getString("courseId").orEmpty()
                                val course = courses.firstOrNull { it.id == courseId }
                                val enrollment = myEnrollments.firstOrNull { it.courseId == courseId }
                                CourseDetailScreen(
                                    course = course,
                                    lessons = lessons,
                                    enrollment = enrollment,
                                    messages = myMessages,
                                    currentUserId = currentUserId,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onEnroll = { targetCourse, paymentMethod ->
                                        aietViewModel.enrollInCourse(targetCourse, paymentMethod)
                                    },
                                    onOpenVideoPlayer = { cid ->
                                        navController.navigate(AietRoutes.videoPlayer(cid))
                                    },
                                    onOpenExams = { cid ->
                                        navController.navigate(AietRoutes.exams(cid))
                                    },
                                    onOpenAssignments = { cid ->
                                        navController.navigate(AietRoutes.assignments(cid))
                                    },
                                    onSendQuestion = { targetCourse, question ->
                                        aietViewModel.sendMessage(targetCourse, currentUserId, question)
                                    }
                                )
                            }

                            composable(
                                route = AietRoutes.VIDEO_PLAYER,
                                arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                            ) { entry ->
                                val courseId = entry.arguments?.getString("courseId").orEmpty()
                                val course = courses.firstOrNull { it.id == courseId }
                                val courseLessons = remember(lessons, courseId) {
                                    lessons.filter { it.courseId == courseId }
                                }
                                val enrollment = myEnrollments.firstOrNull { it.courseId == courseId }
                                VideoLearningScreen(
                                    course = course,
                                    courseLessons = courseLessons,
                                    enrollment = enrollment,
                                    onBack = { navController.popBackStack() },
                                    onToggleComplete = { enr, lessonId ->
                                        aietViewModel.toggleLessonCompletion(enr, lessonId)
                                    }
                                )
                            }

                            composable(AietRoutes.MATERIALS) {
                                StudyMaterialsScreen(
                                    materials = materials,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = AietRoutes.EXAMS,
                                arguments = listOf(
                                    navArgument("courseId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val courseId = entry.arguments?.getString("courseId")
                                OnlineExaminationScreen(
                                    initialCourseId = courseId,
                                    courses = courses,
                                    allQuestions = examQuestions,
                                    myResults = myExamResults,
                                    onBack = { navController.popBackStack() },
                                    onRecordResult = { course, totalQ, correctQ, durationSec, onRecorded ->
                                        aietViewModel.recordExamAttempt(course, totalQ, correctQ, durationSec, onRecorded)
                                    },
                                    onClaimCertificate = { course, grade ->
                                        aietViewModel.claimCertificate(course, grade)
                                    }
                                )
                            }

                            composable(
                                route = AietRoutes.ASSIGNMENTS,
                                arguments = listOf(
                                    navArgument("courseId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val courseId = entry.arguments?.getString("courseId")
                                AssignmentsScreen(
                                    initialCourseId = courseId,
                                    assignments = assignments,
                                    mySubmissions = mySubmissions,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onSubmitAssignment = { assignment, answer, fileName, fileUri ->
                                        aietViewModel.submitAssignment(assignment, answer, fileName, fileUri)
                                    }
                                )
                            }

                            composable(AietRoutes.CERTIFICATES) {
                                CertificatesScreen(
                                    certificates = myCertificates,
                                    verifyState = certVerifyState,
                                    onBack = { navController.popBackStack() },
                                    onVerifyCode = { code ->
                                        aietViewModel.verifyCertificate(code)
                                    }
                                )
                            }

                            composable(AietRoutes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    announcements = announcements,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AietRoutes.SETTINGS) {
                                SettingsScreen(
                                    prefs = prefs,
                                    instituteSettings = instituteSettings,
                                    onBack = { navController.popBackStack() },
                                    onToggleDarkMode = onToggleDarkMode,
                                    onChangeLanguage = onChangeLanguage,
                                    onToggleNotifications = onToggleNotifications,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
