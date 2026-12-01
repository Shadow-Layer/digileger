package com.digileger.app.data.security

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

enum class AuthenticationGateState {
    LOCAL_ONLY,
    SIGN_IN_REQUIRED,
    AUTHENTICATED,
}

data class AccessCapabilities(
    val localAccessAvailable: Boolean,
    val authenticatedCloudIdentityAvailable: Boolean,
)

fun resolveAccessCapabilities(
    firebaseConfigured: Boolean,
    userId: String?,
): AccessCapabilities = AccessCapabilities(
    localAccessAvailable = true,
    authenticatedCloudIdentityAvailable = firebaseConfigured && !userId.isNullOrBlank(),
)

fun resolveAuthenticationGate(
    firebaseConfigured: Boolean,
    userId: String?,
): AuthenticationGateState = when {
    !firebaseConfigured -> AuthenticationGateState.LOCAL_ONLY
    userId.isNullOrBlank() -> AuthenticationGateState.SIGN_IN_REQUIRED
    else -> AuthenticationGateState.AUTHENTICATED
}

object WorkspaceAccessPolicy {
    fun canWriteAsMember(role: String?): Boolean = role == "owner" || role == "member"

    fun canWriteAsProvider(status: String?, permissions: List<String>): Boolean =
        status == "approved" && "write" in permissions
}

class FirebaseWorkspaceAuthorization(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    fun canSynchronize(workspaceId: String): Boolean {
        val userId = auth.currentUser?.uid?.takeIf(String::isNotBlank) ?: return false
        val workspace = firestore.collection("workspaces").document(workspaceId)
        val membership = Tasks.await(workspace.collection("members").document(userId).get())
        if (WorkspaceAccessPolicy.canWriteAsMember(membership.getString("role"))) return true

        val grant = Tasks.await(workspace.collection("provider_grants").document(userId).get())
        val permissions = (grant.get("permissions") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()
        return WorkspaceAccessPolicy.canWriteAsProvider(
            status = grant.getString("status"),
            permissions = permissions,
        )
    }
}
