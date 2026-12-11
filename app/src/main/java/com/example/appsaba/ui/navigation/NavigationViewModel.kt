package com.example.appsaba.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appsaba.core.jwt.JwtDecoder
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.domain.model.SessionUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Gestiona el estado de navegación y el ciclo de vida del perfil de UI. */
internal class NavigationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState.asStateFlow()

    private var session: SessionUser? = null
    private var activeIdToken: String? = null
    private var activeAccessToken: String? = null
    private var expirationJob: Job? = null
    private var sessionRevision = 0L

    fun isCurrentSession(idToken: String, cognitoAccessToken: String?, revision: Long): Boolean =
        activeIdToken == idToken && activeAccessToken == cognitoAccessToken &&
                sessionRevision == revision

    fun bindSession(idToken: String, cognitoAccessToken: String?) {
        expirationJob?.cancel()
        activeIdToken = idToken
        activeAccessToken = cognitoAccessToken
        session = JwtDecoder.decode(idToken).getOrNull()
        sessionRevision += 1
        _uiState.value = NavigationUiState(
            role = currentRole(),
            sessionRevision = sessionRevision
        )

        // Conserva la comprobación periódica de expiración del Parche 04.
        expirationJob = viewModelScope.launch {
            while (true) {
                val role = currentRole()
                _uiState.value = _uiState.value.withRole(role)
                if (role == AppRole.UNASSIGNED) break
                delay(1000L)
            }
        }
    }

    fun navigate(destination: MainSection, initialTab: Int = 0) {
        if (activeIdToken == null) return
        // Verifica el vencimiento también al intentar una navegación.
        _uiState.value = _uiState.value.withRole(currentRole())
            .navigate(destination, initialTab)
    }

    fun clearSession() {
        expirationJob?.cancel()
        expirationJob = null
        session = null
        activeIdToken = null
        activeAccessToken = null
        sessionRevision += 1
        _uiState.value = NavigationUiState(sessionRevision = sessionRevision)
    }

    private fun currentRole(): AppRole = if (activeAccessToken.isNullOrBlank()) {
        AppRole.UNASSIGNED
    } else {
        session?.appRole ?: AppRole.UNASSIGNED
    }
}
