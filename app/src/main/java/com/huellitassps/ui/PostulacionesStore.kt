package com.huellitassps.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SolicitudAdopcion(
    val id: Long,
    val mascotaId: Int,
    val mascotaNombre: String,
    val postulanteNombre: String,
    val telefono: String,
    val sector: String,
    val motivo: String,
    val fechaHora: String,
    val estado: String = "Pendiente"
)

object PostulacionesStore {
    private const val PREFS_NAME = "huellitassps_postulaciones_prefs"
    private const val KEY_SOLICITUDES = "solicitudes_json"

    fun guardarSolicitud(
        context: Context,
        mascotaId: Int,
        mascotaNombre: String,
        postulanteNombre: String,
        telefono: String,
        sector: String,
        motivo: String
    ): SolicitudAdopcion {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val actual = obtenerSolicitudes(context).toMutableList()
        val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val nueva = SolicitudAdopcion(
            id = System.currentTimeMillis(),
            mascotaId = mascotaId,
            mascotaNombre = mascotaNombre.ifBlank { "Mascota general" },
            postulanteNombre = postulanteNombre,
            telefono = telefono,
            sector = sector,
            motivo = motivo,
            fechaHora = fechaActual,
            estado = "Pendiente"
        )
        actual.add(0, nueva)

        val jsonArray = JSONArray()
        actual.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                put("mascotaId", s.mascotaId)
                put("mascotaNombre", s.mascotaNombre)
                put("postulanteNombre", s.postulanteNombre)
                put("telefono", s.telefono)
                put("sector", s.sector)
                put("motivo", s.motivo)
                put("fechaHora", s.fechaHora)
                put("estado", s.estado)
            }
            jsonArray.put(obj)
        }

        prefs.edit().putString(KEY_SOLICITUDES, jsonArray.toString()).apply()
        return nueva
    }

    fun obtenerSolicitudes(context: Context): List<SolicitudAdopcion> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SOLICITUDES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        SolicitudAdopcion(
                            id = obj.optLong("id", i.toLong()),
                            mascotaId = obj.optInt("mascotaId", -1),
                            mascotaNombre = obj.optString("mascotaNombre", "Mascota"),
                            postulanteNombre = obj.optString("postulanteNombre", ""),
                            telefono = obj.optString("telefono", ""),
                            sector = obj.optString("sector", ""),
                            motivo = obj.optString("motivo", ""),
                            fechaHora = obj.optString("fechaHora", ""),
                            estado = obj.optString("estado", "Pendiente")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}