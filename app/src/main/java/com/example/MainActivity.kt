package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.AcademyCatalog
import com.example.data.model.Course
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AcademyRepository
import com.example.data.repository.ErpFinanceAndAcademicRepo
import com.example.data.repository.ErpRepository
import com.example.data.repository.LearningRepository
import com.example.ui.components.AcademyLoadingState
import com.example.ui.components.BrandWordmarkHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.erp.admin.AdminErpPortalScreen
import com.example.ui.screens.erp.parent.ParentErpPortalScreen
import com.example.ui.screens.erp.student.StudentErpPortalScreen
import com.example.ui.screens.erp.teacher.TeacherErpPortalScreen
import com.example.ui.screens.public.AboutScreen
import com.example.ui.screens.public.AdmissionScreen
import com.example.ui.screens.public.ContactScreen
import com.example.ui.screens.public.CourseDetailScreen
import com.example.ui.screens.public.CoursesScreen
import com.example.ui.screens.public.HomeScreen
import com.example.ui.screens.public.MethodologyScreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MentorAcademyTheme
import com.example.ui.theme.NavyPrimary
import com.example.viewmodel.ErpViewModel
import com.example.viewmodel.PortalViewModel
import com.example.viewmodel.PublicPortalViewModel
import com.example.viewmodel.PublicTab
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MentorAcademyTheme {
                MentorAcademyRoot()
            }
        }
    }
}

private fun brochureCoursesFallback(): List<Course> =
    AcademyCatalog.CORE_COURSES.map { seed ->
        Course(
            id = seed.id,
            title = seed.title,
            code = seed.code,
            category = seed.category,
            summary = seed.summary,
            description = seed.description,
            topics = seed.topics,
            level = seed.level,
            durationLabel = seed.durationLabel,
            published = true,
            teacherName = "Mentor Academy Faculty"
        )
    }

@Composable
private fun MentorAcademyRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val publicVm: PublicPortalViewModel = viewModel()

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var showAuthScreen by remember { mutableStateOf(false) }
    var authHint by remember { mutableStateOf("Sign in with Google to access your Mentor Academy portal.") }
    var pendingActionAfterAuth by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val user = currentUser
    if (showAuthScreen && user == null) {
        BackHandler { showAuthScreen = false; pendingActionAfterAuth = null }
        AuthGateScreen(
            contextHint = authHint,
            onBack = { showAuthScreen = false; pendingActionAfterAuth = null },
            onAuthSuccess = {
                showAuthScreen = false
                if (pendingActionAfterAuth == null) {
                    publicVm.openPortal()
                }
            }
        )
        return
    }

    if (user == null) {
        MentorAcademyShell(
            publicVm = publicVm,
            portalVm = null,
            erpVm = null,
            userProfile = null,
            pendingActionAfterAuth = null,
            onConsumePendingAction = {},
            onRequestSignIn = { hint, afterAction ->
                authHint = hint
                pendingActionAfterAuth = afterAction
                showAuthScreen = true
            },
            onSignOut = {}
        )
    } else {
        key(user.uid) {
            val portalVm: PortalViewModel = viewModel(
                key = "portal_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PortalViewModel(
                            academyRepo = AcademyRepository(db),
                            learningRepo = LearningRepository(db),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            val erpVm: ErpViewModel = viewModel(
                key = "erp_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val erpRepo = ErpRepository(db)
                        ErpViewModel(
                            academyRepo = AcademyRepository(db),
                            erpRepo = erpRepo,
                            opsRepo = ErpFinanceAndAcademicRepo(erpRepo),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            val profileState by portalVm.profileState.collectAsStateWithLifecycle()
            val profile = (profileState as? UiState.Success)?.data

            MentorAcademyShell(
                publicVm = publicVm,
                portalVm = portalVm,
                erpVm = erpVm,
                userProfile = profile,
                pendingActionAfterAuth = pendingActionAfterAuth,
                onConsumePendingAction = { pendingActionAfterAuth = null },
                onRequestSignIn = { _, _ -> publicVm.openPortal() },
                onSignOut = {
                    publicVm.closePortal()
                    signOutUser(credentialManager, scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MentorAcademyShell(
    publicVm: PublicPortalViewModel,
    portalVm: PortalViewModel?,
    erpVm: ErpViewModel?,
    userProfile: UserProfile?,
    pendingActionAfterAuth: String?,
    onConsumePendingAction: () -> Unit,
    onRequestSignIn: (String, String?) -> Unit,
    onSignOut: () -> Unit
) {
    val selectedTab by publicVm.selectedTab.collectAsStateWithLifecycle()
    val selectedCourseId by publicVm.selectedCourseId.collectAsStateWithLifecycle()
    val showContact by publicVm.showContactPage.collectAsStateWithLifecycle()
    val showPortal by publicVm.showPortal.collectAsStateWithLifecycle()
    val admissionDraft by publicVm.admissionDraft.collectAsStateWithLifecycle()
    val lastAdmissionRef by publicVm.lastAdmissionRef.collectAsStateWithLifecycle()
    val contactDraft by publicVm.contactDraft.collectAsStateWithLifecycle()

    val isBusy = (portalVm?.isBusy?.collectAsStateWithLifecycle()?.value ?: false) ||
        (erpVm?.isErpBusy?.collectAsStateWithLifecycle()?.value ?: false)
    val statusMessage = erpVm?.erpMessage?.collectAsStateWithLifecycle()?.value
        ?: portalVm?.statusMessage?.collectAsStateWithLifecycle()?.value

    // Resolve published courses from Firestore when authenticated, fallback to official curriculum brochure
    val publishedCoursesState = portalVm?.publishedCoursesState?.collectAsStateWithLifecycle()?.value
    val publicCourses = remember(publishedCoursesState) {
        val live = (publishedCoursesState as? UiState.Success)?.data
        if (!live.isNullOrEmpty()) live else brochureCoursesFallback()
    }

    val ownAdmissionsState = portalVm?.admissionsState?.collectAsStateWithLifecycle()?.value
    val myAdmissions = remember(ownAdmissionsState, userProfile) {
        val list = (ownAdmissionsState as? UiState.Success)?.data ?: emptyList()
        if (userProfile?.parsedRole == UserRole.ADMIN) {
            list.filter { it.applicantUserId == userProfile.userId }
        } else {
            list
        }
    }

    // Complete deferred Admission or Contact submit right after Google Sign-In
    LaunchedEffect(portalVm, pendingActionAfterAuth) {
        if (portalVm != null && pendingActionAfterAuth != null) {
            when (pendingActionAfterAuth) {
                "submit_admission" -> {
                    onConsumePendingAction()
                    portalVm.submitAdmission(admissionDraft) { ref ->
                        publicVm.setAdmissionSubmittedRef(ref)
                    }
                }
                "submit_inquiry" -> {
                    onConsumePendingAction()
                    portalVm.submitInquiry(contactDraft) {
                        publicVm.clearContactDraft()
                    }
                }
                else -> onConsumePendingAction()
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(shadowElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    title = {
                        BrandWordmarkHeader(
                            subtitle = if (showPortal) {
                                when (userProfile?.parsedRole) {
                                    UserRole.ADMIN -> "ADMIN ERP"
                                    UserRole.TEACHER -> "TEACHER PORTAL"
                                    UserRole.PARENT -> "PARENT PORTAL"
                                    else -> "STUDENT PORTAL"
                                }
                            } else {
                                "ACADEMY"
                            }
                        )
                    },
                    actions = {
                        if (portalVm == null) {
                            TextButton(
                                onClick = {
                                    onRequestSignIn("Sign in to open your Student, Teacher, or Admin dashboard.", null)
                                },
                                modifier = Modifier.testTag("topbar_login_button")
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = "Login", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    " Login",
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            if (showPortal) {
                                IconButton(
                                    onClick = { publicVm.closePortal() },
                                    modifier = Modifier.testTag("switch_to_public_button")
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = "Public Academy Home", tint = NavyPrimary)
                                }
                                IconButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                TextButton(
                                    onClick = { publicVm.openPortal() },
                                    modifier = Modifier.testTag("open_portal_button")
                                ) {
                                    Icon(Icons.Rounded.Dashboard, contentDescription = "Dashboard", tint = GoldDark, modifier = Modifier.size(18.dp))
                                    Text(" Portal", color = NavyPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!showPortal) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    PublicTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            PublicTab.HOME -> Icons.Rounded.Home
                            PublicTab.COURSES -> Icons.AutoMirrored.Rounded.MenuBook
                            PublicTab.METHOD -> Icons.Rounded.Psychology
                            PublicTab.ADMIT -> Icons.Rounded.HowToReg
                            PublicTab.MORE -> Icons.Rounded.Info
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { publicVm.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NavyPrimary,
                                selectedTextColor = NavyPrimary,
                                indicatorColor = GoldSoft,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
            if (statusMessage != null && portalVm != null) {
                FeedbackBanner(
                    isSuccess = statusMessage.first,
                    message = statusMessage.second,
                    onDismiss = {
                        erpVm?.clearMessage()
                        portalVm.clearMessage()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (showPortal && portalVm != null && erpVm != null) {
                    BackHandler { publicVm.closePortal() }
                    RoleDashboardHost(portalVm = portalVm, erpVm = erpVm)
                } else if (selectedCourseId != null) {
                    val course = publicCourses.firstOrNull { it.id == selectedCourseId }
                        ?: publicCourses.first()
                    CourseDetailScreen(
                        course = course,
                        onBack = { publicVm.closeCourse() },
                        onApplyForCourse = { c ->
                            publicVm.openAdmissionForCourse(c.id, c.title)
                        }
                    )
                } else if (showContact) {
                    ContactScreen(
                        draft = contactDraft,
                        isSignedIn = portalVm != null,
                        isBusy = isBusy,
                        onDraftChange = { publicVm.updateContactDraft(it) },
                        onRequestSignIn = {
                            onRequestSignIn(
                                "Sign in with Google to save your inquiry securely.",
                                "submit_inquiry"
                            )
                        },
                        onSubmit = {
                            portalVm?.submitInquiry(contactDraft) {
                                publicVm.clearContactDraft()
                            }
                        },
                        onBack = { publicVm.closeContact() }
                    )
                } else {
                    when (selectedTab) {
                        PublicTab.HOME -> HomeScreen(
                            courses = publicCourses,
                            isSignedIn = portalVm != null,
                            userRoleLabel = when (userProfile?.parsedRole) {
                                UserRole.ADMIN -> "Admin ERP"
                                UserRole.TEACHER -> "Teacher Portal"
                                UserRole.PARENT -> "Parent Portal"
                                UserRole.STUDENT -> "My Portal"
                                null -> null
                            },
                            onExploreCourses = { publicVm.selectTab(PublicTab.COURSES) },
                            onOpenLoginOrPortal = {
                                if (portalVm == null) {
                                    onRequestSignIn("Sign in to access your Mentor Academy portal.", null)
                                } else {
                                    publicVm.openPortal()
                                }
                            },
                            onOpenAdmission = { publicVm.selectTab(PublicTab.ADMIT) },
                            onOpenMethodology = { publicVm.selectTab(PublicTab.METHOD) },
                            onOpenContact = { publicVm.openContact() },
                            onOpenCourse = { publicVm.openCourse(it) }
                        )

                        PublicTab.COURSES -> CoursesScreen(
                            courses = publicCourses,
                            onSelectCourse = { publicVm.openCourse(it) }
                        )

                        PublicTab.METHOD -> MethodologyScreen()

                        PublicTab.ADMIT -> AdmissionScreen(
                            courses = publicCourses,
                            draft = admissionDraft,
                            lastSubmittedRef = lastAdmissionRef,
                            myAdmissions = myAdmissions,
                            isSignedIn = portalVm != null,
                            isBusy = isBusy,
                            onDraftChange = { publicVm.updateAdmissionDraft(it) },
                            onRequestSignIn = {
                                onRequestSignIn(
                                    "Sign in with Google to submit your admission application and receive a tracking number.",
                                    "submit_admission"
                                )
                            },
                            onSubmit = {
                                portalVm?.submitAdmission(admissionDraft) { ref ->
                                    publicVm.setAdmissionSubmittedRef(ref)
                                }
                            },
                            onStartAnother = { publicVm.setAdmissionSubmittedRef(null) }
                        )

                        PublicTab.MORE -> AboutScreen(
                            onOpenContact = { publicVm.openContact() },
                            onOpenAdmission = { publicVm.selectTab(PublicTab.ADMIT) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleDashboardHost(portalVm: PortalViewModel, erpVm: ErpViewModel) {
    val profileState by portalVm.profileState.collectAsStateWithLifecycle()
    val coursesState by portalVm.coursesState.collectAsStateWithLifecycle()
    val enrollmentsState by portalVm.enrollmentsState.collectAsStateWithLifecycle()
    val lessonsState by portalVm.lessonsState.collectAsStateWithLifecycle()
    val resourcesState by portalVm.resourcesState.collectAsStateWithLifecycle()
    val completionsState by portalVm.completionsState.collectAsStateWithLifecycle()
    val assignmentsState by portalVm.assignmentsState.collectAsStateWithLifecycle()
    val submissionsState by portalVm.submissionsState.collectAsStateWithLifecycle()
    val quizzesState by portalVm.quizzesState.collectAsStateWithLifecycle()
    val questionsState by portalVm.questionsState.collectAsStateWithLifecycle()
    val attemptsState by portalVm.attemptsState.collectAsStateWithLifecycle()
    val announcementsState by portalVm.announcementsState.collectAsStateWithLifecycle()
    val notificationsState by portalVm.notificationsState.collectAsStateWithLifecycle()
    val admissionsState by portalVm.admissionsState.collectAsStateWithLifecycle()
    val inquiriesState by portalVm.inquiriesState.collectAsStateWithLifecycle()
    val usersState by portalVm.allProfilesState.collectAsStateWithLifecycle()
    val teachersState by portalVm.allTeachersState.collectAsStateWithLifecycle()

    when (val state = profileState) {
        is UiState.Loading -> AcademyLoadingState("Preparing your role-based dashboard...")
        is UiState.Error -> EmptyStateCard(
            title = "Unable to load profile",
            description = state.message
        )
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                AcademyLoadingState("Setting up your account...")
                return
            }
            if (!profile.active) {
                EmptyStateCard(
                    title = "Account Deactivated",
                    description = "Your Mentor Academy account is currently inactive. Please contact administration."
                )
                return
            }

            val courses = (coursesState as? UiState.Success)?.data ?: emptyList()
            val enrollments = (enrollmentsState as? UiState.Success)?.data ?: emptyList()
            val lessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
            val resources = (resourcesState as? UiState.Success)?.data ?: emptyList()
            val completions = (completionsState as? UiState.Success)?.data ?: emptyList()
            val assignments = (assignmentsState as? UiState.Success)?.data ?: emptyList()
            val submissions = (submissionsState as? UiState.Success)?.data ?: emptyList()
            val quizzes = (quizzesState as? UiState.Success)?.data ?: emptyList()
            val questions = (questionsState as? UiState.Success)?.data ?: emptyList()
            val attempts = (attemptsState as? UiState.Success)?.data ?: emptyList()
            val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
            val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
            val admissions = (admissionsState as? UiState.Success)?.data ?: emptyList()
            val inquiries = (inquiriesState as? UiState.Success)?.data ?: emptyList()
            val users = (usersState as? UiState.Success)?.data ?: emptyList()
            val teachers = (teachersState as? UiState.Success)?.data ?: emptyList()

            when (profile.parsedRole) {
                UserRole.ADMIN -> AdminErpPortalScreen(
                    adminProfile = profile,
                    erpVm = erpVm,
                    users = users,
                    teachers = teachers,
                    courses = courses,
                    enrollments = enrollments,
                    assignments = assignments,
                    admissions = admissions,
                    announcements = announcements,
                    inquiries = inquiries,
                    onInitializeOfficialCourses = { portalVm.initializeOfficialCourses() },
                    onSaveCourse = { id, title, code, cat, sum, desc, topics, level, dur, pub, tid, tname ->
                        portalVm.saveCourse(id, title, code, cat, sum, desc, topics, level, dur, pub, tid, tname)
                    },
                    onDeleteCourse = { portalVm.deleteCourse(it) },
                    onEnrollStudent = { s, c -> portalVm.enrollStudent(s, c) },
                    onUpdateUserRole = { u, role, active -> portalVm.updateUserRoleAndStatus(u, role, active) },
                    onReviewAdmission = { adm, st, notes -> portalVm.reviewAdmission(adm, st, notes) },
                    onPublishAnnouncement = { t, b, a -> portalVm.publishAnnouncement(t, b, a, profile.displayName) },
                    onDeleteAnnouncement = { portalVm.deleteAnnouncement(it) },
                    onMarkInquiryReviewed = { portalVm.markInquiryReviewed(it) }
                )

                UserRole.TEACHER -> TeacherErpPortalScreen(
                    profile = profile,
                    erpVm = erpVm,
                    courses = courses,
                    enrollments = enrollments,
                    lessons = lessons,
                    assignments = assignments,
                    submissions = submissions,
                    quizzes = quizzes,
                    attempts = attempts,
                    onSaveLesson = { id, cid, tid, title, topic, desc, content, video, idx, pub ->
                        portalVm.saveLesson(id, cid, tid, title, topic, desc, content, video, idx, pub)
                    },
                    onDeleteLesson = { portalVm.deleteLesson(it) },
                    onAddResource = { lid, cid, tid, title, type, url, notes ->
                        portalVm.addResource(lid, cid, tid, title, type, url, notes)
                    },
                    onCreateAssignment = { c, t, inst, due, max, pub ->
                        portalVm.createAssignment(c, t, inst, due, max, pub)
                    },
                    onGradeSubmission = { sub, marks, fb -> portalVm.gradeSubmission(sub, marks, fb) },
                    onCreateQuiz = { c, t, d, m, exp, pub -> portalVm.createQuiz(c, t, d, m, exp, pub) },
                    onAddQuestion = { q, p, type, opts, ci, exp, pts ->
                        portalVm.addQuizQuestion(q, p, type, opts, ci, exp, pts)
                    }
                )

                UserRole.PARENT -> ParentErpPortalScreen(
                    profile = profile,
                    erpVm = erpVm,
                    announcements = announcements
                )

                UserRole.STUDENT -> StudentErpPortalScreen(
                    profile = profile,
                    erpVm = erpVm,
                    courses = courses,
                    enrollments = enrollments,
                    lessons = lessons,
                    resources = resources,
                    completions = completions,
                    assignments = assignments,
                    submissions = submissions,
                    quizzes = quizzes,
                    questions = questions,
                    attempts = attempts,
                    announcements = announcements,
                    notifications = notifications,
                    onToggleLesson = { cid, lid, done -> portalVm.toggleLessonComplete(cid, lid, done) },
                    onSubmitAssignment = { asg, text, name, url ->
                        portalVm.submitAssignment(asg, profile.displayName, text, name, url)
                    },
                    onSubmitQuiz = { q, qs, picked, onRes ->
                        portalVm.submitQuiz(q, profile.displayName, qs, picked, onRes)
                    },
                    onMarkNotificationRead = { portalVm.markNotificationRead(it) },
                    onEditProfile = { n, p, l, g, a -> portalVm.updateProfile(n, p, l, g, a) }
                )
            }
        }
    }
}
