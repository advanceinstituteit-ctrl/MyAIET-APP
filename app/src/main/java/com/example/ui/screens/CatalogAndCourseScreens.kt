package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.CourseLevel
import com.example.data.CourseMessage
import com.example.data.Enrollment
import com.example.data.Lesson
import com.example.ui.components.CourseListCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryGradient
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatFee
import com.example.ui.theme.SuccessGreen

@Composable
fun CourseCatalogScreen(
    lang: String,
    initialCategoryId: String?,
    categories: List<CourseCategory>,
    courses: List<Course>,
    myEnrollments: List<Enrollment>,
    onOpenCourse: (String) -> Unit
) {
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var selectedLevel by remember { mutableStateOf<CourseLevel?>(null) }
    var query by remember { mutableStateOf("") }
    val enrolledIds = remember(myEnrollments) { myEnrollments.map { it.courseId }.toSet() }

    val filteredCourses = remember(courses, selectedCategoryId, selectedLevel, query) {
        courses.filter { c ->
            val catOk = selectedCategoryId == null || c.categoryId == selectedCategoryId
            val lvlOk = selectedLevel == null || c.levelEnum() == selectedLevel
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || c.title.lowercase().contains(q) ||
                c.shortCode.lowercase().contains(q) || c.categoryName.lowercase().contains(q)
            catOk && lvlOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = AppStrings.courseCategories(lang),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${categories.size} Categories • ${courses.size} Dynamic Courses",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(AppStrings.searchCourses(lang)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
            )
        }

        // Category Cards Horizontal / Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("All (${courses.size})") }
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    val count = courses.count { it.categoryId == cat.id }
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                        },
                        label = { Text("${cat.name} ($count)") }
                    )
                }
            }
        }

        // Level filter row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedLevel == null,
                        onClick = { selectedLevel = null },
                        label = { Text("All Levels") }
                    )
                }
                items(CourseLevel.entries) { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { selectedLevel = if (selectedLevel == lvl) null else lvl },
                        label = { Text(lvl.label) }
                    )
                }
            }
        }

        // Category overview cards when no specific category filter is active and search is empty
        if (selectedCategoryId == null && query.isBlank() && categories.isNotEmpty()) {
            item {
                SectionHeader("Explore 8 AIET Tracks")
            }
            items(categories, key = { "cat_card_${it.id}" }) { cat ->
                val count = courses.count { it.categoryId == cat.id }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCategoryId = cat.id },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(categoryGradient(cat.iconKey))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIcon(cat.iconKey), contentDescription = cat.name, tint = Color.White)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(
                                    "$count active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = cat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Courses (${filteredCourses.size})")
        }

        if (filteredCourses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "No courses found",
                    subtitle = "Clear filters or ask an AIET Admin to publish courses in this category."
                )
            }
        } else {
            items(filteredCourses, key = { it.id }) { course ->
                CourseListCard(
                    course = course,
                    isEnrolled = course.id in enrolledIds,
                    onClick = { onOpenCourse(course.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    course: Course?,
    lessons: List<Lesson>,
    enrollment: Enrollment?,
    messages: List<CourseMessage>,
    currentUserId: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onEnroll: (Course, String) -> Unit,
    onOpenVideoPlayer: (String) -> Unit,
    onOpenExams: (String) -> Unit,
    onOpenAssignments: (String) -> Unit,
    onSendQuestion: (Course, String) -> Unit
) {
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var selectedMethod by remember { mutableStateOf("RAZORPAY_TEST") }
    var showQaDialog by remember { mutableStateOf(false) }
    var questionText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course?.shortCode ?: "Course Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (course == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Course not found.")
            }
            return@Scaffold
        }

        val courseLessons = remember(lessons, course.id) { lessons.filter { it.courseId == course.id } }
        val courseMessages = remember(messages, course.id) { messages.filter { it.courseId == course.id } }
        val gradient = categoryGradient(course.thumbnailKey)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Course Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(gradient))
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${course.shortCode} • ${course.categoryName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(categoryIcon(course.thumbnailKey), contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = course.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                MetaBadge(Icons.Default.Schedule, course.duration)
                                MetaBadge(Icons.Default.School, course.levelEnum().label)
                                MetaBadge(Icons.Default.Language, course.language)
                            }
                        }
                    }
                }
            }

            // Instructor & Fee + Primary CTA
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Instructor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(course.instructorName, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Course Fee", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatFee(course.feeInr),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (enrollment != null) {
                            LinearProgressIndicator(
                                progress = { (enrollment.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Enrolled • ${enrollment.progressPercent}% Complete",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessGreen
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onOpenVideoPlayer(course.id) },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("course_start_learning_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open Video Lectures (${courseLessons.size})")
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenExams(course.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Exam")
                                }
                                OutlinedButton(
                                    onClick = { onOpenAssignments(course.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tasks")
                                }
                                OutlinedButton(
                                    onClick = { showQaDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Q&A")
                                }
                            }
                        } else {
                            Button(
                                onClick = { showCheckoutDialog = true },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("course_enroll_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Enroll Now • ${formatFee(course.feeInr)}", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }

            // Description
            item {
                Text("About This Course", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = course.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Syllabus
            if (course.syllabus.isNotEmpty()) {
                item {
                    SectionHeader("Course Syllabus (${course.syllabus.size} Modules)")
                }
                items(course.syllabus.withIndex().toList()) { (idx, mod) ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(mod, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Learning Outcomes
            if (course.outcomes.isNotEmpty()) {
                item {
                    SectionHeader("What You Will Achieve")
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            course.outcomes.forEach { outcome ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(outcome, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Enrollment & Payment Checkout Dialog
        if (showCheckoutDialog) {
            AlertDialog(
                onDismissRequest = { showCheckoutDialog = false },
                title = { Text("Course Enrollment Checkout") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${course.title} (${formatFee(course.feeInr)})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Razorpay India Sandbox / Institute Receipt Mode — no live card charges are processed inside the test build.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val methods = listOf(
                            "RAZORPAY_TEST" to "Razorpay Checkout (Test Mode)",
                            "UPI" to "UPI / QR Institute Fee",
                            "CARD" to "Debit / Credit Card (Test)",
                            "FREE_SCHOLARSHIP" to "AIET Scholarship Waiver"
                        )
                        methods.forEach { (code, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMethod = code }
                            ) {
                                RadioButton(selected = selectedMethod == code, onClick = { selectedMethod = code })
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showCheckoutDialog = false
                            onEnroll(course, selectedMethod)
                        },
                        modifier = Modifier.testTag("confirm_enroll_button")
                    ) {
                        Text("Confirm Enrollment")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCheckoutDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Instructor Q&A Dialog
        if (showQaDialog) {
            AlertDialog(
                onDismissRequest = { showQaDialog = false },
                title = { Text("Ask Instructor (${course.shortCode})") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (courseMessages.isEmpty()) {
                            Text(
                                "No questions yet. Ask your instructor anything about this course.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            courseMessages.takeLast(5).forEach { msg ->
                                Surface(
                                    color = if (msg.senderId == currentUserId)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            "${msg.senderName} (${msg.senderRole})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(msg.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it },
                            label = { Text("Your question") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (questionText.isNotBlank()) {
                                onSendQuestion(course, questionText)
                                questionText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showQaDialog = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun MetaBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

@Composable
fun MyLearningScreen(
    lang: String,
    enrollments: List<Enrollment>,
    courses: List<Course>,
    onOpenVideoPlayer: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onClaimCertificate: (Course) -> Unit,
    onBrowseCatalog: () -> Unit
) {
    var filterTab by remember { mutableStateOf(0) } // 0=All, 1=In Progress, 2=Completed
    val filtered = remember(enrollments, filterTab) {
        when (filterTab) {
            1 -> enrollments.filter { it.status != "COMPLETED" }
            2 -> enrollments.filter { it.status == "COMPLETED" }
            else -> enrollments
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = AppStrings.navLearning(lang),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "${enrollments.size} Enrolled • ${enrollments.count { it.status == "COMPLETED" }} Completed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterTab == 0, onClick = { filterTab = 0 }, label = { Text("All (${enrollments.size})") })
                FilterChip(
                    selected = filterTab == 1,
                    onClick = { filterTab = 1 },
                    label = { Text("In Progress (${enrollments.count { it.status != "COMPLETED" }})") }
                )
                FilterChip(
                    selected = filterTab == 2,
                    onClick = { filterTab = 2 },
                    label = { Text("Completed (${enrollments.count { it.status == "COMPLETED" }})") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "No enrolled courses here yet",
                    subtitle = "Explore AIET courses in Basic Computers, Programming, Web, AI, Cloud, and Networking to start learning.",
                    actionLabel = "Browse Catalog",
                    onAction = onBrowseCatalog
                )
            }
        } else {
            items(filtered, key = { it.id }) { enrollment ->
                val courseObj = courses.firstOrNull { it.id == enrollment.courseId }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = enrollment.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = enrollment.courseTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (enrollment.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${enrollment.completedLessonIds.size} lessons done • ${enrollment.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${enrollment.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onOpenVideoPlayer(enrollment.courseId) },
                                modifier = Modifier.weight(1f).testTag("continue_learning_${enrollment.courseId}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Continue")
                            }
                            if (enrollment.progressPercent >= 100L && courseObj != null) {
                                OutlinedButton(
                                    onClick = { onClaimCertificate(courseObj) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Certificate")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onOpenCourse(enrollment.courseId) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Details")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
