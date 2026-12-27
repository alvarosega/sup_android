package com.alvarosega.trackingventas.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `zona` TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `zona` TEXT DEFAULT NULL")
    }
}

val MIGRATION_2_4 = object : Migration(2, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `zona` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `zona` TEXT DEFAULT NULL")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `locations`")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `locations`")
        db.execSQL("ALTER TABLE `visitas` ADD COLUMN `uuid` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `visitas` ADD COLUMN `distanceToClient` REAL")
        db.execSQL("ALTER TABLE `visitas` ADD COLUMN `isMockLocation` INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `pedidos_rechazados_local` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uuid` TEXT NOT NULL,
                `clienteId` TEXT NOT NULL,
                `clienteNombre` TEXT,
                `nroPreventa` TEXT,
                `fechaPreventa` TEXT,
                `fechaRechazo` TEXT NOT NULL,
                `motivo` TEXT NOT NULL,
                `tipoRechazo` TEXT NOT NULL,
                `comentarios` TEXT,
                `latitude` REAL,
                `longitude` REAL,
                `accuracy` REAL,
                `isMockLocation` INTEGER NOT NULL DEFAULT 0,
                `localPhotoPath` TEXT,
                `itemsJson` TEXT NOT NULL,
                `isSynced` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `inventario_cliente_local` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uuid` TEXT NOT NULL,
                `clienteId` TEXT NOT NULL,
                `clienteNombre` TEXT,
                `latitude` REAL,
                `longitude` REAL,
                `accuracy` REAL,
                `isMockLocation` INTEGER NOT NULL DEFAULT 0,
                `comments` TEXT,
                `itemsJson` TEXT NOT NULL,
                `createdAt` TEXT NOT NULL,
                `isSynced` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `requiereSaneamiento` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `saneamientoObligatorio` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `saneamientoAlertasJson` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `saneamientoCamposJson` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `calidadScore` INTEGER DEFAULT NULL")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `inventario_cliente_local` ADD COLUMN `codigoCliente` TEXT DEFAULT NULL")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `pedidos_rechazados_local` ADD COLUMN `distribuidor` TEXT DEFAULT NULL")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `nombres` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `apellidoPaterno` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `apellidoMaterno` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `documentoIdentidad` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `expedido` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `complemento` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `tipoDocumento` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `tipoNit` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `razonSocial` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `listaPrecios` TEXT DEFAULT NULL")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `tieneUbicacionVisitaDiferente` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `direccionVisita` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `referenciaVisita` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `latitudeVisita` REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE `saneamiento_base_local` ADD COLUMN `longitudeVisita` REAL DEFAULT NULL")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `objetivo_al_dia` REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE `plan_ruteo_local` ADD COLUMN `venta_acumulada` REAL NOT NULL DEFAULT 0.0")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `device_events`")
        db.execSQL("DROP TABLE IF EXISTS `locations`")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `visitas` ADD COLUMN `evidencesJson` TEXT DEFAULT NULL")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `sync_outbox` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uuid` TEXT NOT NULL,
                `entity_type` TEXT NOT NULL,
                `local_entity_id` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `created_at` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `retry_count` INTEGER NOT NULL,
                `last_http_code` INTEGER,
                `last_error_message` TEXT,
                `updated_at_ms` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sync_outbox_status_created_at` ON `sync_outbox` (`status`, `created_at`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sync_outbox_entity_type_local_entity_id` ON `sync_outbox` (`entity_type`, `local_entity_id`)"
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `producto_precio_local` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `producto` TEXT NOT NULL,
                `categoria` TEXT NOT NULL,
                `codigo_barra` TEXT,
                `precio_lista` REAL,
                `precio_marcaje` REAL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_producto_precio_local_codigo_barra` ON `producto_precio_local` (`codigo_barra`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_producto_precio_local_categoria` ON `producto_precio_local` (`categoria`)"
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `edicion_cliente_local` (
                `cliente_id` INTEGER NOT NULL,
                `nombre` TEXT NOT NULL,
                `ruta` TEXT,
                `dia_visita` TEXT,
                `latitude` REAL,
                `longitude` REAL,
                `estado_edicion` TEXT,
                `alertas_json` TEXT NOT NULL,
                PRIMARY KEY(`cliente_id`)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `preventa_pendiente_local` (
                `nro_preventa` INTEGER NOT NULL,
                `cliente_id` TEXT NOT NULL,
                `payload_json` TEXT NOT NULL,
                PRIMARY KEY(`nro_preventa`)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `innovacion_local` (
                `id` INTEGER NOT NULL,
                `mes_actual` TEXT,
                `destacado` INTEGER NOT NULL,
                `orden` INTEGER NOT NULL,
                `payload_json` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `reference_clients`")
        db.execSQL("DROP TABLE IF EXISTS `client_audits`")
    }
}
