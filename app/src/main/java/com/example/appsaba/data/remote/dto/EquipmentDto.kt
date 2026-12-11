package com.example.appsaba.data.remote.dto

/** Nullable en la frontera JSON para detectar respuestas incompletas antes de usarlas. */
data class EquipmentDto(
    val id: Long?, val parkingId: Long?, val name: String?, val type: String?,
    val detail: String?, val status: String?, val problem: String?,
    val revision: Long?, val updatedAt: Long?
)

data class EquipmentRequestDto(
    val name: String, val type: String, val detail: String, val status: String,
    val problem: String?, val revision: Long? = null
)
