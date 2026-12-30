package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DietPreference
import com.example.data.DinacharyaCatalog
import com.example.data.FitnessGoal
import com.example.data.UserProfile
import com.example.ui.CheckoutItem
import com.example.ui.components.OnboardingHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TimePickerField
import com.example.ui.theme.DinacharyaMonoMedium
import com.example.ui.theme.DinacharyaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    isSignedIn: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    initialProfile: UserProfile,
    isAuthLoading: Boolean,
    isSaving: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenCheckout: (CheckoutItem) -> Unit,
    onWebStoreClick: (String, String, String) -> Unit,
    onSaveAndStart: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var ageText by remember(initialProfile.age) { mutableStateOf(initialProfile.age.toString()) }
    var heightText by remember(initialProfile.heightCm) { mutableStateOf(formatCleanDouble(initialProfile.heightCm)) }
    var weightText by remember(initialProfile.weightKg) { mutableStateOf(formatCleanDouble(initialProfile.weightKg)) }
    var waistText by remember(initialProfile.waistCm) { mutableStateOf(formatCleanDouble(initialProfile.waistCm)) }
    var diet by remember(initialProfile.dietPreference) { mutableStateOf(DietPreference.fromKey(initialProfile.dietPreference)) }
    var goal by remember(initialProfile.goal) {
        val parsed = FitnessGoal.fromKey(initialProfile.goal)
        mutableStateOf(if (parsed == FitnessGoal.MAINTAIN) FitnessGoal.MUSCLE else parsed)
    }
    var ownedSupplement by remember(initialProfile.purchasedSupplement) { mutableStateOf(initialProfile.purchasedSupplement) }
    var wakeTime by remember(initialProfile.wakeTime) { mutableStateOf(initialProfile.wakeTime.ifBlank { initialProfile.alarmTime }) }
    var sleepTime by remember(initialProfile.sleepTime) { mutableStateOf(initialProfile.sleepTime.ifBlank { "10:30 PM" }) }
    var goesToGym by remember(initialProfile.goesToGym) { mutableStateOf(initialProfile.goesToGym) }
    var gymFocus by remember(initialProfile.gymFocus) { mutableStateOf(initialProfile.gymFocus.ifBlank { "Full Body Conditioning" }) }
    var notificationsEnabled by remember(initialProfile.notificationsEnabled) { mutableStateOf(initialProfile.notificationsEnabled) }
    var searchQuery by remember { mutableStateOf("") }
    var webNoteVisible by remember { mutableStateOf(false) }

    val recommendation = remember(goal, ownedSupplement) {
        DinacharyaCatalog.recommendationFor(goal.key, ownedSupplement)
    }

    val filteredProducts = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            DinacharyaCatalog.allProducts.filter {
                it.id in listOf("omega3_d3", "plant_protein", "ashwagandha_ksm66")
            }
        } else {
            DinacharyaCatalog.allProducts.filter {
                it.name.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.tag.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        OnboardingHeader(
            badgeText = if (isSignedIn) "Ready" else stringResource(R.string.badge_new_user)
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
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Login / Account Card (Google Sign-In via Credential Manager)
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isSignedIn) "Account connected" else stringResource(R.string.sign_in_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.sign_in_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DinacharyaTheme.statusColors.successContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = DinacharyaTheme.statusColors.onSuccessContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = userDisplayName?.ifBlank { "Google Account" } ?: "Google Account",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DinacharyaTheme.statusColors.onSuccessContainer
                                    )
                                    if (!userEmail.isNullOrBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DinacharyaTheme.statusColors.onSuccessContainer
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onGoogleSignInClick,
                            enabled = !isAuthLoading,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Box(Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.sign_in_google_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // 2. Your Measurements
                SectionCard {
                    Text(
                        text = stringResource(R.string.your_measurements),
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
                            onValueChange = { ageText = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_age_input"
                        )
                        MonoMeasurementField(
                            label = "Height (cm)",
                            value = heightText,
                            onValueChange = { heightText = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_height_input"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonoMeasurementField(
                            label = "Weight (kg)",
                            value = weightText,
                            onValueChange = { weightText = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_weight_input"
                        )
                        MonoMeasurementField(
                            label = "Waist (cm)",
                            value = waistText,
                            onValueChange = { waistText = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_waist_input"
                        )
                    }
                }

                // 2b. Your Day Schedule & Gym Preference
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Your Day Schedule & Gym",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Start your daily routine on your preferred wake-up and sleep window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimePickerField(
                            label = "Wake-up time",
                            timeValue = wakeTime,
                            onTimeSelected = { wakeTime = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_wake_time"
                        )
                        TimePickerField(
                            label = "Sleep time",
                            timeValue = sleepTime,
                            onTimeSelected = { sleepTime = it },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_sleep_time"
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
                                    text = "Do you go to the gym?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (goesToGym) "Suggests gym machine & weight workouts"
                                    else "Suggests home & bodyweight workouts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = goesToGym,
                                onCheckedChange = { goesToGym = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("onboarding_gym_switch")
                            )
                        }
                    }

                    if (goesToGym) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Preferred gym focus",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DinacharyaCatalog.gymFocusOptions.forEach { focus ->
                                    SelectablePillChip(
                                        label = focus,
                                        selected = gymFocus == focus,
                                        onClick = { gymFocus = focus },
                                        testTag = "onboarding_gym_focus_${focus.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                                    )
                                }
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
                                    text = "Challenge notifications",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Alerts for completed, skipped & pending challenges",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { notificationsEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("onboarding_notifications_switch")
                            )
                        }
                    }
                }

                // 3. Diet & Result Wanted
                SectionCard {
                    Text(
                        text = stringResource(R.string.diet_preference),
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
                                onClick = { diet = option },
                                modifier = Modifier.weight(1f),
                                testTag = "onb_diet_${option.key.lowercase()}"
                            )
                        }
                    }

                    Box(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.result_you_want),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(FitnessGoal.LOSE, FitnessGoal.GAIN, FitnessGoal.MUSCLE).forEach { option ->
                            SelectablePillChip(
                                label = option.label,
                                selected = goal == option,
                                onClick = { goal = option },
                                modifier = Modifier.weight(1f),
                                testTag = "onb_goal_${option.key}"
                            )
                        }
                    }
                }

                // 4. Purchased Supplements
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.purchased_supplement),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.purchased_supplement_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DinacharyaCatalog.ownedSupplementOptions.forEach { (key, label) ->
                            SelectablePillChip(
                                label = label,
                                selected = ownedSupplement == key,
                                onClick = { ownedSupplement = key },
                                testTag = "owned_supp_${key.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                            )
                        }
                    }
                }

                // 5. Recommended Stack Booster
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
                                text = stringResource(R.string.recommended_stack_booster),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = recommendation.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPillBadge(
                            text = stringResource(R.string.speeds_goal),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    Text(
                        text = recommendation.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recommendation.priceMeta,
                            style = DinacharyaMonoMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.in_app_or_web_store),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onOpenCheckout(
                                    CheckoutItem(
                                        productId = recommendation.productId,
                                        name = recommendation.title,
                                        priceDisplay = recommendation.priceOnly
                                    )
                                )
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("buy_booster_in_app_button")
                        ) {
                            Icon(Icons.Filled.ShoppingBag, null, Modifier.size(16.dp))
                            Box(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.buy_in_app),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                webNoteVisible = true
                                onWebStoreClick(
                                    recommendation.productId,
                                    recommendation.title,
                                    recommendation.priceOnly
                                )
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(DinacharyaCatalog.WEB_STORE_URL))
                                    )
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("buy_booster_web_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                            Box(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.buy_on_website),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }

                    if (webNoteVisible) {
                        Text(
                            text = "Opening dinacharya.in/store with your stack pre-selected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 6. Search More Products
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
                                text = stringResource(R.string.search_more_products),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.search_more_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            onClick = onOpenStore,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("view_all_supplements_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.view_all),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Whey, Creatine, Omega-3...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.content_desc_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_product_search")
                    )

                    if (filteredProducts.isEmpty()) {
                        Text(
                            text = "No matching supplements found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredProducts.forEach { product ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = product.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${product.priceDisplay} · ${product.servingsLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                onOpenCheckout(
                                                    CheckoutItem(
                                                        productId = product.id,
                                                        name = product.name,
                                                        priceDisplay = product.priceDisplay
                                                    )
                                                )
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("quick_buy_${product.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Buy",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary Submit CTA
                Button(
                    onClick = {
                        val updated = initialProfile.copy(
                            displayName = userDisplayName?.ifBlank { initialProfile.displayName } ?: initialProfile.displayName,
                            age = ageText.toIntOrNull()?.coerceIn(13, 120) ?: 29,
                            heightCm = heightText.toDoubleOrNull()?.coerceIn(80.0, 250.0) ?: 174.0,
                            weightKg = weightText.toDoubleOrNull()?.coerceIn(25.0, 300.0) ?: 68.5,
                            waistCm = waistText.toDoubleOrNull()?.coerceIn(40.0, 200.0) ?: 84.0,
                            dietPreference = diet.key,
                            goal = goal.key,
                            purchasedSupplement = ownedSupplement,
                            alarmTime = wakeTime,
                            wakeTime = wakeTime,
                            sleepTime = sleepTime,
                            goesToGym = goesToGym,
                            gymFocus = gymFocus,
                            notificationsEnabled = notificationsEnabled,
                            onboardingDone = true
                        )
                        onSaveAndStart(updated)
                    },
                    enabled = !isSaving && !isAuthLoading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_start_routine_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isSignedIn) stringResource(R.string.save_start_routine)
                            else "Sign in & start daily routine",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Box(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun MonoMeasurementField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = DinacharyaMonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

fun formatCleanDouble(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", value)
