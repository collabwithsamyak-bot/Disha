package com.disha.app.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.ContentPackModel
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.model.ThemeMode
import com.disha.app.domain.model.UserRole
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchCheckbox
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchRadioButton
import com.disha.app.ui.designsystem.SketchTextField
import com.disha.app.ui.state.DishaAppUiState

import androidx.compose.ui.platform.LocalUriHandler

@Composable
fun ProfileScreen(
    state: DishaAppUiState,
    googleOAuthUrl: String?,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onOpenExams: () -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetDailyTarget: (Int) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onDownloadPack: (ContentPackModel) -> Unit,
    onGoogleSignIn: ((String) -> Unit) -> Unit = { open -> googleOAuthUrl?.let(open) },
    onSignIn: (String, String, String) -> Unit,
    onSignInAnonymously: (String) -> Unit,
    onSignOut: () -> Unit,
    onToggleAdminRole: (Boolean) -> Unit,
    onOpenAdminStudio: () -> Unit,
) {
    val colors = DishaTheme.colors
    val prefs = state.preferences
    val uriHandler = LocalUriHandler.current

    var nameInput by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
    var emailInput by remember(prefs.email) { mutableStateOf(prefs.email) }
    var passwordInput by remember { mutableStateOf("") }

    PaperBackground(pattern = PaperPattern.RULED) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile & Study Settings",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "${prefs.displayName} · ${state.selectedExam?.nameEn ?: "No exam selected"}",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            // Aspirant Identity & Seamless Account
            item {
                SketchCard(seed = 601, backgroundColor = colors.paperHighlight) {
                    Text("Aspirant Profile", style = DishaTheme.typography.cardTitle, color = colors.inkPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    SketchTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = "Your Name",
                        label = "Display Name",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SketchButton(
                            text = "Save Name",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = { onUpdateName(nameInput) },
                        )
                        SketchButton(
                            text = "Target: ${state.selectedExam?.nameEn ?: "Pick Exam"}",
                            variant = SketchButtonVariant.ACCENT,
                            onClick = onOpenExams,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HandDrawnDivider(seed = 602)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (prefs.isSignedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                InkBadge(text = "Signed In · Cloud Sync Active", tone = InkBadgeTone.SUCCESS)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = prefs.email.ifBlank { prefs.displayName },
                                    style = DishaTheme.typography.cardTitle,
                                    color = colors.inkPrimary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Your mock tests, bookmarks, and SM-2 flashcards stay synced automatically with Supabase.",
                                    style = DishaTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            SketchButton(
                                text = "Sign Out",
                                variant = SketchButtonVariant.DANGER,
                                onClick = onSignOut,
                            )
                        }
                    } else {
                        Text(
                            text = "Sign in to sync your mock tests, bookmarks, and streaks across devices",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            placeholder = "aspirant@example.com",
                            label = "Email",
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SketchTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            placeholder = "Minimum 6 characters",
                            label = "Password",
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchButton(
                            text = "Sign In",
                            variant = SketchButtonVariant.CORAL,
                            onClick = {
                                onSignIn(emailInput, passwordInput, nameInput)
                                passwordInput = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!googleOAuthUrl.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            SketchButton(
                                text = "Continue with Google",
                                variant = SketchButtonVariant.SECONDARY,
                                onClick = {
                                    onGoogleSignIn { verifiedUrl -> uriHandler.openUri(verifiedUrl) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Language & Theme Preferences
            item {
                SketchCard(seed = 610) {
                    Text("Study Language (Default: हिन्दी)", style = DishaTheme.typography.cardTitle, color = colors.inkPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LanguageSegmentedToggle(
                        selected = prefs.language,
                        onSelect = onSetLanguage,
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HandDrawnDivider(seed = 611)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Notebook Theme", style = DishaTheme.typography.cardTitle, color = colors.inkPrimary)
                    ThemeMode.entries.forEach { mode ->
                        SketchRadioButton(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            label = mode.label,
                        )
                    }
                }
            }

            // Daily Target & Notifications
            item {
                SketchCard(seed = 620) {
                    Text("Daily Study Target", style = DishaTheme.typography.cardTitle, color = colors.inkPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SketchButton(
                            text = "-5 Qs",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = { onSetDailyTarget(prefs.dailyQuestionTarget - 5) },
                        )
                        Text(
                            text = "${prefs.dailyQuestionTarget} Qs / day",
                            style = DishaTheme.typography.tabularNumber,
                            color = colors.blueInk,
                        )
                        SketchButton(
                            text = "+5 Qs",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = { onSetDailyTarget(prefs.dailyQuestionTarget + 5) },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchCheckbox(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = onSetNotifications,
                        label = "Daily study reminder & Rajasthan exam alerts",
                    )
                }
            }

            // Study Library Packs (auto-cached in the background; optional on-demand download)
            item {
                NotebookSectionHeader(
                    title = "Rajasthan Study Library",
                    annotation = "Automatically kept up to date for instant offline study",
                    underlineColor = colors.successGreen,
                )
            }

            items(state.contentPacks, key = { it.packId }) { pack ->
                SketchCard(seed = pack.packId.hashCode()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pack.title, style = DishaTheme.typography.cardTitle, color = colors.inkPrimary)
                            Text(pack.description, style = DishaTheme.typography.bodySmall, color = colors.inkSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InkBadge(text = "${pack.questionCount} Qs · ${pack.noteCount} Notes", tone = InkBadgeTone.BLUE_INK)
                                if (pack.isDownloaded) {
                                    InkBadge(text = "Saved Offline", tone = InkBadgeTone.SUCCESS)
                                } else {
                                    InkBadge(text = "${pack.compressedSizeKb} KB", tone = InkBadgeTone.NEUTRAL)
                                }
                            }
                        }
                    }
                    if (!pack.isDownloaded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchButton(
                            text = "Download Now",
                            leadingIcon = Icons.Rounded.CloudDownload,
                            variant = SketchButtonVariant.ACCENT,
                            onClick = { onDownloadPack(pack) },
                        )
                    }
                }
            }

            // Strictly Separated Editorial / Admin Portal Entry
            item {
                NotebookSectionHeader(
                    title = "Editorial Staff Access",
                    annotation = "Strictly separated from student workflows",
                    underlineColor = colors.reviewIndigo,
                )
            }
            item {
                SketchCard(seed = 699, borderColor = colors.reviewIndigo) {
                    Text(
                        text = "Students never have access to AI generation or unverified drafts. Staff editors with Admin privileges manage authorized uploads, pattern analysis, review, and publishing inside the isolated Admin Content Studio.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SketchButton(
                            text = if (prefs.role == UserRole.ADMIN) "Exit Admin Role" else "Enable Admin Editorial Role",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = { onToggleAdminRole(prefs.role != UserRole.ADMIN) },
                            modifier = Modifier.weight(1f),
                        )
                        if (prefs.role == UserRole.ADMIN) {
                            SketchButton(
                                text = "Open Studio",
                                leadingIcon = Icons.Rounded.AdminPanelSettings,
                                variant = SketchButtonVariant.ACCENT,
                                onClick = onOpenAdminStudio,
                            )
                        }
                    }
                }
            }

            // Feedback & Support + Founder Credit
            item {
                SketchCard(
                    seed = 705,
                    backgroundColor = colors.tintSky,
                    borderColor = colors.blueInk.copy(alpha = 0.4f),
                    accentStripColor = colors.blueInk,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "Feedback & Suggestions",
                        style = DishaTheme.typography.cardTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Found a question typo, bug, or feature idea? Message directly on Telegram.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchButton(
                        text = "Feedback: t.me/its4samyak",
                        leadingIcon = Icons.AutoMirrored.Rounded.Send,
                        variant = SketchButtonVariant.ACCENT,
                        onClick = { uriHandler.openUri("https://t.me/its4samyak") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Disha - Rajasthan GK",
                        style = DishaTheme.typography.badge,
                        color = colors.inkSecondary,
                    )
                    Text(
                        text = "Founder: Samyak Panchori · Feedback: t.me/its4samyak",
                        style = DishaTheme.typography.marginNote,
                        color = colors.inkTertiary,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
