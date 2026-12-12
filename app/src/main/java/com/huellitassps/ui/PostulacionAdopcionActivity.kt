package com.huellitassps.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.huellitassps.R

class PostulacionAdopcionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_postulacion_adopcion)

        val mascotaId = intent.getIntExtra("MASCOTA_ID", -1)
        val nombreMascota = intent.getStringExtra("MASCOTA_NOMBRE").orEmpty()
        val tvMascota = findViewById<TextView>(R.id.tvMascotaPostulacion)
        tvMascota.text = if (nombreMascota.isNotBlank()) {
            "Postulación para: $nombreMascota"
        } else {
            "Postulación general de adopción"
        }

        val etNombre = findViewById<TextInputEditText>(R.id.etPostulanteNombre)
        val etTelefono = findViewById<TextInputEditText>(R.id.etPostulanteTelefono)
        val etSector = findViewById<TextInputEditText>(R.id.etPostulanteSector)
        val etMotivo = findViewById<TextInputEditText>(R.id.etPostulanteMotivo)
        val btnEnviar = findViewById<Button>(R.id.btnEnviarPostulacion)

        btnEnviar.setOnClickListener {
            val nombre = etNombre.text?.toString()?.trim().orEmpty()
            val telefono = etTelefono.text?.toString()?.trim().orEmpty()
            val sector = etSector.text?.toString()?.trim().orEmpty()
            val motivo = etMotivo.text?.toString()?.trim().orEmpty()

            if (nombre.isEmpty()) {
                etNombre.error = "Ingresa tu nombre"
                return@setOnClickListener
            }
            if (telefono.isEmpty()) {
                etTelefono.error = "Ingresa tu teléfono"
                return@setOnClickListener
            }
            if (sector.isEmpty()) {
                etSector.error = "Ingresa tu sector o colonia"
                return@setOnClickListener
            }
            if (motivo.isEmpty()) {
                etMotivo.error = "Cuéntanos sobre el hogar para la mascota"
                return@setOnClickListener
            }

            PostulacionesStore.guardarSolicitud(
                context = this,
                mascotaId = mascotaId,
                mascotaNombre = nombreMascota,
                postulanteNombre = nombre,
                telefono = telefono,
                sector = sector,
                motivo = motivo
            )

            if (AccesoUsuarioStore.esEncargadoActivo(this)) {
                Toast.makeText(
                    this,
                    "Solicitud registrada para $nombre",
                    Toast.LENGTH_SHORT
                ).show()
                startActivity(Intent(this, SolicitudesAdopcionActivity::class.java))
            } else {
                Toast.makeText(
                    this,
                    "¡Solicitud enviada! El usuario encargado revisará tu postulación.",
                    Toast.LENGTH_LONG
                ).show()
            }

            finish()
        }
    }
}