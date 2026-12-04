package com.pawrescue.app.ui.report

import android.content.ActivityNotFoundException
import coil.load
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.pawrescue.app.R
import com.pawrescue.app.data.model.Report
import com.pawrescue.app.data.model.Status
import com.pawrescue.app.databinding.ReportStageBinding
import com.pawrescue.app.ui.*

private enum class Stage(val title: Int, val status: String, val hint: Int) {
  VERIFY(R.string.stage_verify, Status.waiting, R.string.stage_note_verify),
  NEARBY(R.string.stage_nearby, Status.order[1], R.string.stage_search_hint),
  START(R.string.stage_start, Status.order[1], R.string.stage_note_start),
  FINISH(R.string.stage_finish, Status.order[2], R.string.stage_note_finish)
}

private fun stagePage(report: Report, stage: Stage) =
    ReportStage().args("id" to report.reportId, "stage" to stage.name)

fun reportPage(report: Report, role: String): Fragment {
  val stage = when (report.status) {
    Stage.VERIFY.status -> Stage.VERIFY
    Stage.NEARBY.status -> Stage.NEARBY
    Stage.FINISH.status -> Stage.FINISH
    else -> null
  }
  return if (role == "admin" && stage != null) stagePage(report, stage)
  else ReportDetail().args("id" to report.reportId)
}

class ReportStage : Screen<ReportStageBinding>(ReportStageBinding::inflate, R.string.detail_title) {
  private val pickProof = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      runCatching { requireContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
      action.saved["proofUri"] = uri.toString()
      if (view != null) { b.proof.isVisible = true; b.proof.load(uri) }
    }
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    if (user.role != "admin") {
      host.landing()
      return
    }
    val id = requireArguments().getString("id")
    val stage = Stage.valueOf(requireArguments().getString("stage")!!)
    val search = stage == Stage.NEARBY
    val finishing = stage == Stage.FINISH
    b.pickProof.isVisible = finishing
    b.pickProof.setOnClickListener { pickProof.launch(arrayOf("image/*")) }
    action.saved.get<String>("proofUri")?.let {
      b.proof.isVisible = finishing
      b.proof.load(Uri.parse(it))
    }
    toolbarTitle(stage.title)
    b.note.isVisible = !search
    b.note.setHint(stage.hint)
    b.submit.setText(if (search) R.string.stage_contact else stage.title)
    b.pet.isVisible = search
    b.clinic.isVisible = search
    b.skip.isVisible = search

    var photoPath: String? = null
    var current: Report? = null
    b.details.setOnClickListener {
      current?.let { host.push(ReportDetail().args("id" to it.reportId)) }
    }
    b.pet.setOnClickListener { current?.let { openMaps(it, "pet shop") } }
    b.clinic.setOnClickListener { current?.let { openMaps(it, "klinik hewan") } }
    b.skip.setOnClickListener { current?.let { host.push(stagePage(it, Stage.START)) } }
    b.submit.setOnClickListener {
      val report = current ?: return@setOnClickListener
      if (search) {
        host.push(stagePage(report, Stage.START))
      } else {
        val note = b.note.text.toString().trim()
        val uri = action.saved.get<String>("proofUri")
        val app = requireContext().applicationContext
        if (finishing && uri == null) { toast(R.string.proof_required); return@setOnClickListener }
        if (note.length !in 2..500) b.note.error = getString(R.string.invalid_note)
        else action.run(R.string.status_changed) { repo.advance(report, note, uri?.let { com.pawrescue.app.utils.Photos.jpeg(app, Uri.parse(it)) }) }
      }
    }
    watch(session.reports) { load ->
      current = null
      data(load, b.progress, b.state, R.string.not_available) { rows ->
        val report = rows.find { it.reportId == id }
        if (report == null || report.status != stage.status) {
          b.contextInfo.setText(R.string.stage_changed)
        } else {
          current = report
          b.photo.isVisible = stage == Stage.VERIFY
          if (stage == Stage.VERIFY && photoPath != report.imageUrl) {
            photoPath = report.imageUrl
            b.photo.cloudPhoto(report.imageUrl, viewLifecycleOwner)
          }
          b.title.text = report.title(requireContext())
          val note = report.history[report.status]?.note.orEmpty()
          b.contextInfo.text =
              listOf(
                      report.animalType,
                      report.condition,
                      report.address,
                      if (stage == Stage.VERIFY) report.description else note,
                      if (search) getString(R.string.stage_search_hint) else "")
                  .filter { it.isNotBlank() }
                  .joinToString("\n")
        }
      }
      listOf(b.submit, b.details, b.pet, b.clinic, b.skip).forEach {
        it.isVisible = current != null && (it == b.submit || it == b.details || search)
      }
    }
    actions(b.progress, b.state, listOf(b.submit)) { host.landing() }
  }

  private fun openMaps(report: Report, query: String) {
    val coordinates = "${report.latitude},${report.longitude}"
    val term = "$query ${getString(R.string.stage_near)} $coordinates"
    val geo = Uri.parse("geo:$coordinates?q=${Uri.encode(term)}")
    try {
      startActivity(Intent(Intent.ACTION_VIEW, geo).setPackage("com.google.android.apps.maps"))
    } catch (_: ActivityNotFoundException) {
      val web =
          Uri.parse("https://www.google.com/maps/search/")
              .buildUpon()
              .appendQueryParameter("api", "1")
              .appendQueryParameter("query", term)
              .build()
      try {
        startActivity(Intent(Intent.ACTION_VIEW, web))
      } catch (_: ActivityNotFoundException) {
        toast(R.string.stage_no_maps)
      }
    }
  }
}
