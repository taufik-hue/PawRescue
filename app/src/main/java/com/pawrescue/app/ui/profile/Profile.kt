package com.pawrescue.app.ui.profile

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pawrescue.app.R
import com.pawrescue.app.data.repository.Accounts
import com.pawrescue.app.databinding.*
import com.pawrescue.app.ui.*
import com.pawrescue.app.ui.auth.AuthScreen
import com.pawrescue.app.ui.report.ReportList
import com.pawrescue.app.utils.Validation

private fun Context.prefs() = getSharedPreferences("pawrescue_preferences", Context.MODE_PRIVATE)

fun Context.alertsEnabled(uid: String) = prefs().getBoolean("alerts_$uid", true)

class ProfileScreen : Screen<ProfileBinding>(ProfileBinding::inflate, R.string.profile_title) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val profile = user
        b.name.text = profile.name
        b.email.text = profile.email
        if (profile.photoUrl.isNotBlank()) b.avatar.cloudPhoto(profile.photoUrl, viewLifecycleOwner)
        b.history.setOnClickListener { host.push(ReportList().args("mode" to "mine")) }
        b.settings.setOnClickListener { host.push(AccountScreen()) }
        b.notifications.isChecked = requireContext().alertsEnabled(profile.uid)
        b.notifications.setOnCheckedChangeListener { _, enabled ->
            requireContext().prefs().edit().putBoolean("alerts_${profile.uid}", enabled).apply()
        }
        b.about.setOnClickListener { info(R.string.about, R.string.about_body) }
        b.help.setOnClickListener { info(R.string.help, R.string.help_body) }
        actions(b.progress, b.state, listOf(b.logout)) { host.root(AuthScreen()) }
        b.logout.setOnClickListener {
            val app = requireContext().applicationContext
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_title)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout) { _, _ ->
                    action.run {
                        Accounts.logout()
                        session.session(null)
                        runCatching {
                            CredentialManager.create(app)
                                .clearCredentialState(ClearCredentialStateRequest())
                        }
                    }
                }
                .show()
        }
    }

    private fun info(title: Int, message: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.back, null)
            .show()
    }
}

class AccountScreen : Screen<AccountBinding>(AccountBinding::inflate, R.string.edit_account) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            b.name.setText(user.name)
            b.phone.setText(user.phone)
        }
        actions(b.progress, b.state, listOf(b.save)) { host.back() }
        b.save.setOnClickListener {
            val name = b.name.value()
            val phone = b.phone.value()
            when {
                !Validation.name(name) -> b.name.error = getString(R.string.invalid_name)
                !Validation.phone(phone) -> b.phone.error = getString(R.string.invalid_phone)
                else -> action.run(R.string.saved) { session.session(Accounts.update(name, phone)) }
            }
        }
    }
}
