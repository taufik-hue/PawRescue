package com.pawrescue.app.data.repository

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.pawrescue.app.data.model.UserProfile
import kotlinx.coroutines.tasks.await

object Accounts {
    fun configured(context: android.content.Context) = FirebaseApp.getApps(context).isNotEmpty()

    val auth
        get() = FirebaseAuth.getInstance()

    val uid
        get() = checkNotNull(auth.currentUser?.uid)

    private val users
        get() = FirebaseFirestore.getInstance().collection("users")

    suspend fun login(email: String, password: String): UserProfile {
        auth.signInWithEmailAndPassword(email, password).await()
        return profile()
    }

    suspend fun google(token: String): UserProfile {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        return profile()
    }

    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
    ): UserProfile {
        val user = checkNotNull(auth.createUserWithEmailAndPassword(email, password).await().user)
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        return profile(name, phone)
    }

    // The same path repairs a missing profile after a partially completed registration.
    suspend fun profile(name: String? = null, phone: String = ""): UserProfile {
        val user = checkNotNull(auth.currentUser)
        val ref = users.document(user.uid)
        val fallback =
            (name ?: user.displayName ?: user.email?.substringBefore('@'))
                .orEmpty()
                .trim()
                .take(80)
                .ifBlank { "PawRescue" }
        return FirebaseFirestore.getInstance()
            .runTransaction { tx ->
                val existing = tx.get(ref).toObject(UserProfile::class.java)
                if (existing != null) existing
                else {
                    val newProfile =
                        UserProfile(
                            user.uid,
                            fallback,
                            user.email.orEmpty(),
                            phone,
                            user.photoUrl?.toString().orEmpty(),
                        )
                    tx.set(
                        ref,
                        mapOf(
                            "uid" to newProfile.uid,
                            "name" to fallback,
                            "email" to newProfile.email,
                            "phone" to phone,
                            "photoUrl" to newProfile.photoUrl,
                            "role" to "user",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    newProfile
                }
            }
            .await()
    }

    suspend fun update(name: String, phone: String): UserProfile {
        val ref = users.document(uid)
        FirebaseFirestore.getInstance()
            .runTransaction { tx ->
                tx.get(ref)
                tx.update(ref, mapOf("name" to name, "phone" to phone))
            }
            .await()
        return profile()
    }

    fun logout() = auth.signOut()
}
