package com.pawrescue.app.data.model

import com.google.firebase.Timestamp

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val role: String = "user",
    val createdAt: Timestamp? = null,
)

data class HistoryEvent(val time: Timestamp? = null, val note: String = "", val actor: String = "")

data class Report(
    val reportId: String = "",
    val reporterId: String = "",
    val animalName: String = "",
    val animalType: String = "",
    val condition: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = Status.waiting,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val proofPath: String = "",
    val adoptionPetId: String = "",
    val history: Map<String, HistoryEvent> = emptyMap(),
)

data class Pet(
    val petId: String = "",
    val name: String = "",
    val animalType: String = "",
    val age: String = "",
    val gender: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val adoptionStatus: String = "available",
    val createdAt: Timestamp? = null,
    val demo: Boolean = false,
)

object Status {
    const val waiting = "Menunggu"
    val order = listOf(waiting, "Diverifikasi", "Diproses", "Selesai")

    fun next(current: String) =
        order.indexOf(current).takeIf { it >= 0 }?.let { order.getOrNull(it + 1) }
}

data class Point(val latitude: Double, val longitude: Double, val address: String)

data class Draft(
    val name: String,
    val type: String,
    val condition: String,
    val description: String,
    val point: Point,
)

data class AdoptionRequest(
    val userId: String = "",
    val requestId: String = "",
    val petId: String = "",
    val petName: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val reason: String = "",
    val status: String = "",
    val createdAt: Timestamp? = null,
)
