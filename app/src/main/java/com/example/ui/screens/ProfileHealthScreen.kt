package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DietPreference
import com.example.data.DinacharyaCatalog
import com.example.data.FitnessGoal
import com.example.data.MetricLevel
import com.example.data.UserProfile
import com.example.ui.components.DinacharyaShellHeader
import com.example.ui.components.DinacharyaTab
import com.example.ui.components.SafeModeBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TimePickerField
import com.example.ui.theme.DinacharyaMonoLarge
import com.example.ui.theme.DinacharyaTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHealthScreen(
    profile: UserProfile,
    isSaving: Boolean,
    isAdmin: Boolean,
    onSelectTab: (DinacharyaTab) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenCoaches: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val dateLabel = remember { DinacharyaCatalog.todayDateLabel() }

    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var sex by remember(profile.sex) { mutableStateOf(profile.sex) }
    var heightText by remember(profile.heightCm) { mutableStateOf(formatCleanDouble(profile.heightCm)) }
    var weightText by remember(profile.weightKg) { mutableStateOf(formatCleanDouble(profile.weightKg)) }
    var waistText by remember(profile.waistCm) { mutableStateOf(formatCleanDouble(profile.waistCm)) }
    var hipsText by remember(profile.hipsCm) { mutableStateOf(formatCleanDouble(profile.hipsCm)) }
    var chestText by remember(profile.chestCm) { mutableStateOf(formatCleanDouble(profile.chestCm)) }
    var goal by remember(profile.goal) { mutableStateOf(FitnessGoal.fromKey(profile.goal)) }
    var diet by remember(profile.dietPreference) { mutableStateOf(DietPreference.fromKey(profile.dietPreference)) }
    var wakeTime by remember(profile.wakeTime) { mutableStateOf(profile.wakeTime.ifBlank { profile.alarmTime }) }
    var sleepTime by remember(profile.sleepTime) { mutableStateOf(profile.sleepTime.ifBlank { "10:30 PM" }) }
    var goesToGym by remember(profile.goesToGym) { mutableStateOf(profile.goesToGym) }
    var gymFocus by remember(profile.gymFocus) { mutableStateOf(profile.gymFocus.ifBlank { "Full Body Conditioning" }) }
    var notificationsEnabled by remember(profile.notificationsEnabled) { mutableStateOf(profile.notificationsEnabled) }
    var allergies by remember(profile.allergies) { mutableStateOf(profile.allergies) }
    var newAllergy by remember { mutableStateOf("") }
    var medicalFlag by remember(profile.medicalFlag) { mutableStateOf(profile.medicalFlag) }
    var savedBanner by remember { mutableStateOf(false) }

    val draftProfile = remember(
        ageText, sex, heightText, weightText, waistText, hipsText, chestText,
        goal, diet, wakeTime, sleepTime, goesToGym, gymFocus, notificationsEnabled,
        allergies, medicalFlag, profile
    ) {
        profile.copy(
            age = ageText.toIntOrNull()?.coerceIn(13, 120) ?: profile.age,
            sex = sex,
            heightCm = heightText.toDoubleOrNull()?.coerceIn(80.0, 250.0) ?: profile.heightCm,
            weightKg = weightText.toDoubleOrNull()?.coerceIn(25.0, 300.0) ?: profile.weightKg,
            waistCm = waistText.toDoubleOrNull()?.coerceIn(40.0, 200.0) ?: profile.waistCm,
            hipsCm = hipsText.toDoubleOrNull()?.coerceIn(50.0, 220.0) ?: profile.hipsCm,
            chestCm = chestText.toDoubleOrNull()?.coerceIn(50.0, 220.0) ?: profile.chestCm,
            goal = goal.key,
            dietPreference = diet.key,
            alarmTime = wakeTime,
            wakeTime = wakeTime,
            sleepTime = sleepTime,
            goesToGym = goesToGym,
            gymFocus = gymFocus,
            notificationsEnabled = notificationsEnabled,
            allergies = allergies,
            medicalFlag = medicalFlag
        )
    }

    val metrics = remember(draftProfile) { DinacharyaCatalog.calculateHealthMetrics(draftProfile) }

    val (bmiBg, bmiFg) = when (metrics.bmiStatus) {
        MetricLevel.NORMAL -> DinacharyaTheme.statusColors.successContainer to DinacharyaTheme.statusColors.onSuccessContainer
        MetricLevel.WARNING -> DinacharyaTheme.statusColors.warningContainer to DinacharyaTheme.statusColors.onWarningContainer
        MetricLevel.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DinacharyaShellHeader(
            userName = profile.displayName,
            dateLabel = dateLabel,
            alarmTime = wakeTime,
            currentTab = DinacharyaTab.PROFILE,
            onSelectTab = onSelectTab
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
                // Health Check Summary Card
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Health Check · Asian Indian Cut-offs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "BMI & Waist-to-Height",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPillBadge(
                            text = metrics.bmiLabel,
                            containerColor = bmiBg,
                            contentColor = bmiFg
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "BMI (kg/m²)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", metrics.bmi),
                                    style = DinacharyaMonoLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Normal: 18.5–22.9",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Waist-to-Height",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", metrics.whtr),
                                    style = DinacharyaMonoLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = metrics.whtrFlag,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (draftProfile.safeModeActive) {
                    SafeModeBanner()
                }

                // Day Schedule, Gym & Notifications Card
                SectionCard {
                    Text(
                        text = "Day Schedule, Gym & Alerts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimePickerField(
                            label = "Wake-up time",
                            timeValue = wakeTime,
                            onTimeSelected = { wakeTime = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_wake_time"
                        )
                        TimePickerField(
                            label = "Sleep time",
                            timeValue = sleepTime,
                            onTimeSelected = { sleepTime = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_sleep_time"
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Goes to Gym",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (goesToGym) "Tailored gym exercises enabled"
                                    else "Home bodyweight exercises active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = goesToGym,
                                onCheckedChange = { goesToGym = it; savedBanner = false },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("profile_gym_switch")
                            )
                        }
                    }

                    if (goesToGym) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DinacharyaCatalog.gymFocusOptions.forEach { focus ->
                                SelectablePillChip(
                                    label = focus,
                                    selected = gymFocus == focus,
                                    onClick = { gymFocus = focus; savedBanner = false },
                                    testTag = "profile_gym_focus_${focus.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Challenge Notifications",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Push alerts for completed, skipped & pending tasks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = {
                                    notificationsEnabled = it
                                    savedBanner = false
                                    onToggleNotifications(it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("profile_notifications_switch")
                            )
                        }
                    }
                }

                // Profile & Measurements Form
                SectionCard {
                    Text(
                        text = "Profile & Body Measurements",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonoMeasurementField(
                            label = "Age (13+ yrs)",
                            value = ageText,
                            onValueChange = { ageText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_age_input"
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Sex",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Male", "Female").forEach { option ->
                                    SelectablePillChip(
                                        label = option,
                                        selected = sex.equals(option, ignoreCase = true),
                                        onClick = { sex = option; savedBanner = false },
                                        modifier = Modifier.weight(1f),
                                        testTag = "profile_sex_${option.lowercase()}"
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonoMeasurementField(
                            label = "Height (cm)",
                            value = heightText,
                            onValueChange = { heightText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_height_input"
                        )
                        MonoMeasurementField(
                            label = "Weight (kg)",
                            value = weightText,
                            onValueChange = { weightText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_weight_input"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoMeasurementField(
                            label = "Waist (cm)",
                            value = waistText,
                            onValueChange = { waistText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_waist_input"
                        )
                        MonoMeasurementField(
                            label = "Hips (cm)",
                            value = hipsText,
                            onValueChange = { hipsText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_hips_input"
                        )
                        MonoMeasurementField(
                            label = "Chest (cm)",
                            value = chestText,
                            onValueChange = { chestText = it; savedBanner = false },
                            modifier = Modifier.weight(1f),
                            testTag = "profile_chest_input"
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FitnessGoal.entries.forEach { option ->
                                SelectablePillChip(
                                    label = option.profileLabel,
                                    selected = goal == option,
                                    onClick = { goal = option; savedBanner = false },
                                    testTag = "profile_goal_${option.key}"
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.diet_preference),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DietPreference.entries.forEach { option ->
                                SelectablePillChip(
                                    label = option.label,
                                    selected = diet == option,
                                    onClick = { diet = option; savedBanner = false },
                                    modifier = Modifier.weight(1f),
                                    testTag = "profile_diet_${option.key.lowercase()}"
                                )
                            }
                        }
                    }

                    // Allergies
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Allergies",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allergies.forEach { item ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp)
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        IconButton(
                                            onClick = {
                                                allergies = allergies.filterNot { it == item }
                                                savedBanner = false
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove $item",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newAllergy,
                                onValueChange = { newAllergy = it },
                                placeholder = { Text("Add allergy (e.g., Dairy)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val clean = newAllergy.trim().take(50)
                                    if (clean.isNotEmpty() && allergies.size < 15 && clean !in allergies) {
                                        allergies = allergies + clean
                                        newAllergy = ""
                                        savedBanner = false
                                    }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add allergy",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // Medical Flag Toggle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Medical Condition Flag",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Hides automated diet & AI targets",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = medicalFlag,
                                onCheckedChange = { medicalFlag = it; savedBanner = false },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("medical_flag_switch")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(draftProfile)
                            savedBanner = true
                        },
                        enabled = !isSaving,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Save profile & schedule",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (savedBanner) {
                        Text(
                            text = "Saved & synced to your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DinacharyaTheme.statusColors.success,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }

                // Coach & Admin Shortcuts
                Surface(
                    onClick = onOpenCoaches,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_coaches_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Personal Trainer & Dietician",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Choose and request a dedicated coach",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isAdmin) {
                    Surface(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_admin_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Admin Panel",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Manage trainers, dieticians & requests",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Sign Out
                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.sign_out),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
