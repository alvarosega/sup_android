package com.alvarosega.trackingventas.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.alvarosega.trackingventas.data.remote.dto.ModuleItemDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Secciones visibles en el menú principal (`HomeScreen`), ordenadas dinámicamente por el
 * campo `order` devuelto por `GET /api/app/modulos` y filtradas por `is_active`.
 */
enum class HomeMenuSection(
    val defaultOrder: Int,
    val matchingCodes: Set<String>
) {
    VISITAS(1, setOf(ModuleConfigManager.CODE_VISITAS, ModuleConfigManager.CODE_RUTEO)),
    PIZARRA(2, setOf(ModuleConfigManager.CODE_PIZARRA, ModuleConfigManager.CODE_AVANCE_DIARIO)),
    AVANCE_MENSUAL(3, setOf(ModuleConfigManager.CODE_AVANCE_MENSUAL)),
    ALTAS(4, setOf(ModuleConfigManager.CODE_ALTAS)),
    EDICIONES(5, setOf(ModuleConfigManager.CODE_EDICIONES)),
    HISTORIAL_ALTAS(6, setOf(ModuleConfigManager.CODE_HISTORIAL_ALTAS, ModuleConfigManager.CODE_HISTORIAL)),
    PEDIDOS_RECHAZADOS(7, setOf(ModuleConfigManager.CODE_PEDIDOS_RECHAZADOS)),
    PRECIOS(8, setOf(ModuleConfigManager.CODE_PRECIOS)),
    INNOVACIONES(9, setOf(ModuleConfigManager.CODE_INNOVACIONES))
}

@Singleton
class ModuleConfigManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "MODULE_CONFIG"
        private const val PREFS_NAME = "app_modules_prefs"
        private const val KEY_MODULES_LIST_JSON = "key_modules_list_json"
        private const val KEY_MODULES_ACTIVE_MAP = "key_modules_active_map"
        private const val KEY_MODULES_CONFIG_MAP = "key_modules_config_map"

        const val CODE_VISITAS = "visitas"
        const val CODE_RUTEO = "ruteo"
        const val CODE_ALTAS = "altas"
        const val CODE_EDICIONES = "ediciones"
        const val CODE_HISTORIAL_ALTAS = "historial_altas"
        const val CODE_HISTORIAL = "historial"
        const val CODE_PEDIDOS_RECHAZADOS = "pedidos_rechazados"
        const val CODE_INVENTARIO_CLIENTE = "inventario_cliente"
        const val CODE_SUGERIDO = "sugerido"
        const val CODE_AVANCE_MENSUAL = "avance_mensual"
        const val CODE_AVANCE_DIARIO = "avance_diario"
        const val CODE_PIZARRA = "pizarra"
        const val CODE_PRECIOS = "precios"
        const val CODE_INNOVACIONES = "innovaciones"

        /**
         * Códigos retirados por el backend: deben ignorarse siempre, incluso si existían
         * en una caché local antigua.
         */
        val RETIRED_MODULE_CODES = setOf(
            "tracking",
            "oportunidades",
            "saneamiento"
        )

        /**
         * Módulos activos por defecto únicamente como respaldo offline antes de recibir
         * la primera sincronización de `GET /api/app/modulos`.
         */
        val DEFAULT_CORE_MODULES = setOf(
            CODE_VISITAS,
            CODE_RUTEO,
            CODE_PIZARRA,
            CODE_AVANCE_DIARIO,
            CODE_AVANCE_MENSUAL,
            CODE_ALTAS,
            CODE_EDICIONES,
            CODE_HISTORIAL_ALTAS,
            CODE_PEDIDOS_RECHAZADOS,
            CODE_INVENTARIO_CLIENTE,
            CODE_SUGERIDO,
            CODE_PRECIOS,
            CODE_INNOVACIONES
        )

        fun normalizeCode(code: String): String = code.trim().lowercase(Locale.ROOT)

        fun isRetiredCode(code: String): Boolean = RETIRED_MODULE_CODES.contains(normalizeCode(code))

        /**
         * Descarta códigos retirados (`tracking`, `oportunidades`, `saneamiento`), normaliza
         * los códigos y ordena por `order ASC`, luego `id ASC`.
         */
        fun sanitizeAndSortModules(modules: List<ModuleItemDto>): List<ModuleItemDto> {
            return modules
                .mapNotNull { mod ->
                    val normalized = normalizeCode(mod.code)
                    if (normalized.isEmpty() || RETIRED_MODULE_CODES.contains(normalized)) {
                        null
                    } else {
                        mod.copy(code = normalized)
                    }
                }
                .distinctBy { it.code }
                .sortedWith(
                    compareBy<ModuleItemDto> { it.order ?: Int.MAX_VALUE }
                        .thenBy { it.id ?: Long.MAX_VALUE }
                        .thenBy { it.code }
                )
        }

        /**
         * Calcula qué secciones deben mostrarse en el menú principal y en qué orden exacto
         * según `is_active` y `order` devueltos por `GET /api/app/modulos`.
         */
        fun resolveHomeMenuSections(modules: List<ModuleItemDto>): List<HomeMenuSection> {
            val sanitized = sanitizeAndSortModules(modules)
            if (sanitized.isEmpty()) {
                return HomeMenuSection.entries.sortedBy { it.defaultOrder }
            }

            val byCode = sanitized.associateBy { it.code }

            data class ScoredSection(
                val section: HomeMenuSection,
                val effectiveOrder: Int
            )

            return HomeMenuSection.entries.mapNotNull { section ->
                val matched = section.matchingCodes.mapNotNull { byCode[it] }
                if (matched.isNotEmpty()) {
                    val activeMatched = matched.filter { it.isActive }
                    if (activeMatched.isEmpty()) {
                        // Explícitamente inactivo en backend -> ocultar del menú principal
                        null
                    } else {
                        val order = activeMatched.mapNotNull { it.order }.minOrNull()
                            ?: matched.mapNotNull { it.order }.minOrNull()
                            ?: section.defaultOrder
                        ScoredSection(section, order)
                    }
                } else if (section == HomeMenuSection.HISTORIAL_ALTAS) {
                    // Si el backend no declara explícitamente `historial_altas`, depende de `altas` o `ediciones`
                    val related = listOfNotNull(byCode[CODE_ALTAS], byCode[CODE_EDICIONES])
                    if (related.isNotEmpty() && related.none { it.isActive }) {
                        null
                    } else {
                        ScoredSection(section, section.defaultOrder + 100)
                    }
                } else {
                    // Código aún no presente en respuesta del servidor -> mantener fallback por defecto
                    ScoredSection(section, section.defaultOrder + 100)
                }
            }
                .sortedWith(
                    compareBy<ScoredSection> { it.effectiveOrder }
                        .thenBy { it.section.defaultOrder }
                )
                .map { it.section }
        }
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val gson = Gson()

    private val _orderedModules = MutableStateFlow<List<ModuleItemDto>>(loadOrderedModulesFromPrefs())
    val orderedModules: StateFlow<List<ModuleItemDto>> = _orderedModules.asStateFlow()

    private val _activeModules = MutableStateFlow<Map<String, Boolean>>(loadActiveModulesFromPrefs())
    val activeModules: StateFlow<Map<String, Boolean>> = _activeModules.asStateFlow()

    private val _homeMenuSections = MutableStateFlow<List<HomeMenuSection>>(
        resolveHomeMenuSections(_orderedModules.value)
    )
    val homeMenuSections: StateFlow<List<HomeMenuSection>> = _homeMenuSections.asStateFlow()

    private var moduleConfigsMap: Map<String, Map<String, Any>> = loadModuleConfigsFromPrefs()

    fun updateModules(modules: List<ModuleItemDto>) {
        val sanitized = sanitizeAndSortModules(modules)
        val newActiveMap = LinkedHashMap<String, Boolean>()
        val newConfigMap = LinkedHashMap<String, Map<String, Any>>()

        sanitized.forEach { mod ->
            newActiveMap[mod.code] = mod.isActive
            mod.config?.let { newConfigMap[mod.code] = it }
        }

        _orderedModules.value = sanitized
        _activeModules.value = newActiveMap
        _homeMenuSections.value = resolveHomeMenuSections(sanitized)
        moduleConfigsMap = newConfigMap

        saveToPrefs(sanitized, newActiveMap, newConfigMap)
        Log.d(
            TAG,
            "Módulos sincronizados (${sanitized.size}): " +
                sanitized.joinToString(", ") { "${it.code}(active=${it.isActive},order=${it.order})" }
        )
    }

    fun clearModules() {
        _orderedModules.value = emptyList()
        _activeModules.value = emptyMap()
        _homeMenuSections.value = resolveHomeMenuSections(emptyList())
        moduleConfigsMap = emptyMap()
        prefs.edit().clear().apply()
    }

    fun isModuleActive(code: String): Boolean {
        val norm = normalizeCode(code)
        if (norm.isEmpty() || RETIRED_MODULE_CODES.contains(norm)) {
            return false
        }
        val currentMap = _activeModules.value
        if (currentMap.containsKey(norm)) {
            return currentMap[norm] ?: false
        }
        // Fallback offline por defecto para módulos núcleo si aún no se ha sincronizado ese código
        return DEFAULT_CORE_MODULES.contains(norm)
    }

    fun getModuleOrder(code: String): Int? {
        val norm = normalizeCode(code)
        if (norm.isEmpty() || RETIRED_MODULE_CODES.contains(norm)) return null
        return _orderedModules.value.firstOrNull { it.code == norm }?.order
    }

    fun getIntConfig(moduleCode: String, key: String, default: Int): Int {
        val norm = normalizeCode(moduleCode)
        if (RETIRED_MODULE_CODES.contains(norm)) return default
        val config = moduleConfigsMap[norm] ?: return default
        val value = config[key] ?: return default
        return (value as? Number)?.toInt() ?: default
    }

    fun getStringConfig(moduleCode: String, key: String, default: String): String {
        val norm = normalizeCode(moduleCode)
        if (RETIRED_MODULE_CODES.contains(norm)) return default
        val config = moduleConfigsMap[norm] ?: return default
        val value = config[key] ?: return default
        return value.toString()
    }

    fun getBooleanConfig(moduleCode: String, key: String, default: Boolean): Boolean {
        val norm = normalizeCode(moduleCode)
        if (RETIRED_MODULE_CODES.contains(norm)) return default
        val config = moduleConfigsMap[norm] ?: return default
        val value = config[key] ?: return default
        return (value as? Boolean) ?: default
    }

    private fun saveToPrefs(
        orderedList: List<ModuleItemDto>,
        activeMap: Map<String, Boolean>,
        configMap: Map<String, Map<String, Any>>
    ) {
        try {
            prefs.edit()
                .putString(KEY_MODULES_LIST_JSON, gson.toJson(orderedList))
                .putString(KEY_MODULES_ACTIVE_MAP, gson.toJson(activeMap))
                .putString(KEY_MODULES_CONFIG_MAP, gson.toJson(configMap))
                .apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error al guardar configuración de módulos en caché local", e)
        }
    }

    private fun loadOrderedModulesFromPrefs(): List<ModuleItemDto> {
        val listJson = prefs.getString(KEY_MODULES_LIST_JSON, null)
        if (!listJson.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<ModuleItemDto>>() {}.type
                val parsed: List<ModuleItemDto> = gson.fromJson(listJson, type) ?: emptyList()
                return sanitizeAndSortModules(parsed)
            } catch (_: Exception) {
            }
        }
        // Respaldo migrando desde caché legada (KEY_MODULES_ACTIVE_MAP) descartando códigos retirados
        val legacyMap = loadActiveModulesFromPrefs()
        if (legacyMap.isEmpty()) return emptyList()
        return sanitizeAndSortModules(
            legacyMap.entries.map { (code, active) ->
                ModuleItemDto(id = null, code = code, name = code, isActive = active)
            }
        )
    }

    private fun loadActiveModulesFromPrefs(): Map<String, Boolean> {
        val json = prefs.getString(KEY_MODULES_ACTIVE_MAP, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, Boolean>>() {}.type
            val raw: Map<String, Boolean> = gson.fromJson(json, type) ?: emptyMap()
            raw.entries
                .mapNotNull { (code, active) ->
                    val norm = normalizeCode(code)
                    if (norm.isEmpty() || RETIRED_MODULE_CODES.contains(norm)) null else norm to active
                }
                .toMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun loadModuleConfigsFromPrefs(): Map<String, Map<String, Any>> {
        val json = prefs.getString(KEY_MODULES_CONFIG_MAP, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, Map<String, Any>>>() {}.type
            val raw: Map<String, Map<String, Any>> = gson.fromJson(json, type) ?: emptyMap()
            raw.entries
                .mapNotNull { (code, cfg) ->
                    val norm = normalizeCode(code)
                    if (norm.isEmpty() || RETIRED_MODULE_CODES.contains(norm)) null else norm to cfg
                }
                .toMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
