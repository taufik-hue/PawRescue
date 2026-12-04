package com.pawrescue.app.ui.report

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import com.pawrescue.app.databinding.ListScreenBinding
import com.pawrescue.app.ui.*
import com.pawrescue.app.ui.map.RescueMap
import com.pawrescue.app.ui.profile.alertsEnabled

class ReportList : Screen<ListScreenBinding>(ListScreenBinding::inflate, R.string.all_reports) {
  private var rows: List<Report> = emptyList()
  private var loaded = false

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    val mode = arguments?.getString("mode")
    if (mode != null)
        toolbarTitle(if (mode == "inbox") R.string.notifications_title else R.string.history)
    b.map.isVisible = mode == null
    b.statusFilter.choices(listOf(getString(R.string.all_status)) + Status.order)
    b.typeFilter.choices(
        listOf(getString(R.string.all_types)) + resources.getStringArray(R.array.animal_types))
    if (savedInstanceState == null)
        b.statusFilter.setSelection(Status.order.indexOf(arguments?.getString("filter")) + 1)
    val cards = b.items.reports(viewLifecycleOwner) { host.push(reportPage(it, user.role)) }
    fun render() {
      if (!loaded) return
      val query = b.search.value()
      val result =
          rows
              .filter {
                (mode == null || it.reporterId == user.uid) &&
                    (mode != "inbox" ||
                        (it.history.size > 1 && requireContext().alertsEnabled(user.uid))) &&
                    (b.statusFilter.selectedItemPosition <= 0 ||
                        b.statusFilter.selectedItem == it.status) &&
                    (b.typeFilter.selectedItemPosition <= 0 ||
                        b.typeFilter.selectedItem == it.animalType) &&
                    listOf(
                            it.animalName,
                            it.animalType,
                            it.address,
                            it.condition,
                            it.description,
                        )
                        .any { field -> field.contains(query, true) }
              }
              .let { if (mode == "inbox") it.sortedByDescending { row -> row.updatedAt } else it }
      cards.submitList(result)
      b.state.text =
          when {
            mode == "inbox" && !requireContext().alertsEnabled(user.uid) ->
                getString(R.string.disabled_updates)
            result.isNotEmpty() -> ""
            query.isNotEmpty() ||
                b.statusFilter.selectedItemPosition > 0 ||
                b.typeFilter.selectedItemPosition > 0 -> getString(R.string.no_match)
            mode == "inbox" -> getString(R.string.no_updates)
            else -> getString(R.string.no_reports)
          }
    }
    watch(session.reports) {
      loaded = it is com.pawrescue.app.viewmodel.Load.Data
      data(it, b.progress, b.state, R.string.no_reports) { value ->
        rows = value
        render()
      }
    }
    b.search.doAfterTextChanged { render() }
    b.statusFilter.onSelection { render() }
    b.typeFilter.onSelection { render() }
    b.map.setOnClickListener {
      host.push(RescueMap().args("filter" to b.statusFilter.selectedItem.toString()))
    }
  }
}
