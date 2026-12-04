package com.pawrescue.app.ui.report

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.isVisible
import coil.load
import com.google.android.gms.maps.*
import com.google.android.gms.maps.model.*
import com.google.firebase.Timestamp
import com.pawrescue.app.BuildConfig
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import com.pawrescue.app.databinding.ReportFormBinding
import com.pawrescue.app.ui.*
import com.pawrescue.app.ui.map.RescueMap
import com.pawrescue.app.utils.*
import com.pawrescue.app.viewmodel.Load
import java.io.File

class ReportForm : Screen<ReportFormBinding>(ReportFormBinding::inflate, R.string.create_title) {
    private var preview: GoogleMap? = null
    private val editId
        get() = arguments?.getString("id")

    private val saved
        get() = action.saved

    private val camera =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            if (ok) saved.get<String>("camera")?.let { photo(it) }
        }
    private val gallery =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    requireContext()
                        .contentResolver
                        .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                photo(uri.toString())
            }
        }

    private fun photo(uri: String) {
        saved["photo"] = uri
        if (view != null) {
            b.photo.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            b.photo.tag = null
            b.photo.load(uri.toUri())
        }
    }

    private fun point(): Point? {
        val lat = saved.get<Double>("lat") ?: return null
        return Point(
            lat,
            saved.get<Double>("lng") ?: return null,
            saved.get<String>("address").orEmpty(),
        )
    }

    private fun displayPoint() {
        val pt = point() ?: return
        b.address.text = pt.address
        val pos = LatLng(pt.latitude, pt.longitude)
        preview?.apply {
            clear()
            addMarker(MarkerOptions().position(pos))
            moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f))
        }
    }

    private fun pick(gps: Boolean) {
        val pt = point()
        val args =
            Bundle().apply {
                putBoolean("pick", true)
                putBoolean("gps", gps)
                if (pt != null) {
                    putDouble("lat", pt.latitude)
                    putDouble("lng", pt.longitude)
                    putString("address", pt.address)
                }
            }
        host.push(RescueMap().apply { arguments = args })
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val owner = viewLifecycleOwner
        b.animalType.choices(resources.getStringArray(R.array.animal_types).toList())
        b.condition.choices(resources.getStringArray(R.array.conditions).toList())
        b.animalName.filters = arrayOf(android.text.InputFilter.LengthFilter(80))
        b.photo.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        b.preview.isVisible = BuildConfig.MAPS_CONFIGURED
        if (!BuildConfig.MAPS_CONFIGURED) b.address.setText(R.string.need_maps)
        if (BuildConfig.MAPS_CONFIGURED) {
            val map =
                childFragmentManager.findFragmentById(R.id.preview) as? SupportMapFragment
                    ?: SupportMapFragment.newInstance(GoogleMapOptions().liteMode(true)).also {
                        childFragmentManager
                            .beginTransaction()
                            .replace(R.id.preview, it)
                            .commitNow()
                    }
            map.getMapAsync {
                if (this.view === view) {
                    preview = it
                    it.uiSettings.isMapToolbarEnabled = false
                    it.setOnMapClickListener { pick(false) }
                    displayPoint()
                }
            }
        }
        parentFragmentManager.setFragmentResultListener("point", owner) { _, result ->
            saved["lat"] = result.getDouble("lat")
            saved["lng"] = result.getDouble("lng")
            saved["address"] = result.getString("address")
            displayPoint()
        }
        displayPoint()
        saved.get<String>("photo")?.let { photo(it) }
        val editing = editId != null
        if (editing) {
            toolbarTitle(R.string.edit_title)
            b.send.setText(R.string.save)
            watch(session.reports) { load ->
                if (load is Load.Data) {
                    val r = load.value.find { it.reportId == editId }
                    if (r == null || r.status != Status.waiting || r.reporterId != user.uid) {
                        b.state.setText(R.string.permission_changed)
                        b.send.isEnabled = false
                    } else {
                        if (saved.get<Boolean>("prefilled") != true) {
                            b.animalName.setText(r.animalName)
                            b.description.setText(r.description)
                            b.animalType.setSelection(
                                resources
                                    .getStringArray(R.array.animal_types)
                                    .indexOf(r.animalType)
                                    .coerceAtLeast(0)
                            )
                            b.condition.setSelection(
                                resources
                                    .getStringArray(R.array.conditions)
                                    .indexOf(r.condition)
                                    .coerceAtLeast(0)
                            )
                            saved["lat"] = r.latitude
                            saved["lng"] = r.longitude
                            saved["address"] = r.address
                            saved["original"] = r.updatedAt
                            saved["prefilled"] = true
                        }
                        if (saved.get<String>("photo") == null) {
                            b.photo.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                            b.photo.cloudPhoto(r.imageUrl, owner)
                        }
                        displayPoint()
                    }
                } else if (load is Load.Failure) b.state.text = explain(load.error)
            }
        }
        b.camera.setOnClickListener {
            runCatching {
                    val dir = File(requireContext().cacheDir, "camera").apply { mkdirs() }
                    val file = File.createTempFile("paw_", ".jpg", dir)
                    val uri =
                        FileProvider.getUriForFile(
                            requireContext(),
                            requireContext().packageName + ".photos",
                            file,
                        )
                    saved["camera"] = uri.toString()
                    camera.launch(uri)
                }
                .onFailure { b.state.setText(R.string.camera_error) }
        }
        b.gallery.setOnClickListener {
            runCatching { gallery.launch(arrayOf("image/*")) }
                .onFailure { b.state.setText(R.string.open_gallery) }
        }
        b.choose.setOnClickListener { pick(false) }
        b.location.setOnClickListener { pick(true) }
        actions(b.progress, b.state, listOf(b.send, b.camera, b.gallery, b.location, b.choose)) {
            if (editing) host.back() else host.root(ReportList())
        }
        b.send.setOnClickListener {
            val pt = point()
            val uri = saved.get<String>("photo")
            val desc = b.description.value()
            when {
                editing && saved.get<Boolean>("prefilled") != true ->
                    b.state.setText(R.string.loading)
                uri == null && !editing -> b.state.setText(R.string.missing_photo)
                !Validation.description(desc) ->
                    b.description.error = getString(R.string.invalid_desc)
                pt == null -> b.state.setText(R.string.missing_point)
                else -> {
                    val app = requireContext().applicationContext
                    val draft =
                        Draft(
                            b.animalName.value(),
                            b.animalType.selectedItem.toString(),
                            b.condition.selectedItem.toString(),
                            desc,
                            pt,
                        )
                    val id =
                        editId
                            ?: saved.get<String>("draftId")
                            ?: repo.newReportId().also { saved["draftId"] = it }
                    val version = saved.get<Timestamp>("original")
                    action.run(R.string.report_saved) {
                        repo.saveReport(
                            id,
                            version,
                            editing,
                            draft,
                            uri?.let { Photos.jpeg(app, it.toUri()) },
                        )
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        preview = null
        super.onDestroyView()
    }
}
