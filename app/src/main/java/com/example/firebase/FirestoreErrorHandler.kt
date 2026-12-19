package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        if (BuildConfig.DEBUG) {
            val currentUser = try {
                FirebaseAuth.getInstance().currentUser
            } catch (_: Exception) {
                null
            }
            val providerInfoList = currentUser?.providerData?.map { provider ->
                JSONObject().apply {
                    put("providerId", provider.providerId)
                }
            } ?: emptyList()
            put(
                "authInfo",
                JSONObject().apply {
                    put("hasUser", currentUser != null)
                    put("emailVerified", currentUser?.isEmailVerified)
                    put("providerInfo", JSONArray(providerInfoList))
                }
            )
        }
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreMessage(error: Throwable): String {
    val msg = error.message.orEmpty()
    return when {
        "PERMISSION_DENIED" in msg ->
            "Access denied by security rules. Please ensure you are signed in with your account."
        "Quota exceeded" in msg || "RESOURCE_EXHAUSTED" in msg ->
            "Daily database quota reached. Please try again tomorrow."
        "UNAVAILABLE" in msg || "network" in msg.lowercase() ->
            "Network unavailable. Changes will sync when connection is restored."
        else -> error.localizedMessage ?: "A database error occurred."
    }
}
