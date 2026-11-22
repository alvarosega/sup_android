package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AltasCatalogosResponseDto(
    @SerializedName(value = "status", alternate = ["success"]) val status: String? = "success",
    @SerializedName(value = "data", alternate = ["catalogos"]) val data: AltasCatalogosDataDto? = null
)

data class AltasCatalogosDataDto(
    @SerializedName("expedidos") val expedidos: List<String> = emptyList(),
    @SerializedName("tipos_documento") val tiposDocumento: List<String> = emptyList(),
    @SerializedName("tipos_nit") val tiposNit: List<String> = emptyList(),
    @SerializedName("tipos_negocio") val tiposNegocio: List<String> = emptyList()
)
