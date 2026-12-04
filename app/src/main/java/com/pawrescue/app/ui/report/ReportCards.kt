package com.pawrescue.app.ui.report

import android.view.*
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.*
import com.pawrescue.app.R
import com.pawrescue.app.data.model.Report
import com.pawrescue.app.databinding.RowReportBinding
import com.pawrescue.app.ui.*

fun RowReportBinding.display(item: Report, owner: LifecycleOwner, click: (Report) -> Unit) {
    val c = root.context
    title.text = item.title(c)
    meta.text = c.getString(R.string.place_time, item.address, c.date(item.createdAt))
    badge.badge(item.status)
    photo.cloudPhoto(item.imageUrl, owner)
    root.setOnClickListener { click(item) }
}

class ReportCards(private val owner: LifecycleOwner, private val click: (Report) -> Unit) :
    ListAdapter<Report, ReportCards.Holder>(
        object : DiffUtil.ItemCallback<Report>() {
            override fun areItemsTheSame(a: Report, b: Report) = a.reportId == b.reportId

            override fun areContentsTheSame(a: Report, b: Report) = a == b
        }
    ) {
    class Holder(val row: RowReportBinding) : RecyclerView.ViewHolder(row.root)

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(RowReportBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) =
        holder.row.display(getItem(position), owner, click)
}

fun RecyclerView.reports(owner: LifecycleOwner, click: (Report) -> Unit): ReportCards {
    layoutManager = LinearLayoutManager(context)
    return ReportCards(owner, click).also { adapter = it }
}
