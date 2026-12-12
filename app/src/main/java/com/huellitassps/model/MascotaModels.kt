package com.huellitassps.model

data class MascotaDto(
    val id: Int = 0,
    val nombre: String = "",
    val especieId: Int = 1,
    val especieNombre: String? = null,
    val raza: String? = null,
    val edadMeses: Int? = null,
    val sexo: String? = null,
    val tamano: String? = null,
    val vacunada: Boolean = false,
    val esterilizada: Boolean = false,
    val estado: String? = null,
    val historia: String? = null,
    val fotoUrl: String? = null,
    val videoUrl: String? = null
)

data class CrearMascotaRequest(
    val nombre: String,
    val especieId: Int,
    val raza: String?,
    val edadMeses: Int?,
    val sexo: String?,
    val tamano: String?,
    val vacunada: Boolean,
    val esterilizada: Boolean,
    val historia: String?
)

data class MascotasPagedResponse(
    val items: List<MascotaDto> = emptyList(),
    val page: Int? = null,
    val pageSize: Int? = null,
    val totalCount: Int? = null,
    val totalPages: Int? = null
)

data class ImagenBase64Request(
    val fileName: String,
    val base64Data: String
)

data class MediaUploadResponse(
    val id: Int,
    val fotoUrl: String? = null,
    val videoUrl: String? = null
)

data class EspecieDto(
    val id: Int,
    val nombre: String
)