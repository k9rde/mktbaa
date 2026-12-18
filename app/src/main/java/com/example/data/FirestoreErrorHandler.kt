package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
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

fun resolveFirestoreDatabaseId(context: Context): String {
    val resId = context.applicationContext.resources.getIdentifier(
        "firestore_database_id",
        "string",
        context.packageName
    )
    return if (resId != 0) context.applicationContext.getString(resId) else ""
}

fun hasConfiguredFirebase(context: Context): Boolean {
    return try {
        val dbId = resolveFirestoreDatabaseId(context)
        if (dbId.isBlank()) return false
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) != null
        } else {
            true
        }
    } catch (_: Exception) {
        false
    }
}

fun createConfiguredFirestore(context: Context): FirebaseFirestore? {
    return try {
        if (!hasConfiguredFirebase(context)) return null
        val dbId = resolveFirestoreDatabaseId(context)
        if (dbId.isBlank()) null else FirebaseFirestore.getInstance(dbId)
    } catch (e: Exception) {
        Log.w("FirestoreInit", "Failed to initialize Firestore: ${e.message}")
        null
    }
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

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
