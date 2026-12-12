package com.huellitassps.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.huellitassps.R

class SolicitudesAdopcionActivity : AppCompatActivity() {

    private lateinit var tvContador: TextView
    private lateinit var tvSinSolicitudes: TextView
    private lateinit var rvSolicitudes: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
            Toast.makeText(
                this,
                "Solo el usuario encargado puede ver las solicitudes enviadas.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        setContentView(R.layout.activity_solicitudes_adopcion)

        tvContador = findViewById(R.id.tvContadorSolicitudes)
        tvSinSolicitudes = findViewById(R.id.tvSinSolicitudes)
        rvSolicitudes = findViewById(R.id.rvSolicitudesAdopcion)

        rvSolicitudes.layoutManager = LinearLayoutManager(this)
        cargarSolicitudes()
    }

    override fun onResume() {
        super.onResume()
        if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
            Toast.makeText(
                this,
                "Acceso de encargado cerrado.",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }
        cargarSolicitudes()
    }

    private fun cargarSolicitudes() {
        val lista = PostulacionesStore.obtenerSolicitudes(this)
        tvContador.text = "${lista.size} postulación(es) registrada(s)"
        tvSinSolicitudes.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
        rvSolicitudes.adapter = SolicitudesAdapter(lista)
    }

    private class SolicitudesAdapter(
        private val items: List<SolicitudAdopcion>
    ) : RecyclerView.Adapter<SolicitudesAdapter.SolicitudViewHolder>() {

        class SolicitudViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvMascota: TextView = view.findViewById(R.id.tvSolicitudMascota)
            val tvEstado: TextView = view.findViewById(R.id.tvSolicitudEstado)
            val tvDetalle: TextView = view.findViewById(R.id.tvSolicitudDetalle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SolicitudViewHolder {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_solicitud_adopcion, parent, false)
            return SolicitudViewHolder(v)
        }

        override fun onBindViewHolder(holder: SolicitudViewHolder, position: Int) {
            val s = items[position]
            holder.tvMascota.text = "Mascota: ${s.mascotaNombre}"
            holder.tvEstado.text = s.estado
            holder.tvDetalle.text = buildString {
                append("Postulante: ${s.postulanteNombre}\n")
                append("Teléfono: ${s.telefono}\n")
                append("Sector: ${s.sector}\n")
                if (s.fechaHora.isNotBlank()) {
                    append("Fecha: ${s.fechaHora}\n")
                }
                append("Motivo: ${s.motivo}")
            }
        }

        override fun getItemCount(): Int = items.size
    }
}