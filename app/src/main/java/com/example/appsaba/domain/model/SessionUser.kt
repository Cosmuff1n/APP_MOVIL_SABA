package com.example.appsaba.domain.model

/** Identidad para presentación; no sustituye la autorización del servidor. */
data class SessionUser(
    val rut: String = "",
    val roles: List<String> = emptyList(),
    val iss: String = "",
    val sub: String = "",
    val iat: Long = 0,
    val exp: Long = 0,
    val name: String = "",
    val cognitoGroups: List<String> = emptyList(),
    val tokenUse: String = ""
) {
    val secondsRemaining: Long get() = exp - (System.currentTimeMillis() / 1000)
    val isExpired: Boolean get() = secondsRemaining <= 0

    val displayName: String get() = name.ifBlank { rut.ifBlank { "Usuario" } }

    // Los roles locales y el nombre visible no otorgan perfiles de Cognito.
    // Solo para la UI: el BFF debe validar y autorizar el Access Token.
    val appRole: AppRole
        get() = if (tokenUse == "id" && !isExpired) {
            AppRole.fromGroups(cognitoGroups)
        } else {
            AppRole.UNASSIGNED
        }
}
