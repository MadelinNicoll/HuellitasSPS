package com.huellitassps.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.huellitassps.R
import com.huellitassps.model.MascotaDto
import com.huellitassps.network.ApiCliente

class MascotaAdapter(
    private var items: List<MascotaDto>,
    private val onClick: (MascotaDto) -> Unit
) : RecyclerView.Adapter<MascotaAdapter.MascotaViewHolder>() {

    class MascotaViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivFoto: ImageView = view.findViewById(R.id.ivItemFoto)
        val tvNombre: TextView = view.findViewById(R.id.tvItemNombre)
        val tvSubtitulo: TextView = view.findViewById(R.id.tvItemSubtitulo)
        val tvEstado: TextView = view.findViewById(R.id.tvItemEstado)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MascotaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mascota, parent, false)
        return MascotaViewHolder(view)
    }

    override fun onBindViewHolder(holder: MascotaViewHolder, position: Int) {
        val mascota = items[position]
        val context = holder.itemView.context

        holder.ivFoto.scaleType = ImageView.ScaleType.FIT_CENTER
        holder.tvNombre.text = mascota.nombre.ifBlank { "Mascota" }
        holder.tvSubtitulo.text = listOfNotNull(
            mascota.especieNombre?.takeIf { it.isNotBlank() },
            mascota.raza?.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { "Sin detalles" }

        val estadoVisible = AccesoUsuarioStore.obtenerEstadoMascota(
            context,
            mascota.id,
            mascota.estado
        )
        holder.tvEstado.text = estadoVisible

        when (estadoVisible) {
            "Dado en adopción" -> {
                holder.tvEstado.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.estado_adoptado_bg)
                )
                holder.tvEstado.setTextColor(
                    ContextCompat.getColor(context, R.color.estado_adoptado_txt)
                )
            }
            "En proceso" -> {
                holder.tvEstado.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.estado_proceso_bg)
                )
                holder.tvEstado.setTextColor(
                    ContextCompat.getColor(context, R.color.estado_proceso_txt)
                )
            }
            else -> {
                holder.tvEstado.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.estado_disponible_bg)
                )
                holder.tvEstado.setTextColor(
                    ContextCompat.getColor(context, R.color.estado_disponible_txt)
                )
            }
        }

        val fotoUrl = ApiCliente.resolveMediaUrl(
            mascota.fotoUrl ?: "/api/mascotas/${mascota.id}/imagen"
        )
        holder.ivFoto.load(fotoUrl) {
            placeholder(android.R.drawable.ic_menu_gallery)
            error(android.R.drawable.ic_menu_gallery)
            crossfade(true)
        }

        holder.itemView.setOnClickListener {
            onClick(mascota)
        }
    }

    override fun getItemCount(): Int = items.size
}