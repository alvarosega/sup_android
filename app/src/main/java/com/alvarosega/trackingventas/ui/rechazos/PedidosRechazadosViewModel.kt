package com.alvarosega.trackingventas.ui.rechazos

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.PedidoRechazadoDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.PreventaPendienteDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.entity.PedidoRechazadoEntity
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.PreventaPendienteEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxType
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.DistribuidorDto
import com.alvarosega.trackingventas.data.remote.dto.MotivoRechazoDto
import com.alvarosega.trackingventas.data.remote.dto.PedidoRechazadoResponseDto
import com.alvarosega.trackingventas.data.remote.dto.PreventaItemDto
import com.alvarosega.trackingventas.data.remote.dto.PreventaPendienteDto
import com.alvarosega.trackingventas.data.remote.dto.RechazoItemPayloadDto
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import com.alvarosega.trackingventas.worker.SyncScheduler
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class EditableItemRechazo(
    val item: PreventaItemDto,
    var cantidadRechazada: Int
)

@HiltViewModel
class PedidosRechazadosViewModel @Inject constructor(
    private val pedidoRechazadoDao: PedidoRechazadoDao,
    private val planRuteoDao: PlanRuteoDao,
    private val preventaPendienteDao: PreventaPendienteDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val apiService: VisitaApiService,
    private val locationClient: LocationClient,
    private val sessionPreferences: SessionPreferences,
    private val serverTimeManager: ServerTimeManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "RECHAZO_VM"
    }

    private val _motivosList = MutableStateFlow<List<MotivoRechazoDto>>(emptyList())
    val motivosList: StateFlow<List<MotivoRechazoDto>> = _motivosList.asStateFlow()

    private val _pendingRechazosCount = MutableStateFlow(0)
    val pendingRechazosCount: StateFlow<Int> = _pendingRechazosCount.asStateFlow()

    val localRechazos: StateFlow<List<PedidoRechazadoEntity>> =
        pedidoRechazadoDao.getAllLocalRechazos().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _clientsList = MutableStateFlow<List<PlanRuteoEntity>>(emptyList())
    val clientsList: StateFlow<List<PlanRuteoEntity>> = _clientsList.asStateFlow()

    private val _selectedClient = MutableStateFlow<PlanRuteoEntity?>(null)
    val selectedClient: StateFlow<PlanRuteoEntity?> = _selectedClient.asStateFlow()

    private val _preventasPendientes = MutableStateFlow<List<PreventaPendienteDto>>(emptyList())
    val preventasPendientes: StateFlow<List<PreventaPendienteDto>> = _preventasPendientes.asStateFlow()

    private val _selectedPreventa = MutableStateFlow<PreventaPendienteDto?>(null)
    val selectedPreventa: StateFlow<PreventaPendienteDto?> = _selectedPreventa.asStateFlow()

    private val _tipoRechazo = MutableStateFlow("TOTAL") // "TOTAL" o "PARCIAL"
    val tipoRechazo: StateFlow<String> = _tipoRechazo.asStateFlow()

    private val _selectedMotivo = MutableStateFlow<MotivoRechazoDto?>(null)
    val selectedMotivo: StateFlow<MotivoRechazoDto?> = _selectedMotivo.asStateFlow()

    private val _distribuidoresList = MutableStateFlow<List<DistribuidorDto>>(emptyList())
    val distribuidoresList: StateFlow<List<DistribuidorDto>> = _distribuidoresList.asStateFlow()

    private val _selectedDistribuidor = MutableStateFlow<DistribuidorDto?>(null)
    val selectedDistribuidor: StateFlow<DistribuidorDto?> = _selectedDistribuidor.asStateFlow()

    fun selectDistribuidor(distribuidor: DistribuidorDto) {
        _selectedDistribuidor.value = distribuidor
    }

    private val _comentarios = MutableStateFlow("")
    val comentarios: StateFlow<String> = _comentarios.asStateFlow()

    private val _itemsState = MutableStateFlow<List<EditableItemRechazo>>(emptyList())
    val itemsState: StateFlow<List<EditableItemRechazo>> = _itemsState.asStateFlow()

    private val _capturedPhotoFile = MutableStateFlow<File?>(null)
    val capturedPhotoFile: StateFlow<File?> = _capturedPhotoFile.asStateFlow()

    private val _isLoadingPreventas = MutableStateFlow(false)
    val isLoadingPreventas: StateFlow<Boolean> = _isLoadingPreventas.asStateFlow()

    private val _historialRechazos = MutableStateFlow<List<PedidoRechazadoResponseDto>>(emptyList())
    val historialRechazos: StateFlow<List<PedidoRechazadoResponseDto>> = _historialRechazos.asStateFlow()

    private val _isLoadingHistorial = MutableStateFlow(false)
    val isLoadingHistorial: StateFlow<Boolean> = _isLoadingHistorial.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        loadMotivos()
        loadDistribuidores()
        loadLocalClients()
    }

    fun loadMotivos() {
        val cached = sessionPreferences.getMotivosRechazoDirect()
        if (cached.isNotEmpty()) {
            _motivosList.value = cached
        }
        if (!sessionPreferences.shouldFetchMotivosRechazo()) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.getMotivosRechazo()
                Log.d(TAG, "getMotivosRechazo HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.motivos
                    if (list.isNotEmpty()) {
                        sessionPreferences.saveMotivosRechazo(list)
                        _motivosList.value = list
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error cargando catálogo de motivos", e)
            }
        }
    }

    fun loadDistribuidores() {
        val cached = sessionPreferences.getDistribuidoresRechazoDirect()
        if (cached.isNotEmpty()) {
            _distribuidoresList.value = cached
        }
        if (!sessionPreferences.shouldFetchDistribuidoresRechazo()) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.getDistribuidores()
                Log.d(TAG, "getDistribuidores HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.data
                    if (list.isNotEmpty()) {
                        sessionPreferences.saveDistribuidoresRechazo(list)
                        _distribuidoresList.value = list
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error cargando catálogo de distribuidores", e)
            }
        }
    }

    fun fetchHistorialRechazos(fecha: String? = null, dias: Int? = 30) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingHistorial.value = true
            try {
                val response = apiService.getHistorialRechazos(fecha = fecha, dias = dias)
                Log.d(TAG, "getHistorialRechazos (fecha=$fecha, dias=$dias) HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    _historialRechazos.value = response.body()!!.data
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error cargando historial de pedidos rechazados", e)
            } finally {
                _isLoadingHistorial.value = false
            }
        }
    }

    private fun loadLocalClients() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val clients = planRuteoDao.getPendingClientsByDay().firstOrNull() ?: emptyList()
                _clientsList.value = clients
            } catch (e: Exception) {
                Log.e(TAG, "Error cargando clientes locales", e)
            }
        }
    }

    fun selectClient(client: PlanRuteoEntity) {
        _selectedClient.value = client
        _selectedPreventa.value = null
        _itemsState.value = emptyList()
        fetchPreventasPendientes(client.clientId.toString())
    }

    fun selectClientById(clienteIdStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val client = planRuteoDao.getClientById(clienteIdStr.toLongOrNull() ?: -1L)
            _selectedClient.value = client
            _selectedPreventa.value = null
            _itemsState.value = emptyList()
            fetchPreventasPendientes(clienteIdStr)
        }
    }

    fun fetchPreventasPendientes(
        clienteId: String? = null,
        dias: Int = 30,
        incluirHoy: Boolean = true,
        nroPreventa: Long? = null,
        incluirJustificados: Boolean? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val gson = Gson()
            // 1. Cargar respaldo offline desde Room primero para operar 100% sin señal
            val cachedLocal = try {
                preventaPendienteDao.getAll().mapNotNull { row ->
                    try {
                        gson.fromJson(row.payloadJson, PreventaPendienteDto::class.java)
                    } catch (_: Exception) {
                        null
                    }
                }.let { all ->
                    if (clienteId.isNullOrBlank()) all else all.filter { it.clienteId == clienteId }
                }
            } catch (_: Exception) {
                emptyList()
            }

            if (cachedLocal.isNotEmpty() && _preventasPendientes.value.isEmpty()) {
                _preventasPendientes.value = cachedLocal
                _pendingRechazosCount.value = cachedLocal.size
                selectPreventa(cachedLocal.first())
            }

            _isLoadingPreventas.value = _preventasPendientes.value.isEmpty()
            try {
                val response = apiService.getPreventasPendientes(
                    clienteId = clienteId,
                    dias = dias,
                    incluirHoy = incluirHoy,
                    nroPreventa = nroPreventa,
                    incluirJustificados = incluirJustificados
                )
                Log.d(TAG, "getPreventasPendientes (dias=$dias, incluirHoy=$incluirHoy) HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val list = body.data
                    _preventasPendientes.value = list
                    _pendingRechazosCount.value = if (body.total > 0) body.total else list.size
                    if (clienteId.isNullOrBlank() && nroPreventa == null) {
                        preventaPendienteDao.replaceAll(
                            list.map { dto ->
                                PreventaPendienteEntity(
                                    nroPreventa = dto.nroPreventa,
                                    clienteId = dto.clienteId,
                                    payloadJson = gson.toJson(dto)
                                )
                            }
                        )
                    }
                    Log.d(TAG, "Preventas pendientes cargadas exitosamente: ${list.size} preventas (total ${body.total})")
                    if (list.isNotEmpty()) {
                        selectPreventa(list.first())
                    } else {
                        _selectedPreventa.value = null
                        _itemsState.value = emptyList()
                    }
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "Error HTTP ${response.code()} consultando preventas pendientes: $err")
                    if (_preventasPendientes.value.isEmpty() && cachedLocal.isNotEmpty()) {
                        _preventasPendientes.value = cachedLocal
                        _pendingRechazosCount.value = cachedLocal.size
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción consultando preventas pendientes (usando respaldo Room si existe)", e)
                if (_preventasPendientes.value.isEmpty() && cachedLocal.isNotEmpty()) {
                    _preventasPendientes.value = cachedLocal
                    _pendingRechazosCount.value = cachedLocal.size
                }
            } finally {
                _isLoadingPreventas.value = false
            }
        }
    }

    fun selectPreventa(preventa: PreventaPendienteDto) {
        _selectedPreventa.value = preventa
        val tipo = preventa.tipoSugerido ?: if ((preventa.montoTotalFacturado ?: 0.0) == 0.0) "TOTAL" else "PARCIAL"
        _tipoRechazo.value = tipo
        _selectedMotivo.value = null
        _selectedDistribuidor.value = null
        updateItemsState(preventa, tipo)
    }

    private fun updateItemsState(preventa: PreventaPendienteDto, tipo: String) {
        val rawItems = preventa.items ?: emptyList()
        val editables = rawItems.map { item ->
            val cantRechazada = if (tipo == "TOTAL") {
                item.cantidadPreventa
            } else {
                val sug = item.cantidadRechazada ?: (item.cantidadPreventa - (item.cantidadFacturada ?: 0))
                sug.coerceIn(0, item.cantidadPreventa)
            }
            EditableItemRechazo(item = item, cantidadRechazada = cantRechazada)
        }
        _itemsState.value = editables
    }

    fun updateItemCantidadRechazada(index: Int, nuevaCantidad: Int) {
        val list = _itemsState.value.toMutableList()
        if (index in list.indices) {
            val current = list[index]
            val clamped = nuevaCantidad.coerceIn(0, current.item.cantidadPreventa)
            list[index] = current.copy(cantidadRechazada = clamped)
            _itemsState.value = list
        }
    }

    fun setSelectedMotivo(motivo: MotivoRechazoDto) {
        _selectedMotivo.value = motivo
    }

    fun setComentarios(text: String) {
        _comentarios.value = text
    }

    fun createPrivatePhotoFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val photoFile = File(context.filesDir, "RECHAZO_${timeStamp}.jpg")
        _capturedPhotoFile.value = photoFile
        return photoFile
    }

    fun processCapturedPhoto(onComplete: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = _capturedPhotoFile.value
            if (file != null && file.exists() && file.length() > 0L) {
                ExifMetadataHelper.compressToJpeg75(file)
            }
            withContext(Dispatchers.Main) {
                _capturedPhotoFile.value = file
                onComplete()
            }
        }
    }

    fun removeCapturedPhoto() {
        _capturedPhotoFile.value?.let { if (it.exists()) it.delete() }
        _capturedPhotoFile.value = null
    }

    fun savePhotoFromGalleryUri(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val destinationFile = createPrivatePhotoFile()
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destinationFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                ExifMetadataHelper.compressToJpeg75(destinationFile)
                _capturedPhotoFile.value = destinationFile
            } catch (e: Exception) {
                Log.e(TAG, "Error guardando foto desde galería", e)
                _statusMessage.value = "Error al seleccionar imagen de galería"
            }
        }
    }

    fun isGpsEnabled(): Boolean = locationClient.isGpsEnabled()

    fun guardarRechazo(onSuccess: () -> Unit) {
        val preventa = _selectedPreventa.value
        val items = _itemsState.value
        val motivoObj = _selectedMotivo.value
        val distribuidorObj = _selectedDistribuidor.value

        if (preventa == null) {
            _statusMessage.value = "Debe seleccionar una preventa rechazada de la lista"
            return
        }

        if (distribuidorObj == null) {
            _statusMessage.value = "Debe seleccionar un distribuidor / repartidor"
            return
        }

        if (motivoObj == null) {
            _statusMessage.value = "Debe seleccionar un motivo de rechazo"
            return
        }

        if (items.isEmpty()) {
            _statusMessage.value = "No hay productos en la preventa elegida"
            return
        }

        if (_tipoRechazo.value == "PARCIAL" && items.all { it.cantidadRechazada == 0 }) {
            _statusMessage.value = "Para rechazo parcial, al menos un producto debe tener cantidad mayor a 0"
            return
        }

        val motivoCodigo = motivoObj?.codigo ?: "OTRO"

        viewModelScope.launch {
            _isSaving.value = true
            try {
                val loc = withContext(Dispatchers.IO) { locationClient.getCurrentLocation() }
                val spoofReason = locationClient.consumeLastSpoofingReason()
                    ?: com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper.detectSpoofingReason(loc, context)
                if (spoofReason != null) {
                    _statusMessage.value = "Ubicación simulada o Fake GPS detectado. Registro bloqueado por seguridad."
                    return@launch
                }

                val visitedAt = serverTimeManager.getBoliviaTimestamp()
                val uuid = UUID.randomUUID().toString()

                val itemsPayload = items.filter { it.cantidadRechazada > 0 }.map { editable ->
                    RechazoItemPayloadDto(
                        productoId = editable.item.productoId,
                        codigoProducto = editable.item.codigoProducto ?: "",
                        productoNombre = editable.item.productoNombre ?: "Producto",
                        categoria = editable.item.categoria ?: "General",
                        cantidadPreventa = editable.item.cantidadPreventa,
                        cantidadRechazada = editable.cantidadRechazada,
                        precioUnitario = editable.item.precioUnitario,
                        motivoEspecifico = motivoCodigo
                    )
                }

                val itemsJson = Gson().toJson(itemsPayload)

                val compressedPhotoPath = withContext(Dispatchers.IO) {
                    _capturedPhotoFile.value?.let { file ->
                        if (file.exists()) {
                            ExifMetadataHelper.compressToPendingUpload(context.filesDir, file).absolutePath
                        } else {
                            null
                        }
                    }
                }

                val entity = PedidoRechazadoEntity(
                    uuid = uuid,
                    clienteId = preventa.clienteId,
                    clienteNombre = preventa.clienteNombre ?: "Cliente #${preventa.clienteId}",
                    nroPreventa = preventa.nroPreventa.toString(),
                    fechaPreventa = preventa.fechaPreventa,
                    fechaRechazo = visitedAt,
                    motivo = motivoCodigo,
                    distribuidor = _selectedDistribuidor.value?.nombre,
                    tipoRechazo = _tipoRechazo.value,
                    comentarios = _comentarios.value.ifBlank { null },
                    latitude = loc?.latitude,
                    longitude = loc?.longitude,
                    accuracy = loc?.accuracy,
                    isMockLocation = com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper.isMockFlagSet(loc),
                    localPhotoPath = compressedPhotoPath,
                    itemsJson = itemsJson,
                    isSynced = false
                )

                withContext(Dispatchers.IO) {
                    val insertedId = pedidoRechazadoDao.insertPedidoRechazado(entity)
                    syncOutboxDao.insert(
                        SyncOutboxEntity(
                            uuid = uuid,
                            entityType = SyncOutboxType.PEDIDO_RECHAZADO,
                            localEntityId = insertedId,
                            title = "Pedido Rechazado · ${entity.clienteNombre ?: "#${entity.clienteId}"}",
                            createdAt = visitedAt,
                            status = SyncOutboxStatus.PENDING
                        )
                    )
                    preventaPendienteDao.deleteByNroPreventa(preventa.nroPreventa)
                    Log.d(TAG, "Rechazo guardado en Room + sync_outbox ID: $insertedId, UUID: $uuid")
                    enqueueSyncWorker()
                }

                _statusMessage.value = "Justificación de rechazo registrada correctamente"

                // Actualizar la lista local removiendo la preventa justificada
                val updatedList = _preventasPendientes.value.filter { it.nroPreventa != preventa.nroPreventa }
                _preventasPendientes.value = updatedList
                _pendingRechazosCount.value = updatedList.size

                resetForm()
                onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Error guardando justificación de rechazo", e)
                _statusMessage.value = "Error al guardar rechazo: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    private fun enqueueSyncWorker() {
        SyncScheduler.enqueueOutboxSync(context)
        Log.d(TAG, "WorkManager: Encolado SyncOutboxWorker único (KEEP + backoff exponencial)")
    }

    fun resetForm() {
        _selectedClient.value = null
        _selectedPreventa.value = null
        _itemsState.value = emptyList()
        _tipoRechazo.value = "TOTAL"
        _selectedMotivo.value = _motivosList.value.firstOrNull()
        _comentarios.value = ""
        _capturedPhotoFile.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toStateFlow(initialValue: T): StateFlow<T> {
        val flow = MutableStateFlow(initialValue)
        viewModelScope.launch {
            collect { flow.value = it }
        }
        return flow.asStateFlow()
    }
}
