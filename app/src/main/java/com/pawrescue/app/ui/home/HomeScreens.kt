package com.pawrescue.app.ui.home

import android.os.Bundle
import android.view.View
import android.widget.GridLayout
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.pawrescue.app.R
import com.pawrescue.app.data.model.Status
import com.pawrescue.app.databinding.*
import com.pawrescue.app.ui.*
import com.pawrescue.app.ui.report.*

class HomeScreen : Screen<HomeBinding>(HomeBinding::inflate) {
  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    b.greeting.text = getString(R.string.greet, user.name.substringBefore(" "))
    b.hero.setOnClickListener { host.push(ReportForm()) }
    b.alerts.setOnClickListener { host.push(ReportList().args("mode" to "inbox")) }
    b.all.setOnClickListener { host.root(ReportList()) }
    val cards = b.items.reports(viewLifecycleOwner) { host.push(reportPage(it, user.role)) }
    watch(session.reports) {
      data(it, b.progress, b.state, R.string.no_reports) { rows -> cards.submitList(rows.take(4)) }
    }
  }
}

class AdminScreen : Screen<AdminBinding>(AdminBinding::inflate) {
  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    if (user.role != "admin") {
      host.root(HomeScreen())
      return
    }
    val cards = b.items.reports(viewLifecycleOwner) { host.push(reportPage(it, user.role)) }
    b.all.setOnClickListener { host.root(ReportList()) }
    val labels =
        listOf(
            R.string.total_reports,
            R.string.finished_status,
            R.string.processing_status,
            R.string.waiting_status,
        )
    val columns = if (resources.configuration.screenWidthDp >= 580) 4 else 2
    b.stats.columnCount = columns
    val cells =
        labels.mapIndexed { index, label ->
          StatBinding.inflate(layoutInflater, b.stats, false).apply {
            this.label.setText(label)
            icon.setImageResource(
                listOf(
                    R.drawable.ic_paw,
                    R.drawable.ic_check,
                    R.drawable.ic_clock,
                    R.drawable.ic_hourglass,
                )[index])
            icon.setColorFilter(
                requireContext()
                    .getColor(if (index == 1) android.R.color.holo_green_dark else R.color.primary))
            number.text = "—"
            val params =
                GridLayout.LayoutParams(
                    GridLayout.spec(index / columns),
                    GridLayout.spec(index % columns, 1f),
                )
            params.width = 0
            params.setMargins(5, 5, 5, 5)
            b.stats.addView(root, params)
            root.setOnClickListener {
              val filter = listOf("", Status.order[3], Status.order[2], Status.order[0])[index]
              host.push(ReportList().args("filter" to filter))
            }
          }
        }
    watch(session.reports) { load ->
      data(load, b.progress, b.state, R.string.no_reports) { rows ->
        val count =
            listOf(
                rows.size,
                rows.count { it.status == Status.order[3] },
                rows.count { it.status == Status.order[2] },
                rows.count { it.status == Status.waiting },
            )
        cells.forEachIndexed { i, cell -> cell.number.text = count[i].toString() }
        cards.submitList(rows.take(5))
      }
    }
    val prefs = requireContext().getSharedPreferences("catalog_migration", android.content.Context.MODE_PRIVATE)
    val key = com.google.firebase.FirebaseApp.getInstance().options.projectId.orEmpty() + "_remove_samples_v1"
    if (!prefs.getBoolean(key, false)) viewLifecycleOwner.lifecycleScope.launch {
      try {
        repo.removeSeededPets()
        prefs.edit().putBoolean(key, true).apply()
      } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
        // Retry on the next dashboard visit when online with admin permissions.
      }
    }
  }
}
