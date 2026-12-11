package com.example.appsaba.core.jwt

import android.util.Base64
import com.example.appsaba.domain.model.SessionUser
import org.json.JSONObject

/** Decodificación para presentación. No verifica firma ni autentica el JWT. */
object JwtDecoder {
    fun decode(accessToken: String): Result<SessionUser> = runCatching {
        val pieces = accessToken.split('.')
        require(pieces.size == 3) { "Token sin formato JWT" }
        val body = String(
            Base64.decode(pieces[1], Base64.URL_SAFE or Base64.NO_WRAP),
            Charsets.UTF_8
        )
        val json = JSONObject(body)
        val cognitoGroups = readStringArray(json, "cognito:groups")
        val legacyRoles = readStringArray(json, "roles")
        val tokenUse = json.optString("token_use")
        SessionUser(
            rut = json.optString("rut").ifBlank { json.optString("email") },
            roles = if (json.has("cognito:groups")) cognitoGroups else legacyRoles,
            iss = json.optString("iss"),
            sub = json.optString("sub"),
            iat = json.optLong("iat", 0L),
            exp = json.optLong("exp", 0L),
            name = (json.opt("name") as? String).orEmpty(),
            cognitoGroups = cognitoGroups,
            tokenUse = tokenUse
        )
    }

    private fun readStringArray(json: JSONObject, claim: String): List<String> {
        val values = json.optJSONArray(claim) ?: return emptyList()
        return (0 until values.length()).mapNotNull { index ->
            (values.opt(index) as? String)?.takeIf(String::isNotBlank)
        }
    }
}
