package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

const val MIN_PASSWORD = 8

typealias FieldErrors = Map<String, String>

enum class AuthStep { SIGN_IN, SIGN_UP, CODE, SEND_CODE, NEW_PASSWORD, SIGN_OUT }

enum class SignUpResult { SIGNED_IN, NEEDS_CODE }

object AuthValidation {
    private val codeRegex = Regex("^\\d{6}$")

    fun authMessage(step: AuthStep, error: Throwable): String {
        val rest = error as? AuthRestException
        val code = rest?.errorCode?.name?.lowercase() ?: rest?.error ?: ""
        val msg = rest?.errorDescription ?: error.message ?: ""
        val answered = rest != null

        if (code == "weak_password" || msg.contains("weak_password", ignoreCase = true)) {
            return "Use a longer password with letters and numbers."
        }
        return when (step) {
            AuthStep.SIGN_IN -> if (code == "invalid_credentials" || rest?.statusCode == 400) {
                "That email and password don't match an account."
            } else {
                "Couldn't sign in. Check your connection and try again."
            }
            AuthStep.SIGN_UP -> if (code == "user_already_exists" || code == "email_exists" || msg.contains("registered", ignoreCase = true)) {
                "That email already has an account. Sign in instead."
            } else {
                "Couldn't create the account. Try again."
            }
            AuthStep.CODE -> if (answered) {
                "That code is wrong or has expired. Send a new code and try again."
            } else {
                "Couldn't check the code. Check your connection and try again."
            }
            AuthStep.SEND_CODE -> "Couldn't send the code. Check your connection and try again."
            AuthStep.NEW_PASSWORD -> if (code == "same_password" || msg.contains("same_password", ignoreCase = true)) {
                "Choose a password you haven't used here before."
            } else {
                "Couldn't save the new password. Try again."
            }
            AuthStep.SIGN_OUT -> "Couldn't sign out. Try again."
        }
    }

    fun validateEmail(email: String): String? =
        if (email.trim().contains('@')) null else "Enter your school email."

    fun validateCode(code: String): String? =
        if (codeRegex.matches(code)) null else "Enter the 6-digit code from the email."

    fun validateSignIn(email: String, password: String): FieldErrors = buildMap {
        validateEmail(email)?.let { put("email", it) }
        if (password.isEmpty()) put("password", "Enter your password.")
    }

    fun validateSignUp(name: String, email: String, password: String, consent: Boolean): FieldErrors = buildMap {
        if (name.trim().isEmpty()) put("name", "Enter your name.")
        validateEmail(email)?.let { put("email", it) }
        if (password.length < MIN_PASSWORD) put("password", "Use at least $MIN_PASSWORD characters.")
        if (!consent) put("consent", "Agree to this to create an account.")
    }

    fun validateNewPassword(code: String, password: String, confirm: String): FieldErrors = buildMap {
        validateCode(code)?.let { put("code", it) }
        if (password.length < MIN_PASSWORD) {
            put("password", "Use at least $MIN_PASSWORD characters.")
        } else if (password != confirm) {
            put("confirm", "The two passwords are different.")
        }
    }

    fun safeNext(next: String?, fallback: String = "/browse"): String =
        if (next != null && next.startsWith("/") && !next.startsWith("//") && !next.startsWith("/\\")) next else fallback
}

/** [demoUserId] signs a made-up student in for tests; a real backend's session replaces it. */
class AuthController(demoUserId: String? = null) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _signedIn = MutableStateFlow(demoUserId != null)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _userId = MutableStateFlow(demoUserId)
    val userId: StateFlow<String?> = _userId.asStateFlow()

    private var codeAcceptedFor: String? = null

    init {
        if (!Backend.isDemo) {
            val auth = Backend.client.auth
            val initial = auth.currentSessionOrNull()
            _signedIn.value = initial != null
            _userId.value = initial?.user?.id
            scope.launch {
                auth.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> {
                            _signedIn.value = true
                            _userId.value = status.session.user?.id
                        }
                        is SessionStatus.NotAuthenticated -> {
                            _signedIn.value = false
                            _userId.value = null
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    /** Stands in for a finished sign-in in tests, where there is no backend to answer one. */
    internal fun demoSignIn(userId: String) {
        _userId.value = userId
        _signedIn.value = true
    }

    val currentEmail: String?
        get() = if (Backend.isDemo) null else Backend.client.auth.currentUserOrNull()?.email

    suspend fun signIn(email: String, password: String): String? = runAuth(AuthStep.SIGN_IN) {
        Backend.client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUp(name: String, email: String, password: String): Pair<SignUpResult?, String?> {
        return try {
            Backend.client.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                data = buildJsonObject {
                    put("full_name", name.trim())
                    put("consent", true)
                }
            }
            val session = Backend.client.auth.currentSessionOrNull()
            (if (session != null) SignUpResult.SIGNED_IN else SignUpResult.NEEDS_CODE) to null
        } catch (e: Exception) {
            null to AuthValidation.authMessage(AuthStep.SIGN_UP, e)
        }
    }

    suspend fun confirmEmail(email: String, code: String): String? = runAuth(AuthStep.CODE) {
        Backend.client.auth.verifyEmailOtp(type = OtpType.Email.SIGNUP, email = email.trim(), token = code)
    }

    suspend fun resendCode(email: String): String? = runAuth(AuthStep.SEND_CODE) {
        Backend.client.auth.resendEmail(type = OtpType.Email.SIGNUP, email = email.trim())
    }

    suspend fun sendResetCode(email: String): String? {
        return try {
            Backend.client.auth.resetPasswordForEmail(email.trim())
            null
        } catch (e: AuthRestException) {
            if (e.statusCode == 400) null else AuthValidation.authMessage(AuthStep.SEND_CODE, e)
        } catch (e: Exception) {
            AuthValidation.authMessage(AuthStep.SEND_CODE, e)
        }
    }

    suspend fun resetPassword(email: String, code: String, password: String): String? {
        val address = email.trim()
        if (codeAcceptedFor != address) {
            val error = runAuth(AuthStep.CODE) {
                Backend.client.auth.verifyEmailOtp(type = OtpType.Email.RECOVERY, email = address, token = code)
            }
            if (error != null) return error
            codeAcceptedFor = address
        }
        val error = runAuth(AuthStep.NEW_PASSWORD) {
            Backend.client.auth.updateUser {
                this.password = password
            }
        }
        if (error == null) codeAcceptedFor = null
        return error
    }

    suspend fun signOut(): String? = runAuth(AuthStep.SIGN_OUT) {
        // Only tests are signed in on demo data; there is no session to end.
        if (Backend.isDemo) {
            _signedIn.value = false
            _userId.value = null
        } else {
            Backend.client.auth.signOut()
        }
    }

    private suspend fun runAuth(step: AuthStep, call: suspend () -> Unit): String? {
        return try {
            call()
            null
        } catch (e: Exception) {
            AuthValidation.authMessage(step, e)
        }
    }
}
