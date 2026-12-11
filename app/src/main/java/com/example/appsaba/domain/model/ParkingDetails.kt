package com.example.appsaba.domain.model

/** Campos editables; no incluye identidad, revision ni metadatos del servidor. */
data class ParkingDetails(
    val name: String,
    val address: String,
    val commune: String,
    val totalSpaces: Int,
    val freeSpaces: Int,
    val isActive: Boolean = true
) {
    init {
        require(name.isNotBlank() && name.trim().length <= 150) { "Nombre obligatorio (maximo 150 caracteres)" }
        require(address.trim().length <= 255) { "Direccion: maximo 255 caracteres" }
        require(commune.trim().length <= 120) { "Comuna: maximo 120 caracteres" }
        require(totalSpaces >= 0 && freeSpaces in 0..totalSpaces) {
            "Las plazas libres deben estar entre 0 y la capacidad total"
        }
    }
}
