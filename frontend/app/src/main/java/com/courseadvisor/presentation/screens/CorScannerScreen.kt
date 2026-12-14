package com.courseadvisor.presentation.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.data.model.CorExtractedSubject
import com.courseadvisor.data.model.CorStudentInfo
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.MainColorBlueContainer
import com.courseadvisor.presentation.theme.MainColorOnBlueContainer
import com.courseadvisor.presentation.theme.OnSurfaceText
import com.courseadvisor.presentation.theme.OnSurfaceTextSecondary
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBg
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBorder
import com.courseadvisor.presentation.theme.StatusDanger
import com.courseadvisor.presentation.theme.StatusDangerBg
import com.courseadvisor.presentation.theme.StatusDangerBorder
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.StatusPassedBorder
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel

/**
 * Certificate of Registration (COR) Scan & Options Modal Dialog.
 * Provides Camera capture, Gallery/PDF document picking, and sample reference testing.
 */
@Composable
fun CorScannerModal(
    state: MainUiState,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val seniorMode = LocalSeniorMode.current
    val corState = state.corState

    // 1. Camera Launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            viewModel.processCorBitmap(bitmap)
        }
    }

    // 2. Document / Gallery Picker Launcher (Supports JPG, PNG, and PDF)
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.processCorUri(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!corState.isProcessingOcr) onDismiss()
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MainColorBlueContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MainColorBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Scan Certificate of Registration",
                        fontSize = if (seniorMode) 18.sp else 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceText
                    )
                    Text(
                        text = "Automatic OCR Subject Extraction",
                        fontSize = 11.5.sp,
                        color = OnSurfaceTextSecondary
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Upload or scan your official Certificate of Registration (COR). The system will automatically read your enrolled subjects, section, units, and schedule.",
                    fontSize = if (seniorMode) 14.sp else 12.5.sp,
                    color = OnSurfaceTextSecondary,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Processing / Progress Indicator
                if (corState.isProcessingOcr) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MainColorBlueContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MainColorBlue.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = MainColorBlue,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = corState.ocrStatusMessage ?: "Reading document text...",
                                fontSize = if (seniorMode) 14.sp else 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MainColorOnBlueContainer,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "On-device private OCR processing",
                                fontSize = 11.sp,
                                color = OnSurfaceTextSecondary
                            )
                        }
                    }
                } else {
                    // Option 1: Upload Image or PDF
                    Button(
                        onClick = {
                            documentLauncher.launch(arrayOf("image/*", "application/pdf"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (seniorMode) 54.dp else 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Upload Image or PDF",
                            fontSize = if (seniorMode) 16.sp else 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(color = CharcoalCardBorder)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Option 3: Quick Reference Sample Loader
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.loadSampleCor() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(TealAccent.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = TealAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Load Sample COR (MSU Naawan)",
                                    fontSize = if (seniorMode) 13.5.sp else 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnSurfaceText
                                )
                                Text(
                                    text = "Cristy Mae Alcover • FIS130, FIS134, FIS150",
                                    fontSize = 11.sp,
                                    color = OnSurfaceTextSecondary
                                )
                            }
                        }
                    }
                }

                // Error message
                if (corState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusDangerBg,
                        border = BorderStroke(1.dp, StatusDangerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = StatusDanger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = corState.errorMessage,
                                fontSize = 12.sp,
                                color = StatusDanger,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (!corState.isProcessingOcr) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = OnSurfaceTextSecondary)
                }
            }
        }
    )
}

/**
 * Review & Verification Screen for Scanned Certificate of Registration.
 * Allows students to check extracted personal info, modify incorrectly recognized text,
 * add/remove subjects, and confirm before enrolling into the database.
 */
@Composable
fun CorReviewScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val corState = state.corState
    val scanResult = corState.scanResult ?: return
    val studentInfo = scanResult.studentInfo

    var showEditStudentModal by remember { mutableStateOf(false) }
    var editingSubjectIndex by remember { mutableStateOf<Int?>(null) }
    var showAddSubjectModal by remember { mutableStateOf(false) }
    var previewExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(if (seniorMode) 18.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header with Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Verify Certificate of Registration",
                    style = if (seniorMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnSurfaceText
                )
                Text(
                    text = "Review and edit recognized details before saving.",
                    fontSize = if (seniorMode) 13.5.sp else 12.sp,
                    color = OnSurfaceTextSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusCurrentlyTakingBg,
                border = BorderStroke(1.dp, StatusCurrentlyTakingBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = StatusCurrentlyTaking,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Enrolling",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = StatusCurrentlyTaking
                    )
                }
            }
        }

        // Warnings / Discrepancy Banner
        if (scanResult.warnings.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verification Recommended",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                    }
                    scanResult.warnings.forEach { warning ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• $warning",
                            fontSize = 12.sp,
                            color = Color(0xFF78350F),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 2. Scanned Document Thumbnail Preview (Optional/Collapsible)
        if (corState.previewBitmap != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewExpanded = !previewExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MainColorBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Document Preview",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnSurfaceText
                            )
                        }
                        Icon(
                            imageVector = if (previewExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = OnSurfaceTextSecondary
                        )
                    }

                    AnimatedVisibility(visible = previewExpanded) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            Image(
                                bitmap = corState.previewBitmap.asImageBitmap(),
                                contentDescription = "Scanned COR Preview",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }

        // 3. Student Information Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Registration Details",
                        fontSize = if (seniorMode) 15.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MainColorBlue
                    )
                    IconButton(
                        onClick = { showEditStudentModal = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Student Info",
                            tint = MainColorBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                InfoRow("Student Name", studentInfo.studentName.ifBlank { "Not Detected" }, seniorMode)
                InfoRow("ID Number", studentInfo.idNumber.ifBlank { "Not Detected" }, seniorMode)
                InfoRow("Degree Program", studentInfo.degreeProgram, seniorMode)
                InfoRow("Term / AY", "${studentInfo.semester} • AY ${studentInfo.academicYear}", seniorMode)
                if (studentInfo.datePrinted.isNotBlank()) {
                    InfoRow("Date Printed", studentInfo.datePrinted, seniorMode)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        viewModel.setUpdateStudentProfileWithCor(!corState.updateStudentProfileWithCor)
                    }
                ) {
                    Checkbox(
                        checked = corState.updateStudentProfileWithCor,
                        onCheckedChange = { viewModel.setUpdateStudentProfileWithCor(it) },
                        colors = CheckboxDefaults.colors(checkedColor = MainColorBlue)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Update profile name & semester with this COR",
                        fontSize = if (seniorMode) 13.sp else 12.sp,
                        color = OnSurfaceText
                    )
                }
            }
        }

        // 4. Extracted Enrolled Subjects Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Enrolled Subjects (${scanResult.subjects.size})",
                            fontSize = if (seniorMode) 15.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSurfaceText
                        )
                        Text(
                            text = "Classified as Currently Enrolled (In-Progress)",
                            fontSize = 11.5.sp,
                            color = StatusCurrentlyTaking,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedButton(
                        onClick = { showAddSubjectModal = true },
                        border = BorderStroke(1.dp, MainColorBlue),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MainColorBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MainColorBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (scanResult.subjects.isEmpty()) {
                    Text(
                        text = "No subjects extracted. Tap '+ Add' to input subjects.",
                        fontSize = 13.sp,
                        color = OnSurfaceTextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    scanResult.subjects.forEachIndexed { index, subject ->
                        SubjectItemCard(
                            subject = subject,
                            seniorMode = seniorMode,
                            onEdit = { editingSubjectIndex = index },
                            onDelete = { viewModel.removeScannedSubject(index) }
                        )
                        if (index < scanResult.subjects.lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CharcoalCardBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Summary Row
                val totalExtractedUnits = scanResult.subjects.sumOf { it.units }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Enrolled Load",
                        fontSize = if (seniorMode) 14.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceText
                    )
                    Text(
                        text = "$totalExtractedUnits Units (${scanResult.subjects.size} Subjects)",
                        fontSize = if (seniorMode) 14.sp else 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MainColorBlue
                    )
                }
            }
        }

        // 5. Actions: Confirm & Cancel
        Button(
            onClick = { viewModel.confirmAndSaveCor() },
            enabled = !corState.isSaving && scanResult.subjects.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (seniorMode) 56.dp else 50.dp)
        ) {
            if (corState.isSaving) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Saving to Database...", fontWeight = FontWeight.Bold, color = Color.White)
            } else {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Confirm & Save Enrolled Subjects",
                    fontSize = if (seniorMode) 16.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        OutlinedButton(
            onClick = { viewModel.closeCorReview() },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (seniorMode) 50.dp else 46.dp)
        ) {
            Text(
                text = "Cancel / Retake Photo",
                fontSize = if (seniorMode) 15.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnSurfaceTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Modal: Edit Student Information
    if (showEditStudentModal) {
        EditStudentInfoDialog(
            studentInfo = studentInfo,
            onConfirm = { updated ->
                viewModel.updateScannedStudentInfo(updated)
                showEditStudentModal = false
            },
            onDismiss = { showEditStudentModal = false }
        )
    }

    // Modal: Edit Subject Entry
    editingSubjectIndex?.let { idx ->
        if (idx in scanResult.subjects.indices) {
            EditSubjectDialog(
                subject = scanResult.subjects[idx],
                onConfirm = { updated ->
                    viewModel.updateScannedSubject(idx, updated)
                    editingSubjectIndex = null
                },
                onDismiss = { editingSubjectIndex = null }
            )
        }
    }

    // Modal: Add Subject Entry
    if (showAddSubjectModal) {
        EditSubjectDialog(
            subject = CorExtractedSubject(code = "", description = "", units = 3),
            title = "Add Enrolled Subject",
            onConfirm = { newSub ->
                if (newSub.code.isNotBlank()) {
                    viewModel.addScannedSubject(newSub)
                }
                showAddSubjectModal = false
            },
            onDismiss = { showAddSubjectModal = false }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, seniorMode: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (seniorMode) 13.sp else 12.sp,
            color = OnSurfaceTextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = if (seniorMode) 13.5.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = OnSurfaceText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.8f)
        )
    }
}

@Composable
private fun SubjectItemCard(
    subject: CorExtractedSubject,
    seniorMode: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(
            1.dp,
            if (subject.isMatchedInCurriculum) StatusPassedBorder.copy(alpha = 0.6f) else StatusCurrentlyTakingBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subject.code,
                        fontSize = if (seniorMode) 16.sp else 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MainColorBlue
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${subject.section}",
                        fontSize = 12.sp,
                        color = OnSurfaceTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Match badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (subject.isMatchedInCurriculum) StatusPassedBg else StatusCurrentlyTakingBg
                    ) {
                        Text(
                            text = if (subject.isMatchedInCurriculum) "Matched" else "Verify",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (subject.isMatchedInCurriculum) StatusPassed else StatusCurrentlyTaking,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Subject",
                            tint = OnSurfaceTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Subject",
                            tint = StatusDanger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subject.description,
                fontSize = if (seniorMode) 13.5.sp else 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnSurfaceText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Units: ${subject.units}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealAccent
                )

                if (subject.schedule.isNotBlank()) {
                    Text(
                        text = "Schedule: ${subject.schedule}",
                        fontSize = 11.5.sp,
                        color = OnSurfaceTextSecondary
                    )
                }

                if (subject.room.isNotBlank()) {
                    Text(
                        text = "Room: ${subject.room}",
                        fontSize = 11.5.sp,
                        color = OnSurfaceTextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Dialog to edit extracted student metadata.
 */
@Composable
private fun EditStudentInfoDialog(
    studentInfo: CorStudentInfo,
    onConfirm: (CorStudentInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(studentInfo.studentName) }
    var idNum by remember { mutableStateOf(studentInfo.idNumber) }
    var deg by remember { mutableStateOf(studentInfo.degreeProgram) }
    var ay by remember { mutableStateOf(studentInfo.academicYear) }
    var sem by remember { mutableStateOf(studentInfo.semester) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Details", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = idNum,
                    onValueChange = { idNum = it },
                    label = { Text("ID Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = deg,
                    onValueChange = { deg = it },
                    label = { Text("Degree Program") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = ay,
                    onValueChange = { ay = it },
                    label = { Text("Academic Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sem,
                    onValueChange = { sem = it },
                    label = { Text("Semester") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        studentInfo.copy(
                            studentName = name.trim(),
                            idNumber = idNum.trim(),
                            degreeProgram = deg.trim(),
                            academicYear = ay.trim(),
                            semester = sem.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Dialog to add or edit an extracted subject.
 */
@Composable
private fun EditSubjectDialog(
    subject: CorExtractedSubject,
    title: String = "Edit Enrolled Subject",
    onConfirm: (CorExtractedSubject) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf(subject.code) }
    var section by remember { mutableStateOf(subject.section) }
    var units by remember { mutableStateOf(subject.units.toString()) }
    var description by remember { mutableStateOf(subject.description) }
    var schedule by remember { mutableStateOf(subject.schedule) }
    var room by remember { mutableStateOf(subject.room) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Subject Code (e.g. FIS130)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Subject Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = { Text("Section") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = units,
                        onValueChange = { units = it },
                        label = { Text("Units") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Schedule (e.g. TH 07:00am-09:30am)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room (e.g. TBA or RM 101)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedUnits = units.toIntOrNull() ?: 3
                    onConfirm(
                        subject.copy(
                            code = code.trim(),
                            section = section.trim().ifBlank { "Section A" },
                            units = parsedUnits,
                            description = description.trim().ifBlank { "Subject $code" },
                            schedule = schedule.trim().ifBlank { "TBA" },
                            room = room.trim().ifBlank { "TBA" }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue)
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
