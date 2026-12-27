package com.alvarosega.trackingventas.ui.saneamiento

import android.content.Context
import android.location.Location
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.SaneamientoBaseEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxType
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.alvarosega.trackingventas.util.CatalogoTiposNegocio
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import com.alvarosega.trackingventas.worker.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class SaneamientoFormState(
    val clienteId: Long? = null,
    val esEdicion: Boolean = false,
    val route: String = "",
    val cliente: String = "",
    val nombres: String = "",
    val apellidoPaterno: String = "",
    val apellidoMaterno: String = "",
    val documentoIdentidad: String = "",
    val expedido: String = "",
    val complemento: String = "",
    val tipoDocumento: String = "",
    val tipoNit: String = "",
    val razonSocial: String = "",
    val listaPrecios: String = "",
    val tipoNegocio: String = "",
    val zona: String = "",
    val contacto: String = "",
    val telefono: String = "",
    val celular: String = "",
    val direccion: String = "",
    val referencia: String = "",
    val nombreFactura: String = "",
    val nit: String = "",
    val tieneUbicacionVisitaDiferente: Boolean = false,
    val direccionVisita: String = "",
    val referenciaVisita: String = "",
    val latitudeVisita: Double? = null,
    val longitudeVisita: Double? = null,
    val photoCaptured: Boolean = false,
    val isSaving: Boolean = false,
    val gpsReady: Boolean = false,
    val expedidosList: List<String> = listOf("BEN", "CBBA", "LP", "OR", "PAN", "PT", "SC", "SUC", "TJA"),
    val tiposDocumentoList: List<String> = listOf("CI - CÉDULA DE IDENTIDAD", "CEX - CÉDULA DE IDENTIDAD DE EXTRANJERO", "PAS - PASAPORTE", "OD - OTRO DOCUMENTO DE IDENTIDAD", "NIT - NÚMERO DE IDENTIFICACIÓN TRIBUTARIA"),
    val tiposNitList: List<String> = listOf("CI", "RG", "RTS"),
    val tiposNegocioList: List<String> = CatalogoTiposNegocio.TIPOS,
    val zonasList: List<String> = CatalogoTiposNegocio.ZONAS
)

@HiltViewModel
class SaneamientoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionPreferences: SessionPreferences,
    private val locationClient: LocationClient,
    private val planRuteoDao: PlanRuteoDao,
    private val saneamientoDao: SaneamientoDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val serverTimeManager: ServerTimeManager,
    private val apiService: VisitaApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SaneamientoFormState())
    val uiState: StateFlow<SaneamientoFormState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _capturedLocation = MutableStateFlow<Location?>(null)
    val capturedLocation: StateFlow<Location?> = _capturedLocation.asStateFlow()

    private val _gpsRecalculateTrigger = MutableStateFlow(0L)
    val gpsRecalculateTrigger: StateFlow<Long> = _gpsRecalculateTrigger.asStateFlow()

    private val _gpsVisitaRecalculateTrigger = MutableStateFlow(0L)
    val gpsVisitaRecalculateTrigger: StateFlow<Long> = _gpsVisitaRecalculateTrigger.asStateFlow()

    var activePhotoFile: File? = null

    companion object {
        private const val TAG = "SANEAMIENTO_VM"
    }

    fun initForm(clientId: Long?) {
        val currentRoute = sessionPreferences.activeRoute.value.ifBlank { "SIN_RUTA" }
        fetchAltasCatalogos()

        if (clientId != null && clientId > 0L) {
            // Establecer inmediatamente el modo edición para que clientes fuera del plan del día también carguen limpio
            _uiState.value = _uiState.value.copy(
                clienteId = clientId,
                esEdicion = true,
                route = currentRoute
            )
            viewModelScope.launch(Dispatchers.IO) {
                val clienteOriginal = planRuteoDao.getClientById(clientId)
                withContext(Dispatchers.Main) {
                    if (clienteOriginal != null) {
                        if (clienteOriginal.latitude != 0.0 && clienteOriginal.longitude != 0.0) {
                            setManualLocation(clienteOriginal.latitude, clienteOriginal.longitude, 5.0f)
                        }

                        _uiState.value = _uiState.value.copy(
                            clienteId = clienteOriginal.clientId,
                            esEdicion = true,
                            route = clienteOriginal.route.ifBlank { currentRoute },
                            cliente = clienteOriginal.clientName,
                            tipoNegocio = clienteOriginal.tipoNegocio ?: "",
                            zona = clienteOriginal.zona ?: "",
                            contacto = clienteOriginal.contacto ?: "",
                            telefono = clienteOriginal.telefono ?: "",
                            celular = clienteOriginal.celular ?: "",
                            direccion = clienteOriginal.address ?: "",
                            referencia = clienteOriginal.referencia ?: "",
                            nombreFactura = clienteOriginal.nombreFactura ?: "",
                            nit = clienteOriginal.nit ?: "",
                            gpsReady = clienteOriginal.latitude != 0.0
                        )
                    }
                }

                // Consultar API Laravel GET /api/ediciones/cliente/{clienteId} para traer datos extendidos de edición
                try {
                    val resp = apiService.getClienteEdicion(clientId)
                    if (resp.isSuccessful && resp.body()?.data != null) {
                        val d = resp.body()!!.data!!
                        withContext(Dispatchers.Main) {
                            val latApi = d.latitud ?: d.entrega?.latitud
                            val lonApi = d.longitud ?: d.entrega?.longitud
                            if (latApi != null && lonApi != null) {
                                setManualLocation(latApi, lonApi, 5.0f)
                            }

                            _uiState.value = _uiState.value.copy(
                                clienteId = d.clienteId,
                                esEdicion = true,
                                route = d.ruta?.takeIf { it.isNotBlank() } ?: _uiState.value.route,
                                cliente = d.cliente ?: _uiState.value.cliente,
                                nombres = d.nombres ?: "",
                                apellidoPaterno = d.apellidoPaterno ?: "",
                                apellidoMaterno = d.apellidoMaterno ?: "",
                                tipoNegocio = d.tipoNegocio ?: _uiState.value.tipoNegocio,
                                zona = d.zona ?: _uiState.value.zona,
                                contacto = d.contacto ?: _uiState.value.contacto,
                                telefono = d.telefono ?: _uiState.value.telefono,
                                celular = d.celular ?: _uiState.value.celular,
                                documentoIdentidad = d.documentoIdentidad ?: "",
                                expedido = d.expedido ?: "",
                                complemento = d.complemento ?: "",
                                tipoDocumento = d.tipoDocumento ?: "",
                                tipoNit = d.tipoNit ?: "",
                                nombreFactura = d.nombreFactura ?: _uiState.value.nombreFactura,
                                razonSocial = d.razonSocial ?: "",
                                nit = d.nit ?: _uiState.value.nit,
                                direccion = d.direccion ?: d.entrega?.direccion ?: _uiState.value.direccion,
                                referencia = d.referencia ?: d.entrega?.referencia ?: _uiState.value.referencia,
                                tieneUbicacionVisitaDiferente = d.tieneUbicacionVisitaDiferente,
                                direccionVisita = d.direccionVisita ?: d.visita?.direccionVisita ?: "",
                                referenciaVisita = d.referenciaVisita ?: d.visita?.referenciaVisita ?: "",
                                latitudeVisita = d.latitudVisita ?: d.visita?.latitudVisita,
                                longitudeVisita = d.longitudVisita ?: d.visita?.longitudVisita,
                                gpsReady = true
                            )
                        }
                        Log.d(TAG, "Datos de cliente #${clientId} cargados desde GET /api/ediciones/cliente/$clientId")
                    } else if (clienteOriginal == null) {
                        _errorMessage.value = "No se pudieron cargar los datos del cliente #$clientId (${resp.code()})."
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "No se pudo consultar API de edición de cliente (usando datos locales)", e)
                    if (clienteOriginal == null) {
                        _errorMessage.value = "Error de conexión al cargar datos del cliente #$clientId."
                    }
                }
            }
        } else {
            _uiState.value = _uiState.value.copy(
                clienteId = null,
                esEdicion = false,
                route = currentRoute,
                gpsReady = false
            )
            capturarGpsParaAlta()
        }
    }

    fun fetchAltasCatalogos() {
        // Aplicar inmediatamente desde caché local (no cambia) para evitar latencia y tráfico redundante
        val cached = sessionPreferences.getAltasCatalogosDirect()
        if (cached != null) {
            applyCatalogos(cached)
        }
        if (!sessionPreferences.shouldFetchAltasCatalogos()) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.getAltasCatalogos()
                val body = response.body()
                if (response.isSuccessful && body != null && body.hasData()) {
                    sessionPreferences.saveAltasCatalogos(body)
                    withContext(Dispatchers.Main) {
                        applyCatalogos(body)
                    }
                    Log.d(TAG, "Catálogos de Altas cargados y cacheados desde GET /api/altas/catalogos")
                }
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo cargar catálogos dinámicos de altas (usando locales/caché)", e)
            }
        }
    }

    private fun applyCatalogos(cat: com.alvarosega.trackingventas.data.remote.dto.AltasCatalogosResponseDto) {
        _uiState.value = _uiState.value.copy(
            expedidosList = cat.expedidos.ifEmpty { _uiState.value.expedidosList },
            tiposDocumentoList = cat.tiposDocumento.ifEmpty { _uiState.value.tiposDocumentoList },
            tiposNitList = cat.tiposNit.ifEmpty { _uiState.value.tiposNitList },
            tiposNegocioList = cat.tiposNegocio.ifEmpty { _uiState.value.tiposNegocioList }
        )
    }

    fun updateNombresYApellidos(nombres: String, paterno: String, materno: String) {
        val fullName = listOf(nombres.trim(), paterno.trim(), materno.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        _uiState.value = _uiState.value.copy(
            nombres = nombres,
            apellidoPaterno = paterno,
            apellidoMaterno = materno,
            cliente = fullName
        )
    }

    fun toggleTieneUbicacionVisitaDiferente(enabled: Boolean) {
        val currentLoc = _capturedLocation.value
        _uiState.value = _uiState.value.copy(
            tieneUbicacionVisitaDiferente = enabled,
            latitudeVisita = if (enabled) (_uiState.value.latitudeVisita ?: currentLoc?.latitude) else null,
            longitudeVisita = if (enabled) (_uiState.value.longitudeVisita ?: currentLoc?.longitude) else null
        )
    }

    fun setUbicacionVisitaLocation(lat: Double, lon: Double) {
        _uiState.value = _uiState.value.copy(
            latitudeVisita = lat,
            longitudeVisita = lon
        )
    }

    fun capturarGpsParaVisita() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locationClient.getCurrentLocation()
            val spoofReason = locationClient.consumeLastSpoofingReason()
                ?: com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper.detectSpoofingReason(loc, context)
            if (spoofReason != null) {
                Log.w("SANEAMIENTO_DEBUG", "Captura GPS de visita bloqueada por anti-spoofing: $spoofReason")
                _errorMessage.value = "Ubicación simulada o Fake GPS detectado. Debe usar su ubicación GPS real."
                return@launch
            }
            if (loc != null) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        latitudeVisita = loc.latitude,
                        longitudeVisita = loc.longitude
                    )
                    _gpsVisitaRecalculateTrigger.value = serverTimeManager.getSecureCurrentTimeMillis()
                }
            }
        }
    }

    fun capturarGpsParaAlta() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locationClient.getCurrentLocation()
            val spoofReason = locationClient.consumeLastSpoofingReason()
                ?: com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper.detectSpoofingReason(loc, context)
            if (spoofReason != null) {
                Log.w("SANEAMIENTO_DEBUG", "Intento de alta/edición comercial bloqueado por anti-spoofing: $spoofReason")
                _errorMessage.value = "Ubicación simulada o Fake GPS detectado. Debe usar su ubicación GPS real."
                return@launch
            }
            if (loc == null) {
                _errorMessage.value = "No se pudo obtener la señal GPS para el registro."
                return@launch
            }

            _capturedLocation.value = loc
            _gpsRecalculateTrigger.value = serverTimeManager.getSecureCurrentTimeMillis()
            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(gpsReady = true)
            }
        }
    }

    fun setManualLocation(lat: Double, lon: Double, accuracy: Float = 5.0f) {
        val loc = Location("ManualLocation").apply {
            latitude = lat
            longitude = lon
            this.accuracy = accuracy
            time = serverTimeManager.getSecureCurrentTimeMillis()
        }
        _capturedLocation.value = loc
        _uiState.value = _uiState.value.copy(gpsReady = true)
        Log.d(TAG, "Ubicación ajustada manualmente: Lat $lat, Lon $lon")
    }

    fun updateField(fieldUpdater: SaneamientoFormState.() -> SaneamientoFormState) {
        _uiState.value = _uiState.value.fieldUpdater()
    }

    fun getOrCreatePrivatePhotoFile(): File {
        val dir = File(context.filesDir, "saneamiento_evidence").apply { mkdirs() }
        val secureNow = serverTimeManager.getSecureCurrentTimeMillis()
        val file = File(dir, "ALTA_${secureNow}.jpg")
        activePhotoFile = file
        return file
    }

    fun generatePrivatePhotoUri(): Uri {
        val file = getOrCreatePrivatePhotoFile()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun processCapturedPhoto(sellerCode: String, onComplete: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = activePhotoFile
            val loc = _capturedLocation.value
            if (file != null && file.exists() && file.length() > 0L) {
                try {
                    val serverTime = serverTimeManager.getSecureCurrentTimeMillis()
                    loc?.time = serverTime
                    ExifMetadataHelper.compressAndInjectMetadata(
                        photoFile = file,
                        location = loc,
                        sellerCode = sellerCode.ifBlank { sessionPreferences.activeRoute.value },
                        serverTimeMillis = serverTime
                    )
                } catch (e: Throwable) {
                    Log.e(TAG, "Error procesando foto de saneamiento, aplicando respaldo", e)
                    ExifMetadataHelper.ensureUploadSize(file)
                }
            }
            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(photoCaptured = true)
                onComplete()
            }
        }
    }

    fun guardarRegistro(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return

        if (state.esEdicion) {
            if (state.cliente.isBlank()) {
                _errorMessage.value = "El nombre o razón social es obligatorio."
                return
            }
            if (state.direccion.isBlank()) {
                _errorMessage.value = "La dirección es obligatoria."
                return
            }
            if (state.celular.isBlank() && state.telefono.isBlank()) {
                _errorMessage.value = "Debe ingresar al menos un número de celular o teléfono de contacto."
                return
            }
        } else {
            if (state.nombres.trim().length < 2) {
                _errorMessage.value = "Los nombres del cliente son obligatorios (mínimo 2 caracteres)."
                return
            }
            if (state.apellidoPaterno.trim().length < 2) {
                _errorMessage.value = "El apellido paterno es obligatorio (mínimo 2 caracteres)."
                return
            }
            if (state.apellidoMaterno.trim().length < 2) {
                _errorMessage.value = "El apellido materno es obligatorio (mínimo 2 caracteres)."
                return
            }
            if (state.documentoIdentidad.trim().length < 5) {
                _errorMessage.value = "El documento de identidad (CI) es obligatorio para un Alta."
                return
            }
            if (state.expedido.isBlank()) {
                _errorMessage.value = "El departamento de expedición es obligatorio para un Alta."
                return
            }
            if (state.tipoDocumento.isBlank()) {
                _errorMessage.value = "El tipo de documento es obligatorio para un Alta."
                return
            }
            if (state.direccion.trim().length < 2) {
                _errorMessage.value = "La dirección del comercio es obligatoria (mínimo 2 caracteres)."
                return
            }
            if (state.referencia.trim().length < 2) {
                _errorMessage.value = "La referencia visual es obligatoria (mínimo 2 caracteres)."
                return
            }
            if (state.celular.isBlank()) {
                _errorMessage.value = "Debe ingresar el número de celular de contacto."
                return
            }
        }

        if (state.tipoNegocio.isBlank()) {
            _errorMessage.value = "Debe seleccionar un Tipo de Negocio."
            return
        }

        if (!state.esEdicion) {
            if (_capturedLocation.value == null) {
                _errorMessage.value = "El GPS es obligatorio para un Alta."
                return
            }
            if (activePhotoFile == null || !activePhotoFile!!.exists() || !state.photoCaptured) {
                _errorMessage.value = "La fotografía de fachada es obligatoria para un Alta."
                return
            }
        }

        _uiState.value = _uiState.value.copy(isSaving = true)

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val timestamp = serverTimeManager.getBoliviaTimestamp()
                    val loc = _capturedLocation.value

                    val entity = SaneamientoBaseEntity(
                        clienteId = if (state.esEdicion) state.clienteId else null,
                        tipoRegistro = if (state.esEdicion) "EDICION" else "ALTA",
                        route = state.route.ifBlank { "SIN_RUTA" },
                        cliente = state.cliente.trim(),
                        nombres = state.nombres.trim().ifEmpty { null },
                        apellidoPaterno = state.apellidoPaterno.trim().ifEmpty { null },
                        apellidoMaterno = state.apellidoMaterno.trim().ifEmpty { null },
                        documentoIdentidad = state.documentoIdentidad.trim().ifEmpty { null },
                        expedido = state.expedido.trim().ifEmpty { null },
                        complemento = state.complemento.trim().ifEmpty { null },
                        tipoDocumento = state.tipoDocumento.trim().ifEmpty { null },
                        tipoNit = state.tipoNit.trim().ifEmpty { null },
                        razonSocial = state.razonSocial.trim().ifEmpty { null },
                        listaPrecios = state.listaPrecios.trim().ifEmpty { null },
                        tipoNegocio = state.tipoNegocio.trim(),
                        zona = state.zona.trim(),
                        contacto = state.contacto.trim().ifEmpty { null },
                        telefono = state.telefono.trim().ifEmpty { null },
                        celular = state.celular.trim().ifEmpty { null },
                        direccion = state.direccion.trim().ifEmpty { null },
                        referencia = state.referencia.trim().ifEmpty { null },
                        nombreFactura = state.nombreFactura.trim().ifEmpty { null },
                        nit = state.nit.trim().ifEmpty { null },
                        latitude = loc?.latitude,
                        longitude = loc?.longitude,
                        accuracy = loc?.accuracy,
                        tieneUbicacionVisitaDiferente = state.tieneUbicacionVisitaDiferente,
                        direccionVisita = state.direccionVisita.trim().ifEmpty { null },
                        referenciaVisita = state.referenciaVisita.trim().ifEmpty { null },
                        latitudeVisita = state.latitudeVisita,
                        longitudeVisita = state.longitudeVisita,
                        localPhotoPath = if (state.photoCaptured && activePhotoFile != null) {
                            ExifMetadataHelper.compressToPendingUpload(context.filesDir, activePhotoFile!!).absolutePath
                        } else {
                            null
                        },
                        createdAt = timestamp,
                        isSynced = false
                    )

                    val insertedId = saneamientoDao.insertSaneamiento(entity)
                    val outboxType = if (entity.tipoRegistro == "EDICION") SyncOutboxType.EDICION else SyncOutboxType.ALTA
                    val outboxPrefix = if (outboxType == SyncOutboxType.EDICION) "Edición" else "Alta"
                    syncOutboxDao.insert(
                        SyncOutboxEntity(
                            uuid = java.util.UUID.randomUUID().toString(),
                            entityType = outboxType,
                            localEntityId = insertedId,
                            title = "$outboxPrefix · ${entity.cliente.ifBlank { "Cliente" }}",
                            createdAt = timestamp,
                            status = SyncOutboxStatus.PENDING
                        )
                    )
                    Log.d(TAG, "Saneamiento/Edición persistido en Room + sync_outbox. ID: $insertedId, Tipo: ${entity.tipoRegistro}")

                    if (state.esEdicion && state.clienteId != null) {
                        val original = planRuteoDao.getClientById(state.clienteId)
                        if (original != null) {
                            val updated = original.copy(
                                clientName = state.cliente.trim(),
                                tipoNegocio = state.tipoNegocio.trim(),
                                zona = state.zona.trim(),
                                contacto = state.contacto.trim().ifEmpty { null },
                                telefono = state.telefono.trim().ifEmpty { null },
                                celular = state.celular.trim().ifEmpty { null },
                                address = state.direccion.trim().ifEmpty { null },
                                referencia = state.referencia.trim().ifEmpty { null },
                                nombreFactura = state.nombreFactura.trim().ifEmpty { null },
                                nit = state.nit.trim().ifEmpty { null },
                                latitude = loc?.latitude ?: original.latitude,
                                longitude = loc?.longitude ?: original.longitude,
                                hasPendingReview = true
                            )
                            planRuteoDao.insertIfNotExists(listOf(updated))
                        }
                    } else if (!state.esEdicion) {
                        val tempLocalClientId = System.currentTimeMillis()
                        val newAltaClient = PlanRuteoEntity(
                            clientId = tempLocalClientId,
                            clientName = state.cliente.trim(),
                            route = state.route.ifBlank { "SIN_RUTA" },
                            day = "Lunes",
                            address = state.direccion.trim().ifEmpty { null },
                            latitude = loc?.latitude ?: 0.0,
                            longitude = loc?.longitude ?: 0.0,
                            status = "Activo",
                            isVisited = false,
                            tipoNegocio = state.tipoNegocio.trim(),
                            zona = state.zona.trim(),
                            contacto = state.contacto.trim().ifEmpty { null },
                            telefono = state.telefono.trim().ifEmpty { null },
                            celular = state.celular.trim().ifEmpty { null },
                            referencia = state.referencia.trim().ifEmpty { null },
                            nombreFactura = state.nombreFactura.trim().ifEmpty { null },
                            nit = state.nit.trim().ifEmpty { null },
                            hasPendingReview = true,
                            requiereSaneamiento = false,
                            saneamientoObligatorio = false
                        )
                        planRuteoDao.insertIfNotExists(listOf(newAltaClient))
                        Log.d(TAG, "Alta persistida localmente en plan_ruteo_local con ID temporal $tempLocalClientId")
                    }

                    enqueueSyncWorker()
                }

                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    onSuccess()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error al persistir saneamiento local", e)
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    _errorMessage.value = "Error al guardar: ${e.localizedMessage ?: "Error desconocido"}"
                }
            }
        }
    }

    private fun enqueueSyncWorker() {
        SyncScheduler.enqueueOutboxSync(context)
        Log.d(TAG, "WorkManager: Encolado SyncOutboxWorker único (KEEP + backoff exponencial)")
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
