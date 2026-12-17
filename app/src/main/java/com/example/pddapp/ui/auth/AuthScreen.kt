package com.example.pddapp.ui.auth

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pddapp.R
import com.example.pddapp.data.AppRepository

enum class AuthMode {
    LOG_IN,
    SIGN_UP,
    FORGOT_PASSWORD
}

@Composable
fun AuthScreen(
    initialMode: AuthMode = AuthMode.LOG_IN,
    onAuthSuccess: (String) -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var authMode by remember { mutableStateOf(initialMode) }

    // Form inputs state
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var isPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Purple Gradient for Top Header & Primary Buttons
    val primaryPurple = Color(0xFF5D2EE7)
    val darkPurple = Color(0xFF4C1CCB)
    val lightPurple = Color(0xFF6B3CE8)
    val headerGradient = Brush.verticalGradient(
        colors = listOf(lightPurple, primaryPurple, darkPurple)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FB))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- TOP HEADER BANNER CARD ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(headerGradient)
                    .padding(24.dp)
            ) {
                Column {
                    // Logo Badge & App Name
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "App Logo",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "FocusForge",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Title dynamic to mode
                    Text(
                        text = when (authMode) {
                            AuthMode.LOG_IN -> "Welcome Back"
                            AuthMode.SIGN_UP -> "Create Account"
                            AuthMode.FORGOT_PASSWORD -> "Reset Password"
                        },
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Subtitle dynamic to mode
                    Text(
                        text = when (authMode) {
                            AuthMode.LOG_IN, AuthMode.SIGN_UP -> "Forge Your Focus. Master Your Time."
                            AuthMode.FORGOT_PASSWORD -> "Enter your email to receive password reset instructions."
                        },
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- MAIN FORM CARD ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color.Black.copy(alpha = 0.05f),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // TAB SELECTOR (Log In / Sign Up)
                    if (authMode != AuthMode.FORGOT_PASSWORD) {
                        TabSelector(
                            selectedMode = authMode,
                            onModeSelected = { mode ->
                                authMode = mode
                                errorMessage = null
                                successMessage = null
                            }
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Success / Error Banner
                    AnimatedVisibility(visible = errorMessage != null) {
                        errorMessage?.let { msg ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFEE2E2))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = msg,
                                    color = Color(0xFF991B1B),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = successMessage != null) {
                        successMessage?.let { msg ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFDCFCE7))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = msg,
                                    color = Color(0xFF166534),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // --- FORM FIELDS ---

                    // Full Name (Sign Up only)
                    if (authMode == AuthMode.SIGN_UP) {
                        Text(
                            text = "Full Name",
                            color = Color(0xFF334155),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AuthTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            placeholder = "Enter your full name",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Email Field
                    Text(
                        text = "Email",
                        color = Color(0xFF334155),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "you@example.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = if (authMode == AuthMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                            }
                        )
                    )

                    // Password Field (Log In & Sign Up)
                    if (authMode != AuthMode.FORGOT_PASSWORD) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Password",
                                color = Color(0xFF334155),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (authMode == AuthMode.LOG_IN) {
                                Text(
                                    text = "Forgot?",
                                    color = primaryPurple,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        authMode = AuthMode.FORGOT_PASSWORD
                                        errorMessage = null
                                        successMessage = null
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        AuthTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "••••••••••••",
                            isPassword = true,
                            isPasswordVisible = isPasswordVisible,
                            onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (authMode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            )
                        )
                    }

                    // Confirm Password (Sign Up only)
                    if (authMode == AuthMode.SIGN_UP) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Confirm Password",
                            color = Color(0xFF334155),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        AuthTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            placeholder = "••••••••••••",
                            isPassword = true,
                            isPasswordVisible = isConfirmPasswordVisible,
                            onTogglePasswordVisibility = { isConfirmPasswordVisible = !isConfirmPasswordVisible },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // PRIMARY ACTION BUTTON
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            val repository = AppRepository.getInstance(context)
                            when (authMode) {
                                AuthMode.LOG_IN -> {
                                    if (email.isBlank() || password.isBlank()) {
                                        errorMessage = "Please enter email and password"
                                    } else {
                                        errorMessage = null
                                        successMessage = null
                                        isLoading = true
                                        repository.loginWithFirebase(email, password) { result ->
                                            isLoading = false
                                            result.onSuccess { user ->
                                                Toast.makeText(context, "Logged in successfully!", Toast.LENGTH_SHORT).show()
                                                onAuthSuccess(user.email)
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Login failed. Please check your credentials."
                                            }
                                        }
                                    }
                                }
                                AuthMode.SIGN_UP -> {
                                    if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
                                        errorMessage = "Please fill in all fields"
                                    } else if (password != confirmPassword && confirmPassword.isNotEmpty()) {
                                        errorMessage = "Passwords do not match"
                                    } else if (password.length < 6) {
                                        errorMessage = "Password must be at least 6 characters"
                                    } else {
                                        errorMessage = null
                                        successMessage = null
                                        isLoading = true
                                        repository.signupWithFirebase(fullName, email, password) { result ->
                                            isLoading = false
                                            result.onSuccess { user ->
                                                Toast.makeText(context, "Account created!", Toast.LENGTH_SHORT).show()
                                                onAuthSuccess(user.email)
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Sign up failed. Please try again."
                                            }
                                        }
                                    }
                                }
                                AuthMode.FORGOT_PASSWORD -> {
                                    if (email.isBlank()) {
                                        errorMessage = "Please enter your email address"
                                    } else {
                                        errorMessage = null
                                        successMessage = null
                                        isLoading = true
                                        repository.sendPasswordReset(email) { result ->
                                            isLoading = false
                                            result.onSuccess {
                                                successMessage = "Reset link sent to $email. Check your inbox!"
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Could not send reset email."
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryPurple,
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = when (authMode) {
                                    AuthMode.LOG_IN -> "Log In"
                                    AuthMode.SIGN_UP -> "Create Account"
                                    AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // FORGOT PASSWORD -> BACK TO LOG IN LINK
                    if (authMode == AuthMode.FORGOT_PASSWORD) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = {
                                    authMode = AuthMode.LOG_IN
                                    errorMessage = null
                                    successMessage = null
                                }
                            ) {
                                Text(
                                    text = "Back to Log In",
                                    color = primaryPurple,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // FOOTER TEXT
            Text(
                text = "Synced with Firebase & FocusForge Web",
                color = Color(0xFF64748B),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Tab Selector for Log In and Sign Up modes.
 */
@Composable
private fun TabSelector(
    selectedMode: AuthMode,
    onModeSelected: (AuthMode) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF1F5F9))
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            TabOption(
                title = "Log In",
                isSelected = selectedMode == AuthMode.LOG_IN,
                modifier = Modifier.weight(1f),
                onClick = { onModeSelected(AuthMode.LOG_IN) }
            )

            TabOption(
                title = "Sign Up",
                isSelected = selectedMode == AuthMode.SIGN_UP,
                modifier = Modifier.weight(1f),
                onClick = { onModeSelected(AuthMode.SIGN_UP) }
            )
        }
    }
}

@Composable
private fun TabOption(
    title: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "tabBg"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF0F172A) else Color(0xFF64748B),
        animationSpec = tween(durationMillis = 200),
        label = "tabText"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Custom styled OutlinedTextField for authentication forms.
 */
@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        placeholder = {
            Text(
                text = placeholder,
                color = Color(0xFF94A3B8),
                fontSize = 14.sp
            )
        },
        singleLine = true,
        visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = {
            if (isPassword && onTogglePasswordVisibility != null) {
                Text(
                    text = if (isPasswordVisible) "Hide" else "Show",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTogglePasswordVisibility() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White,
            focusedBorderColor = Color(0xFF5D2EE7),
            unfocusedBorderColor = Color(0xFFE2E8F0),
            focusedTextColor = Color(0xFF0F172A),
            unfocusedTextColor = Color(0xFF0F172A)
        )
    )
}

/**
 * High-quality Canvas Google 'G' Logo.
 */
@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val strokeWidth = width * 0.22f
        val radius = (width - strokeWidth) / 2f
        val center = Offset(width / 2f, height / 2f)

        // Arc 1: Red (Top Arc)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 200f,
            sweepAngle = 90f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2f, radius * 2f)
        )

        // Arc 2: Yellow (Left Arc)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 120f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2f, radius * 2f)
        )

        // Arc 3: Green (Bottom Arc)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 20f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2f, radius * 2f)
        )

        // Arc 4: Blue (Right Arc)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -20f,
            sweepAngle = 40f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2f, radius * 2f)
        )

        // Right horizontal bar for 'G'
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(center.x, center.y),
            end = Offset(width - strokeWidth / 3f, center.y),
            strokeWidth = strokeWidth
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AuthScreenLogInPreview() {
    AuthScreen(initialMode = AuthMode.LOG_IN)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AuthScreenSignUpPreview() {
    AuthScreen(initialMode = AuthMode.SIGN_UP)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AuthScreenForgotPasswordPreview() {
    AuthScreen(initialMode = AuthMode.FORGOT_PASSWORD)
}
