package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AnnouncementCategory
import com.example.data.AssignmentSubmission
import com.example.data.Certificate
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.CourseLevel
import com.example.data.CourseMessage
import com.example.data.Enrollment
import com.example.data.ExamResult
import com.example.data.InstituteSettings
import com.example.data.MaterialType
import com.example.data.PaymentRecord
import com.example.data.PublishStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMetricTile
import com.example.ui.components.formatFee
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.AietViewModel

@Composable
fun AdminAndTeacherConsoleScreen(
    isAdminMode: Boolean,
    viewModel: AietViewModel,
    categories: List<CourseCategory>,
    courses: List<Course>,
    users: List<UserProfile>,
    enrollments: List<Enrollment>,
    submissions: List<AssignmentSubmission>,
    examResults: List<ExamResult>,
    certificates: List<Certificate>,
    payments: List<PaymentRecord>,
    messages: List<CourseMessage>,
    instituteSettings: InstituteSettings,
    isBusy: Boolean
) {
    val tabs = remember(isAdminMode) {
        if (isAdminMode) {
            listOf("Analytics", "Catalog", "Content", "Users", "Grading & Q&A", "Finance & Settings")
        } else {
            listOf("Studio", "Add Content", "Grading", "Student Q&A", "Notices")
        }
    }
    var selectedTab by remember(isAdminMode) { mutableIntStateOf(0) }

    // Modal triggers
    var showAddCategory by remember { mutableStateOf(false) }
    var showAddCourse by remember { mutableStateOf(false) }
    var showAddLesson by remember { mutableStateOf(false) }
    var showAddMaterial by remember { mutableStateOf(false) }
    var showAddAssignment by remember { mutableStateOf(false) }
    var showAddQuestion by remember { mutableStateOf(false) }
    var showAddNotice by remember { mutableStateOf(false) }
    var gradingSubmission by remember { mutableStateOf<AssignmentSubmission?>(null) }
    var replyingMessage by remember { mutableStateOf<CourseMessage?>(null) }

    val totalRevenue = remember(payments) { payments.filter { it.status == "PAID" }.sumOf { it.amountInr } }
    val passRate = remember(examResults) {
        if (examResults.isEmpty()) 0 else (examResults.count { it.passed } * 100) / examResults.size
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdminMode) "AIET Admin Console" else "Instructor Studio",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (isAdminMode) "Full Institute Operations & Dynamic Catalog"
                        else "Lectures, Assignments, Grading & Student Mentoring",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RoleBadgeChip(if (isAdminMode) UserRole.ADMIN else UserRole.TEACHER)
            }
        }

        // Section Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) }
                    )
                }
            }
        }

        val activeLabel = tabs.getOrElse(selectedTab) { tabs.first() }

        when (activeLabel) {
            "Analytics", "Studio" -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricTile("Courses", "${courses.size}", Icons.Default.School, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        StatMetricTile("Enrollments", "${enrollments.size}", Icons.Default.Group, CyanAccent, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricTile("Exam Pass", "$passRate%", Icons.Default.Quiz, SuccessGreen, Modifier.weight(1f))
                        if (isAdminMode) {
                            StatMetricTile("Revenue", formatFee(totalRevenue), Icons.Default.CurrencyRupee, GoldAccent, Modifier.weight(1f))
                        } else {
                            StatMetricTile("Submissions", "${submissions.size}", Icons.Default.Grade, GoldAccent, Modifier.weight(1f))
                        }
                    }
                }
                if (isAdminMode) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Official 8-Category Curriculum Bootstrap", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Seed or refresh all 8 AIET categories, 17 flagship courses, sample lectures, notes, assignments, and MCQ exam banks directly in Firestore.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { viewModel.seedOfficialCurriculum() },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("admin_seed_catalog_btn")
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Seed Official AIET Curriculum")
                                }
                            }
                        }
                    }
                }
                item {
                    SectionHeader("Quick Actions")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAddLesson = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Lecture")
                        }
                        Button(onClick = { showAddNotice = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Notice")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAddAssignment = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Assignment")
                        }
                        OutlinedButton(onClick = { showAddQuestion = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Exam MCQ")
                        }
                    }
                }
            }

            "Catalog" -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddCategory = true },
                            modifier = Modifier.weight(1f).testTag("admin_add_category_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Category")
                        }
                        Button(
                            onClick = { showAddCourse = true },
                            enabled = categories.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("admin_add_course_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Course")
                        }
                    }
                }

                item { SectionHeader("Categories (${categories.size})") }
                items(categories, key = { it.id }) { cat ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${courses.count { it.categoryId == cat.id }} courses • ${cat.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCategory(cat.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete category", tint = DangerRed)
                            }
                        }
                    }
                }

                item { SectionHeader("Courses (${courses.size})") }
                items(courses, key = { it.id }) { course ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${course.shortCode} • ${course.title}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${course.categoryName} • ${formatFee(course.feeInr)} • ${course.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCourse(course.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete course", tint = DangerRed)
                            }
                        }
                    }
                }
            }

            "Content", "Add Content", "Notices" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Publish Learning Content")
                        Button(onClick = { showAddLesson = true }, enabled = courses.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text("Upload Video Lecture to Course")
                        }
                        Button(onClick = { showAddMaterial = true }, enabled = courses.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text("Upload PDF Notes / Practical Material")
                        }
                        Button(onClick = { showAddAssignment = true }, enabled = courses.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text("Create Student Assignment")
                        }
                        Button(onClick = { showAddQuestion = true }, enabled = courses.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text("Add Online Exam MCQ Question")
                        }
                        OutlinedButton(onClick = { showAddNotice = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Broadcast Announcement / Notification")
                        }
                    }
                }
            }

            "Users" -> {
                item { SectionHeader("Registered Accounts (${users.size})") }
                if (users.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Group,
                            title = "No users loaded",
                            subtitle = "Signed-in students and instructors appear here for role management."
                        )
                    }
                } else {
                    items(users, key = { it.id }) { user ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(user.email ?: user.userId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    RoleBadgeChip(user.roleEnum())
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = user.roleEnum() == role,
                                            onClick = { viewModel.assignRole(user, role) },
                                            label = { Text(role.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Grading & Q&A", "Grading", "Student Q&A" -> {
                if (activeLabel != "Student Q&A") {
                    item { SectionHeader("Assignment Submissions (${submissions.size})") }
                    if (submissions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Grade,
                                title = "No student submissions yet",
                                subtitle = "Student assignment answers and file attachments appear here for grading."
                            )
                        }
                    } else {
                        items(submissions, key = { it.id }) { sub ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(sub.assignmentTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(
                                            if (sub.status == "GRADED") "Score: ${sub.score}" else "Pending",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sub.status == "GRADED") SuccessGreen else GoldAccent
                                        )
                                    }
                                    Text("Student: ${sub.studentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(sub.answerText, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                                    Button(onClick = { gradingSubmission = sub }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (sub.status == "GRADED") "Update Grade & Feedback" else "Grade Submission")
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeLabel != "Grading") {
                    item { SectionHeader("Student Q&A Messages (${messages.size})") }
                    if (messages.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Campaign,
                                title = "No student questions yet",
                                subtitle = "Questions sent from Course Details appear here so instructors can reply."
                            )
                        }
                    } else {
                        items(messages.takeLast(12), key = { it.id }) { msg ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${msg.courseTitle} • ${msg.senderName} (${msg.senderRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                    if (msg.senderRole == "STUDENT") {
                                        TextButton(onClick = { replyingMessage = msg }) { Text("Reply to Student") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Finance & Settings" -> {
                item {
                    var instName by remember(instituteSettings) { mutableStateOf(instituteSettings.instituteName) }
                    var tagline by remember(instituteSettings) { mutableStateOf(instituteSettings.tagline) }
                    var email by remember(instituteSettings) { mutableStateOf(instituteSettings.supportEmail) }
                    var phone by remember(instituteSettings) { mutableStateOf(instituteSettings.supportPhone) }
                    var prefix by remember(instituteSettings) { mutableStateOf(instituteSettings.certificatePrefix) }
                    var allowEnroll by remember(instituteSettings) { mutableStateOf(instituteSettings.allowNewEnrollments) }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Institute App Settings", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedTextField(value = instName, onValueChange = { instName = it }, label = { Text("Institute Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Helpline Phone") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Certificate ID Prefix") }, modifier = Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Allow New Enrollments")
                                Switch(checked = allowEnroll, onCheckedChange = { allowEnroll = it })
                            }
                            Button(
                                onClick = {
                                    viewModel.saveInstituteSettings(
                                        instituteSettings.copy(
                                            instituteName = instName,
                                            tagline = tagline,
                                            supportEmail = email,
                                            supportPhone = phone,
                                            certificatePrefix = prefix,
                                            allowNewEnrollments = allowEnroll
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Institute Settings") }
                        }
                    }
                }

                item { SectionHeader("Payments & Transactions (${payments.size})") }
                items(payments, key = { it.id }) { pay ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.courseTitle, style = MaterialTheme.typography.titleSmall)
                                Text("${pay.studentName} • ${pay.method} • ${pay.referenceId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatFee(pay.amountInr), style = MaterialTheme.typography.titleSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item { SectionHeader("Issued Certificates (${certificates.size})") }
                items(certificates, key = { "adm_cert_${it.id}" }) { cert ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${cert.studentName} • ${cert.courseTitle}", style = MaterialTheme.typography.titleSmall)
                                Text("${cert.certificateCode} • ${formatTimestamp(cert.issuedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== ADMIN / TEACHER DIALOGS ====================

    if (showAddCategory) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var iconKey by remember { mutableStateOf("code") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Create Course Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("computer", "code", "web", "ai", "cloud", "hardware", "server", "security")) { key ->
                            FilterChip(selected = iconKey == key, onClick = { iconKey = key }, label = { Text(key) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCategory(null, name, desc, iconKey, categories.size + 1, PublishStatus.PUBLISHED) {
                        showAddCategory = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text("Cancel") } }
        )
    }

    if (showAddCourse && categories.isNotEmpty()) {
        var selectedCat by remember { mutableStateOf(categories.first()) }
        var title by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("10 Weeks") }
        var fee by remember { mutableStateOf("2499") }
        var instructor by remember { mutableStateOf("AIET Faculty") }
        var level by remember { mutableStateOf(CourseLevel.BEGINNER) }
        var syllabusRaw by remember { mutableStateOf("Module 1: Foundations\nModule 2: Hands-on Labs\nModule 3: Capstone Project") }
        AlertDialog(
            onDismissRequest = { showAddCourse = false },
            title = { Text("Create Dynamic Course") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { c ->
                            FilterChip(selected = selectedCat.id == c.id, onClick = { selectedCat = c }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Short Code (e.g. PY-201)") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (10+ chars)") }, minLines = 2)
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") })
                    OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text("Fee (INR)") })
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor Name") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CourseLevel.entries.forEach { lv ->
                            FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv.label) })
                        }
                    }
                    OutlinedTextField(value = syllabusRaw, onValueChange = { syllabusRaw = it }, label = { Text("Syllabus (one per line)") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCourse(
                        courseId = null,
                        category = selectedCat,
                        title = title,
                        shortCode = code,
                        description = desc,
                        duration = duration,
                        level = level,
                        language = "English & Hindi",
                        feeInr = fee.toIntOrNull() ?: 0,
                        instructorName = instructor,
                        syllabus = syllabusRaw.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        outcomes = listOf("Build real-world technical competence", "Earn verified AIET certificate"),
                        featured = true,
                        popular = true,
                        status = PublishStatus.PUBLISHED
                    ) { showAddCourse = false }
                }) { Text("Publish Course") }
            },
            dismissButton = { TextButton(onClick = { showAddCourse = false }) { Text("Cancel") } }
        )
    }

    if (showAddLesson && courses.isNotEmpty()) {
        var selectedCourse by remember { mutableStateOf(courses.first()) }
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var videoUrl by remember { mutableStateOf("https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4") }
        var mins by remember { mutableStateOf("20") }
        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text("Add Video Lecture") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses) { c ->
                            FilterChip(selected = selectedCourse.id == c.id, onClick = { selectedCourse = c }, label = { Text(c.shortCode) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lecture Title") })
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Lecture Notes / Summary") }, minLines = 3)
                    OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Video Stream URL") })
                    OutlinedTextField(value = mins, onValueChange = { mins = it }, label = { Text("Duration (Minutes)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addLesson(selectedCourse, title, summary, videoUrl, mins.toIntOrNull() ?: 15, 1, null, null, true) {
                        showAddLesson = false
                    }
                }) { Text("Upload") }
            },
            dismissButton = { TextButton(onClick = { showAddLesson = false }) { Text("Cancel") } }
        )
    }

    if (showAddMaterial && courses.isNotEmpty()) {
        var selectedCourse by remember { mutableStateOf(courses.first()) }
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(MaterialType.PDF) }
        var desc by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var fileUrl by remember { mutableStateOf("https://developer.android.com/docs") }
        AlertDialog(
            onDismissRequest = { showAddMaterial = false },
            title = { Text("Publish Study Material") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses) { c ->
                            FilterChip(selected = selectedCourse.id == c.id, onClick = { selectedCourse = c }, label = { Text(c.shortCode) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MaterialType.entries) { mt ->
                            FilterChip(selected = type == mt, onClick = { type = mt }, label = { Text(mt.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Material Title") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short Description") })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Study Notes / Code Preview") }, minLines = 3)
                    OutlinedTextField(value = fileUrl, onValueChange = { fileUrl = it }, label = { Text("PDF / Resource URL") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addMaterial(selectedCourse, title, type, desc, fileUrl, content, true) {
                        showAddMaterial = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAddMaterial = false }) { Text("Cancel") } }
        )
    }

    if (showAddAssignment && courses.isNotEmpty()) {
        var selectedCourse by remember { mutableStateOf(courses.first()) }
        var title by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("31 Dec 2026") }
        var marks by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddAssignment = false },
            title = { Text("Create Assignment") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses) { c ->
                            FilterChip(selected = selectedCourse.id == c.id, onClick = { selectedCourse = c }, label = { Text(c.shortCode) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Assignment Title") })
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, minLines = 3)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date") })
                    OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Max Marks") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addAssignment(selectedCourse, title, instructions, due, marks.toIntOrNull() ?: 100) {
                        showAddAssignment = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddAssignment = false }) { Text("Cancel") } }
        )
    }

    if (showAddQuestion && courses.isNotEmpty()) {
        var selectedCourse by remember { mutableStateOf(courses.first()) }
        var qText by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var correctIdx by remember { mutableIntStateOf(0) }
        var exp by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddQuestion = false },
            title = { Text("Add Exam MCQ Question") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses) { c ->
                            FilterChip(selected = selectedCourse.id == c.id, onClick = { selectedCourse = c }, label = { Text(c.shortCode) })
                        }
                    }
                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("Question") })
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A (0)") })
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B (1)") })
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C (2)") })
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D (3)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A" to 0, "B" to 1, "C" to 2, "D" to 3).forEach { (lbl, i) ->
                            FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("Correct: $lbl") })
                        }
                    }
                    OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("Explanation") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(optA, optB, optC, optD).filter { it.isNotBlank() }
                    viewModel.addExamQuestion(selectedCourse.id, qText, opts, correctIdx, exp) {
                        showAddQuestion = false
                    }
                }) { Text("Save Question") }
            },
            dismissButton = { TextButton(onClick = { showAddQuestion = false }) { Text("Cancel") } }
        )
    }

    if (showAddNotice) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(AnnouncementCategory.ANNOUNCEMENT) }
        AlertDialog(
            onDismissRequest = { showAddNotice = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AnnouncementCategory.entries) { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.publishAnnouncement(title, body, cat, null) { showAddNotice = false }
                }) { Text("Broadcast") }
            },
            dismissButton = { TextButton(onClick = { showAddNotice = false }) { Text("Cancel") } }
        )
    }

    val subToGrade = gradingSubmission
    if (subToGrade != null) {
        var scoreInput by remember(subToGrade.id) { mutableStateOf(subToGrade.score.takeIf { it > 0 }?.toString() ?: "85") }
        var feedbackInput by remember(subToGrade.id) { mutableStateOf(subToGrade.teacherFeedback.orEmpty()) }
        AlertDialog(
            onDismissRequest = { gradingSubmission = null },
            title = { Text("Grade: ${subToGrade.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(subToGrade.assignmentTitle, style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(value = scoreInput, onValueChange = { scoreInput = it }, label = { Text("Marks Awarded") })
                    OutlinedTextField(value = feedbackInput, onValueChange = { feedbackInput = it }, label = { Text("Instructor Feedback") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.gradeSubmission(subToGrade.id, scoreInput.toIntOrNull() ?: 0, feedbackInput) {
                        gradingSubmission = null
                    }
                }) { Text("Save Grade") }
            },
            dismissButton = { TextButton(onClick = { gradingSubmission = null }) { Text("Cancel") } }
        )
    }

    val msgToReply = replyingMessage
    if (msgToReply != null) {
        var replyText by remember(msgToReply.id) { mutableStateOf("") }
        val targetCourse = courses.firstOrNull { it.id == msgToReply.courseId }
        AlertDialog(
            onDismissRequest = { replyingMessage = null },
            title = { Text("Reply to ${msgToReply.senderName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Question: ${msgToReply.body}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Your reply") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (targetCourse != null && replyText.isNotBlank()) {
                        viewModel.sendMessage(targetCourse, msgToReply.studentId, replyText) {
                            replyingMessage = null
                        }
                    }
                }) { Text("Send Reply") }
            },
            dismissButton = { TextButton(onClick = { replyingMessage = null }) { Text("Cancel") } }
        )
    }
}
