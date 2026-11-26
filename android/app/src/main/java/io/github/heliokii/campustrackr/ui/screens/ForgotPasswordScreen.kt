package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.AuthValidation
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.FieldErrors
import io.github.heliokii.campustrackr.data.MIN_PASSWORD
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.DemoNotice
import io.github.heliokii.campustrackr.ui.common.InkTextButton
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.form.Field
import io.github.heliokii.campustrackr.ui.form.FieldKind
import io.github.heliokii.campustrackr.ui.form.FormError
import kotlinx.coroutines.launch

/** `/forgot-password`: email, then the 6-digit code and a new password on one screen. */
@Composable
fun ForgotPasswordScreen(
    auth: AuthController,
    canPop: Boolean,
    onPop: () -> Unit,
    onHome: () -> Unit,
    onDone: () -> Unit,
    onToast: (String) -> Unit,
) {
    val c = LocalAppColors.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val autofill = LocalAutofillManager.current

    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<FieldErrors>(emptyMap()) }
    var formError by remember { mutableStateOf<String?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }

    fun send() {
        val target = sentTo ?: email
        val err = AuthValidation.validateEmail(target)
        errors = if (err != null) mapOf("email" to err) else emptyMap()
        formError = null
        if (err != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        val resend = sentTo != null
        busy = true
        scope.launch {
            val failed = auth.sendResetCode(target)
            busy = false
            formError = failed
            if (failed == null) sentTo = target.trim()
            if (failed != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else if (resend) {
                onToast("New code sent.")
            }
        }
    }

    fun save() {
        val target = sentTo ?: return
        val nextErrors = AuthValidation.validateNewPassword(code = code, password = password, confirm = confirm)
        errors = nextErrors
        formError = null
        if (nextErrors.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        scope.launch {
            val failed = auth.resetPassword(target, code, password)
            busy = false
            formError = failed
            if (failed != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                return@launch
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            autofill?.commit()
            onToast("Password updated.")
            onDone()
        }
    }

    val locked = Backend.isDemo || busy
    AppScaffold(
        title = "Reset your password",
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
    ) {
        if (Backend.isDemo) {
            DemoNotice("Accounts are off in this demo copy because it has no backend.")
        }
        val activeEmail = sentTo
        if (activeEmail != null) {
            Text(
                text = "If an account uses $activeEmail, a 6-digit code is on its way. Codes work once.",
                style = AppType.bodyUi.copy(color = c.text),
                modifier = androidx.compose.ui.Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Field(
                label = "Code",
                value = code,
                onValueChange = { code = it },
                kind = FieldKind.CODE,
                enabled = !busy,
                error = errors["code"],
            )
            Field(
                label = "New password",
                value = password,
                onValueChange = { password = it },
                kind = FieldKind.NEW_PASSWORD,
                enabled = !busy,
                help = "At least $MIN_PASSWORD characters.",
                error = errors["password"],
            )
            Field(
                label = "Type it again",
                value = confirm,
                onValueChange = { confirm = it },
                kind = FieldKind.NEW_PASSWORD,
                enabled = !busy,
                error = errors["confirm"],
                imeAction = ImeAction.Done,
                onSubmitted = ::save,
            )
            formError?.let { FormError(it) }
            PrimaryButton(
                label = "Save password",
                busyLabel = "Saving…",
                busy = busy,
                onPressed = ::save,
            )
            InkTextButton(onPressed = if (busy) null else ::send) {
                Text("Send a new code")
            }
        } else {
            Text(
                text = "Enter your school email. We'll send a 6-digit code to reset your password.",
                style = AppType.bodyUi.copy(color = c.text),
            )
            Field(
                label = "School email",
                value = email,
                onValueChange = { email = it },
                kind = FieldKind.EMAIL,
                enabled = !locked,
                error = errors["email"],
                imeAction = ImeAction.Done,
                onSubmitted = { if (!Backend.isDemo) send() },
            )
            formError?.let { FormError(it) }
            PrimaryButton(
                label = "Send code",
                busyLabel = "Sending…",
                busy = busy,
                onPressed = if (Backend.isDemo) null else ::send,
            )
        }
    }
}
