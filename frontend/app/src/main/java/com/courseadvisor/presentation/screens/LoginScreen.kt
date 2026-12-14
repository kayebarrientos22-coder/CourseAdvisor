package com.courseadvisor.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import com.courseadvisor.presentation.theme.CharcoalBackground
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.MainColorBlueContainer
import com.courseadvisor.presentation.theme.MainColorBlueDark
import com.courseadvisor.presentation.theme.MainColorOnBlueContainer
import com.courseadvisor.presentation.theme.OceanAquaTile
import com.courseadvisor.presentation.theme.OceanBlueMid
import com.courseadvisor.presentation.theme.OceanNavyDark
import com.courseadvisor.presentation.theme.OceanNavyDeep
import com.courseadvisor.presentation.theme.OceanSkyLight
import com.courseadvisor.presentation.theme.OnSurfaceText
import com.courseadvisor.presentation.theme.OnSurfaceTextSecondary
import com.courseadvisor.presentation.theme.StatusDanger
import com.courseadvisor.presentation.theme.StatusDangerBg
import com.courseadvisor.presentation.theme.StatusDangerBorder
import com.courseadvisor.presentation.theme.StatusSuccess
import com.courseadvisor.presentation.theme.StatusSuccessBg
import com.courseadvisor.presentation.theme.StatusSuccessBorder
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel

/**
 * Modern, clean, professional, and accessible Login UI for CourseAdvisor.
 *
 * Designed with a calming academic palette (navy blue, light blue, white, and subtle amber accents)
 * with robust client-side validation, secure credentials handling, remember-me session persistence,
 * and integrated student registration & password recovery.
 */
@Composable
fun LoginScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val focusManager = LocalFocusManager.current
    val loginState = state.loginState
    val scrollState = rememberScrollState()

    if (loginState.showAdminLoginScreen) {
        AdminLoginScreen(
            state = state,
            viewModel = viewModel,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        OceanSkyLight,
                        OceanBlueMid,
                        OceanNavyDark,
                        OceanNavyDeep
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = if (seniorMode) 20.dp else 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // =================================================================
            // 1. App Logo & Brand Header
            // =================================================================
            AcademicBrandHeader(
                seniorMode = seniorMode,
                onLogoClick = { viewModel.onLogoClicked() }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // =================================================================
            // 2. Main Login Card Container
            // =================================================================
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (seniorMode) 24.dp else 22.dp)
                ) {
                    // Welcome Title & Subtitle
                    Text(
                        text = "Welcome!",
                        style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in to continue planning your academic journey.",
                        style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceTextSecondary,
                        lineHeight = if (seniorMode) 22.sp else 19.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // General Feedback / Error Banner
                    AnimatedVisibility(
                        visible = loginState.generalError != null,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusDangerBg,
                            border = BorderStroke(1.dp, StatusDangerBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusDanger,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = loginState.generalError ?: "",
                                    color = StatusDanger,
                                    fontSize = if (seniorMode) 14.sp else 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    // =========================================================
                    // 3. Email or Student ID Input Field
                    // =========================================================
                    Text(
                        text = "Email or Student ID",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = loginState.identifier,
                        onValueChange = { viewModel.onLoginIdentifierChange(it) },
                        placeholder = {
                            Text(
                                "e.g., student_default or scholar@msunaawan.edu.ph",
                                fontSize = if (seniorMode) 14.sp else 12.sp,
                                color = OnSurfaceTextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = if (loginState.identifierError != null) StatusDanger else MainColorBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        isError = loginState.identifierError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MainColorBlue,
                            unfocusedBorderColor = CharcoalCardBorder,
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (loginState.identifierError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = loginState.identifierError,
                            color = StatusDanger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // =========================================================
                    // 4. Password Field with Show/Hide Toggle
                    // =========================================================
                    Text(
                        text = "Password",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = loginState.password,
                        onValueChange = { viewModel.onLoginPasswordChange(it) },
                        placeholder = {
                            Text(
                                "Enter your password",
                                fontSize = if (seniorMode) 14.sp else 12.sp,
                                color = OnSurfaceTextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (loginState.passwordError != null) StatusDanger else MainColorBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                                Icon(
                                    imageVector = if (loginState.isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (loginState.isPasswordVisible) "Hide password" else "Show password",
                                    tint = OnSurfaceTextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        visualTransformation = if (loginState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = loginState.passwordError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.login()
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MainColorBlue,
                            unfocusedBorderColor = CharcoalCardBorder,
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (loginState.passwordError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = loginState.passwordError,
                            color = StatusDanger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // =========================================================
                    // 5. Remember Me & Forgot Password Options
                    // =========================================================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { viewModel.setRememberMe(!loginState.rememberMe) }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = loginState.rememberMe,
                                onCheckedChange = { viewModel.setRememberMe(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MainColorBlue,
                                    uncheckedColor = OnSurfaceTextSecondary
                                ),
                                modifier = Modifier.size(if (seniorMode) 28.dp else 24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Remember me",
                                fontSize = if (seniorMode) 15.sp else 13.sp,
                                color = OnSurfaceText,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        TextButton(
                            onClick = { viewModel.openForgotPasswordDialog() },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Forgot Password?",
                                fontSize = if (seniorMode) 14.sp else 13.sp,
                                color = MainColorBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // =========================================================
                    // 6. Sign In Button with Loading & Double-Click Protection
                    // =========================================================
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.login()
                        },
                        enabled = !loginState.isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MainColorBlue,
                            disabledContainerColor = MainColorBlue.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (seniorMode) 56.dp else 52.dp)
                    ) {
                        if (loginState.isSubmitting) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Signing In...",
                                    fontSize = if (seniorMode) 17.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = "Sign In",
                                fontSize = if (seniorMode) 17.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // =========================================================
                    // 7. Account Registration Option
                    // =========================================================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Don't have an account?",
                            fontSize = if (seniorMode) 15.sp else 13.5.sp,
                            color = OnSurfaceTextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Create Account",
                            fontSize = if (seniorMode) 15.sp else 13.5.sp,
                            color = MainColorBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.openRegisterDialog() }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // =================================================================
            // 8. Evaluation & Academic Quick-Fill Helper Card
            // =================================================================
            QuickDemoHelperCard(
                onFillDemo = { viewModel.fillDemoCredentials() },
                seniorMode = seniorMode
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // =========================================================================
    // Forgot Password Modal Dialog
    // =========================================================================
    if (loginState.showForgotPasswordDialog) {
        ForgotPasswordDialog(
            identifier = loginState.forgotIdentifier,
            newPassword = loginState.forgotNewPassword,
            isPasswordVisible = loginState.forgotNewPasswordVisible,
            errorMessage = loginState.forgotError,
            isSubmitting = loginState.isForgotSubmitting,
            onIdentifierChange = { viewModel.onForgotIdentifierChange(it) },
            onNewPasswordChange = { viewModel.onForgotNewPasswordChange(it) },
            onToggleVisibility = { viewModel.toggleForgotNewPasswordVisibility() },
            onConfirm = { viewModel.submitForgotPassword() },
            onDismiss = { viewModel.closeForgotPasswordDialog() }
        )
    }

    // =========================================================================
    // Create Student Account Modal Dialog
    // =========================================================================
    if (loginState.showRegisterDialog) {
        RegisterStudentDialog(
            studentId = loginState.regStudentId,
            email = loginState.regEmail,
            name = loginState.regName,
            degreeProgram = loginState.regDegreeProgram,
            password = loginState.regPassword,
            confirmPassword = loginState.regConfirmPassword,
            isPasswordVisible = loginState.regPasswordVisible,
            errorMessage = loginState.regError,
            isSubmitting = loginState.isRegisterSubmitting,
            onStudentIdChange = { viewModel.onRegStudentIdChange(it) },
            onEmailChange = { viewModel.onRegEmailChange(it) },
            onNameChange = { viewModel.onRegNameChange(it) },
            onDegreeProgramChange = { viewModel.onRegDegreeProgramChange(it) },
            onPasswordChange = { viewModel.onRegPasswordChange(it) },
            onConfirmPasswordChange = { viewModel.onRegConfirmPasswordChange(it) },
            onToggleVisibility = { viewModel.toggleRegPasswordVisibility() },
            onRegister = { viewModel.submitRegistration() },
            onDismiss = { viewModel.closeRegisterDialog() }
        )
    }
}

/**
 * Academic branding header with custom CourseAdvisor graduation & graph emblem
 */
@Composable
private fun AcademicBrandHeader(
    seniorMode: Boolean,
    onLogoClick: () -> Unit = {}
) {
    val logoInteractionSource = remember { MutableInteractionSource() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (seniorMode) 88.dp else 80.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(OceanAquaTile, OceanBlueMid, OceanNavyDark)
                    ),
                    shape = CircleShape
                )
                .border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                .clickable(
                    interactionSource = logoInteractionSource,
                    indication = null,
                    onClick = onLogoClick
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.School,
                contentDescription = "CourseAdvisor Logo",
                tint = Color.White,
                modifier = Modifier.size(if (seniorMode) 44.dp else 40.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "CourseAdvisor",
            style = if (seniorMode) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Don't forget to plan your academic pathway...",
            fontSize = if (seniorMode) 13.5.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

/**
 * Convenient Quick-Fill Helper Card for test evaluations and first-time users.
 */
@Composable
private fun QuickDemoHelperCard(
    onFillDemo: () -> Unit,
    seniorMode: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, CharcoalCardBorder.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(TealAccent.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Demo Student Account",
                        fontSize = if (seniorMode) 13.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceText
                    )
                    Text(
                        text = "scholar@msunaawan.edu.ph",
                        fontSize = if (seniorMode) 12.sp else 11.sp,
                        color = OnSurfaceTextSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = onFillDemo,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MainColorBlue),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = "Quick Fill",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MainColorBlue
                )
            }
        }
    }
}

/**
 * Modal Dialog for Resetting Forgotten Passwords
 */
@Composable
private fun ForgotPasswordDialog(
    identifier: String,
    newPassword: String,
    isPasswordVisible: Boolean,
    errorMessage: String?,
    isSubmitting: Boolean,
    onIdentifierChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = MainColorBlue,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reset Password",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceText
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "Enter your Student ID or registered email to reset your CourseAdvisor account password.",
                    fontSize = 13.sp,
                    color = OnSurfaceTextSecondary,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = identifier,
                    onValueChange = onIdentifierChange,
                    label = { Text("Student ID or Email") },
                    placeholder = { Text("e.g. scholar@msunaawan.edu.ph") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MainColorBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = onNewPasswordChange,
                    label = { Text("New Password (min 6 chars)") },
                    placeholder = { Text("Enter new password") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MainColorBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onToggleVisibility) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = StatusDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("Save New Password", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OnSurfaceTextSecondary)
            }
        }
    )
}

/**
 * Modal Dialog for Creating a New Student Account
 */
@Composable
private fun RegisterStudentDialog(
    studentId: String,
    email: String,
    name: String,
    degreeProgram: String,
    password: String,
    confirmPassword: String,
    isPasswordVisible: Boolean,
    errorMessage: String?,
    isSubmitting: Boolean,
    onStudentIdChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDegreeProgramChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onRegister: () -> Unit,
    onDismiss: () -> Unit
) {
    val scroll = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    tint = MainColorBlue,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create Student Account",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scroll)
            ) {
                Text(
                    text = "Register with your student profile to calculate personalized roadmaps and track graduation requirements.",
                    fontSize = 13.sp,
                    color = OnSurfaceTextSecondary,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = studentId,
                    onValueChange = onStudentIdChange,
                    label = { Text("Student ID") },
                    placeholder = { Text("e.g., 2025-00123") },
                    leadingIcon = { Icon(Icons.Default.Badge, null, modifier = Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Full Name") },
                    placeholder = { Text("e.g., Juan Dela Cruz") },
                    leadingIcon = { Icon(Icons.Default.Person, null, modifier = Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text("Institutional or Personal Email") },
                    placeholder = { Text("e.g., jdelacruz@msunaawan.edu.ph") },
                    leadingIcon = { Icon(Icons.Default.Email, null, modifier = Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = degreeProgram,
                    onValueChange = onDegreeProgramChange,
                    label = { Text("Degree Program") },
                    placeholder = { Text("e.g., BS Fisheries") },
                    leadingIcon = { Icon(Icons.Default.School, null, modifier = Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Password (min 6 characters)") },
                    placeholder = { Text("Choose a password") },
                    leadingIcon = { Icon(Icons.Default.Lock, null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        IconButton(onClick = onToggleVisibility) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = { Text("Confirm Password") },
                    placeholder = { Text("Re-enter password") },
                    leadingIcon = { Icon(Icons.Default.Lock, null, modifier = Modifier.size(20.dp)) },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = StatusDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRegister,
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("Create Account", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OnSurfaceTextSecondary)
            }
        }
    )
}


/**
 * Dedicated Admin Portal Login Screen.
 * Reachable exclusively after clicking the system logo 5 consecutive times within 2-second intervals.
 * Validates both credentials and Admin role permissions before redirecting to the Admin Dashboard.
 */
@Composable
fun AdminLoginScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val focusManager = LocalFocusManager.current
    val loginState = state.loginState
    val scrollState = rememberScrollState()

    BackHandler {
        viewModel.closeAdminLoginScreen()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF1F5F9),
                        Color(0xFFE2E8F0),
                        CharcoalBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = if (seniorMode) 20.dp else 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AcademicBrandHeader(seniorMode = seniorMode)

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (seniorMode) 24.dp else 22.dp)
                ) {
                    Text(
                        text = "Admin Portal Sign In",
                        style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Enter your administrator username or email and password. Access is restricted to accounts with the Admin role.",
                        style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceTextSecondary,
                        lineHeight = if (seniorMode) 22.sp else 19.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedVisibility(
                        visible = loginState.adminGeneralError != null,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusDangerBg,
                            border = BorderStroke(1.dp, StatusDangerBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusDanger,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = loginState.adminGeneralError ?: "",
                                    color = StatusDanger,
                                    fontSize = if (seniorMode) 14.sp else 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "Admin Username or Email",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = loginState.adminIdentifier,
                        onValueChange = { viewModel.onAdminLoginIdentifierChange(it) },
                        placeholder = {
                            Text(
                                "Enter admin username or email",
                                fontSize = if (seniorMode) 14.sp else 12.sp,
                                color = OnSurfaceTextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (loginState.adminIdentifierError != null) StatusDanger else MainColorBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        isError = loginState.adminIdentifierError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MainColorBlue,
                            unfocusedBorderColor = CharcoalCardBorder,
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (loginState.adminIdentifierError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = loginState.adminIdentifierError,
                            color = StatusDanger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Password",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = loginState.adminPassword,
                        onValueChange = { viewModel.onAdminLoginPasswordChange(it) },
                        placeholder = {
                            Text(
                                "Enter admin password",
                                fontSize = if (seniorMode) 14.sp else 12.sp,
                                color = OnSurfaceTextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (loginState.adminPasswordError != null) StatusDanger else MainColorBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { viewModel.toggleAdminPasswordVisibility() }) {
                                Icon(
                                    imageVector = if (loginState.isAdminPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (loginState.isAdminPasswordVisible) "Hide password" else "Show password",
                                    tint = OnSurfaceTextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        visualTransformation = if (loginState.isAdminPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = loginState.adminPasswordError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.loginAdmin()
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MainColorBlue,
                            unfocusedBorderColor = CharcoalCardBorder,
                            focusedContainerColor = Color(0xFFF8FAFC),
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (loginState.adminPasswordError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = loginState.adminPasswordError,
                            color = StatusDanger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.loginAdmin()
                        },
                        enabled = !loginState.isAdminSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MainColorBlue,
                            disabledContainerColor = MainColorBlue.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (seniorMode) 56.dp else 52.dp)
                    ) {
                        if (loginState.isAdminSubmitting) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Verifying Admin Role...",
                                    fontSize = if (seniorMode) 17.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = "Sign In to Admin Portal",
                                fontSize = if (seniorMode) 17.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(
                        onClick = { viewModel.closeAdminLoginScreen() },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "Return to Regular Sign In",
                            fontSize = if (seniorMode) 15.sp else 13.5.sp,
                            color = MainColorBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
