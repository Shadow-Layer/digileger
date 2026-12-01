package com.digileger.app.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseAuthorizationPolicyTest {
    @Test
    fun configuredFirebaseSignedOutUserCanContinueLocallyButCannotUseCloud() {
        val capabilities = resolveAccessCapabilities(firebaseConfigured = true, userId = null)
        assertTrue(capabilities.localAccessAvailable)
        assertFalse(capabilities.authenticatedCloudIdentityAvailable)
    }

    @Test
    fun authenticatedIdentityDoesNotReplaceWorkspaceMembershipCheck() {
        val capabilities = resolveAccessCapabilities(firebaseConfigured = true, userId = "user-1")
        assertTrue(capabilities.authenticatedCloudIdentityAvailable)
        assertFalse(WorkspaceAccessPolicy.canWriteAsMember(null))
    }

    @Test
    fun localOnlyConfigurationKeepsCurrentLocalAccess() {
        val capabilities = resolveAccessCapabilities(firebaseConfigured = false, userId = "ignored-user")
        assertTrue(capabilities.localAccessAvailable)
        assertFalse(capabilities.authenticatedCloudIdentityAvailable)
    }

    @Test
    fun missingFirebaseConfigurationKeepsLocalOnlyAccess() {
        assertEquals(
            AuthenticationGateState.LOCAL_ONLY,
            resolveAuthenticationGate(firebaseConfigured = false, userId = null),
        )
    }

    @Test
    fun configuredFirebaseRequiresSignInBeforeCloudAccess() {
        assertEquals(
            AuthenticationGateState.SIGN_IN_REQUIRED,
            resolveAuthenticationGate(firebaseConfigured = true, userId = null),
        )
    }

    @Test
    fun signedInFirebaseUserCanEnterAuthenticatedApplication() {
        assertEquals(
            AuthenticationGateState.AUTHENTICATED,
            resolveAuthenticationGate(firebaseConfigured = true, userId = "user-1"),
        )
    }

    @Test
    fun onlyCustomerWorkspaceRolesAuthorizeMemberWrites() {
        assertTrue(WorkspaceAccessPolicy.canWriteAsMember("owner"))
        assertTrue(WorkspaceAccessPolicy.canWriteAsMember("member"))
        assertFalse(WorkspaceAccessPolicy.canWriteAsMember("viewer"))
        assertFalse(WorkspaceAccessPolicy.canWriteAsMember(null))
    }

    @Test
    fun providerWriteNeedsApprovedGrantAndExplicitWritePermission() {
        assertTrue(
            WorkspaceAccessPolicy.canWriteAsProvider(
                status = "approved",
                permissions = listOf("read", "write"),
            ),
        )
        assertFalse(
            WorkspaceAccessPolicy.canWriteAsProvider(
                status = "approved",
                permissions = listOf("read"),
            ),
        )
        assertFalse(
            WorkspaceAccessPolicy.canWriteAsProvider(
                status = "revoked",
                permissions = listOf("read", "write"),
            ),
        )
    }
}
