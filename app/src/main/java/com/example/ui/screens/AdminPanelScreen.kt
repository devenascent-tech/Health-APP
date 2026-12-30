package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CoachAssignmentRequest
import com.example.data.SpecialistProfile
import com.example.ui.DataUiState
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.DinacharyaMonoSmall
import com.example.ui.theme.DinacharyaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    specialistsState: DataUiState<List<SpecialistProfile>>,
    allRequestsState: DataUiState<List<CoachAssignmentRequest>>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSaveSpecialist: (SpecialistProfile, () -> Unit) -> Unit,
    onToggleSpecialistActive: (String, Boolean) -> Unit,
    onDeleteSpecialist: (String) -> Unit,
    onUpdateRequestStatus: (String, String) -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf("specialists") }
    var editorTarget by remember { mutableStateOf<SpecialistProfile?>(null) }
    var deleteCandidate by remember { mutableStateOf<SpecialistProfile?>(null) }

    val specialists = (specialistsState as? DataUiState.Success)?.data.orEmpty()
    val requests = (allRequestsState as? DataUiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        ContextualBackHeader(
            title = "Admin Panel",
            subtitle = "Manage trainers, dieticians & requests",
            countBadge = if (activeTab == "specialists") specialists.size.toString() else requests.size.toString(),
            onBack = onBack
        )

        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                SectionCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Admin access required",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Only verified Dinacharya administrators can add trainer/dietician profiles or approve assignments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            return@Column
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Segmented Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectablePillChip(
                        label = "Specialists (${specialists.size})",
                        selected = activeTab == "specialists",
                        onClick = { activeTab = "specialists" },
                        modifier = Modifier.weight(1f),
                        testTag = "admin_tab_specialists"
                    )
                    SelectablePillChip(
                        label = "Requests (${requests.size})",
                        selected = activeTab == "requests",
                        onClick = { activeTab = "requests" },
                        modifier = Modifier.weight(1f),
                        testTag = "admin_tab_requests"
                    )
                }

                if (activeTab == "specialists") {
                    Button(
                        onClick = { editorTarget = SpecialistProfile() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_add_specialist_button")
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Box(Modifier.size(8.dp))
                        Text(
                            text = "Add Personal Trainer / Dietician",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    when (specialistsState) {
                        is DataUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        is DataUiState.Error -> {
                            SectionCard {
                                Text(
                                    text = specialistsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is DataUiState.Success -> {
                            if (specialists.isEmpty()) {
                                SectionCard {
                                    Text(
                                        text = "No specialist profiles yet. Tap the button above to publish your first Personal Trainer or Dietician.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                specialists.forEach { specialist ->
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = specialist.name,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${if (specialist.role == "dietician") "Dietician" else "Personal Trainer"} · ${specialist.specialty}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${specialist.experienceYears} yrs · ${specialist.monthlyFee}",
                                                    style = DinacharyaMonoSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            StatusPillBadge(
                                                text = if (specialist.active) "Active" else "Hidden",
                                                containerColor = if (specialist.active) DinacharyaTheme.statusColors.successContainer
                                                else MaterialTheme.colorScheme.surfaceContainer,
                                                contentColor = if (specialist.active) DinacharyaTheme.statusColors.onSuccessContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Visible",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Switch(
                                                    checked = specialist.active,
                                                    onCheckedChange = { onToggleSpecialistActive(specialist.id, it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                                    )
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(
                                                    onClick = { editorTarget = specialist },
                                                    modifier = Modifier.testTag("admin_edit_${specialist.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Edit,
                                                        contentDescription = "Edit ${specialist.name}",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { deleteCandidate = specialist },
                                                    modifier = Modifier.testTag("admin_delete_${specialist.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "Delete ${specialist.name}",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (allRequestsState) {
                        is DataUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        is DataUiState.Error -> {
                            SectionCard {
                                Text(
                                    text = allRequestsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is DataUiState.Success -> {
                            if (requests.isEmpty()) {
                                SectionCard {
                                    Text(
                                        text = "No member assignment requests yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                requests.forEach { req ->
                                    val (statusBg, statusFg, statusLabel) = when (req.status) {
                                        "assigned" -> Triple(
                                            DinacharyaTheme.statusColors.successContainer,
                                            DinacharyaTheme.statusColors.onSuccessContainer,
                                            "Assigned"
                                        )
                                        "declined" -> Triple(
                                            MaterialTheme.colorScheme.errorContainer,
                                            MaterialTheme.colorScheme.onErrorContainer,
                                            "Declined"
                                        )
                                        else -> Triple(
                                            DinacharyaTheme.statusColors.warningContainer,
                                            DinacharyaTheme.statusColors.onWarningContainer,
                                            "Requested"
                                        )
                                    }
                                    SectionCard {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.userName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Requested: ${req.specialistName} (${if (req.specialistRole == "dietician") "Dietician" else "Trainer"})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusPillBadge(
                                                text = statusLabel,
                                                containerColor = statusBg,
                                                contentColor = statusFg
                                            )
                                        }
                                        if (req.notes.isNotBlank()) {
                                            Text(
                                                text = req.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onUpdateRequestStatus(req.id, "assigned") },
                                                enabled = req.status != "assigned",
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_assign_${req.id}")
                                            ) {
                                                Text("Assign", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = { onUpdateRequestStatus(req.id, "declined") },
                                                enabled = req.status != "declined",
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_decline_${req.id}")
                                            ) {
                                                Text(
                                                    text = "Decline",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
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
    }

    editorTarget?.let { target ->
        SpecialistEditorSheet(
            initial = target,
            isSaving = isSaving,
            onDismiss = { editorTarget = null },
            onSave = { updated ->
                onSaveSpecialist(updated) {
                    editorTarget = null
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This removes the profile from the coach directory.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSpecialist(target.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpecialistEditorSheet(
    initial: SpecialistProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (SpecialistProfile) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var role by remember(initial) { mutableStateOf(if (initial.role == "dietician") "dietician" else "trainer") }
    var specialty by remember(initial) { mutableStateOf(initial.specialty) }
    var expText by remember(initial) { mutableStateOf(initial.experienceYears.toString()) }
    var certification by remember(initial) { mutableStateOf(initial.certification) }
    var monthlyFee by remember(initial) { mutableStateOf(initial.monthlyFee) }
    var availability by remember(initial) { mutableStateOf(initial.availability) }
    var bio by remember(initial) { mutableStateOf(initial.bio) }
    var active by remember(initial) { mutableStateOf(initial.active) }
    var formError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial.id.isBlank()) "Add Specialist Profile" else "Edit Specialist Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePillChip(
                    label = "Personal Trainer",
                    selected = role == "trainer",
                    onClick = { role = "trainer" },
                    modifier = Modifier.weight(1f),
                    testTag = "editor_role_trainer"
                )
                SelectablePillChip(
                    label = "Dietician",
                    selected = role == "dietician",
                    onClick = { role = "dietician" },
                    modifier = Modifier.weight(1f),
                    testTag = "editor_role_dietician"
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; formError = null },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_name_input")
            )
            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it; formError = null },
                label = { Text("Specialty (e.g., Strength & Fat Loss)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_specialty_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = expText,
                    onValueChange = { expText = it },
                    label = { Text("Years Exp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = monthlyFee,
                    onValueChange = { monthlyFee = it },
                    label = { Text("Monthly Fee") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = certification,
                onValueChange = { certification = it },
                label = { Text("Certification (e.g., ACE / RD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = availability,
                onValueChange = { availability = it },
                label = { Text("Availability (e.g., Mon–Sat · 6–10 AM)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 400) bio = it },
                label = { Text("Short Bio") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Visible to members",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            if (formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanSpec = specialty.trim()
                    if (cleanName.length < 2) {
                        formError = "Please enter a name (at least 2 characters)."
                        return@Button
                    }
                    if (cleanSpec.length < 2) {
                        formError = "Please enter a specialty."
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            name = cleanName,
                            role = role,
                            specialty = cleanSpec,
                            experienceYears = expText.toIntOrNull()?.coerceIn(0, 60) ?: 1,
                            certification = certification.trim(),
                            monthlyFee = monthlyFee.trim().ifBlank { "₹2,499/mo" },
                            availability = availability.trim().ifBlank { "Mon–Sat · 6 AM – 9 PM" },
                            bio = bio.trim(),
                            active = active
                        )
                    )
                },
                enabled = !isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("editor_save_specialist_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (initial.id.isBlank()) "Publish Profile" else "Save Changes",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
