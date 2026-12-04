package com.pawrescue.app.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.google.android.gms.maps.*
import com.google.android.gms.maps.model.*
import com.google.android.gms.tasks.CancellationTokenSource
import com.pawrescue.app.BuildConfig
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import com.pawrescue.app.databinding.*
import com.pawrescue.app.ui.*
import com.pawrescue.app.ui.report.*
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await

class RescueMap : Screen<MapScreenBinding>(MapScreenBinding::inflate, R.string.map_title) {
  private var map: GoogleMap? = null
  private var items: List<Report> = emptyList()
  private var marker: Marker? = null
  private var lookup: Job? = null
  private var fix: Job? = null
  private val picking
    get() = arguments?.getBoolean("pick") == true

  private val saved
    get() = action.saved

  private val permissions =
      registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocation()) locate() else b.state.setText(R.string.denied)
      }

  private fun hasLocation() =
      listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
          .any {
            ContextCompat.checkSelfPermission(requireContext(), it) ==
                PackageManager.PERMISSION_GRANTED
          }

  private fun askLocation() {
    if (hasLocation()) locate()
    else
        permissions.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ))
  }

  @SuppressLint("MissingPermission")
  private fun locate() {
    if (!hasLocation()) return
    fix?.cancel()
    fix =
        viewLifecycleOwner.lifecycleScope.launch {
          val token = CancellationTokenSource()
          b.progress.isVisible = true
          try {
            val location =
                withTimeoutOrNull(12000) {
                  LocationServices.getFusedLocationProviderClient(requireActivity())
                      .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                      .await()
                }
            if (location == null) b.state.setText(R.string.point_error)
            else {
              val position = LatLng(location.latitude, location.longitude)
              if (picking) select(position)
              map?.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 16f))
            }
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            b.state.setText(R.string.point_error)
          } finally {
            token.cancel()
            if (view != null) b.progress.isVisible = false
          }
        }
  }

  @Suppress("DEPRECATION")
  private fun select(pos: LatLng) {
    saved["lat"] = pos.latitude
    saved["lng"] = pos.longitude
    marker?.remove()
    marker = map?.addMarker(MarkerOptions().position(pos).draggable(true))
    val coordinates = getString(R.string.point_format, pos.latitude, pos.longitude)
    saved["address"] = coordinates
    b.selected.text = coordinates
    b.state.text = ""
    b.confirmPoint.isEnabled = true
    lookup?.cancel()
    val context = requireContext().applicationContext
    lookup =
        viewLifecycleOwner.lifecycleScope.launch {
          val address =
              withContext(Dispatchers.IO) {
                runCatching {
                      Geocoder(context, Locale.getDefault())
                          .getFromLocation(pos.latitude, pos.longitude, 1)
                          ?.firstOrNull()
                          ?.getAddressLine(0)
                          ?.take(500)
                    }
                    .getOrNull()
              }
          if (!address.isNullOrBlank()) {
            saved["address"] = address
            b.selected.text = address
          }
        }
  }

  private fun displayCard(r: Report?) {
    b.cardHost.removeAllViews()
    saved["selectedId"] = r?.reportId
    if (r == null) return
    RowReportBinding.inflate(layoutInflater, b.cardHost, true).display(r, viewLifecycleOwner) {
      host.push(reportPage(it, user.role))
    }
  }

  private fun drawReports() {
    val g = map ?: return
    if (picking) return
    g.clear()
    val status = saved.get<String>("filter").orEmpty()
    val displayed = items.filter { status.isEmpty() || it.status == status }
    displayed.forEach { r ->
      val hue =
          when (r.status) {
            Status.order[3] -> BitmapDescriptorFactory.HUE_GREEN
            Status.order[2] -> BitmapDescriptorFactory.HUE_AZURE
            Status.order[1] -> BitmapDescriptorFactory.HUE_CYAN
            else -> BitmapDescriptorFactory.HUE_ORANGE
          }
      g.addMarker(
              MarkerOptions()
                  .position(LatLng(r.latitude, r.longitude))
                  .title(r.title(requireContext()))
                  .icon(BitmapDescriptorFactory.defaultMarker(hue)))
          ?.tag = r.reportId
    }
    val selected = displayed.find { it.reportId == saved.get<String>("selectedId") }
    displayCard(selected)
    if (displayed.isNotEmpty() && saved.get<Boolean>("framed") != true) {
      val points = displayed.map { LatLng(it.latitude, it.longitude) }.distinct()
      val width = b.mapHost.width
      val height = b.mapHost.height
      if (points.size > 1 && (width == 0 || height == 0)) {
        b.mapHost.doOnLayout { if (view != null) drawReports() }
        return
      }
      val camera =
          if (points.size == 1) CameraUpdateFactory.newLatLngZoom(points.first(), 15f)
          else
              CameraUpdateFactory.newLatLngBounds(
                  LatLngBounds.builder().apply { points.forEach { include(it) } }.build(),
                  width,
                  height,
                  minOf(width, height) / 10,
              )
      g.moveCamera(camera)
      saved["framed"] = true
    }
    if (displayed.isEmpty())
        b.state.setText(if (items.isEmpty()) R.string.no_reports else R.string.no_match)
    else b.state.text = ""
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    if (picking) toolbarTitle(R.string.point_title)
    b.filtersScroll.isVisible = !picking
    b.confirmPoint.isVisible = picking
    b.confirmPoint.isEnabled = false
    b.selected.isVisible = picking
    b.locate.setOnClickListener { askLocation() }
    if (!BuildConfig.MAPS_CONFIGURED) {
      b.state.setText(R.string.need_maps)
      b.locate.isEnabled = false
      b.filtersScroll.isVisible = false
      return
    }
    if (!picking) {
      val initial = arguments?.getString("filter").orEmpty().takeIf { it in Status.order }.orEmpty()
      if (!saved.contains("filter")) saved["filter"] = initial
      (listOf("") + Status.order).forEach { status ->
        val chip =
            com.google.android.material.chip.Chip(requireContext()).apply {
              text = status.ifEmpty { getString(R.string.all_status) }
              isCheckable = true
              isCheckedIconVisible = false
              id = View.generateViewId()
              isChecked = status == saved.get<String>("filter")
              setOnClickListener {
                saved["filter"] = status
                drawReports()
              }
            }
        b.filters.addView(chip)
      }
      watch(session.reports) {
        data(it, b.progress, b.state, R.string.no_reports) { list ->
          items = list
          drawReports()
        }
      }
    }
    val frag =
        childFragmentManager.findFragmentById(R.id.map_host) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
              childFragmentManager.beginTransaction().replace(R.id.map_host, it).commitNow()
            }
    frag.getMapAsync { g ->
      if (this.view !== view) return@getMapAsync
      map = g
      g.uiSettings.isMapToolbarEnabled = false
      if (savedInstanceState == null)
          g.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(-2.0, 118.0), 4f))
      if (picking) {
        b.state.setText(R.string.point_hint)
        val lat =
            saved.get<Double>("lat")
                ?: arguments?.takeIf { it.containsKey("lat") }?.getDouble("lat")
        val lng =
            saved.get<Double>("lng")
                ?: arguments?.takeIf { it.containsKey("lng") }?.getDouble("lng")
        if (lat != null && lng != null) {
          val point = LatLng(lat, lng)
          select(point)
          g.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 16f))
        }
        g.setOnMapClickListener {
          fix?.cancel()
          select(it)
        }
        g.setOnMarkerDragListener(
            object : GoogleMap.OnMarkerDragListener {
              override fun onMarkerDragStart(m: Marker) {
                fix?.cancel()
              }

              override fun onMarkerDrag(m: Marker) = Unit

              override fun onMarkerDragEnd(m: Marker) {
                select(m.position)
              }
            })
        if (arguments?.getBoolean("gps") == true && saved.get<Boolean>("gpsAsked") != true) {
          saved["gpsAsked"] = true
          askLocation()
        }
      } else {
        drawReports()
        g.setOnMarkerClickListener { m ->
          displayCard(items.find { it.reportId == m.tag })
          true
        }
      }
    }
    b.confirmPoint.setOnClickListener {
      val lat = saved.get<Double>("lat") ?: return@setOnClickListener
      val lng = saved.get<Double>("lng") ?: return@setOnClickListener
      parentFragmentManager.setFragmentResult(
          "point",
          bundleOf("lat" to lat, "lng" to lng, "address" to saved.get<String>("address")),
      )
      host.back()
    }
  }

  override fun onDestroyView() {
    lookup?.cancel()
    fix?.cancel()
    map = null
    marker = null
    super.onDestroyView()
  }
}
