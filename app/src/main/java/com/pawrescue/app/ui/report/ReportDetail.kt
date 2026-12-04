package com.pawrescue.app.ui.report

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import com.pawrescue.app.databinding.DetailBinding
import com.pawrescue.app.ui.*
import com.pawrescue.app.viewmodel.*

class ReportDetail : Screen<DetailBinding>(DetailBinding::inflate, R.string.detail_title) {
  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    val id = requireArguments().getString("id")
    b.edit.isVisible = false
    b.delete.isVisible = false
    watch(session.reports) { load ->
      b.publish.isVisible = false
      data(load, b.progress, b.state, R.string.not_available) { rows ->
        val r = rows.find { it.reportId == id }
        if (r == null) {
          b.state.setText(R.string.not_available)
          b.edit.isVisible = false
          b.delete.isVisible = false
          return@data
        }
        b.proofLabel.isVisible = r.proofPath.isNotEmpty()
        b.proof.isVisible = r.proofPath.isNotEmpty()
        if (r.proofPath.isNotEmpty()) b.proof.cloudPhoto(r.proofPath, viewLifecycleOwner)
        b.photo.cloudPhoto(r.imageUrl, viewLifecycleOwner)
        b.badge.badge(r.status)
        b.title.text = r.title(requireContext())
        b.facts.text =
            getString(
                R.string.detail_facts,
                r.animalType,
                r.condition,
                r.address,
                requireContext().date(r.createdAt),
            )
        b.description.text = r.description
        b.timeline.removeAllViews()
        Status.order.forEach { status ->
          r.history[status]?.let { e ->
            b.timeline.addView(
                TextView(requireContext()).apply {
                  text =
                      getString(
                          R.string.event_line,
                          status,
                          context.date(e.time),
                          e.note.ifBlank { getString(R.string.report_created) },
                      )
                  setPadding(12, 10, 12, 10)
                })
          }
        }
        val own = r.reporterId == user.uid && r.status == Status.waiting
        b.edit.isVisible = own
        b.delete.isVisible = own || user.role == "admin"
        b.edit.setOnClickListener { host.push(ReportForm().args("id" to id)) }
        b.delete.setOnClickListener {
          MaterialAlertDialogBuilder(requireContext())
              .setTitle(R.string.confirm_delete)
              .setMessage(R.string.delete_body)
              .setNegativeButton(R.string.cancel, null)
              .setPositiveButton(R.string.delete) { _, _ ->
                action.run(R.string.deleted) { repo.delete(r) }
              }
              .show()
        }
        if (user.role == "admin" && r.status == Status.order.last())
        {
          toolbarTitle(R.string.stage_summary)
          b.publish.isVisible = true
          b.publish.isEnabled = r.adoptionPetId.isEmpty()
          b.publish.setText(if (r.adoptionPetId.isEmpty()) R.string.pet_register else R.string.pet_published)
          b.publish.setOnClickListener {
            host.push(com.pawrescue.app.ui.adoption.PublishPet().args("id" to r.reportId))
          }
        }
      }
    }
    actions(b.progress, b.state, listOf(b.edit, b.delete)) { host.back() }
  }
}
