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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CoachAssignmentRequest
import com.example.data.SpecialistProfile
import com.example.ui.DataUiState
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.DinacharyaMonoMedium
import com.example.ui.theme.DinacharyaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachScreen(
    specialistsState: DataUiState<List<SpecialistProfile>>,
    myRequestsState: DataUiState<List<CoachAssignmentRequest>>,
    isAdmin: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSubmitRequest: (SpecialistProfile, String, () -> Unit) -> Unit,
    onCancelRequest: (String) -> Unit
) {
    BackHandler { onBack() }

    var roleFilter by remember { mutableStateOf("all") }
    var selectedSpecialist by remember { mutableStateOf<SpecialistProfile?>(null) }
    var requestNotes by remember { mutableStateOf("") }

    val allSpecialists = (specialistsState as? DataUiState.Success)?.data.orEmpty()
    val activeSpecialists = remember(allSpecialists, roleFilter) {
        allSpecialists.filter { specialist ->
            specialist.active && (roleFilter == "all" || specialist.role.equals(roleFilter, ignoreCase = true))
        }
    }
    val myRequests = (myRequestsState as? DataUiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        ContextualBackHeader(
            title = "Coaches & Dieticians",
            subtitle = "Choose a personal trainer or dietician",
            countBadge = activeSpecialists.size.toString(),
            onBack = onBack
        )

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
                // Filter Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "all" to "All",
                        "trainer" to "Personal Trainer",
                        "dietician" to "Dietician"
                    ).forEach { (key, label) ->
                        SelectablePillChip(
                            label = label,
                            selected = roleFilter == key,
                            onClick = { roleFilter = key },
                            modifier = Modifier.weight(1f),
                            testTag = "coach_filter_$key"
                        )
                    }
                }

                // My Active / Pending Assignments
                if (myRequests.isNotEmpty()) {
                    SectionCard {
                        Text(
                            text = "My Coach Requests",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        myRequests.forEach { request ->
                            val (statusBg, statusFg, statusLabel) = when (request.status) {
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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = request.specialistName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (request.specialistRole == "dietician") "Dietician" else "Personal Trainer",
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
                                    if (request.notes.isNotBlank()) {
                                        Text(
                                            text = request.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (request.status != "assigned") {
                                        OutlinedButton(
                                            onClick = { onCancelRequest(request.id) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("cancel_coach_request_${request.id}")
                                        ) {
                                            Text(
                                                text = "Remove request",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Specialists Listing
                when (specialistsState) {
                    is DataUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is DataUiState.Error -> {
                        SectionCard {
                            Text(
                                text = "Could not load coaches right now: ${specialistsState.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    is DataUiState.Success -> {
                        if (activeSpecialists.isEmpty()) {
                            SectionCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SupportAgent,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = "No coaches published yet",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Once your team adds certified personal trainers and dieticians in the Admin Panel, they will appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    if (isAdmin) {
                                        Button(
                                            onClick = onOpenAdmin,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("empty_state_open_admin_button")
                                        ) {
                                            Icon(Icons.Filled.AdminPanelSettings, null, Modifier.size(18.dp))
                                            Box(Modifier.size(8.dp))
                                            Text("Open Admin Panel")
                                        }
                                    }
                                }
                            }
                        } else {
                            activeSpecialists.forEach { specialist ->
                                val alreadyRequested = myRequests.any {
                                    it.specialistId == specialist.id && it.status in listOf("requested", "assigned")
                                }
                                val isDietician = specialist.role.equals("dietician", ignoreCase = true)

                                SectionCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isDietician) Icons.Filled.Restaurant else Icons.Filled.FitnessCenter,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = specialist.name,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = specialist.specialty,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        StatusPillBadge(
                                            text = if (isDietician) "Dietician" else "Trainer",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }

                                    if (specialist.bio.isNotBlank()) {
                                        Text(
                                            text = specialist.bio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${specialist.experienceYears} yrs exp" +
                                                    if (specialist.certification.isNotBlank()) " · ${specialist.certification}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = specialist.availability,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = specialist.monthlyFee,
                                            style = DinacharyaMonoMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            requestNotes = ""
                                            selectedSpecialist = specialist
                                        },
                                        enabled = !alreadyRequested,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("request_coach_${specialist.id}")
                                    ) {
                                        Text(
                                            text = if (alreadyRequested) "Already Requested / Assigned" else "Request Assignment",
                                            style = MaterialTheme.typography.labelLarge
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

    selectedSpecialist?.let { specialist ->
        ModalBottomSheet(
            onDismissRequest = { selectedSpecialist = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Request Assignment",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = specialist.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { selectedSpecialist = null }) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = requestNotes,
                    onValueChange = { if (it.length <= 300) requestNotes = it },
                    label = { Text("Your goal, preferred slot, or notes (optional)") },
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("coach_request_notes_input")
                )

                Button(
                    onClick = {
                        onSubmitRequest(specialist, requestNotes) {
                            selectedSpecialist = null
                        }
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
                        .testTag("submit_coach_request_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Confirm Request",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
