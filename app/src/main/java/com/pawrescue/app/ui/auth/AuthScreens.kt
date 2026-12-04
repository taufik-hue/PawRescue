package com.pawrescue.app.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.core.view.isVisible
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.*
import com.pawrescue.app.R
import com.pawrescue.app.data.repository.*
import com.pawrescue.app.databinding.*
import com.pawrescue.app.ui.*
import com.pawrescue.app.utils.Validation
import com.pawrescue.app.viewmodel.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashScreen : Screen<SplashBinding>(SplashBinding::inflate) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.logo.alpha = 0f
        b.logo.animate().alpha(1f).setDuration(520).start()
        viewLifecycleOwner.lifecycleScope.launch {
            delay(800)
            if (!Accounts.configured(requireContext()) || Accounts.auth.currentUser == null) {
                host.root(AuthScreen())
                return@launch
            }
            val result = runCatching { Accounts.profile() }
            if (result.isSuccess) {
                session.session(result.getOrThrow())
                host.landing()
            } else if (
                isAdded &&
                    viewLifecycleOwner.lifecycle.currentState.isAtLeast(
                        androidx.lifecycle.Lifecycle.State.STARTED
                    )
            ) {
                host.root(AuthScreen().args("resume" to true))
            }
        }
    }
}

class AuthScreen : Screen<AuthBinding>(AuthBinding::inflate) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val signup = arguments?.getBoolean("signup") == true
        val ready = Accounts.configured(requireContext())
        val resume =
            arguments?.getBoolean("resume") == true && ready && Accounts.auth.currentUser != null
        val oauth =
            resources.getIdentifier("default_web_client_id", "string", requireContext().packageName)
        b.name.isVisible = signup
        b.phone.isVisible = signup
        b.confirm.isVisible = signup
        b.google.isVisible = !signup && !resume
        b.orLabel.isVisible = b.google.isVisible
        b.google.isEnabled = ready && oauth != 0
        listOf(b.email, b.passwordBox).forEach { it.isVisible = !resume }
        b.subtitle.setText(
            if (resume) R.string.gate_error
            else if (signup) R.string.register_heading else R.string.subtitle
        )
        b.submit.setText(
            if (resume) R.string.retry else if (signup) R.string.register else R.string.sign_in
        )
        b.switchMode.setText(
            if (resume) R.string.back_login
            else if (signup) R.string.to_login else R.string.switch_mode
        )
        b.switchMode.setOnClickListener {
            if (resume) Accounts.logout()
            host.root(AuthScreen().args("signup" to (!resume && !signup)))
        }
        if (!ready) b.state.setText(R.string.need_firebase)
        else if (!signup && !resume && oauth == 0) b.state.setText(R.string.need_google)
        val controls = mutableListOf<View>(b.switchMode)
        if (ready) controls += b.submit
        if (ready && oauth != 0) controls += b.google
        b.submit.isEnabled = ready
        actions(b.progress, b.state, controls) { host.landing() }
        b.submit.setOnClickListener {
            if (resume) {
                action.run { session.session(Accounts.profile()) }
                return@setOnClickListener
            }
            val email = b.email.value()
            val password = b.password.text.toString()
            val name = b.name.value()
            val phone = b.phone.value()
            when {
                signup && !Validation.name(name) -> b.name.error = getString(R.string.invalid_name)
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                    b.email.error = getString(R.string.invalid_email)
                signup && !Validation.phone(phone) ->
                    b.phone.error = getString(R.string.invalid_phone)
                password.length < 6 -> b.password.error = getString(R.string.invalid_password)
                signup && password != b.confirm.text.toString() ->
                    b.confirm.error = getString(R.string.invalid_confirm)
                else ->
                    action.run {
                        val profile =
                            if (signup) Accounts.register(name, email, phone, password)
                            else Accounts.login(email, password)
                        session.session(profile)
                    }
            }
        }
        b.google.setOnClickListener {
            val activity = requireActivity()
            val client = getString(oauth)
            action.run {
                val option = GetSignInWithGoogleOption.Builder(client).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val credential =
                    try {
                        CredentialManager.create(activity)
                            .getCredential(activity, request)
                            .credential
                    } catch (e: GetCredentialException) {
                        throw InputProblem(R.string.no_google)
                    }
                if (
                    credential !is CustomCredential ||
                        credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                )
                    throw InputProblem(R.string.no_google)
                session.session(
                    Accounts.google(GoogleIdTokenCredential.createFrom(credential.data).idToken)
                )
            }
        }
    }
}
