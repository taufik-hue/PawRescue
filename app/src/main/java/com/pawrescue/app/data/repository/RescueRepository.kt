package com.pawrescue.app.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.*
import com.google.firebase.storage.FirebaseStorage
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class InputProblem(val messageRes: Int) : Exception()

class RescueRepository {
    private val db
        get() = FirebaseFirestore.getInstance()

    private val reports
        get() = db.collection("reports")

    private val pets
        get() = db.collection("adoption_pets")

    private val storage
        get() = FirebaseStorage.getInstance().reference

    private val uid
        get() = Accounts.uid

    private fun <T : Any> listen(query: Query, type: Class<T>) = callbackFlow {
        val registration =
            query.addSnapshotListener { snap, error ->
                if (error != null) close(error) else if (snap != null) trySend(snap.toObjects(type))
            }
        awaitClose { registration.remove() }
    }

    fun reports() =
        listen(reports.orderBy("createdAt", Query.Direction.DESCENDING), Report::class.java)

    fun availablePets() = listen(pets.whereEqualTo("adoptionStatus", "available"), Pet::class.java)
        .map { rows -> rows.filterNot { it.demo } }

    fun newReportId() = reports.document().id

    suspend fun saveReport(
        id: String,
        original: Timestamp?,
        editing: Boolean,
        draft: Draft,
        bytes: ByteArray?,
    ) {
        val owner = uid
        val ref = reports.document(id)
        val photo = db.collection("report_photos").document(id)
        val replaced =
            db.runTransaction { tx ->
                    val current = tx.get(ref).toObject(Report::class.java)
                    if (
                        editing &&
                            (current == null ||
                                current.status != Status.waiting ||
                                current.reporterId != owner ||
                                current.updatedAt != original)
                    )
                        throw InputProblem(R.string.form_conflict)
                    if (!editing && current != null) {
                        // A prior commit can have succeeded even if its acknowledgement was lost.
                        if (current.reporterId == owner) {
                            return@runTransaction null
                        }
                        throw InputProblem(R.string.permission_changed)
                    }
                    val data =
                        mutableMapOf<String, Any>(
                            "animalName" to draft.name,
                            "animalType" to draft.type,
                            "condition" to draft.condition,
                            "description" to draft.description,
                            "address" to draft.point.address,
                            "latitude" to draft.point.latitude,
                            "longitude" to draft.point.longitude,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    if (bytes != null) {
                        tx.set(photo, mapOf("jpeg" to Blob.fromBytes(bytes)))
                        data["imageUrl"] = photo.path
                    }
                    if (current == null) {
                        if (bytes == null) throw InputProblem(R.string.missing_photo)
                        data +=
                            mapOf(
                                "reportId" to id,
                                "reporterId" to owner,
                                "status" to Status.waiting,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "history" to
                                    mapOf(
                                        Status.waiting to
                                            mapOf(
                                                "actor" to owner,
                                                "note" to "",
                                                "time" to FieldValue.serverTimestamp(),
                                            )
                                    ),
                            )
                        tx.set(ref, data)
                    } else {
                        tx.update(ref, data)
                    }
                    current?.imageUrl?.takeIf { bytes != null && it.startsWith("reports/") }
                }
                .await()
        replaced?.let { runCatching { storage.child(it).delete().await() } }
    }

    suspend fun delete(report: Report) {
        val ref = reports.document(report.reportId)
        val oldImage =
            db.runTransaction { tx ->
                    val current =
                        tx.get(ref).toObject(Report::class.java) ?: return@runTransaction null
                    if (current.updatedAt != report.updatedAt)
                        throw InputProblem(R.string.form_conflict)
                    if (current.adoptionPetId.isEmpty() && current.imageUrl == "report_photos/${ref.id}")
                        tx.delete(db.document(current.imageUrl))
                    if (current.proofPath == "care_photos/${ref.id}") tx.delete(db.document(current.proofPath))
                    tx.delete(ref)
                    current.imageUrl.takeIf { current.adoptionPetId.isEmpty() }
                }
                .await()
        oldImage?.takeIf { it.startsWith("reports/") }?.let { runCatching { storage.child(it).delete().await() } }
    }

    suspend fun advance(report: Report, note: String, proof: ByteArray? = null) {
        val next = Status.next(report.status) ?: throw InputProblem(R.string.permission_changed)
        val ref = reports.document(report.reportId)
        db.runTransaction { tx ->
                if (tx.get(ref).getString("status") != report.status)
                    throw InputProblem(R.string.form_conflict)
                val proofFields = if (next == Status.order.last()) {
                    val photo = db.collection("care_photos").document(ref.id)
                    val jpeg = proof ?: throw InputProblem(R.string.proof_required)
                    tx.set(photo, mapOf("jpeg" to Blob.fromBytes(jpeg)))
                    mapOf("proofPath" to photo.path)
                } else emptyMap()
                tx.update(
                    ref,
                    proofFields + mapOf(
                        "status" to next,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "history.$next" to
                            mapOf(
                                "time" to FieldValue.serverTimestamp(),
                                "note" to note,
                                "actor" to uid,
                            ),
                    ),
                )
            }
            .await()
    }

    suspend fun apply(pet: Pet, name: String, phone: String, reason: String) {
        val owner = uid
        val ref = db.collection("adoption_requests").document("${owner}_${pet.petId}")
        db.runTransaction { tx ->
                if (tx.get(ref).exists()) throw InputProblem(R.string.already_applied)
                if (tx.get(pets.document(pet.petId)).getString("adoptionStatus") != "available")
                    throw InputProblem(R.string.not_available)
                tx.set(
                    ref,
                    mapOf(
                        "requestId" to ref.id,
                        "petId" to pet.petId,
                        "petName" to pet.name,
                        "userId" to owner,
                        "applicantName" to name,
                        "phone" to phone,
                        "reason" to reason,
                        "status" to "Menunggu",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            .await()
    }

    fun requests(admin: Boolean) = db.collection("adoption_requests").let {
        listen(if (admin) it else it.whereEqualTo("userId", uid), AdoptionRequest::class.java)
    }

    suspend fun decide(request: AdoptionRequest, approve: Boolean) {
        val ref = db.collection("adoption_requests").document(request.requestId)
        db.runTransaction { tx ->
            val item = tx.get(ref)
            if (item.getString("status") != "Menunggu") throw InputProblem(R.string.form_conflict)
            if (approve) {
                val pet = pets.document(requireNotNull(item.getString("petId")))
                if (tx.get(pet).getString("adoptionStatus") != "available")
                    throw InputProblem(R.string.not_available)
                tx.update(pet, mapOf("adoptionStatus" to "adopted", "approvedRequest" to request.requestId))
            }
            tx.update(ref, "status", if (approve) "Disetujui" else "Ditolak")
        }.await()
    }

    suspend fun publishPet(id: String, name: String, age: String, gender: String, description: String) {
        val ref = reports.document(id)
        val pet = pets.document(id)
        db.runTransaction { tx ->
            val report = tx.get(ref).toObject(Report::class.java)
                ?: throw InputProblem(R.string.not_available)
            if (report.status != Status.order.last()) throw InputProblem(R.string.form_conflict)
            if (tx.get(pet).exists() || report.adoptionPetId.isNotEmpty())
                throw InputProblem(R.string.pet_published)
            tx.set(pet, mapOf(
                "petId" to id, "sourceReportId" to id,
                "name" to report.animalName.ifBlank { name }, "animalType" to report.animalType,
                "imageUrl" to report.imageUrl, "age" to age, "gender" to gender,
                "description" to description, "adoptionStatus" to "available",
                "createdAt" to FieldValue.serverTimestamp()
            ))
            tx.update(ref, "adoptionPetId", id)
        }.await()
    }

    suspend fun removeSeededPets() {
        val sampleIds = listOf("demo_milo", "demo_buddy", "demo_snowy", "demo_bella")
        db.runTransaction { tx ->
            val samples = sampleIds.map { tx.get(pets.document(it)) }
            samples.filter { it.getBoolean("demo") == true }.forEach { tx.delete(it.reference) }
        }.await()
    }
}
