package com.pawrescue.app.ui.adoption

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import com.pawrescue.app.databinding.RowAdoptionRequestBinding
import android.graphics.drawable.GradientDrawable
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pawrescue.app.R
import com.pawrescue.app.databinding.RequestsScreenBinding
import com.pawrescue.app.data.model.AdoptionRequest
import com.pawrescue.app.ui.Screen
import kotlinx.coroutines.flow.catch

class RequestsScreen : Screen<RequestsScreenBinding>(RequestsScreenBinding::inflate, R.string.requests_title) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val admin = user.role == "admin"
        if (!admin) toolbarTitle(R.string.my_requests)
        val petId = arguments?.getString("petId")
        val petName = arguments?.getString("petName")
        watch(repo.requests(admin).catch { b.state.text = explain(it) }) { rows ->
            b.rows.removeAllViews()
            val visible = if (petId == null) rows else rows.filter { it.petId == petId }
            b.state.text = when {
                visible.isNotEmpty() -> ""
                petName != null -> getString(R.string.empty_requests_for_pet, petName)
                else -> getString(R.string.empty_requests)
            }
            for (request in visible.sortedByDescending { it.createdAt }) {
                val card = RowAdoptionRequestBinding.inflate(layoutInflater, b.rows, false)
                card.pet.text = request.petName.ifBlank { request.petId }
                card.status.text = request.status
                val color = when (request.status) {
                    "Disetujui" -> R.color.finished
                    "Ditolak" -> R.color.border
                    else -> R.color.waiting
                }
                card.status.background = GradientDrawable().apply {
                    cornerRadius = 14 * resources.displayMetrics.density
                    setColor(requireContext().getColor(color))
                }
                card.contact.text = getString(R.string.adopt_contact, request.applicantName, request.phone)
                card.reason.text = request.reason
                val reviewing = request.status == "Menunggu" && admin
                card.approve.isVisible = reviewing && request.userId != user.uid
                card.reject.isVisible = reviewing
                card.approve.setOnClickListener { decision(request, true) }
                card.reject.setOnClickListener { decision(request, false) }
                card.nextStep.isVisible = request.status == "Disetujui" || (!admin && request.status == "Menunggu")
                card.nextStep.setText(if (request.status == "Disetujui") R.string.accepted_next else R.string.pending_next)
                b.rows.addView(card.root)
            }
        }
        actions(b.progress, b.state)
    }

    private fun decision(request: AdoptionRequest, approve: Boolean) {
        val label = if (approve) R.string.approve_pet else R.string.reject_pet
        MaterialAlertDialogBuilder(requireContext())
                    .setMessage(if (approve) R.string.approve_prompt else R.string.reject_prompt)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(label) { _, _ -> action.run { repo.decide(request, approve) } }
                    .show()
    }
}
