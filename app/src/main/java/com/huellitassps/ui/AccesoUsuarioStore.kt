package com.huellitassps.ui

import android.content.Context

object AccesoUsuarioStore {
    private const val PREFS_NAME = "huellitassps_acceso_prefs"
    private const val KEY_ES_ENCARGADO = "es_encargado"
    private const val KEY_PIN = "pin_encargado"
    private const val PIN_POR_DEFECTO = "1234"

    fun reiniciarSesionAlIniciar(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ES_ENCARGADO, false).apply()
    }

    fun esEncargadoActivo(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ES_ENCARGADO, false)
    }

    fun validarYActivarEncargado(context: Context, pinIngresado: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pinGuardado = prefs.getString(KEY_PIN, PIN_POR_DEFECTO) ?: PIN_POR_DEFECTO
        return if (pinIngresado.trim() == pinGuardado) {
            prefs.edit().putBoolean(KEY_ES_ENCARGADO, true).apply()
            true
        } else {
            false
        }
    }

    fun cerrarSesionEncargado(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ES_ENCARGADO, false).apply()
    }

    fun estaDadaEnAdopcion(estado: String?): Boolean {
        if (estado.isNullOrBlank()) return false
        return normalizarEstadoVisible(estado) == "Dado en adopción"
    }

    fun guardarEstadoMascota(context: Context, mascotaId: Int, estado: String) {
        if (mascotaId <= 0) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val actual = prefs.getString("estado_mascota_$mascotaId", null)
        if (estaDadaEnAdopcion(actual) && !estaDadaEnAdopcion(estado)) {
            return
        }
        prefs.edit()
            .putString("estado_mascota_$mascotaId", normalizarEstadoVisible(estado))
            .apply()
    }

    fun obtenerEstadoMascota(context: Context, mascotaId: Int, estadoApi: String?): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val local = prefs.getString("estado_mascota_$mascotaId", null)
        val crudo = local ?: estadoApi?.takeIf { it.isNotBlank() } ?: "Disponible"
        return normalizarEstadoVisible(crudo)
    }

    fun normalizarEstadoVisible(estado: String): String {
        return when (estado.trim().lowercase()) {
            "adoptado", "adoptada", "dado en adopción", "dado en adopcion" -> "Dado en adopción"
            "en proceso", "proceso", "reservada", "reservado" -> "En proceso"
            else -> "Disponible"
        }
    }
}