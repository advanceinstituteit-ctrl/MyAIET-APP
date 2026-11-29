package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppStrings
import com.example.data.Announcement
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.Enrollment
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.CourseListCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryGradient
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatFee
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanBright
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SuccessGreen

@Composable
fun HomeDashboardScreen(
    lang: String,
    profile: UserProfile?,
    resolvedRole: UserRole,
    activeWorkspace: UserRole,
    categories: List<CourseCategory>,
    courses: List<Course>,
    myEnrollments: List<Enrollment>,
    announcements: List<Announcement>,
    isBusy: Boolean,
    onSwitchWorkspace: (UserRole) -> Unit,
    onSeedCurriculum: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenVideoPlayer: (String) -> Unit,
    onOpenMaterials: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenCatalog: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val enrolledCourseIds = remember(myEnrollments) { myEnrollments.map { it.courseId }.toSet() }

    val filteredCourses = remember(courses, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val q = searchQuery.trim().lowercase()
            courses.filter {
                it.title.lowercase().contains(q) ||
                    it.shortCode.lowercase().contains(q) ||
                    it.categoryName.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
            }
        }
    }

    val featuredCourses = remember(courses) { courses.filter { it.featured }.ifEmpty { courses.take(4) } }
    val popularCourses = remember(courses) { courses.filter { it.popular }.ifEmpty { courses.take(4) } }
    val recentCourses = remember(courses) { courses.take(5) }
    val recommendedCourses = remember(courses, enrolledCourseIds) {
        courses.filter { it.id !in enrolledCourseIds }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header with Profile Avatar, Role Badge & Notification Bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (profile?.displayName?.firstOrNull() ?: 'A').uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = AppStrings.welcomeBack(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile?.displayName?.ifBlank { "AIET Learner" } ?: "AIET Learner",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            RoleBadgeChip(resolvedRole)
                        }
                    }
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = AppStrings.notifications(lang),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Workspace switcher for Admin & Teacher
        if (resolvedRole != UserRole.STUDENT) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Portal:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilterChip(
                            selected = activeWorkspace == UserRole.STUDENT,
                            onClick = { onSwitchWorkspace(UserRole.STUDENT) },
                            label = { Text("Student") }
                        )
                        FilterChip(
                            selected = activeWorkspace == UserRole.TEACHER,
                            onClick = { onSwitchWorkspace(UserRole.TEACHER) },
                            label = { Text("Instructor") }
                        )
                        if (resolvedRole == UserRole.ADMIN) {
                            FilterChip(
                                selected = activeWorkspace == UserRole.ADMIN,
                                onClick = { onSwitchWorkspace(UserRole.ADMIN) },
                                label = { Text("Admin") }
                            )
                        }
                    }
                }
            }
        }

        // 2. Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(AppStrings.searchCourses(lang)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Live Search Results
        if (searchQuery.isNotBlank()) {
            item {
                SectionHeader("Search Results (${filteredCourses.size})")
            }
            if (filteredCourses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Search,
                        title = "No matching courses",
                        subtitle = "Try searching for Python, ADCA, Linux, CCNA, Web, or AI."
                    )
                }
            } else {
                items(filteredCourses, key = { it.id }) { course ->
                    CourseListCard(
                        course = course,
                        isEnrolled = course.id in enrolledCourseIds,
                        onClick = { onOpenCourse(course.id) }
                    )
                }
            }
        } else {
            // Admin First-Launch Dynamic Catalog Seed Banner
            if (categories.isEmpty() && resolvedRole == UserRole.ADMIN) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyDeep),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Initialize Dynamic AIET Cloud Catalog",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Populate Firestore with all 8 AIET categories (Basic Computer, Programming, Web, AI, DevOps/Cloud, Hardware/Networking, Server Admin, Advanced Tech), 17 flagship courses, video lectures, notes, assignments, and MCQ exams. Everything remains fully editable from the Admin Console.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC8DAF7)
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onSeedCurriculum,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("seed_catalog_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = NavyDeep
                                )
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(18.dp), NavyDeep, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Syncing to Firestore...")
                                } else {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Initialize Official AIET Catalog", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Hero Institute Banner + AI Tutor CTA
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clickable(onClick = onOpenAiTutor)
                        .testTag("home_ai_hero_banner")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_course_banner),
                            contentDescription = "AIET Featured Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NavyDeep.copy(alpha = 0.92f), NavyDeep.copy(alpha = 0.45f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = CyanBright.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanBright, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AIET • Gemini AI Tutor", style = MaterialTheme.typography.labelSmall, color = CyanBright)
                                }
                            }
                            Column {
                                Text(
                                    text = "Learn. Practice. Build. Succeed.",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Ask coding doubts, Linux commands, or generate practice quizzes instantly →",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5E4FF)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Quick Action Grid (Study Materials, Online Exams, Assignments, Certificates)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.Description,
                        label = AppStrings.studyMaterials(lang),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenMaterials,
                        modifier = Modifier.weight(1f).testTag("quick_materials")
                    )
                    QuickActionTile(
                        icon = Icons.Default.Quiz,
                        label = AppStrings.onlineExams(lang),
                        tint = CyanAccent,
                        onClick = onOpenExams,
                        modifier = Modifier.weight(1f).testTag("quick_exams")
                    )
                    QuickActionTile(
                        icon = Icons.Default.Assignment,
                        label = AppStrings.assignments(lang),
                        tint = SuccessGreen,
                        onClick = onOpenAssignments,
                        modifier = Modifier.weight(1f).testTag("quick_assignments")
                    )
                    QuickActionTile(
                        icon = Icons.Default.WorkspacePremium,
                        label = AppStrings.certificates(lang),
                        tint = GoldAccent,
                        onClick = onOpenCertificates,
                        modifier = Modifier.weight(1f).testTag("quick_certificates")
                    )
                }
            }

            // 5. Continue Learning (Active Enrollments)
            if (myEnrollments.isNotEmpty()) {
                item {
                    SectionHeader(AppStrings.continueLearning(lang))
                }
                item {
                    val active = myEnrollments.first()
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenVideoPlayer(active.courseId) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = active.categoryName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = active.courseTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { (active.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${active.completedLessonIds.size} of ${active.totalLessons.coerceAtLeast(1)} lessons completed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${active.progressPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 6. Announcements Ticker
            if (announcements.isNotEmpty()) {
                item {
                    val latest = announcements.first()
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenNotifications)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Campaign,
                                contentDescription = "Announcement",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latest.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = latest.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 7. Course Categories Horizontal Rail
            item {
                SectionHeader(
                    title = AppStrings.courseCategories(lang),
                    actionLabel = "See All",
                    onActionClick = onOpenCatalog
                )
            }
            if (categories.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CloudDownload,
                        title = "Course catalog is being prepared",
                        subtitle = "Courses and categories are dynamically published from the AIET Admin Console."
                    )
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            val liveCount = courses.count { it.categoryId == cat.id }
                            Card(
                                modifier = Modifier
                                    .width(164.dp)
                                    .clickable { onOpenCategory(cat.id) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(categoryGradient(cat.iconKey))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(cat.iconKey),
                                            contentDescription = cat.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${liveCount.coerceAtLeast(cat.courseCount.toInt())} Courses",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Featured Courses Carousel
            if (featuredCourses.isNotEmpty()) {
                item {
                    SectionHeader(AppStrings.featuredCourses(lang))
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featuredCourses, key = { it.id }) { course ->
                            FeaturedCourseCard(
                                course = course,
                                isEnrolled = course.id in enrolledCourseIds,
                                onClick = { onOpenCourse(course.id) }
                            )
                        }
                    }
                }
            }

            // 9. Popular Courses
            if (popularCourses.isNotEmpty()) {
                item {
                    SectionHeader(AppStrings.popularCourses(lang), "Browse", onOpenCatalog)
                }
                items(popularCourses.take(4), key = { "pop_${it.id}" }) { course ->
                    CourseListCard(
                        course = course,
                        isEnrolled = course.id in enrolledCourseIds,
                        onClick = { onOpenCourse(course.id) }
                    )
                }
            }

            // 10. Recently Added & Recommended
            if (recommendedCourses.isNotEmpty()) {
                item {
                    SectionHeader(AppStrings.recommendedForYou(lang))
                }
                items(recommendedCourses.take(3), key = { "rec_${it.id}" }) { course ->
                    CourseListCard(
                        course = course,
                        isEnrolled = false,
                        onClick = { onOpenCourse(course.id) }
                    )
                }
            } else if (recentCourses.isNotEmpty()) {
                item {
                    SectionHeader(AppStrings.recentlyAdded(lang))
                }
                items(recentCourses.take(3), key = { "new_${it.id}" }) { course ->
                    CourseListCard(
                        course = course,
                        isEnrolled = course.id in enrolledCourseIds,
                        onClick = { onOpenCourse(course.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedCourseCard(
    course: Course,
    isEnrolled: Boolean,
    onClick: () -> Unit
) {
    val gradient = categoryGradient(course.thumbnailKey)
    Card(
        modifier = Modifier
            .width(256.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(Brush.linearGradient(gradient))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = course.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = categoryIcon(course.thumbnailKey),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = course.categoryName,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${course.duration} • ${course.levelEnum().label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatFee(course.feeInr),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEnrolled) "Enrolled ✓" else "View Details →",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isEnrolled) SuccessGreen else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
