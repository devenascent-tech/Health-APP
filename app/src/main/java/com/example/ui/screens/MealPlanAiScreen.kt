package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiDayPlan
import com.example.data.DietPreference
import com.example.data.DinacharyaCatalog
import com.example.data.UserProfile
import com.example.ui.AiPlannerUiState
import com.example.ui.components.DinacharyaShellHeader
import com.example.ui.components.DinacharyaTab
import com.example.ui.components.SafeModeBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.DinacharyaMonoLarge
import com.example.ui.theme.DinacharyaMonoMedium
import com.example.ui.theme.DinacharyaMonoSmall

@Composable
fun MealPlanAiScreen(
    profile: UserProfile,
    savedAiPlan: AiDayPlan?,
    aiPlannerUiState: AiPlannerUiState,
    onSelectTab: (DinacharyaTab) -> Unit,
    onSelectDiet: (DietPreference) -> Unit,
    onGenerateAiPlan: () -> Unit
) {
    val dateLabel = remember { DinacharyaCatalog.todayDateLabel() }
    val metrics = remember(profile) { DinacharyaCatalog.calculateHealthMetrics(profile) }
    val diet = DietPreference.fromKey(profile.dietPreference)
    val sampleMeals = remember(diet) { DinacharyaCatalog.sampleMealsFor(diet) }
    var consentChecked by remember { mutableStateOf(true) }
    var consentWarning by remember { mutableStateOf(false) }

    val displayedPlan: AiDayPlan? = when (aiPlannerUiState) {
        is AiPlannerUiState.Success -> aiPlannerUiState.plan
        else -> savedAiPlan
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DinacharyaShellHeader(
            userName = profile.displayName,
            dateLabel = dateLabel,
            alarmTime = profile.alarmTime,
            currentTab = DinacharyaTab.MEALS,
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
                if (profile.safeModeActive) {
                    SafeModeBanner()
                } else {
                    // Mifflin-St Jeor Targets Card
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Mifflin-St Jeor Targets",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${DinacharyaCatalog.formatIndianNumber(metrics.targetKcal)} kcal",
                                    style = DinacharyaMonoLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val allergyNote = if (profile.allergies.isEmpty()) "Balanced macros"
                                else "${profile.allergies.joinToString(", ")}-free"
                                Text(
                                    text = "${metrics.targetProteinGrams} g protein · $allergyNote",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPillBadge(
                                text = "Adult 18+",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    // Sample Meal Plan Card
                    SectionCard {
                        Text(
                            text = "Sample Meal Plan",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DietPreference.entries.forEach { option ->
                                SelectablePillChip(
                                    label = option.label,
                                    selected = diet == option,
                                    onClick = { onSelectDiet(option) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "meals_diet_${option.key.lowercase()}"
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sampleMeals.forEach { meal ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = meal.mealType,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = meal.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = meal.kcalLabel,
                                            style = DinacharyaMonoMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // AI Day Planner Card (Firebase AI Logic / Gemini)
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_planner_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.ai_planner_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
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
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Checkbox(
                                    checked = consentChecked,
                                    onCheckedChange = {
                                        consentChecked = it
                                        if (it) consentWarning = false
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("ai_consent_checkbox")
                                )
                                Text(
                                    text = stringResource(R.string.ai_consent_text),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp, end = 8.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!consentChecked) {
                                    consentWarning = true
                                } else {
                                    consentWarning = false
                                    onGenerateAiPlan()
                                }
                            },
                            enabled = aiPlannerUiState !is AiPlannerUiState.Loading,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_ai_plan_button")
                        ) {
                            if (aiPlannerUiState is AiPlannerUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Box(Modifier.size(8.dp))
                                Text(
                                    text = "Building your schedule...",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Box(Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.ai_generate_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (consentWarning) {
                            Text(
                                text = stringResource(R.string.ai_consent_required),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (aiPlannerUiState is AiPlannerUiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = aiPlannerUiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (displayedPlan != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (displayedPlan.summary.isNotBlank()) {
                                Text(
                                    text = displayedPlan.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                displayedPlan.slots.forEach { slot ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = slot.time,
                                            style = DinacharyaMonoSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                text = slot.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.End
                                            )
                                            if (slot.detail.isNotBlank()) {
                                                Text(
                                                    text = slot.detail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (aiPlannerUiState !is AiPlannerUiState.Loading) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Tap Generate AI day plan to build a personalised schedule for your profile, diet, and supplement stack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.nutrition_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}
