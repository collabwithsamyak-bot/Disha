package com.disha.app.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.disha.app.ui.designsystem.DishaBrandMark
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.EditorialDarkCard
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchTextField

/**
 * Clean, non-blocking Guest-first onboarding screen.
 * - 1-tap "Continue as Guest" (Supabase Anonymous Sign-In with instant offline fallback).
 * - Optional "Continue with Google" or "Sign In with Email".
 * - Top-right "Skip" button ensures users are never trapped behind a forced login wall.
 */
@Composable
fun OnboardingWelcomeScreen(
    googleOAuthUrl: String?,
    onContinueAsGuest: (String) -> Unit,
    onSignInWithEmail: (String, String, String) -> Unit,
    onSkipOffline: () -> Unit,
) {
    val colors = DishaTheme.colors
    val uriHandler = LocalUriHandler.current

    var displayName by remember { mutableStateOf("") }
    var showEmailForm by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DishaBrandMark()
                        Column {
                            Text(
                                text = "DISHA",
                                style = DishaTheme.typography.sectionHeader,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = "Rajasthan Exam Prep",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                        }
                    }
                    SketchButton(
                        text = "Skip",
                        variant = SketchButtonVariant.GHOST,
                        onClick = onSkipOffline,
                    )
                }
            }

            item {
                EditorialDarkCard(seed = 77) {
                    InkBadge(
                        text = "RPSC RAS · RSSB CET · PATWAR · REET",
                        tone = InkBadgeTone.DARK_ON_CHARCOAL,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Structured Rajasthan GK, PYQs & Distraction-Free Mock Tests",
                        style = DishaTheme.typography.displayTitle,
                        color = colors.onDarkAnchor,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Practice topic-wise bilingual questions with detailed व्याख्या, revise with SM-2 flashcards, and read offline notes anytime — even without internet.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.onDarkAnchorMuted,
                    )
                }
            }

            item {
                SketchCard(seed = 88, backgroundColor = colors.paperSurface) {
                    Text(
                        text = "Start Studying in 1 Tap",
                        style = DishaTheme.typography.cardTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter immediately as a guest — your progress is saved locally and syncs automatically when online.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SketchTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        placeholder = "Your Name (optional)",
                        label = "What should we call you?",
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SketchButton(
                        text = "Continue as Guest",
                        leadingIcon = Icons.Rounded.ArrowForward,
                        variant = SketchButtonVariant.CORAL,
                        onClick = { onContinueAsGuest(displayName.trim().ifBlank { "Aspirant" }) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HandDrawnDivider(seed = 89)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (!googleOAuthUrl.isNullOrBlank()) {
                        SketchButton(
                            text = "Continue with Google",
                            leadingIcon = Icons.Rounded.PersonOutline,
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = {
                                uriHandler.openUri(googleOAuthUrl)
                                onSkipOffline()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (!showEmailForm) {
                        SketchButton(
                            text = "Sign In with Email",
                            leadingIcon = Icons.Rounded.Email,
                            variant = SketchButtonVariant.GHOST,
                            onClick = { showEmailForm = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        SketchTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "aspirant@example.com",
                            label = "Email",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "Minimum 6 characters",
                            label = "Password",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchButton(
                            text = "Sign In & Continue",
                            variant = SketchButtonVariant.PRIMARY,
                            enabled = email.contains("@") && password.length >= 6,
                            onClick = {
                                onSignInWithEmail(email, password, displayName.trim().ifBlank { "Aspirant" })
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
