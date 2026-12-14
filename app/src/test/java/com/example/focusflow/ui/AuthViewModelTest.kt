package com.example.focusflow.ui

import com.example.focusflow.R
import com.example.focusflow.core.AppError
import com.example.focusflow.testutil.FakeAuthRepository
import com.example.focusflow.testutil.MainDispatcherRule
import com.example.focusflow.ui.auth.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository()
    private val vm = AuthViewModel(repo)

    private fun fill(email: String = "a@b.co", password: String = "secret1") {
        vm.onEmailChange(email)
        vm.onPasswordChange(password)
    }

    @Test
    fun invalidEmailIsRejectedWithoutCallingRepository() {
        fill(email = "nope")
        var called = false
        vm.submit { called = true }
        assertFalse(called)
        assertEquals(R.string.auth_error_email, vm.uiState.value.errorRes)
        assertNull(repo.lastSignIn)
    }

    @Test
    fun shortPasswordIsRejected() {
        fill(password = "123")
        vm.submit {}
        assertEquals(R.string.auth_error_password, vm.uiState.value.errorRes)
    }

    @Test
    fun signUpRequiresMatchingPasswords() {
        fill()
        vm.toggleAuthMode()
        vm.onNameChange("Ada")
        vm.onConfirmPasswordChange("other")
        vm.submit {}
        assertEquals(R.string.auth_error_confirm_password, vm.uiState.value.errorRes)
    }

    @Test
    fun successfulSignInCallsCallback() {
        fill()
        var called = false
        vm.submit { called = true }
        assertTrue(called)
        assertEquals("a@b.co" to "secret1", repo.lastSignIn)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun successClearsCredentialsAndSignUpMode() {
        vm.toggleAuthMode()
        fill()
        vm.onNameChange("Ada")
        vm.onConfirmPasswordChange("secret1")
        vm.submit {}
        with(vm.uiState.value) {
            assertEquals("", password)
            assertEquals("", email)
            assertFalse(isSignUpMode)
        }
    }

    @Test
    fun failureShowsMessage() {
        repo.result = Result.failure(AppError.Network())
        fill()
        vm.submit {}
        assertEquals(AppError.Network().message, vm.uiState.value.errorMessage)
    }

    @Test
    fun signInWithGoogleSuccessClearsLoading() {
        vm.signInWithGoogle()
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun signInWithGoogleFailureShowsMessage() {
        repo.result = Result.failure(AppError.Network())
        vm.signInWithGoogle()
        assertEquals(AppError.Network().message, vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun resetNeedsAValidEmail() {
        vm.resetPassword()
        assertEquals(R.string.auth_error_email, vm.uiState.value.errorRes)
        assertNull(repo.resetEmail)
    }

    @Test
    fun resetSendsTheLinkAndSaysSo() {
        vm.onEmailChange("ada@example.com")
        vm.resetPassword()
        assertEquals("ada@example.com", repo.resetEmail)
        assertEquals(R.string.auth_reset_sent, vm.uiState.value.infoRes)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun resetFailureShowsMessage() {
        repo.result = Result.failure(AppError.Network())
        vm.onEmailChange("ada@example.com")
        vm.resetPassword()
        assertEquals(AppError.Network().message, vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.infoRes)
    }

    @Test
    fun newPasswordMustBeLongEnoughAndTypedTwice() {
        vm.onPasswordChange("abc")
        vm.saveNewPassword()
        assertEquals(R.string.auth_error_password, vm.uiState.value.errorRes)
        vm.onPasswordChange("secret1")
        vm.onConfirmPasswordChange("secret2")
        vm.saveNewPassword()
        assertEquals(R.string.auth_error_confirm_password, vm.uiState.value.errorRes)
        assertNull(repo.newPassword)
    }

    @Test
    fun savingTheNewPasswordEndsTheRecovery() {
        repo.setPasswordRecovery(true)
        vm.onPasswordChange("secret1")
        vm.onConfirmPasswordChange("secret1")
        vm.saveNewPassword()
        assertEquals("secret1", repo.newPassword)
        assertFalse(repo.passwordRecovery.value)
        assertEquals("", vm.uiState.value.password)
    }

    @Test
    fun cancellingTheRecoverySignsOut() {
        repo.setPasswordRecovery(true)
        vm.cancelRecovery()
        assertTrue(repo.signedOut)
        assertFalse(repo.passwordRecovery.value)
    }
}
