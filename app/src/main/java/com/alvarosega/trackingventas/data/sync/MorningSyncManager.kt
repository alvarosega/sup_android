package com.alvarosega.trackingventas.data.sync

import android.util.Log
import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.dao.EdicionClienteDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.PreventaPendienteDao
import com.alvarosega.trackingventas.data.local.dao.ProductoPrecioDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.EdicionClienteEntity
import com.alvarosega.trackingventas.data.local.entity.PreventaPendienteEntity
import com.alvarosega.trackingventas.data.local.entity.ProductoPrecioEntity
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.FronteraRutaDto
import com.alvarosega.trackingventas.data.remote.dto.PuntoDto
import com.alvarosega.trackingventas.data.remote.dto.findDoubleVisitClientIds
import com.alvarosega.trackingventas.data.remote.dto.toEntity
import com.alvarosega.trackingventas.data.repository.AuthRepository
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.alvarosega.trackingventas.innovaciones.data.repository.InnovacionesRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class MorningSyncResult(
    val executed: Boolean,
    val succeededSteps: Int,
    val totalSteps: Int
)

/**
 * Sincronización ligera matutina (~150 KB totales con gzip + ETag/304).
 *
 * Se ejecuta secuencialmente 1 vez al día al abrir la app (o bajo demanda al pulsar
 * "Actualizar día") para dejar toda la jornada lista en Room / caché local 100% offline.
 *
 * Reglas:
 * - Secuencial (evita ráfagas de red en paralelo).
 * - Guarda en Room el listado ligero de `/api/innovaciones` (las fotos se cachean bajo demanda en Coil).
 * - Si un paso falla por falta de señal, conserva el caché existente en Room y continúa.
 */
@Singleton
class MorningSyncManager @Inject constructor(
    private val authRepository: AuthRepository,
    private val authApiService: AuthApiService,
    private val visitaApiService: VisitaApiService,
    private val innovacionesRepository: InnovacionesRepository,
    private val planRuteoDao: PlanRuteoDao,
    private val visitaDao: VisitaDao,
    private val productoPrecioDao: ProductoPrecioDao,
    private val edicionClienteDao: EdicionClienteDao,
    private val preventaPendienteDao: PreventaPendienteDao,
    private val mapDailyCacheManager: MapDailyCacheManager,
    private val moduleConfigManager: ModuleConfigManager,
    private val sessionPreferences: SessionPreferences,
    private val serverTimeManager: ServerTimeManager
) {
    private val mutex = Mutex()
    private val gson = Gson()

    companion object {
        private const val TAG = "MORNING_SYNC"
    }

    suspend fun runMorningSync(
        forceRefresh: Boolean = false,
        includeAllClients: Boolean = false
    ): MorningSyncResult = withContext(Dispatchers.IO) {
        val todayDate = serverTimeManager.getBoliviaDate()
        if (!forceRefresh && !sessionPreferences.shouldRunMorningSync(todayDate)) {
            Log.d(TAG, "Sync matutina ya completada para $todayDate; omitiendo peticiones redundantes.")
            return@withContext MorningSyncResult(executed = false, succeededSteps = 0, totalSteps = 0)
        }

        if (!mutex.tryLock()) {
            Log.d(TAG, "Sync matutina ya en ejecución; ignorando invocación duplicada.")
            return@withContext MorningSyncResult(executed = false, succeededSteps = 0, totalSteps = 0)
        }

        try {
            var ok = 0
            var total = 2 // Siempre: 1) /api/app/modulos y 2) /api/workday/status
            val routeName = sessionPreferences.getActiveRouteDirect()

            Log.d(TAG, "Iniciando sincronización matutina ligera (fecha=$todayDate, force=$forceRefresh)...")

            // 1. Módulos activos (GET /api/app/modulos)
            try {
                if (authRepository.syncAppModules()) ok++
            } catch (e: Exception) {
                Log.w(TAG, "Paso 1 (/api/app/modulos) omitido por red", e)
            }

            // 2. Horario laboral (GET /api/workday/status)
            try {
                val resp = authApiService.getWorkdayStatus()
                if (resp.isSuccessful && resp.body() != null) {
                    sessionPreferences.saveWorkdayStatus(resp.body()!!, fetchedDate = todayDate)
                    ok++
                }
            } catch (e: Exception) {
                Log.w(TAG, "Paso 2 (/api/workday/status) omitido por red", e)
            }

            val visitasActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_VISITAS) ||
                moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_RUTEO)
            val preciosActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_PRECIOS)
            val innovacionesActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_INNOVACIONES)
            val edicionesActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_EDICIONES)
            val altasActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_ALTAS)
            val rechazosActive = moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_PEDIDOS_RECHAZADOS)

            // 3. Plan de ruteo del día (GET /api/plan-ruteo y opcional ?todos=1)
            if (visitasActive) {
                total++
                try {
                    val dayResp = visitaApiService.getPlanRuteo(todos = null)
                    if (dayResp.isSuccessful && dayResp.body() != null) {
                        val dayDtos = dayResp.body()!!
                        mapDailyCacheManager.savePlanRuteoForDate(todayDate, routeName, showAll = false, pins = dayDtos)
                        val dayIds = dayDtos.map { it.clienteId.toLong() }.toSet()

                        val targetDtos = if (includeAllClients) {
                            val allResp = try {
                                visitaApiService.getPlanRuteo(todos = 1)
                            } catch (_: Exception) {
                                null
                            }
                            if (allResp?.isSuccessful == true && allResp.body() != null) {
                                val allList = allResp.body()!!
                                mapDailyCacheManager.savePlanRuteoForDate(todayDate, routeName, showAll = true, pins = allList)
                                allList
                            } else {
                                dayDtos
                            }
                        } else {
                            dayDtos
                        }

                        sessionPreferences.saveDoubleVisitClientIds(targetDtos.findDoubleVisitClientIds())
                        val unsyncedVisited = visitaDao.getUnsyncedVisitedClientIds().toSet()
                        val entities = targetDtos.map { dto ->
                            val isToday = !includeAllClients || dayIds.contains(dto.clienteId.toLong())
                            dto.toEntity(route = routeName).copy(status = if (isToday) "day" else "referencial")
                        }.distinctBy { it.clientId }
                        planRuteoDao.refreshPreservingVisited(entities, unsyncedVisited)
                        mapDailyCacheManager.markRoomSyncedFor(todayDate, routeName, showAll = includeAllClients)
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 3 (/api/plan-ruteo) omitido por red", e)
                }

                // 4. Frontera de ruta (GET /api/fronteras/ruta)
                total++
                try {
                    val targetRoute = routeName.ifBlank { null }
                    val resp = visitaApiService.getFronteraRuta(targetRoute)
                    when {
                        resp.code() == 404 -> {
                            mapDailyCacheManager.saveFronteraForDate(todayDate, targetRoute, null)
                            ok++
                        }
                        resp.isSuccessful && resp.body() != null -> {
                            val rawJson = resp.body()!!.string()
                            val parsed = try {
                                if (rawJson.trim().startsWith("[")) {
                                    val listType = object : TypeToken<List<PuntoDto>>() {}.type
                                    val points: List<PuntoDto> = gson.fromJson(rawJson, listType) ?: emptyList()
                                    FronteraRutaDto(puntos = points)
                                } else {
                                    gson.fromJson(rawJson, FronteraRutaDto::class.java)
                                }
                            } catch (_: Exception) {
                                null
                            }
                            val valid = parsed?.takeIf { it.puntos.size >= 3 }
                            mapDailyCacheManager.saveFronteraForDate(todayDate, targetRoute, valid)
                            ok++
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 4 (/api/fronteras/ruta) omitido por red", e)
                }
            }

            // 5. Catálogo de precios con precio (GET /api/productos/precios?solo_con_precio=1)
            if (preciosActive) {
                total++
                try {
                    val resp = visitaApiService.getProductosPrecios(soloConPrecio = 1)
                    if (resp.isSuccessful && resp.body() != null) {
                        val list = resp.body()!!.productos
                        productoPrecioDao.replaceAll(
                            list.map {
                                ProductoPrecioEntity(
                                    producto = it.producto,
                                    categoria = it.categoria,
                                    codigoBarra = it.codigoBarra,
                                    precioLista = it.precioLista,
                                    precioMarcaje = it.precioMarcaje
                                )
                            }
                        )
                        sessionPreferences.saveProductosPrecios(list)
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 5 (/api/productos/precios) omitido por red", e)
                }
            }

            // 6. Innovaciones JSON ligero (GET /api/innovaciones -> Room; fotos se cachean en Coil al visualizar)
            if (innovacionesActive) {
                total++
                try {
                    if (innovacionesRepository.fetchInnovaciones().isSuccess) ok++
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 6 (/api/innovaciones) omitido por red", e)
                }
            }

            // 7. Clientes de Ediciones (GET /api/ediciones/clientes)
            if (edicionesActive) {
                total++
                try {
                    val resp = visitaApiService.getEdicionesClientes(dia = null)
                    if (resp.isSuccessful && resp.body() != null) {
                        val items = resp.body()!!
                        edicionClienteDao.replaceAll(
                            items.map { dto ->
                                EdicionClienteEntity(
                                    clienteId = dto.clienteId,
                                    nombre = dto.nombre,
                                    ruta = routeName.ifBlank { null },
                                    diaVisita = dto.diasVisita.joinToString(", "),
                                    latitude = dto.latitud,
                                    longitude = dto.longitud,
                                    estadoEdicion = dto.estadoEdicion,
                                    alertasJson = gson.toJson(dto.alertas)
                                )
                            }
                        )
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 7 (/api/ediciones/clientes) omitido por red", e)
                }
            }

            // 8. Catálogos de Altas (GET /api/altas/catalogos)
            if (altasActive) {
                total++
                try {
                    val resp = visitaApiService.getAltasCatalogos()
                    if (resp.isSuccessful && resp.body() != null) {
                        sessionPreferences.saveAltasCatalogos(resp.body()!!)
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 8 (/api/altas/catalogos) omitido por red", e)
                }
            }

            // 9-11. Catálogos y preventas de Pedidos Rechazados (/api/pedidos-rechazados/*)
            if (rechazosActive) {
                total += 3
                try {
                    val resp = visitaApiService.getMotivosRechazo()
                    if (resp.isSuccessful && resp.body() != null) {
                        sessionPreferences.saveMotivosRechazo(resp.body()!!.motivos)
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 9 (/api/pedidos-rechazados/motivos) omitido por red", e)
                }

                try {
                    val resp = visitaApiService.getDistribuidores()
                    if (resp.isSuccessful && resp.body() != null) {
                        sessionPreferences.saveDistribuidoresRechazo(resp.body()!!.data)
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 10 (/api/pedidos-rechazados/distribuidores) omitido por red", e)
                }

                try {
                    val resp = visitaApiService.getPreventasPendientes(dias = 3, incluirHoy = true)
                    if (resp.isSuccessful && resp.body() != null) {
                        val preventas = resp.body()!!.data
                        preventaPendienteDao.replaceAll(
                            preventas.map { p ->
                                PreventaPendienteEntity(
                                    nroPreventa = p.nroPreventa,
                                    clienteId = p.clienteId,
                                    payloadJson = gson.toJson(p)
                                )
                            }
                        )
                        ok++
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Paso 11 (/api/pedidos-rechazados/preventas-pendientes) omitido por red", e)
                }
            }

            val minSuccessThreshold = (total / 2).coerceAtLeast(1)
            if (ok >= minSuccessThreshold) {
                sessionPreferences.markMorningSyncCompleted(todayDate)
            }
            Log.d(TAG, "Sincronización matutina finalizada: $ok/$total endpoints actualizados.")
            MorningSyncResult(executed = true, succeededSteps = ok, totalSteps = total)
        } finally {
            mutex.unlock()
        }
    }
}
