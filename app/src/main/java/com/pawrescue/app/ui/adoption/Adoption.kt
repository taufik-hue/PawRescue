package com.pawrescue.app.ui.adoption

import android.os.Bundle
import android.view.*
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.*
import com.pawrescue.app.R
import com.pawrescue.app.data.model.Pet
import com.pawrescue.app.databinding.*
import com.pawrescue.app.ui.*
import com.pawrescue.app.utils.Validation

private class PetCards(private val owner: LifecycleOwner, private val canApply: Boolean, private val open: (Pet) -> Unit) :
    ListAdapter<Pet, PetCards.Holder>(
        object : DiffUtil.ItemCallback<Pet>() {
            override fun areItemsTheSame(a: Pet, b: Pet) = a.petId == b.petId

            override fun areContentsTheSame(a: Pet, b: Pet) = a == b
        }
    ) {
    class Holder(val b: RowPetBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(RowPetBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val p = getItem(position)
        with(holder.b) {
            val c = root.context
            photo.cloudPhoto(p.imageUrl, owner)
            title.text = p.name
            meta.text = c.getString(R.string.pet_meta, p.animalType, p.age)
            root.setOnClickListener { open(p) }
            adopt.setText(if (canApply) R.string.adopt else R.string.adopt_detail)
            adopt.setOnClickListener { open(p) }
        }
    }
}

class PetList : Screen<AdoptCatalogBinding>(AdoptCatalogBinding::inflate, R.string.pets_title) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.requests.isVisible = true
        b.requests.setText(if (user.role == "admin") R.string.requests_title else R.string.my_requests)
        b.requests.setOnClickListener { host.push(RequestsScreen()) }
        b.search.setHint(R.string.pet_search)
        val cards = PetCards(viewLifecycleOwner, user.role == "user") { host.push(PetDetail().args("id" to it.petId)) }
        b.items.layoutManager =
            GridLayoutManager(
                requireContext(),
                if (resources.configuration.screenWidthDp >= 600) 2 else 1,
            )
        b.items.adapter = cards
        var items = emptyList<Pet>()
        fun filter() {
            val q = b.search.value()
            val rows =
                items
                    .filter { it.name.contains(q, true) || it.animalType.contains(q, true) }
                    .sortedBy { it.name }
            cards.submitList(rows)
            b.state.text =
                if (rows.isNotEmpty()) ""
                else getString(if (q.isEmpty()) R.string.no_pets else R.string.no_match)
        }
        watch(session.pets) {
            data(it, b.progress, b.state, R.string.no_pets) { list ->
                items = list
                filter()
            }
        }
        b.search.doAfterTextChanged { filter() }
    }
}

class PetDetail : Screen<PetDetailBinding>(PetDetailBinding::inflate, R.string.pet_title) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val canApply = user.role == "user"
        listOf(b.applyLabel, b.applicant, b.phone, b.reason).forEach { it.isVisible = canApply }
        b.apply.isVisible = false
        if (canApply && savedInstanceState == null) {
            b.applicant.setText(user.name)
            b.phone.setText(user.phone)
        }
        var current: Pet? = null
        b.requests.setOnClickListener {
            current?.let { pet -> host.push(RequestsScreen().args("petId" to pet.petId, "petName" to pet.name)) }
        }
        watch(session.pets) {
            data(it, b.progress, b.state, R.string.not_available) { list ->
                current = list.find { it.petId == arguments?.getString("id") }
                val p = current
                b.requests.isVisible = user.role == "admin" && p != null
                if (p != null) b.requests.text = getString(R.string.requests_for_pet, p.name)
                b.apply.isVisible = canApply && p != null
                if (p != null) {
                    b.title.text = p.name
                    b.photo.cloudPhoto(p.imageUrl, viewLifecycleOwner)
                    b.facts.text = getString(R.string.pet_details, p.animalType, p.age, p.gender)
                    b.description.text = p.description
                } else b.state.setText(R.string.not_available)
            }
        }
        if (!canApply) return
        actions(b.progress, b.state, listOf(b.apply)) { host.back() }
        b.apply.setOnClickListener {
            val p = current ?: return@setOnClickListener
            val name = b.applicant.value()
            val phone = b.phone.value()
            val reason = b.reason.value()
            when {
                !Validation.name(name) -> b.applicant.error = getString(R.string.invalid_name)
                !Validation.phone(phone) -> b.phone.error = getString(R.string.invalid_phone)
                !Validation.description(reason) ->
                    b.reason.error = getString(R.string.invalid_reason)
                else -> action.run(R.string.adopted_request) { repo.apply(p, name, phone, reason) }
            }
        }
    }
}
