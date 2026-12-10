package com.example.appsaba.data.remote.apiservice

import com.example.appsaba.data.remote.dto.LoginRequest
import com.example.appsaba.data.remote.dto.LoginResponse
import com.example.appsaba.data.remote.dto.UserDto
import java.util.Base64
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * API SIMULADA únicamente para desarrollo (DEBUG).
 * Implementa el mismo contrato que Retrofit: AuthApiService.
 * No usa Internet ni autentica personas reales.
 */
class FakeAuthApiService : AuthApiService {

    override suspend fun login(body: LoginRequest): LoginResponse {
        delay(500)

        val input = body.rut.trim().replace(".", "").uppercase(Locale.ROOT)
        val password = body.password

        val (role, normalizedRut, userId) = when {
            (input == "11111111-1" || input == "ADMIN@SABA.CL") && password == DEMO_PASSWORD ->
                Triple("admin", "11.111.111-1", 1L)
            (input == "22222222-2" || input == "JEFE@SABA.CL") && password == DEMO_PASSWORD ->
                Triple("jefe_estacionamiento", "22.222.222-2", 2L)
            (input == "33333333-3" || input == "MANTENIMIENTO@SABA.CL") && password == DEMO_PASSWORD ->
                Triple("equipo_mantenimiento", "33.333.333-3", 3L)
            (input == "12345678-5" || input == "DEMO@SABA.CL") && password == DEMO_PASSWORD ->
                Triple("admin", "12.345.678-5", 1L)
            else -> throw IllegalArgumentException("RUT o contraseña de prueba incorrectos")
        }

        val now = System.currentTimeMillis() / 1000L
        val header = """{"alg":"none","typ":"JWT","mock":true}"""
        val payload = """{"rut":"$normalizedRut","roles":["$role"],"iss":"saba-mock-debug","sub":"user-$userId","iat":$now,"exp":${now + 3600}}"""
        val simulatedToken = "${encode(header)}.${encode(payload)}.MOCK_NOT_SIGNED"

        return LoginResponse(
            access_token = simulatedToken,
            token_type = "Bearer",
            expires_in = 3600,
            user = UserDto(id = userId.toInt(), rut = normalizedRut)
        )
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(Charsets.UTF_8))

    companion object {
        const val ADMIN_RUT = "11.111.111-1"
        const val JEFE_RUT = "22.222.222-2"
        const val MANTENIMIENTO_RUT = "33.333.333-3"
        const val DEMO_RUT = "12345678-5"
        const val DEMO_PASSWORD = "Password123"
    }
}
