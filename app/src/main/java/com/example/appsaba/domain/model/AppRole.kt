package com.example.appsaba.domain.model

enum class AppRole(val key: String, val label: String) {
    ADMIN("admin", "Administrador"),
    PARKING_LEADER("jefe_estacionamiento", "Jefe de Estacionamiento"),
    MAINTENANCE_TEAM("equipo_mantenimiento", "Equipo de Mantenimiento");

    companion object {
        fun fromKey(key: String?): AppRole {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
                ?: when (key?.lowercase()) {
                    "lider", "jefe", "jefe_estacionamiento" -> PARKING_LEADER
                    "mantenimiento", "tecnico", "equipo_mantenimiento" -> MAINTENANCE_TEAM
                    else -> ADMIN
                }
        }
    }
}
