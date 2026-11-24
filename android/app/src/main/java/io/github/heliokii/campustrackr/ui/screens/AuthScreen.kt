package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.AuthValidation
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.FieldErrors
import io.github.heliokii.campustrackr.data.MIN_PASSWORD
import io.github.heliokii.campustrackr.data.SignUpResult
import io.github.heliokii.campustrackr.theme.AppMotion
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.DemoNotice
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.form.ConsentCheck
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FieldKind
import io.github.heliokii.campustrackr.ui.form.FormError
import io.github.heliokii.campustrackr.ui.signature.Segmented
import kotlinx.coroutines.launch

/** `/auth`: sign in, or create an account and confirm it with the 6-digit code from the email. */
@Composable
fun AuthScreen(
    auth: AuthController,
    canPop: Boolean,
    onPop: () -> Unit,
    onHome: () -> Unit,
    onForgotPassword: () -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    var tab by remember { mutableIntStateOf(0) }
    val quickMs = AppMotion.duration(AppMotion.QuickMs)

    AppScaffold(
        title = "Sign in to claim and report",
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
    ) {
        Text(
            text = "Use your school email. It stays private: other students never see your name, email or number.",
            style = AppType.bodyUi.copy(color = c.text),
        )
        if (Backend.isDemo) {
            DemoNotice("Accounts are off in this demo copy because it has no backend. Browsing works without an account.")
        }
        Segmented(
            labels = listOf("Sign in", "Create account"),
            value = tab,
            onChanged = { tab = it },
        )
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                fadeIn(tween(quickMs, easing = AppMotion.HouseEasing)) togetherWith
                    fadeOut(tween(quickMs, easing = AppMotion.HouseEasing))
            },
            label = "authTab",
        ) { activeTab ->
            if (activeTab == 0) {
                SignInForm(
                    auth = auth,
                    onForgotPassword = onForgotPassword,
                )
            } else {
                CreateAccountForm(
                    auth = auth,
                    onToast = onToast,
                )
            }
        }
    }
}

@Composable
private fun SignInForm(
    auth: AuthController,
    onForgotPassword: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val autofill = LocalAutofillManager.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<FieldErrors>(emptyMap()) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val nextErrors = AuthValidation.validateSignIn(email, password)
        errors = nextErrors
        formError = null
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        scope.launch {
            val err = auth.signIn(email, password)
            busy = false
            formError = err
            if (err != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                autofill?.commit()
            }
        }
    }

    val locked = Backend.isDemo || busy
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Field(
            label = "School email",
            value = email,
            onValueChange = { email = it },
            kind = FieldKind.EMAIL,
            enabled = !locked,
            error = errors["email"],
        )
        Field(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            kind = FieldKind.PASSWORD,
            enabled = !locked,
            error = errors["password"],
            imeAction = ImeAction.Done,
            onSubmitted = { if (!Backend.isDemo) submit() },
        )
        formError?.let { FormError(it) }
        PrimaryButton(
            label = "Sign in",
            busyLabel = "Signing in…",
            busy = busy,
            onPressed = if (Backend.isDemo) null else ::submit,
        )
        InkTextButton(onPressed = onForgotPassword) {
            Text("Forgot your password?")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAccountForm(
    auth: AuthController,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val autofill = LocalAutofillManager.current

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<FieldErrors>(emptyMap()) }
    var formError by remember { mutableStateOf<String?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }

    fun welcome() {
        autofill?.commit()
        onToast("Account created. Welcome.")
    }

    fun create() {
        val nextErrors = AuthValidation.validateSignUp(name = name, email = email, password = password, consent = consent)
        errors = nextErrors
        formError = null
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        scope.launch {
            val (result, err) = auth.signUp(name = name, email = email, password = password)
            busy = false
            formError = err
            if (result == SignUpResult.NEEDS_CODE) {
                sentTo = email.trim()
            }
            if (err != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                return@launch
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (result == SignUpResult.SIGNED_IN) welcome()
        }
    }

    fun confirm() {
        val target = sentTo ?: return
        if (busy) return
        val codeError = AuthValidation.validateCode(code)
        errors = if (codeError != null) mapOf("code" to codeError) else emptyMap()
        formError = null
        if (codeError != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        scope.launch {
            val failed = auth.confirmEmail(target, code)
            busy = false
            formError = failed
            if (failed != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                return@launch
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            welcome()
        }
    }

    fun resend() {
        val target = sentTo ?: return
        scope.launch {
            val err = auth.resendCode(target)
            onToast(err ?: "New code sent.")
        }
    }

    val pendingEmail = sentTo
    if (pendingEmail != null) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Check your email", style = AppType.bodyUiStrong.copy(color = c.ink))
                Text(
                    "We sent a 6-digit code to $pendingEmail. Enter it to finish signing up.",
                    style = AppType.bodyUi.copy(color = c.text),
                )
            }
            Field(
                label = "Code",
                value = code,
                onValueChange = {
                    code = it
                    if (it.length == 6) confirm()
                },
                kind = FieldKind.CODE,
                enabled = !busy,
                error = errors["code"],
                imeAction = ImeAction.Done,
                onSubmitted = ::confirm,
            )
            formError?.let { FormError(it) }
            PrimaryButton(
                label = "Confirm email",
                busyLabel = "Checking…",
                busy = busy,
                onPressed = ::confirm,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                InkTextButton(onPressed = if (busy) null else ::resend) {
                    Text("Send a new code")
                }
                InkTextButton(
                    onPressed = if (busy) null else {
                        {
                            sentTo = null
                            code = ""
                            formError = null
                        }
                    },
                ) {
                    Text("Change email")
                }
            }
        }
        return
    }

    val locked = Backend.isDemo || busy
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Field(
            label = "Your name",
            value = name,
            onValueChange = { name = it },
            kind = FieldKind.NAME,
            enabled = !locked,
            help = "Only you see it. Other students see “a verified student”.",
            error = errors["name"],
        )
        Field(
            label = "School email",
            value = email,
            onValueChange = { email = it },
            kind = FieldKind.EMAIL,
            enabled = !locked,
            error = errors["email"],
        )
        Field(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            kind = FieldKind.NEW_PASSWORD,
            enabled = !locked,
            help = "At least $MIN_PASSWORD characters.",
            error = errors["password"],
            imeAction = ImeAction.Done,
        )
        ConsentCheck(
            label = "I agree that CampusTrackr keeps my email private and uses it only for sign-in and updates about my reports and claims (Data Privacy Act of 2012).",
            value = consent,
            onChanged = { consent = it },
            enabled = !locked,
            error = errors["consent"],
        )
        formError?.let { FormError(it) }
        PrimaryButton(
            label = "Create account",
            busyLabel = "Creating account…",
            busy = busy,
            onPressed = if (Backend.isDemo) null else ::create,
        )
    }
}
