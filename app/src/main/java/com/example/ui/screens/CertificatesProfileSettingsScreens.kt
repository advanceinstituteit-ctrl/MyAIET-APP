package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppStrings
import com.example.core.UserPrefs
import com.example.data.Announcement
import com.example.data.AnnouncementCategory
import com.example.data.Certificate
import com.example.data.Enrollment
import com.example.data.ExamResult
import com.example.data.InstituteSettings
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMetricTile
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.CertVerifyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificatesScreen(
    certificates: List<Certificate>,
    verifyState: CertVerifyState,
    onBack: () -> Unit,
    onVerifyCode: (String) -> Unit
) {
    val context = LocalContext.current
    var verifyInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Certificates & Verification") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Verification Box
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Verify AIET Certificate ID", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = verifyInput,
                            onValueChange = { verifyInput = it },
                            placeholder = { Text("e.g. AIET-2026-PY101-A1B2C3") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("verify_cert_input")
                        )
                        Button(
                            onClick = { onVerifyCode(verifyInput) },
                            modifier = Modifier.fillMaxWidth().testTag("verify_cert_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Verify Authenticity")
                        }
                        when (verifyState) {
                            CertVerifyState.Idle -> Unit
                            CertVerifyState.Loading -> CircularProgressIndicator(Modifier.size(24.dp))
                            is CertVerifyState.Found -> {
                                val c = verifyState.certificate
                                Surface(
                                    color = SuccessGreen.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text("Verified Authentic Credential", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                                            Text("${c.studentName} • ${c.courseTitle} (${c.grade})", style = MaterialTheme.typography.bodySmall)
                                            Text("Issued: ${formatTimestamp(c.issuedAt)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            is CertVerifyState.NotFound -> {
                                Text("No verified certificate found for ID: ${verifyState.query}", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            }
                            is CertVerifyState.Error -> {
                                Text(verifyState.message, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            }
                        }
                    }
                }
            }

            item { SectionHeader("My Earned Certificates (${certificates.size})") }

            if (certificates.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.WorkspacePremium,
                        title = "No certificates earned yet",
                        subtitle = "Complete all lessons in a course or pass an Online Examination (60%+) to unlock your verified AIET certificate."
                    )
                }
            } else {
                items(certificates, key = { it.id }) { cert ->
                    CertificatePreviewCard(
                        cert = cert,
                        onShare = {
                            val shareText = buildString {
                                appendLine("AIET Verified Course Completion Certificate")
                                appendLine("Student: ${cert.studentName}")
                                appendLine("Course: ${cert.courseTitle}")
                                appendLine("Grade: ${cert.grade}")
                                appendLine("Date: ${formatTimestamp(cert.issuedAt)}")
                                appendLine("Certificate ID: ${cert.certificateCode}")
                                appendLine("Issued by: ${cert.issuedBy}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share AIET Certificate"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CertificatePreviewCard(cert: Certificate, onShare: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, GoldBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(NavyDeep, NavySurface)))
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldBright, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "AIET • CERTIFICATE OF COMPLETION",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Advanced Institute of Education & Technology",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBBD2F5)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "This proudly certifies that",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9EB6DC)
                )
                Text(
                    text = cert.studentName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "has successfully completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9EB6DC)
                )
                Text(
                    text = cert.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldBright,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "ID: ${cert.certificateCode} • ${cert.grade}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Issued ${formatTimestamp(cert.issuedAt)} • ${cert.issuedBy}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBBD2F5)
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onShare,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Verified Credential", color = GoldBright)
                }
            }
        }
    }
}

@Composable
fun StudentProfileScreen(
    lang: String,
    profile: UserProfile?,
    resolvedRole: UserRole,
    myEnrollments: List<Enrollment>,
    myResults: List<ExamResult>,
    myCertificates: List<Certificate>,
    onSaveProfile: (String, String?, String?, String) -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMyLearning: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var editPhone by remember(profile) { mutableStateOf(profile?.phone.orEmpty()) }
    var editBio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }

    val avgScore = remember(myResults) {
        if (myResults.isEmpty()) 0 else myResults.map { it.scorePercent }.average().toInt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(AppStrings.navProfile(lang), style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                    Icon(Icons.Default.Settings, contentDescription = AppStrings.settings(lang))
                }
            }
        }

        // Profile Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(84.dp).clip(CircleShape)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (profile?.displayName?.firstOrNull() ?: 'A').uppercase(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile?.displayName?.ifBlank { "AIET Learner" } ?: "AIET Learner",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (!profile?.email.isNullOrBlank()) {
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    RoleBadgeChip(resolvedRole)
                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = profile?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Personal Details")
                    }
                }
            }
        }

        // Learning Stats Grid
        item {
            SectionHeader("Learning Statistics")
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("Enrolled", "${myEnrollments.size}", Icons.Default.School, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatMetricTile("Completed", "${myEnrollments.count { it.status == "COMPLETED" }}", Icons.Default.CheckCircle, SuccessGreen, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("Avg Exam", "$avgScore%", Icons.Default.Quiz, CyanAccent, Modifier.weight(1f))
                StatMetricTile("Certificates", "${myCertificates.size}", Icons.Default.WorkspacePremium, GoldAccent, Modifier.weight(1f))
            }
        }

        // Quick Links
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    TextButton(onClick = onOpenMyLearning, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text("My Enrolled Courses (${myEnrollments.size})", modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider()
                    TextButton(onClick = onOpenCertificates, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text("Certificates & Verification (${myCertificates.size})", modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider()
                    TextButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Settings, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text("Language, Dark Mode, Security & Logout", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone Number") }, singleLine = true)
                    OutlinedTextField(value = editBio, onValueChange = { editBio = it }, label = { Text("Learning Goals / Bio") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.isNotBlank()) {
                        onSaveProfile(editName, editPhone, editBio, lang)
                        showEditDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    announcements: List<Announcement>,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<AnnouncementCategory?>(null) }
    val filtered = remember(announcements, selectedCategory) {
        if (selectedCategory == null) announcements
        else announcements.filter { it.categoryEnum() == selectedCategory }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications & Notices") },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${announcements.size})") }
                        )
                    }
                    items(AnnouncementCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Notifications,
                        title = "All caught up!",
                        subtitle = "Course updates, new lectures, exam alerts, and institute notices appear here."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { notice ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(notice.categoryEnum().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(formatTimestamp(notice.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(notice.title, style = MaterialTheme.typography.titleMedium)
                            Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Posted by ${notice.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    instituteSettings: InstituteSettings,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppStrings.settings(prefs.language)) },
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
            // Appearance & Language
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Preferences", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                                    Text("Midnight Academy theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = prefs.darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("settings_dark_mode_switch")
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text("Language / भाषा", style = MaterialTheme.typography.bodyLarge)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = prefs.language == "en",
                                    onClick = { onChangeLanguage("en") },
                                    label = { Text("English") }
                                )
                                FilterChip(
                                    selected = prefs.language == "hi",
                                    onClick = { onChangeLanguage("hi") },
                                    label = { Text("हिंदी") }
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Course & Exam Alerts", style = MaterialTheme.typography.bodyLarge)
                                    Text("Deadlines & institute notices", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = prefs.notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                        }
                    }
                }
            }

            // Legal & Support
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        TextButton(
                            onClick = {
                                infoDialogTitle = "Privacy Policy"
                                infoDialogBody = "AIET isolates student PII (email, phone, profile) with zero-trust Firestore rules so only you and verified AIET administrators can view account details. No API keys or secrets are stored on device."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Policy, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text("Privacy Policy", modifier = Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider()
                        TextButton(
                            onClick = {
                                infoDialogTitle = "Terms & Conditions"
                                infoDialogBody = "All AIET course materials, exam banks, and digital certificates are issued under the ${instituteSettings.instituteName} Academic Honor Code. Certificates carry a unique verifiable ID."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GppGood, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text("Terms & Conditions", modifier = Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider()
                        TextButton(
                            onClick = {
                                infoDialogTitle = "Help & Support"
                                infoDialogBody = "${instituteSettings.instituteName}\nTagline: ${instituteSettings.tagline}\n\nSupport Email: ${instituteSettings.supportEmail}\nHelpline: ${instituteSettings.supportPhone}\n\nAccount Security: Your sign-in is protected by Google Identity Services. Manage password & 2FA in your Google Account security settings."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Help, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text("Help & Support", modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Logout
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, DangerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_logout_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = DangerRed)
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.signOut(prefs.language), color = DangerRed, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (infoDialogTitle != null) {
            AlertDialog(
                onDismissRequest = { infoDialogTitle = null },
                title = { Text(infoDialogTitle.orEmpty()) },
                text = { Text(infoDialogBody) },
                confirmButton = { TextButton(onClick = { infoDialogTitle = null }) { Text("OK") } }
            )
        }
    }
}
