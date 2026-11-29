package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Assignment
import com.example.data.AssignmentSubmission
import com.example.data.Course
import com.example.data.ExamQuestion
import com.example.data.ExamResult
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineExaminationScreen(
    initialCourseId: String?,
    courses: List<Course>,
    allQuestions: List<ExamQuestion>,
    myResults: List<ExamResult>,
    onBack: () -> Unit,
    onRecordResult: (Course, Int, Int, Int, (ExamResult) -> Unit) -> Unit,
    onClaimCertificate: (Course, String) -> Unit
) {
    val coursesWithExams = remember(courses, allQuestions) {
        val idsWithQ = allQuestions.map { it.courseId }.toSet()
        courses.filter { it.id in idsWithQ }
    }

    var activeCourse by remember(initialCourseId, coursesWithExams) {
        mutableStateOf(coursesWithExams.firstOrNull { it.id == initialCourseId })
    }
    var examStarted by remember { mutableStateOf(false) }
    var examFinishedResult by remember { mutableStateOf<ExamResult?>(null) }
    var currentQIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var totalDurationSeconds by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }

    val activeQuestions = remember(activeCourse, allQuestions) {
        val cid = activeCourse?.id ?: return@remember emptyList()
        allQuestions.filter { it.courseId == cid }
    }

    fun submitCurrentExam() {
        val course = activeCourse ?: return
        if (activeQuestions.isEmpty()) return
        val correct = activeQuestions.count { q -> selectedAnswers[q.id] == q.correctIndex.toInt() }
        val elapsed = (totalDurationSeconds - secondsLeft).coerceAtLeast(1)
        examStarted = false
        onRecordResult(course, activeQuestions.size, correct, elapsed) { res ->
            examFinishedResult = res
        }
    }

    LaunchedEffect(examStarted, secondsLeft) {
        if (examStarted && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 0) {
                submitCurrentExam()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Online Examination") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (examStarted || examFinishedResult != null) {
                            examStarted = false
                            examFinishedResult = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (examStarted) {
                        Surface(
                            color = if (secondsLeft < 60) DangerRed.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Timer,
                                    contentDescription = "Timer",
                                    tint = if (secondsLeft < 60) DangerRed else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "%02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (secondsLeft < 60) DangerRed else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            examFinishedResult != null && activeCourse != null -> {
                val res = examFinishedResult!!
                val course = activeCourse!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (res.passed) SuccessGreen.copy(alpha = 0.14f)
                                else DangerRed.copy(alpha = 0.12f)
                            ),
                            border = BorderStroke(1.dp, if (res.passed) SuccessGreen else DangerRed)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (res.passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (res.passed) SuccessGreen else DangerRed,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (res.passed) "EXAMINATION PASSED" else "NEEDS IMPROVEMENT",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (res.passed) SuccessGreen else DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${res.scorePercent}%",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${res.correctAnswers} of ${res.totalQuestions} correct • ${course.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (res.passed) {
                                        Button(
                                            onClick = {
                                                val grade = when {
                                                    res.scorePercent >= 90 -> "Distinction (A+)"
                                                    res.scorePercent >= 75 -> "First Class (A)"
                                                    else -> "Merit (B+)"
                                                }
                                                onClaimCertificate(course, grade)
                                            },
                                            modifier = Modifier.testTag("exam_claim_cert_btn")
                                        ) {
                                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Claim Certificate")
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        examFinishedResult = null
                                        selectedAnswers.clear()
                                    }) {
                                        Text("Done")
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader("Detailed Explanations") }

                    itemsIndexed(activeQuestions, key = { _, q -> q.id }) { idx, q ->
                        val chosen = selectedAnswers[q.id]
                        val right = chosen == q.correctIndex.toInt()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (right) SuccessGreen.copy(alpha = 0.5f) else DangerRed.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Q${idx + 1}. ${q.questionText}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Your Answer: ${chosen?.let { q.options.getOrNull(it) } ?: "Not answered"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (right) SuccessGreen else DangerRed
                                )
                                Text(
                                    text = "Correct Answer: ${q.options.getOrNull(q.correctIndex.toInt()).orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SuccessGreen
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Explanation: ${q.explanation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            examStarted && activeQuestions.isNotEmpty() -> {
                val safeIdx = currentQIndex.coerceIn(0, activeQuestions.lastIndex)
                val q = activeQuestions[safeIdx]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Question Palette Navigation
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(activeQuestions) { idx, itemQ ->
                            val answered = selectedAnswers.containsKey(itemQ.id)
                            val isCurrent = idx == safeIdx
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    answered -> SuccessGreen.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { currentQIndex = idx }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "Question ${safeIdx + 1} of ${activeQuestions.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(q.questionText, style = MaterialTheme.typography.titleLarge)
                            }
                            itemsIndexed(q.options) { optIdx, option ->
                                val selected = selectedAnswers[q.id] == optIdx
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedAnswers[q.id] = optIdx }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = selected, onClick = { selectedAnswers[q.id] = optIdx })
                                        Spacer(Modifier.width(8.dp))
                                        Text(option, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (safeIdx > 0) currentQIndex = safeIdx - 1 },
                            enabled = safeIdx > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Previous")
                        }
                        if (safeIdx < activeQuestions.lastIndex) {
                            Button(
                                onClick = { currentQIndex = safeIdx + 1 },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Next")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            Button(
                                onClick = { submitCurrentExam() },
                                modifier = Modifier.weight(1f).testTag("submit_exam_button")
                            ) {
                                Text("Submit Exam")
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SectionHeader("Available Certification Exams (${coursesWithExams.size})")
                    }
                    if (coursesWithExams.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Quiz,
                                title = "No exams available yet",
                                subtitle = "Admins and instructors can publish MCQ exam banks for any course."
                            )
                        }
                    } else {
                        items(coursesWithExams, key = { it.id }) { course ->
                            val qCount = allQuestions.count { it.courseId == course.id }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(course.shortCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    Text(course.title, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "$qCount Questions • ${qCount * 2} Minutes • Passing Score: 60%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            activeCourse = course
                                            selectedAnswers.clear()
                                            currentQIndex = 0
                                            totalDurationSeconds = (qCount * 120).coerceAtLeast(120)
                                            secondsLeft = totalDurationSeconds
                                            examFinishedResult = null
                                            examStarted = true
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("start_exam_${course.id}")
                                    ) {
                                        Text("Start Timed Exam")
                                    }
                                }
                            }
                        }
                    }

                    if (myResults.isNotEmpty()) {
                        item { SectionHeader("Recent Exam Results (${myResults.size})") }
                        items(myResults, key = { it.id }) { res ->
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
                                        Text(res.courseTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${res.correctAnswers}/${res.totalQuestions} correct • ${formatTimestamp(res.takenAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = if (res.passed) SuccessGreen.copy(alpha = 0.16f) else DangerRed.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${res.scorePercent}% ${if (res.passed) "PASS" else "RETRY"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.passed) SuccessGreen else DangerRed,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentsScreen(
    initialCourseId: String?,
    assignments: List<Assignment>,
    mySubmissions: List<AssignmentSubmission>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitAssignment: (Assignment, String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    var filterCourseOnly by remember(initialCourseId) { mutableStateOf(!initialCourseId.isNullOrBlank()) }
    var activeAssignment by remember { mutableStateOf<Assignment?>(null) }
    var answerText by remember { mutableStateOf("") }
    var attachedName by remember { mutableStateOf<String?>(null) }
    var attachedUri by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Storage Access Framework document picker (Google Play Policy compliant)
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            attachedUri = uri.toString()
            var displayName = uri.lastPathSegment ?: "attachment"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && cursor.moveToFirst()) {
                        displayName = cursor.getString(nameIdx)
                    }
                }
            }
            attachedName = displayName
        }
    }

    val displayed = remember(assignments, initialCourseId, filterCourseOnly) {
        if (filterCourseOnly && !initialCourseId.isNullOrBlank()) {
            assignments.filter { it.courseId == initialCourseId }
        } else {
            assignments
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assignments & Practicals") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!initialCourseId.isNullOrBlank()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterCourseOnly,
                            onClick = { filterCourseOnly = true },
                            label = { Text("This Course") }
                        )
                        FilterChip(
                            selected = !filterCourseOnly,
                            onClick = { filterCourseOnly = false },
                            label = { Text("All Assignments") }
                        )
                    }
                }
            }

            if (displayed.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Assignment,
                        title = "No assignments posted yet",
                        subtitle = "Practical coding tasks and projects from your instructors will appear here."
                    )
                }
            } else {
                items(displayed, key = { it.id }) { assignment ->
                    val submission = mySubmissions.firstOrNull { it.assignmentId == assignment.id }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = assignment.courseTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Due: ${assignment.dueDateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(assignment.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = assignment.instructions,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Max Marks: ${assignment.maxMarks}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (submission != null) {
                                Surface(
                                    color = if (submission.status == "GRADED") SuccessGreen.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (submission.status == "GRADED")
                                                "Graded: ${submission.score}/${assignment.maxMarks}"
                                            else "Submitted • Awaiting Instructor Review",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (submission.status == "GRADED") SuccessGreen else MaterialTheme.colorScheme.primary
                                        )
                                        if (!submission.attachmentName.isNullOrBlank()) {
                                            Text(
                                                "Attachment: ${submission.attachmentName}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (!submission.teacherFeedback.isNullOrBlank()) {
                                            Text(
                                                "Instructor Feedback: ${submission.teacherFeedback}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            if (submission == null || submission.status != "GRADED") {
                                Button(
                                    onClick = {
                                        activeAssignment = assignment
                                        answerText = submission?.answerText.orEmpty()
                                        attachedName = submission?.attachmentName
                                        attachedUri = submission?.attachmentUri
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().testTag("submit_assignment_${assignment.id}")
                                ) {
                                    Text(if (submission == null) "Submit Assignment" else "Edit Submission")
                                }
                            }
                        }
                    }
                }
            }
        }

        val current = activeAssignment
        if (current != null) {
            AlertDialog(
                onDismissRequest = { activeAssignment = null },
                title = { Text("Submit: ${current.title}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = { Text("Write solution, code, or project link") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(attachedName ?: "Attach PDF / Code / Image File")
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (answerText.trim().length >= 2) {
                                onSubmitAssignment(current, answerText, attachedName, attachedUri)
                                activeAssignment = null
                            }
                        }
                    ) { Text("Submit") }
                },
                dismissButton = {
                    TextButton(onClick = { activeAssignment = null }) { Text("Cancel") }
                }
            )
        }
    }
}
