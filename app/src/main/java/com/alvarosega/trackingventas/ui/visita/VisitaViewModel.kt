package com.alvarosega.trackingventas.ui.visita

import android.content.Context
import android.location.Location
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.dao.InventarioClienteDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.InventarioClienteEntity
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxType
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaEvidenceLocal
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.InventarioItemPayloadDto
import com.alvarosega.trackingventas.data.remote.dto.InventarioProductoHistorialDto
import com.alvarosega.trackingventas.data.remote.dto.ProductoInventarioDto
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.alvarosega.trackingventas.sugerido.data.repository.SugeridoRepository
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper
import com.alvarosega.trackingventas.worker.SyncScheduler
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class CapturedVisitEvidence(
    val file: File,
    val activityType: VisitaActivityType,
    val capturedAt: String
)

sealed interface ProximityUiState {
    object Idle : ProximityUiState
    object Loading : ProximityUiState
    object OperationNotActive : ProximityUiState
    data class OutOfRange(val message: String) : ProximityUiState
    data class SingleClientMatch(val client: PlanRuteoEntity, val distance: Float) : ProximityUiState
    data class MultipleClientsMatch(val clientsWithDistance: List<Pair<PlanRuteoEntity, Float>>) : ProximityUiState
}

@HiltViewModel
class VisitaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionPreferences: SessionPreferences,
    private val locationClient: LocationClient,
    private val planRuteoDao: PlanRuteoDao,
    private val visitaDao: VisitaDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val serverTimeManager: ServerTimeManager,
    private val apiService: VisitaApiService,
    private val sugeridoRepository: SugeridoRepository,
    private val inventarioClienteDao: InventarioClienteDao,
    private val moduleConfigManager: ModuleConfigManager
) : ViewModel() {

    val isOperationActive: StateFlow<Boolean> = sessionPreferences.isOperationActive
    val activeRoute: StateFlow<String> = sessionPreferences.activeRoute
    val activeModules: StateFlow<Map<String, Boolean>> = moduleConfigManager.activeModules

    private val _proximityState = MutableStateFlow<ProximityUiState>(ProximityUiState.Idle)
    val proximityState: StateFlow<ProximityUiState> = _proximityState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _capturedEvidences = MutableStateFlow<List<CapturedVisitEvidence>>(emptyList())
    val capturedEvidences: StateFlow<List<CapturedVisitEvidence>> = _capturedEvidences.asStateFlow()

    // ESTADO PARA INVENTARIO EN PDV INTEGRADO EN VISITA
    private val _productosHistorial = MutableStateFlow<List<InventarioProductoHistorialDto>>(emptyList())
    val productosHistorial: StateFlow<List<InventarioProductoHistorialDto>> = _productosHistorial.asStateFlow()

    // El mapa almacena la cadena digitada para cada producto por su clave única (Key -> String)
    private val _stockMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val stockMap: StateFlow<Map<String, String>> = _stockMap.asStateFlow()

    private val _isLoadingProductos = MutableStateFlow(false)
    val isLoadingProductos: StateFlow<Boolean> = _isLoadingProductos.asStateFlow()

    private val _ultimasVisitasState = MutableStateFlow<com.alvarosega.trackingventas.data.remote.dto.UltimasVisitasResponse?>(null)
    val ultimasVisitasState: StateFlow<com.alvarosega.trackingventas.data.remote.dto.UltimasVisitasResponse?> = _ultimasVisitasState.asStateFlow()

    private val _isLoadingUltimasVisitas = MutableStateFlow(false)
    val isLoadingUltimasVisitas: StateFlow<Boolean> = _isLoadingUltimasVisitas.asStateFlow()

    private val _ultimasVisitasError = MutableStateFlow(false)
    val ultimasVisitasError: StateFlow<Boolean> = _ultimasVisitasError.asStateFlow()

    @Volatile
    private var latestUltimasVisitasClientId: Long = 0L

    var activePhotoFile: File? = null
    var capturedLocation: Location? = null

    companion object {
        private const val MAX_PROXIMITY_RADIUS_METERS = 150.0f
        private const val TAG = "VISITA_DEBUG"
    }

    fun isModuleActive(code: String): Boolean {
        return moduleConfigManager.isModuleActive(code)
    }

    fun getProdKey(prod: InventarioProductoHistorialDto, idx: Int): String {
        return if (!prod.codigo.isNullOrBlank()) {
            prod.codigo!!
        } else if (prod.productoId != null && prod.productoId!! > 0L) {
            prod.productoId!!.toString()
        } else {
            "PROD_IDX_$idx"
        }
    }

    fun startVisitaForClient(client: PlanRuteoEntity, distanceMeters: Float, lat: Double, lon: Double, accuracy: Float) {
        _capturedEvidences.value = emptyList()
        _stockMap.value = emptyMap()
        _ultimasVisitasState.value = null
        _ultimasVisitasError.value = false
        activePhotoFile = null
        val loc = Location("FusedLocation").apply {
            latitude = lat
            longitude = lon
            this.accuracy = accuracy
            time = serverTimeManager.getSecureCurrentTimeMillis()
        }
        capturedLocation = loc
        _proximityState.value = ProximityUiState.SingleClientMatch(client, distanceMeters)

        if (isModuleActive("inventario_cliente")) {
            fetchHistorialProductos(client.clientId)
        }
        fetchUltimasVisitasCliente(client.clientId)
    }

    fun fetchHistorialProductos(clienteId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingProductos.value = true
            try {
                var dias = moduleConfigManager.getIntConfig("inventario_cliente", "dias_historial", 90)
                if (dias < 90) dias = 90
                val response = apiService.getHistorialProductosCliente(clienteId.toString(), dias)
                Log.d(TAG, "getHistorialProductosCliente ($dias días) HTTP Code: ${response.code()}")

                var rawList = if (response.isSuccessful && response.body() != null) {
                    response.body()!!.productos ?: emptyList()
                } else emptyList()

                // Si con 90 días no vino nada, reintentar ampliando a 180 días
                if (rawList.isEmpty()) {
                    val fallbackResp = apiService.getHistorialProductosCliente(clienteId.toString(), 180)
                    if (fallbackResp.isSuccessful && fallbackResp.body() != null) {
                        rawList = fallbackResp.body()!!.productos ?: emptyList()
                    }
                }

                // Fallback adicional: Si tampoco hay historial en ese endpoint y el módulo Sugerido está activo
                if (rawList.isEmpty() && isModuleActive(ModuleConfigManager.CODE_SUGERIDO)) {
                    val sugItems = sugeridoRepository.getSugeridoCliente(clienteId).getOrNull()?.sugeridos.orEmpty()
                    rawList = sugItems.mapIndexed { idx, sug ->
                        ProductoInventarioDto(
                            productoId = idx + 1L,
                            codigo = "",
                            producto = sug.producto,
                            categoria = sug.estado.ifBlank { "General" },
                            jerarquia1 = null,
                            totalComprado = 0
                        )
                    }
                }

                val sortedList = rawList.sortedWith(
                    compareByDescending<ProductoInventarioDto> {
                        (it.historialCompras?.size ?: 0).coerceAtLeast(it.frecuenciaCompra ?: 0)
                    }
                    .thenByDescending {
                        it.montoHistorico ?: (it.totalComprado ?: 0).toDouble()
                    }
                    .thenBy { it.producto ?: "" }
                )
                _productosHistorial.value = sortedList
                _stockMap.value = emptyMap() // Por defecto es vacío/sin censar
                Log.d(TAG, "Productos de inventario cargados exitosamente para cliente #$clienteId: ${sortedList.size} productos")
            } catch (e: Exception) {
                Log.e(TAG, "Error cargando productos de inventario en visita", e)
                _productosHistorial.value = emptyList()
            } finally {
                _isLoadingProductos.value = false
            }
        }
    }

    fun applyClienteAvance(
        clienteId: Long,
        objetivoAlDia: Double,
        ventaAcumulada: Double,
        clienteNombre: String? = null,
        diaVisita: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            persistAndEmitClienteAvance(
                clienteId = clienteId,
                objetivoAlDia = objetivoAlDia,
                ventaAcumulada = ventaAcumulada,
                clienteNombre = clienteNombre,
                diaVisita = diaVisita
            )
        }
    }

    fun fetchAvanceCliente(clienteId: Long, ruta: String? = null, fechaCorte: String? = null) {
        if (!isModuleActive(ModuleConfigManager.CODE_AVANCE_MENSUAL)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.getAvanceCliente(clienteId, ruta, fechaCorte)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    persistAndEmitClienteAvance(
                        clienteId = clienteId,
                        objetivoAlDia = body.objetivoAlDia,
                        ventaAcumulada = body.ventaAcumulada,
                        clienteNombre = body.cliente,
                        diaVisita = body.diaVisita
                    )
                    Log.d(TAG, "Avance refrescado para cliente #$clienteId: Obj=${body.objetivoAlDia}, Acum=${body.ventaAcumulada}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción refrescando avance de cliente #$clienteId", e)
            }
        }
    }

    fun fetchUltimasVisitasCliente(clienteId: Long, limit: Int = 4) {
        if (clienteId <= 0L) {
            _ultimasVisitasState.value = null
            _ultimasVisitasError.value = false
            return
        }
        latestUltimasVisitasClientId = clienteId
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingUltimasVisitas.value = true
            _ultimasVisitasError.value = false
            try {
                val response = apiService.getUltimasVisitasCliente(clienteId.toInt(), limit)
                if (latestUltimasVisitasClientId != clienteId) return@launch
                Log.d(TAG, "getUltimasVisitasCliente(#$clienteId) HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    _ultimasVisitasState.value = response.body()
                    _ultimasVisitasError.value = false
                } else {
                    val err = response.errorBody()?.string()
                    Log.w(TAG, "Error HTTP ${response.code()} consultando últimas visitas de cliente #$clienteId: $err")
                    _ultimasVisitasState.value = null
                    _ultimasVisitasError.value = true
                }
            } catch (e: Exception) {
                if (latestUltimasVisitasClientId != clienteId) return@launch
                Log.w(TAG, "Sin red o excepción consultando últimas visitas de cliente #$clienteId", e)
                _ultimasVisitasState.value = null
                _ultimasVisitasError.value = true
            } finally {
                if (latestUltimasVisitasClientId == clienteId) {
                    _isLoadingUltimasVisitas.value = false
                }
            }
        }
    }

    private suspend fun persistAndEmitClienteAvance(
        clienteId: Long,
        objetivoAlDia: Double,
        ventaAcumulada: Double,
        clienteNombre: String? = null,
        diaVisita: String? = null
    ) {
        planRuteoDao.updateClienteAvance(clienteId, objetivoAlDia, ventaAcumulada)
        val currentState = _proximityState.value
        if (currentState is ProximityUiState.SingleClientMatch && currentState.client.clientId == clienteId) {
            val updatedName = currentState.client.clientName.ifBlank { clienteNombre?.trim().orEmpty() }
            val updatedDay = currentState.client.day.ifBlank { diaVisita?.trim().orEmpty() }
            _proximityState.value = currentState.copy(
                client = currentState.client.copy(
                    clientName = updatedName,
                    day = updatedDay,
                    objetivoAlDia = objetivoAlDia,
                    ventaAcumulada = ventaAcumulada
                )
            )
        }
    }

    fun updateStockInput(key: String, inputVal: String) {
        val filtered = inputVal.filter { it.isDigit() }
        val currentMap = _stockMap.value.toMutableMap()
        currentMap[key] = filtered
        _stockMap.value = currentMap
    }

    fun adjustStockFisico(key: String, delta: Int) {
        val currentMap = _stockMap.value.toMutableMap()
        val currentVal = currentMap[key]?.toIntOrNull() ?: 0
        val newVal = (currentVal + delta).coerceAtLeast(0)
        currentMap[key] = "$newVal"
        _stockMap.value = currentMap
    }

    fun resetForm() {
        _capturedEvidences.value = emptyList()
        _productosHistorial.value = emptyList()
        _stockMap.value = emptyMap()
        _ultimasVisitasState.value = null
        _ultimasVisitasError.value = false
        latestUltimasVisitasClientId = 0L
        activePhotoFile = null
        capturedLocation = null
        _proximityState.value = ProximityUiState.Idle
    }

    fun evaluateProximity(currentDay: String) {
        if (!sessionPreferences.isOperationActive.value) {
            _proximityState.value = ProximityUiState.OperationNotActive
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _proximityState.value = ProximityUiState.Loading
            val currentLocation = locationClient.getCurrentLocation()
            val spoofingReason = locationClient.consumeLastSpoofingReason()
                ?: LocationAntiSpoofingHelper.detectSpoofingReason(currentLocation, context)

            if (spoofingReason != null) {
                Log.w(TAG, "Intento de visita bloqueado por anti-spoofing: $spoofingReason")
                _proximityState.value = ProximityUiState.OutOfRange("Ubicación simulada o Fake GPS detectado. Acción bloqueada por seguridad.")
                return@launch
            }

            if (currentLocation == null) {
                _proximityState.value = ProximityUiState.OutOfRange("Imposible obtener coordenadas GPS válidas.")
                return@launch
            }

            capturedLocation = currentLocation
            val pendingClients = planRuteoDao.getPendingClientsByDay().first()

            val clientsInRange = pendingClients.mapNotNull { client ->
                val distanceResults = FloatArray(1)
                Location.distanceBetween(
                    currentLocation.latitude,
                    currentLocation.longitude,
                    client.latitude,
                    client.longitude,
                    distanceResults
                )
                val distance = distanceResults[0]
                if (distance <= MAX_PROXIMITY_RADIUS_METERS) Pair(client, distance) else null
            }.sortedBy { it.second }

            _proximityState.value = when {
                clientsInRange.isEmpty() -> ProximityUiState.OutOfRange("Fuera del rango de clientes. Registro como Cliente Oportunidad.")
                clientsInRange.size == 1 -> ProximityUiState.SingleClientMatch(clientsInRange.first().first, clientsInRange.first().second)
                else -> ProximityUiState.MultipleClientsMatch(clientsInRange)
            }
        }
    }

    fun createPrivatePhotoFile(): File {
        val dir = File(context.filesDir, "visitas_evidence").apply { mkdirs() }
        val secureNow = serverTimeManager.getSecureCurrentTimeMillis()
        val count = _capturedEvidences.value.size + 1
        val file = File(dir, "VISITA_${secureNow}_$count.jpg")
        activePhotoFile = file
        return file
    }

    fun getOrCreatePrivatePhotoFile(): File {
        return activePhotoFile ?: createPrivatePhotoFile()
    }

    fun removeCapturedPhoto(file: File) {
        _capturedEvidences.value = _capturedEvidences.value.filter { it.file != file }
        if (file.exists()) {
            file.delete()
        }
        if (activePhotoFile == file) {
            activePhotoFile = _capturedEvidences.value.lastOrNull()?.file
        }
    }

    fun updateEvidenceActivityType(file: File, activityType: VisitaActivityType) {
        _capturedEvidences.value = _capturedEvidences.value.map { evidence ->
            if (evidence.file == file) evidence.copy(activityType = activityType) else evidence
        }
    }

    fun generatePrivatePhotoUri(): Uri {
        val file = getOrCreatePrivatePhotoFile()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun processCapturedPhoto(
        sellerCode: String,
        activityType: VisitaActivityType,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = activePhotoFile
            val loc = capturedLocation
            val capturedTimestamp = serverTimeManager.getBoliviaTimestamp()
            if (file != null && file.exists() && file.length() > 0) {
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
                    Log.e(TAG, "Error procesando foto de visita, aplicando respaldo ensureUploadSize", e)
                    ExifMetadataHelper.ensureUploadSize(file)
                }
            }
            withContext(Dispatchers.Main) {
                val currentFile = activePhotoFile
                if (currentFile != null && currentFile.exists() && currentFile.length() > 0) {
                    val existingIdx = _capturedEvidences.value.indexOfFirst { it.file == currentFile }
                    if (existingIdx == -1) {
                        _capturedEvidences.value = _capturedEvidences.value + CapturedVisitEvidence(
                            file = currentFile,
                            activityType = activityType,
                            capturedAt = capturedTimestamp
                        )
                    } else {
                        _capturedEvidences.value = _capturedEvidences.value.toList()
                    }
                }
                onComplete()
            }
        }
    }

    fun isGpsEnabled(): Boolean = locationClient.isGpsEnabled()

    fun saveVisita(
        selectedClient: PlanRuteoEntity?,
        isOpportunity: Boolean,
        opportunityClientName: String?,
        status: String?,
        comments: String?,
        distanceToClientMeters: Double? = null,
        onSuccess: () -> Unit
    ) {
        Log.d(TAG, "saveVisita invocado. Status: $status, isOpp: $isOpportunity")

        if (!locationClient.isGpsEnabled()) {
            _errorMessage.value = "El GPS debe estar encendido para guardar la visita."
            return
        }

        if (!sessionPreferences.isOperationActive.value) {
            _errorMessage.value = "Fuera de horario laboral. No se pueden registrar visitas en este momento."
            return
        }

        if (status.isNullOrBlank() || VisitaActivityRules.allowedActivitiesFor(status).isEmpty()) {
            _errorMessage.value = "Debe seleccionar un estado de atención válido."
            return
        }

        val evidences = _capturedEvidences.value.filter { it.file.exists() && it.file.length() > 0L }
        val loc = capturedLocation

        if (evidences.isEmpty()) {
            _errorMessage.value = "Debe tomar al menos una fotografía de evidencia."
            return
        }

        if (!VisitaActivityRules.areEvidencesValidForStatus(status, evidences.map { it.activityType })) {
            _errorMessage.value = "El tipo de actividad fotográfica no corresponde al estado seleccionado."
            return
        }

        if (loc == null) {
            _errorMessage.value = "Lectura de GPS no disponible."
            return
        }

        val currentRoute = sessionPreferences.activeRoute.value

        viewModelScope.launch {
            try {
                val spoofingError: String? = withContext(Dispatchers.IO) {
                    // Revalidación obligatoria anti-Fake GPS antes de persistir la visita (reutiliza caché real <15s)
                    val verifiedLoc = locationClient.getCurrentLocation()
                    val spoofReason = locationClient.consumeLastSpoofingReason()
                        ?: LocationAntiSpoofingHelper.detectSpoofingReason(verifiedLoc ?: loc, context)

                    if (spoofReason != null) {
                        Log.w(TAG, "Guardado de visita bloqueado por anti-spoofing: $spoofReason")
                        return@withContext "Ubicación simulada o Fake GPS detectado. Visita bloqueada por seguridad."
                    }

                    val finalLoc = verifiedLoc ?: loc
                    val visitedAt = serverTimeManager.getBoliviaTimestamp()
                    val isMockFlag = LocationAntiSpoofingHelper.isMockFlagSet(finalLoc)

                    // Comprimir todas las evidencias a JPEG 75% en filesDir/pending_uploads/ ANTES de guardar en cola offline
                    val compressedEvidences = evidences.map { item ->
                        val pendingPhoto = ExifMetadataHelper.compressToPendingUpload(
                            filesDir = context.filesDir,
                            sourceFile = item.file
                        )
                        VisitaEvidenceLocal(
                            filePath = pendingPhoto.absolutePath,
                            activityType = VisitaActivityType.normalize(item.activityType.apiValue, status),
                            capturedAt = item.capturedAt.ifBlank { visitedAt }
                        )
                    }
                    val persistedPhotoPathsString = compressedEvidences.joinToString("|") { it.filePath }
                    val evidencesJson = Gson().toJson(compressedEvidences)
                    val visitaUuid = UUID.randomUUID().toString()

                    // 1. Guardar SIEMPRE primero la Visita en Room + cola persistente sync_outbox
                    val visita = VisitaEntity(
                        uuid = visitaUuid,
                        clientId = if (isOpportunity) null else selectedClient?.clientId,
                        route = currentRoute.ifBlank { "SIN_RUTA" },
                        status = status,
                        isOpportunity = isOpportunity,
                        opportunityClientName = if (isOpportunity) opportunityClientName else null,
                        distanceToClient = distanceToClientMeters,
                        isMockLocation = isMockFlag,
                        latitude = finalLoc.latitude,
                        longitude = finalLoc.longitude,
                        accuracy = finalLoc.accuracy,
                        photoPath = persistedPhotoPathsString,
                        comments = comments,
                        visitedAt = visitedAt,
                        isSynced = false,
                        evidencesJson = evidencesJson
                    )

                    val insertedId = visitaDao.insertVisita(visita)
                    val visitaLabel = if (isOpportunity) {
                        opportunityClientName?.takeIf { it.isNotBlank() } ?: "Oportunidad"
                    } else {
                        selectedClient?.clientName?.takeIf { it.isNotBlank() } ?: "Cliente #${selectedClient?.clientId ?: ""}"
                    }
                    syncOutboxDao.insert(
                        SyncOutboxEntity(
                            uuid = visitaUuid,
                            entityType = SyncOutboxType.VISITA,
                            localEntityId = insertedId,
                            title = "Visita · $visitaLabel",
                            createdAt = visitedAt,
                            status = SyncOutboxStatus.PENDING
                        )
                    )
                    Log.d(TAG, "Visita guardada en Room + sync_outbox ID: $insertedId (uuid=$visitaUuid)")

                    // 2. Guardar Inventario en PDV si hay productos cargados
                    val prods = _productosHistorial.value
                    if (prods.isNotEmpty() && selectedClient != null) {
                        val itemsPayload = prods.mapIndexed { idx, prod ->
                            val key = getProdKey(prod, idx)
                            val valorStock = _stockMap.value[key]?.toIntOrNull() ?: 0
                            val prodId = if (prod.productoId != null && prod.productoId!! > 0L) prod.productoId else (idx + 1L)
                            InventarioItemPayloadDto(
                                productoId = prodId,
                                codigoProducto = prod.codigo ?: "",
                                productoNombre = prod.producto ?: "Producto",
                                categoria = prod.categoria ?: "General",
                                jerarquia1 = prod.jerarquia1,
                                jerarquia2 = prod.jerarquia2,
                                jerarquia3 = prod.jerarquia3,
                                stockFisico = valorStock,
                                cantidadHistorica = prod.totalComprado,
                                ultimaCompraFecha = prod.ultimaCompra?.fecha,
                                ultimaCompraCantidad = prod.ultimaCompra?.cantidad
                            )
                        }
                        val itemsJson = Gson().toJson(itemsPayload)
                        val invUuid = UUID.randomUUID().toString()

                        val invEntity = InventarioClienteEntity(
                            uuid = invUuid,
                            clienteId = selectedClient.clientId.toString(),
                            clienteNombre = selectedClient.clientName,
                            latitude = finalLoc.latitude,
                            longitude = finalLoc.longitude,
                            accuracy = finalLoc.accuracy,
                            isMockLocation = isMockFlag,
                            comments = comments,
                            itemsJson = itemsJson,
                            createdAt = visitedAt,
                            isSynced = false
                        )

                        val invInsertedId = inventarioClienteDao.insertInventario(invEntity)
                        syncOutboxDao.insert(
                            SyncOutboxEntity(
                                uuid = invUuid,
                                entityType = SyncOutboxType.INVENTARIO,
                                localEntityId = invInsertedId,
                                title = "Inventario · ${selectedClient.clientName}",
                                createdAt = visitedAt,
                                status = SyncOutboxStatus.PENDING
                            )
                        )
                        Log.d(TAG, "INVENTARIO_INSERT: Guardado en Room + sync_outbox ID: $invInsertedId, UUID: $invUuid")
                    }

                    if (!isOpportunity && selectedClient != null) {
                        planRuteoDao.markClientVisited(selectedClient.clientId)
                    }

                    // Encolar el ÚNICO worker secuencial SyncOutboxWorker (ExistingWorkPolicy.KEEP)
                    SyncScheduler.enqueueOutboxSync(context)
                    null
                }

                withContext(Dispatchers.Main) {
                    if (spoofingError != null) {
                        _errorMessage.value = spoofingError
                    } else {
                        resetForm()
                        onSuccess()
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error crítico al registrar visita", e)
                _errorMessage.value = "Error al guardar: ${e.localizedMessage ?: "Excepción desconocida"}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
