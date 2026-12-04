package com.pawrescue.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.pawrescue.app.data.model.*
import com.pawrescue.app.data.repository.*
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ZBackendTest {
    @Test
    fun twoAccountsReportLifecyclePhotoAndAdoption() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("testServices") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeFalse(Accounts.configured(context))
        val config = JSONObject(URL("http://127.0.0.1:5000/__/firebase/init.json").readText())
        val project = config.getString("projectId")
        assertEquals("demo-pawrescue", project)
        val options =
            FirebaseOptions.Builder()
                .setProjectId(project)
                .setApiKey(config.getString("apiKey"))
                .setApplicationId(context.packageName)
                .setStorageBucket(config.getString("storageBucket"))
                .build()
        val app = FirebaseApp.initializeApp(context, options)
        FirebaseAuth.getInstance().useEmulator("127.0.0.1", 9099)
        val db = FirebaseFirestore.getInstance().apply { useEmulator("127.0.0.1", 8080) }
        val repo = RescueRepository()
        val password = UUID.randomUUID().toString()
        val email = "demo-" + UUID.randomUUID() + "@example.test"
        val phone = "08123456789"
        try {
            runBlocking {
                withTimeout(240000) {
                    val owner = Accounts.register("DEMO Pemilik", email, phone, password)
                    assertEquals("user", owner.role)
                    Accounts.logout()
                    assertNull(Accounts.auth.currentUser)
                    assertEquals(owner.uid, Accounts.login(email, password).uid)
                    val jpeg =
                        ByteArrayOutputStream().use { out ->
                            val bitmap =
                                BitmapFactory.decodeResource(
                                    context.resources,
                                    R.drawable.demo_milo,
                                )
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                            bitmap.recycle()
                            out.toByteArray()
                        }
                    val draft =
                        Draft(
                            "DEMO Milo",
                            "Kucing",
                            "Luka",
                            "DEMO luka di kaki",
                            Point(-6.2, 106.8, "DEMO Kampus"),
                        )
                    val id = repo.newReportId()
                    val ref = db.collection("reports").document(id)
                    suspend fun report() =
                        requireNotNull(ref.get(Source.SERVER).await().toObject(Report::class.java))
                    repo.saveReport(id, null, false, draft, jpeg)
                    val fresh = report()
                    assertEquals(owner.uid, fresh.reporterId)
                    assertArrayEquals(
                        jpeg,
                        (db.document(fresh.imageUrl).get(Source.SERVER).await().get("jpeg") as com.google.firebase.firestore.Blob).toBytes(),
                    )
                    repo.saveReport(
                        id,
                        fresh.updatedAt,
                        true,
                        draft.copy(description = "DEMO kondisi terbaru"),
                        null,
                    )
                    assertEquals("DEMO kondisi terbaru", report().description)
                    val disposable = repo.newReportId()
                    repo.saveReport(disposable, null, false, draft, jpeg)
                    val remove =
                        requireNotNull(
                            db.collection("reports")
                                .document(disposable)
                                .get(Source.SERVER)
                                .await()
                                .toObject(Report::class.java)
                        )
                    repo.delete(remove)
                    assertFalse(
                        db.collection("reports")
                            .document(disposable)
                            .get(Source.SERVER)
                            .await()
                            .exists()
                    )
                    Accounts.logout()
                    val volunteer =
                        Accounts.register(
                            "DEMO Relawan",
                            "relawan-" + UUID.randomUUID() + "@example.test",
                            phone,
                            password,
                        )
                    // Only the local emulator's administrative endpoint provisions the test role.
                    val endpoint =
                        "http://127.0.0.1:8080/v1/projects/demo-pawrescue/databases/(default)/documents/users/" +
                            volunteer.uid +
                            "?updateMask.fieldPaths=role"
                    val conn = URL(endpoint).openConnection() as HttpURLConnection
                    try {
                        conn.requestMethod = "PATCH"
                        conn.setRequestProperty("Authorization", "Bearer owner")
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.doOutput = true
                        conn.outputStream.use {
                            it.write(
                                """{"fields":{"role":{"stringValue":"admin"}}}""".toByteArray()
                            )
                        }
                        assertEquals(200, conn.responseCode)
                    } finally {
                        conn.disconnect()
                    }
                    assertEquals("admin", Accounts.profile().role)
                    for (next in Status.order.drop(1)) {
                        repo.advance(report(), "DEMO catatan penanganan", if (next == Status.order.last()) jpeg else null)
                        assertEquals(next, report().status)
                    }
                    assertEquals(4, report().history.size)
                    repo.publishPet(id, report().animalName, "1 tahun", "Jantan", "Siap diadopsi")
                    val pet =
                        repo
                            .availablePets()
                            .first { rows -> rows.any { it.petId == id } }
                            .first { it.petId == id }
                    Accounts.logout()
                    Accounts.login(email, password)
                    repo.apply(pet, owner.name, phone, "DEMO rumah siap untuk merawat")
                    assertTrue(
                        db.collection("adoption_requests")
                            .document(owner.uid + "_" + pet.petId)
                            .get(Source.SERVER)
                            .await()
                            .exists()
                    )
                    assertTrue(
                        runCatching { repo.apply(pet, owner.name, phone, "DEMO pengajuan kedua") }
                            .isFailure
                    )
                    assertTrue(runCatching { repo.delete(report()) }.isFailure)
                }
            }
        } finally {
            Accounts.logout()
            app.delete()
        }
    }
}
