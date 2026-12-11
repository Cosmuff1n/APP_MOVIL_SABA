package com.example.appsaba

import androidx.compose.runtime.Composable
import com.example.appsaba.ui.navigation.NavigationScreen

@Composable
fun AppNavigation(accessToken: String, cognitoAccessToken: String? = null, onLogout: () -> Unit) {
    NavigationScreen(
        accessToken = accessToken,
        cognitoAccessToken = cognitoAccessToken,
        onLogout = onLogout
    )
}
