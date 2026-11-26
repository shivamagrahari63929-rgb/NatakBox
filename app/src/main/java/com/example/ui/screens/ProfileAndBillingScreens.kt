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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContactSupport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.firebase.signOut
import com.example.data.model.AppSettings
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentRecord
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionTier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.preferences.OttStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal

@Composable
fun ProfileScreen(
    strings: OttStrings,
    userProfile: UserProfile?,
    userRole: UserRole,
    appSettings: AppSettings,
    onSetLanguage: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    val activeLang = userProfile?.preferredLanguage ?: "en"
    val tier = userProfile?.parsedTier ?: SubscriptionTier.FREE

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (!userProfile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userProfile?.photoUrl,
                            contentDescription = "Profile avatar",
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(CinemaCrimson)
                        ) {
                            Text(
                                text = (userProfile?.displayName?.firstOrNull() ?: 'N').uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile?.displayName?.ifBlank { "NatakBox Viewer" } ?: "NatakBox Viewer",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = userProfile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = if (activeLang == "hi") tier.labelHi else tier.labelEn,
                                color = if (tier == SubscriptionTier.FREE) Color.White else RoyalGold
                            )
                            if (userRole != UserRole.USER) {
                                StatusPill(text = userRole.name.replace("_", " "), color = CinemaCrimson)
                            }
                        }
                    }
                    IconButton(onClick = { showEditNameDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit display name")
                    }
                }
            }
        }

        if (userRole != UserRole.USER) {
            item {
                Button(
                    onClick = onOpenAdminStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_admin_studio_button")
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.adminStudio} (${userRole.name.replace("_", " ")})", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = RoyalGold)
                        Spacer(Modifier.width(12.dp))
                        Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeLang == "en",
                            onClick = { onSetLanguage("en") },
                            label = { Text("English") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = activeLang == "hi",
                            onClick = { onSetLanguage("hi") },
                            label = { Text("हिंदी") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        item {
            ProfileMenuItem(
                icon = Icons.Rounded.WorkspacePremium,
                title = strings.subscriptionPlans,
                subtitle = if (activeLang == "hi") tier.labelHi else tier.labelEn,
                tint = RoyalGold,
                onClick = onOpenSubscriptions,
                testTag = "profile_subscriptions_item"
            )
        }

        item {
            ProfileMenuItem(
                icon = Icons.Rounded.Notifications,
                title = strings.notifications,
                subtitle = "Release alerts & announcements",
                tint = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenNotifications
            )
        }

        item {
            ProfileMenuItem(
                icon = Icons.Rounded.PrivacyTip,
                title = strings.privacyPolicy,
                subtitle = "Data protection & streaming privacy",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = {
                    infoDialogTitle = strings.privacyPolicy
                    infoDialogBody = "NatakBox OTT secures all personal profiles, watchlists, and watch history per-user in Firebase Firestore using verified Google Sign-In credentials. We never sell personal viewing records."
                }
            )
        }

        item {
            ProfileMenuItem(
                icon = Icons.Rounded.Description,
                title = strings.termsConditions,
                subtitle = "Content licensing & subscription terms",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = {
                    infoDialogTitle = strings.termsConditions
                    infoDialogBody = "All movies and web series streamed on NatakBox OTT are licensed for personal, non-commercial viewing. Premium subscriptions are managed via Google Play Billing and verified server-side."
                }
            )
        }

        item {
            ProfileMenuItem(
                icon = Icons.Rounded.ContactSupport,
                title = strings.contactSupport,
                subtitle = appSettings.supportEmail,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = {
                    infoDialogTitle = strings.contactSupport
                    infoDialogBody = "Support Email: ${appSettings.supportEmail}\nPlatform: NatakBox OTT\nTagline: ${appSettings.tagline}"
                }
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { signOut(credentialManager, scope) },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = VelvetCharcoal,
            title = { Text("Update Display Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (nameInput.isNotBlank()) {
                        onUpdateDisplayName(nameInput)
                        showEditNameDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            containerColor = VelvetCharcoal,
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SubscriptionScreen(
    strings: OttStrings,
    userProfile: UserProfile?,
    subscriptionsState: UiState<List<SubscriptionRecord>>,
    paymentsState: UiState<List<PaymentRecord>>,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTier = userProfile?.parsedTier ?: SubscriptionTier.FREE
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(8.dp))
                Text(strings.subscriptionPlans, style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("CURRENT MEMBERSHIP", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                    Spacer(Modifier.height(4.dp))
                    Text(activeTier.labelEn, style = MaterialTheme.typography.headlineMedium)
                    val latestSub = subscriptions.firstOrNull()
                    if (latestSub != null) {
                        Text(
                            text = "Provider: ${latestSub.provider} • Status: ${latestSub.status}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Upgrade via Google Play Billing to unlock ad-free streaming and all Premium Originals.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            PlanComparisonCard(
                name = "Free Plan",
                price = "₹0 / forever",
                features = listOf("Access to all Free Movies & Series", "Ad-supported streaming", "Standard HD playback"),
                isCurrent = activeTier == SubscriptionTier.FREE,
                onSelect = { onNotify("You are on the Free Plan.") }
            )
        }

        item {
            PlanComparisonCard(
                name = "Premium Monthly",
                price = "₹199 / month",
                features = listOf("Ad-free streaming across Android & Web", "All Premium Originals & Web Series", "4K Adaptive HLS + Priority Access"),
                isCurrent = activeTier == SubscriptionTier.PREMIUM_MONTHLY,
                highlighted = true,
                onSelect = {
                    onNotify("Google Play Billing product 'natakbox_premium_monthly' requires Play Console merchant verification and backend receipt validation.")
                }
            )
        }

        item {
            PlanComparisonCard(
                name = "Premium Yearly",
                price = "₹1,499 / year (Save 37%)",
                features = listOf("All Premium Monthly benefits", "12 months uninterrupted cinema", "Early access to new web series seasons"),
                isCurrent = activeTier == SubscriptionTier.PREMIUM_YEARLY,
                onSelect = {
                    onNotify("Google Play Billing product 'natakbox_premium_yearly' requires Play Console merchant verification and backend receipt validation.")
                }
            )
        }

        if (payments.isNotEmpty()) {
            item {
                Text("Payment History", style = MaterialTheme.typography.titleLarge)
            }
            items(payments, key = { it.id }) { pay ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(pay.planId, style = MaterialTheme.typography.titleMedium)
                            Text("${pay.provider} • ${pay.status}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${pay.currency} ${pay.amountInr}", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanComparisonCard(
    name: String,
    price: String,
    features: List<String>,
    isCurrent: Boolean,
    highlighted: Boolean = false,
    onSelect: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
        border = BorderStroke(
            width = if (highlighted || isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) EmeraldSuccess else if (highlighted) RoyalGold else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                Text(price, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
            }
            Spacer(Modifier.height(10.dp))
            features.forEach { feat ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(feat, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onSelect,
                enabled = !isCurrent,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (highlighted) RoyalGold else CinemaCrimson,
                    contentColor = if (highlighted) ObsidianBlack else Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isCurrent) "Active Plan" else "Subscribe via Google Play")
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    strings: OttStrings,
    notificationsState: UiState<List<NotificationItem>>,
    preferredLanguage: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = (notificationsState as? UiState.Success)?.data.orEmpty()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(6.dp))
            Text(strings.notifications, style = MaterialTheme.typography.headlineMedium)
        }
        if (items.isEmpty()) {
            EmptyStateCard(
                title = "No Notifications",
                subtitle = "New movie premieres and platform alerts will appear here.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { notif ->
                    val title = if (preferredLanguage == "hi" && !notif.titleHi.isNullOrBlank()) notif.titleHi else notif.title
                    val body = if (preferredLanguage == "hi" && !notif.bodyHi.isNullOrBlank()) notif.bodyHi else notif.body
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                StatusPill(text = notif.targetAudience, color = RoyalGold)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
