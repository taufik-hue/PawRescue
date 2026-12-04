package com.pawrescue.app.ui.adoption

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import com.pawrescue.app.R
import com.pawrescue.app.data.model.Status
import com.pawrescue.app.databinding.PublishPetBinding
import com.pawrescue.app.ui.*

class PublishPet : Screen<PublishPetBinding>(PublishPetBinding::inflate, R.string.pet_register) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (user.role != "admin") { host.landing(); return }
        val id = requireNotNull(requireArguments().getString("id"))
        b.gender.choices(listOf(R.string.pet_unknown, R.string.male, R.string.female).map { getString(it) })
        watch(session.reports) { load ->
            b.submit.isVisible = false
            data(load, b.progress, b.state, R.string.not_available) { rows ->
                val report = rows.find { it.reportId == id && it.status == Status.order.last() }
                if (report == null) { b.state.setText(R.string.not_available); return@data }
                b.title.text = report.animalType
                b.photo.cloudPhoto(report.imageUrl, viewLifecycleOwner)
                if (report.animalName.isNotBlank()) b.name.setText(report.animalName)
                b.name.isEnabled = report.animalName.isBlank()
                b.submit.isVisible = report.adoptionPetId.isEmpty()
                if (!b.submit.isVisible) b.state.setText(R.string.pet_published)
            }
        }
        actions(b.progress, b.state, listOf(b.submit)) { host.back() }
        b.submit.setOnClickListener {
            val name = b.name.value()
            val age = b.age.value()
            val description = b.description.value()
            val gender = b.gender.selectedItem.toString()
            when {
                name.isEmpty() -> b.name.error = getString(R.string.pet_required)
                age.isEmpty() -> b.age.error = getString(R.string.pet_required)
                description.isEmpty() -> b.description.error = getString(R.string.pet_required)
                else -> action.run(R.string.pet_published) { repo.publishPet(id, name, age, gender, description) }
            }
        }
    }
}
