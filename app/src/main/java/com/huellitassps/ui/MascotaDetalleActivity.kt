package com.huellitassps.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.load
import coil.request.CachePolicy
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.huellitassps.R
import com.huellitassps.model.CrearMascotaRequest
import com.huellitassps.model.ImagenBase64Request
import com.huellitassps.model.MascotaDto
import com.huellitassps.network.ApiCliente
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

class MascotaDetalleActivity : AppCompatActivity() {

    private var mascotaId: Int = -1
    private var mascotaActual: MascotaDto? = null

    private lateinit var ivFoto: ImageView
    private lateinit var btnSubirFoto: Button
    private lateinit var btnEditarMascota: Button
    private lateinit var pbSubiendoFoto: ProgressBar
    private lateinit var tvNombre: TextView
    private lateinit var tvEstadoBadge: TextView
    private lateinit var tvInfo: TextView
    private lateinit var btnLeerTts: Button
    private lateinit var btnCompartir: Button
    private lateinit var btnPostularAdopcion: Button
    private lateinit var btnSubirVideo: Button
    private lateinit var cardVideo: MaterialCardView
    private lateinit var playerView: PlayerView

    private var exoPlayer: ExoPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val lugaresAdopcionComunes = listOf(
        "San Pedro Sula - Centro",
        "San Pedro Sula - Barrio Guamilito",
        "San Pedro Sula - Col. Jardines del Valle",
        "San Pedro Sula - Col. Satélite",
        "Hogar temporal / Refugio aliado",
        "Otro lugar (escribir...)"
    )

    private val razasGatoComunes = listOf(
        "Mestizo / Criollo", "Angora", "Siamés", "Persa", "Bengalí",
        "Sphynx", "Maine Coon", "Ragdoll", "Azul Ruso", "Scottish Fold",
        "Otra (escribir raza...)"
    )

    private val razasPerroComunes = listOf(
        "Mestizo / Criollo", "Labrador Retriever", "Golden Retriever", "Pastor Alemán",
        "Poodle / Caniche", "Chihuahua", "Bulldog Francés", "Bulldog Inglés",
        "Beagle", "Husky Siberiano", "Schnauzer", "Pug", "Rottweiler",
        "Otra (escribir raza...)"
    )

    private val tiposOtroAnimalComunes = listOf(
        "Conejo", "Hámster", "Cobayo / Cuy", "Perico / Ave", "Tortuga",
        "Otra (escribir tipo o raza...)"
    )

    private val seleccionarImagenLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { enviarImagenBase64(it) }
        }

    private val seleccionarVideoLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { reproducirYSubirVideo(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mascota_detalle)

        mascotaId = intent.getIntExtra("MASCOTA_ID", -1)
        if (mascotaId <= 0) {
            finish()
            return
        }

        ivFoto = findViewById(R.id.ivDetalleFoto)
        btnSubirFoto = findViewById(R.id.btnSubirFotoBase64)
        btnEditarMascota = findViewById(R.id.btnEditarMascota)
        pbSubiendoFoto = findViewById(R.id.pbSubiendoFoto)
        tvNombre = findViewById(R.id.tvDetalleNombre)
        tvEstadoBadge = findViewById(R.id.tvEstadoBadge)
        tvInfo = findViewById(R.id.tvDetalleInfo)
        btnLeerTts = findViewById(R.id.btnLeerEnVozAlta)
        btnCompartir = findViewById(R.id.btnCompartirFicha)
        btnPostularAdopcion = findViewById(R.id.btnPostularAdopcion)
        btnSubirVideo = findViewById(R.id.btnSubirVideo)
        cardVideo = findViewById(R.id.cardVideoMascota)
        playerView = findViewById(R.id.playerViewVideo)

        ivFoto.scaleType = ImageView.ScaleType.FIT_CENTER

        exoPlayer = ExoPlayer.Builder(this).build().also {
            playerView.player = it
        }

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("es", "HN"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }

        tvEstadoBadge.setOnClickListener {
            mascotaActual?.let { mostrarSelectorEstado(it) }
        }

        btnSubirFoto.setOnClickListener {
            if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
                Toast.makeText(this, "Solo el usuario encargado puede cambiar la foto.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            seleccionarImagenLauncher.launch("image/*")
        }

        btnEditarMascota.setOnClickListener {
            mascotaActual?.let { mostrarDialogoEditarMascota(it) }
        }

        btnLeerTts.setOnClickListener {
            val m = mascotaActual ?: return@setOnClickListener
            if (!ttsReady) {
                Toast.makeText(this, "Voz en español no disponible", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (tts?.isSpeaking == true) {
                tts?.stop()
                return@setOnClickListener
            }
            val texto = construirTextoLectura(m)
            tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "MASCOTA_TTS")
        }

        btnCompartir.setOnClickListener {
            val m = mascotaActual ?: return@setOnClickListener
            compartirFicha(m)
        }

        btnPostularAdopcion.setOnClickListener {
            val estadoActual = AccesoUsuarioStore.obtenerEstadoMascota(
                this,
                mascotaId,
                mascotaActual?.estado
            )
            if (AccesoUsuarioStore.estaDadaEnAdopcion(estadoActual)) {
                Toast.makeText(
                    this,
                    "Esta mascota ya fue dada en adopción.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val intent = Intent(this, PostulacionAdopcionActivity::class.java)
            intent.putExtra("MASCOTA_ID", mascotaId)
            intent.putExtra("MASCOTA_NOMBRE", mascotaActual?.nombre ?: "Mascota")
            startActivity(intent)
        }

        btnSubirVideo.setOnClickListener {
            if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
                Toast.makeText(this, "Solo el usuario encargado puede subir videos.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            seleccionarVideoLauncher.launch("video/*")
        }

        actualizarVisibilidadAcciones()
        cargarDetalle()
    }

    override fun onResume() {
        super.onResume()
        actualizarVisibilidadAcciones()
    }

    private fun actualizarVisibilidadAcciones() {
        val esEncargado = AccesoUsuarioStore.esEncargadoActivo(this)
        val estadoActual = AccesoUsuarioStore.obtenerEstadoMascota(
            this,
            mascotaId,
            mascotaActual?.estado
        )
        val yaAdoptada = AccesoUsuarioStore.estaDadaEnAdopcion(estadoActual)

        btnSubirFoto.visibility = if (esEncargado && !yaAdoptada) View.VISIBLE else View.GONE
        btnEditarMascota.visibility = if (esEncargado && !yaAdoptada) View.VISIBLE else View.GONE
        btnSubirVideo.visibility = if (esEncargado && !yaAdoptada) View.VISIBLE else View.GONE
        btnPostularAdopcion.visibility = if (yaAdoptada) View.GONE else View.VISIBLE
    }

    private fun aplicarEstiloEstado(estado: String) {
        tvEstadoBadge.text = estado
        when (estado) {
            "Dado en adopción" -> {
                tvEstadoBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.estado_adoptado_bg))
                tvEstadoBadge.setTextColor(ContextCompat.getColor(this, R.color.estado_adoptado_txt))
            }
            "En proceso" -> {
                tvEstadoBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.estado_proceso_bg))
                tvEstadoBadge.setTextColor(ContextCompat.getColor(this, R.color.estado_proceso_txt))
            }
            else -> {
                tvEstadoBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.estado_disponible_bg))
                tvEstadoBadge.setTextColor(ContextCompat.getColor(this, R.color.estado_disponible_txt))
            }
        }
    }

    private fun mostrarSelectorEstado(m: MascotaDto) {
        if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
            Toast.makeText(
                this,
                "Solo el usuario autorizado puede cambiar el estado. Entra desde 'Usuario (Acceso estado)'.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val actual = AccesoUsuarioStore.obtenerEstadoMascota(this, m.id, m.estado)
        if (AccesoUsuarioStore.estaDadaEnAdopcion(actual)) {
            Toast.makeText(
                this,
                "Esta mascota ya está en 'Dado en adopción' y su estado no puede cambiarse.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val opciones = arrayOf("Disponible", "En proceso", "Dado en adopción")
        val indice = opciones.indexOf(actual).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Estado de ${m.nombre}")
            .setSingleChoiceItems(opciones, indice) { dialog, which ->
                val elegido = opciones[which]
                AccesoUsuarioStore.guardarEstadoMascota(this, m.id, elegido)
                aplicarEstiloEstado(elegido)
                actualizarVisibilidadAcciones()
                cargarDetalle()
                Toast.makeText(this, "Estado actualizado a: $elegido", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun cargarDetalle() {
        lifecycleScope.launch {
            try {
                val response = ApiCliente.apiService.getMascotaById(mascotaId)
                if (response.isSuccessful && response.body() != null) {
                    val m = response.body()!!
                    mascotaActual = m
                    mostrarMascota(m)
                    actualizarVisibilidadAcciones()
                } else {
                    Toast.makeText(
                        this@MascotaDetalleActivity,
                        "No se pudo cargar el detalle (${response.code()})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MascotaDetalleActivity,
                    "Error de red: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun mostrarMascota(m: MascotaDto) {
        tvNombre.text = m.nombre.ifBlank { "Mascota" }
        val estadoVisible = AccesoUsuarioStore.obtenerEstadoMascota(this, m.id, m.estado)
        aplicarEstiloEstado(estadoVisible)

        val especieTexto = m.especieNombre?.takeIf { it.isNotBlank() } ?: when (m.especieId) {
            1 -> "Perro"
            2 -> "Gato"
            else -> "Otro animal"
        }
        val razaTexto = m.raza?.takeIf { it.isNotBlank() } ?: "No especificada"
        val sexoTexto = m.sexo?.takeIf { it.isNotBlank() } ?: "No especificado"
        val tamanoTexto = m.tamano?.takeIf { it.isNotBlank() } ?: "No especificado"
        val edadTexto = formatearEdad(m.edadMeses) ?: "No especificada"
        val vacunaTexto = if (m.vacunada) "Sí" else "No"
        val esterilizadaTexto = if (m.esterilizada) "Sí" else "No"

        val historiaRaw = m.historia?.takeIf { it.isNotBlank() } ?: "Sin historia registrada"
        val lineaLugar = historiaRaw.lineSequence().firstOrNull {
            it.startsWith("Lugar de adopción:", ignoreCase = true)
        }
        val lugarTexto = lineaLugar?.substringAfter(":")?.trim()?.takeIf { it.isNotBlank() }
            ?: "San Pedro Sula"
        val historiaLimpia = historiaRaw.lineSequence()
            .filterNot { it.startsWith("Lugar de adopción:", ignoreCase = true) }
            .joinToString("\n")
            .trim()
            .ifBlank { "Sin historia registrada" }

        tvInfo.text = buildString {
            append("Especie: $especieTexto\n")
            append("Raza: $razaTexto\n")
            append("Estado: $estadoVisible\n")
            append("Lugar de adopción: $lugarTexto\n")
            append("Sexo: $sexoTexto\n")
            append("Tamaño: $tamanoTexto\n")
            append("Edad: $edadTexto\n")
            append("Vacunada: $vacunaTexto\n")
            append("Esterilizada: $esterilizadaTexto\n")
            append("\nHistoria:\n$historiaLimpia")
        }

        val fotoUrl = ApiCliente.resolveMediaUrl(m.fotoUrl ?: "/api/mascotas/${m.id}/imagen")
        ivFoto.load(fotoUrl) {
            placeholder(android.R.drawable.ic_menu_gallery)
            error(android.R.drawable.ic_menu_gallery)
            memoryCachePolicy(CachePolicy.DISABLED)
            diskCachePolicy(CachePolicy.DISABLED)
        }

        val videoUrl = ApiCliente.resolveMediaUrl(m.videoUrl ?: "/api/mascotas/${m.id}/video")
        if (!videoUrl.isNullOrBlank()) {
            cardVideo.visibility = View.VISIBLE
            exoPlayer?.setMediaItem(MediaItem.fromUri(videoUrl))
            exoPlayer?.prepare()
        } else {
            cardVideo.visibility = View.GONE
        }
    }

    private fun mostrarDialogoEditarMascota(m: MascotaDto) {
        if (!AccesoUsuarioStore.esEncargadoActivo(this)) {
            Toast.makeText(this, "Solo el usuario encargado puede editar mascotas.", Toast.LENGTH_SHORT).show()
            return
        }

        val estadoActual = AccesoUsuarioStore.obtenerEstadoMascota(this, m.id, m.estado)
        if (AccesoUsuarioStore.estaDadaEnAdopcion(estadoActual)) {
            Toast.makeText(
                this,
                "Esta mascota ya fue dada en adopción y no puede modificarse.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_crear_mascota, null)

        val tvTitulo = dialogView.findViewById<TextView>(R.id.tvTituloDialogMascota)
        val cardPreview = dialogView.findViewById<MaterialCardView>(R.id.cardPreviewNuevaMascota)
        val btnElegirFoto = dialogView.findViewById<Button>(R.id.btnElegirFotoNueva)
        val etNombre = dialogView.findViewById<TextInputEditText>(R.id.etNombreMascota)
        val spEspecie = dialogView.findViewById<Spinner>(R.id.spEspecie)
        val tilOtraEspecie = dialogView.findViewById<TextInputLayout>(R.id.tilOtraEspecie)
        val etOtraEspecie = dialogView.findViewById<TextInputEditText>(R.id.etOtraEspecie)
        val actvRaza = dialogView.findViewById<AutoCompleteTextView>(R.id.actvRaza)
        val tilRazaPersonalizada = dialogView.findViewById<TextInputLayout>(R.id.tilRazaPersonalizada)
        val etRazaPersonalizada = dialogView.findViewById<TextInputEditText>(R.id.etRazaPersonalizada)
        val spLugar = dialogView.findViewById<Spinner>(R.id.spLugarAdopcion)
        val tilLugarPersonalizado = dialogView.findViewById<TextInputLayout>(R.id.tilLugarPersonalizado)
        val etLugarPersonalizado = dialogView.findViewById<TextInputEditText>(R.id.etLugarPersonalizado)
        val etEdadMeses = dialogView.findViewById<TextInputEditText>(R.id.etEdadMeses)
        val etSexo = dialogView.findViewById<TextInputEditText>(R.id.etSexo)
        val etTamano = dialogView.findViewById<TextInputEditText>(R.id.etTamano)
        val cbVacunada = dialogView.findViewById<CheckBox>(R.id.cbVacunada)
        val cbEsterilizada = dialogView.findViewById<CheckBox>(R.id.cbEsterilizada)
        val etHistoria = dialogView.findViewById<TextInputEditText>(R.id.etHistoria)

        tvTitulo.text = "Editar mascota"
        cardPreview.visibility = View.GONE
        btnElegirFoto.visibility = View.GONE
        etNombre.setText(m.nombre)
        etEdadMeses.setText(m.edadMeses?.toString().orEmpty())
        etSexo.setText(m.sexo.orEmpty())
        etTamano.setText(m.tamano.orEmpty())
        cbVacunada.isChecked = m.vacunada
        cbEsterilizada.isChecked = m.esterilizada

        val historiaRaw = m.historia.orEmpty()
        val lugarGuardado = historiaRaw.lineSequence()
            .firstOrNull { it.startsWith("Lugar de adopción:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty()
        val historiaSinLugar = historiaRaw.lineSequence()
            .filterNot { it.startsWith("Lugar de adopción:", ignoreCase = true) }
            .joinToString("\n").trim()
        etHistoria.setText(historiaSinLugar)

        spEspecie.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Perro", "Gato", "Otro animal")
        )
        val posInicialEspecie = when (m.especieId) {
            2 -> 1
            1 -> 0
            else -> 2
        }
        spEspecie.setSelection(posInicialEspecie)

        spLugar.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            lugaresAdopcionComunes
        )
        val idxLugar = lugaresAdopcionComunes.indexOfFirst {
            it.equals(lugarGuardado, ignoreCase = true)
        }
        if (idxLugar >= 0) {
            spLugar.setSelection(idxLugar)
        } else if (lugarGuardado.isNotEmpty()) {
            spLugar.setSelection(lugaresAdopcionComunes.lastIndex)
            tilLugarPersonalizado.visibility = View.VISIBLE
            etLugarPersonalizado.setText(lugarGuardado)
        }

        spLugar.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                tilLugarPersonalizado.visibility =
                    if (lugaresAdopcionComunes[position].startsWith("Otro")) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        fun configurarRazas(pos: Int) {
            tilOtraEspecie.visibility = if (pos == 2) View.VISIBLE else View.GONE
            val lista = when (pos) {
                1 -> razasGatoComunes
                2 -> tiposOtroAnimalComunes
                else -> razasPerroComunes
            }
            actvRaza.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, lista))
            actvRaza.setText(m.raza ?: lista.first(), false)
        }
        configurarRazas(posInicialEspecie)

        spEspecie.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                configurarRazas(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        actvRaza.setOnClickListener { actvRaza.showDropDown() }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar cambios", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nombre = etNombre.text?.toString()?.trim().orEmpty()
                if (nombre.isEmpty()) {
                    etNombre.error = "Ingresa el nombre"
                    return@setOnClickListener
                }

                val posEsp = spEspecie.selectedItemPosition
                val especieId = when (posEsp) {
                    1 -> 2
                    2 -> 3
                    else -> 1
                }

                val razaElegida = actvRaza.text?.toString()?.trim().orEmpty()
                val razaFinal = if (razaElegida.startsWith("Otra") || razaElegida.isEmpty()) {
                    etRazaPersonalizada.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                        ?: "Mestizo / Criollo"
                } else {
                    razaElegida
                }

                val lugarElegido = spLugar.selectedItem?.toString().orEmpty()
                val lugarFinal = if (lugarElegido.startsWith("Otro")) {
                    etLugarPersonalizado.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                        ?: "San Pedro Sula"
                } else {
                    lugarElegido
                }

                val otroAnimal = etOtraEspecie.text?.toString()?.trim().orEmpty()
                val historiaTexto = etHistoria.text?.toString()?.trim().orEmpty()
                val historiaConLugar = buildString {
                    append("Lugar de adopción: $lugarFinal")
                    if (posEsp == 2 && otroAnimal.isNotEmpty()) {
                        append("\nTipo de animal: $otroAnimal")
                    }
                    if (historiaTexto.isNotEmpty()) {
                        append("\n$historiaTexto")
                    }
                }

                val req = CrearMascotaRequest(
                    nombre = nombre,
                    especieId = especieId,
                    raza = razaFinal,
                    edadMeses = etEdadMeses.text?.toString()?.trim()?.toIntOrNull(),
                    sexo = etSexo.text?.toString()?.trim()?.takeIf { it.isNotEmpty() },
                    tamano = etTamano.text?.toString()?.trim()?.takeIf { it.isNotEmpty() },
                    vacunada = cbVacunada.isChecked,
                    esterilizada = cbEsterilizada.isChecked,
                    historia = historiaConLugar
                )

                actualizarMascotaEnApi(req) {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun actualizarMascotaEnApi(req: CrearMascotaRequest, onSuccess: () -> Unit) {
        lifecycleScope.launch {
            try {
                val response = ApiCliente.apiService.actualizarMascota(mascotaId, req)
                if (response.isSuccessful) {
                    Toast.makeText(this@MascotaDetalleActivity, "Datos actualizados", Toast.LENGTH_SHORT).show()
                    onSuccess()
                    cargarDetalle()
                } else {
                    Toast.makeText(
                        this@MascotaDetalleActivity,
                        "No se pudo guardar en servidor (${response.code()})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MascotaDetalleActivity,
                    "Error al actualizar: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun reproducirYSubirVideo(uri: Uri) {
        cardVideo.visibility = View.VISIBLE
        exoPlayer?.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer?.prepare()
        exoPlayer?.playWhenReady = true

        lifecycleScope.launch {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null || bytes.isEmpty()) return@launch
                val mime = contentResolver.getType(uri) ?: "video/mp4"
                val requestBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", "mascota_$mascotaId.mp4", requestBody)
                val response = ApiCliente.apiService.subirVideo(mascotaId, part)
                if (response.isSuccessful) {
                    Toast.makeText(this@MascotaDetalleActivity, "Video guardado", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        this@MascotaDetalleActivity,
                        "Video en vista previa (servidor respondió ${response.code()})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MascotaDetalleActivity,
                    "Video en vista previa local: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun formatearEdad(edadMeses: Int?): String? {
        if (edadMeses == null || edadMeses <= 0) return null
        return if (edadMeses < 12) {
            if (edadMeses == 1) "1 mes" else "$edadMeses meses"
        } else {
            val anios = edadMeses / 12
            val mesesRestantes = edadMeses % 12
            val parteAnio = if (anios == 1) "1 año" else "$anios años"
            if (mesesRestantes == 0) parteAnio
            else "$parteAnio y ${if (mesesRestantes == 1) "1 mes" else "$mesesRestantes meses"}"
        }
    }

    private fun construirTextoLectura(m: MascotaDto): String {
        val raza = m.raza?.takeIf { it.isNotBlank() } ?: "no especificada"
        val estado = AccesoUsuarioStore.obtenerEstadoMascota(this, m.id, m.estado)
        val historia = m.historia?.takeIf { it.isNotBlank() } ?: ""
        return "Mascota ${m.nombre}. Raza $raza. Estado $estado. $historia"
    }

    private fun compartirFicha(m: MascotaDto) {
        val estado = AccesoUsuarioStore.obtenerEstadoMascota(this, m.id, m.estado)
        val resumen = buildString {
            append("HuellitasSPS - ${m.nombre}\n")
            append("Raza: ${m.raza ?: "No especificada"}\n")
            append("Estado: $estado\n")
            m.historia?.takeIf { it.isNotBlank() }?.let {
                append("\n$it")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, resumen)
        }
        startActivity(Intent.createChooser(intent, "Compartir ficha de ${m.nombre}"))
    }

    private fun enviarImagenBase64(uri: Uri) {
        lifecycleScope.launch {
            btnSubirFoto.isEnabled = false
            pbSubiendoFoto.visibility = View.VISIBLE
            try {
                val base64 = ImagenHelper.uriToBase64Comprimido(this@MascotaDetalleActivity, uri)
                if (base64.isNullOrBlank()) {
                    Toast.makeText(this@MascotaDetalleActivity, "No se pudo leer la imagen", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val request = ImagenBase64Request(
                    fileName = "mascota_$mascotaId.jpg",
                    base64Data = base64
                )
                val response = ApiCliente.apiService.subirImagenBase64(mascotaId, request)
                if (response.isSuccessful) {
                    Toast.makeText(this@MascotaDetalleActivity, "Imagen actualizada", Toast.LENGTH_SHORT).show()
                    cargarDetalle()
                } else {
                    val detalleError = response.errorBody()?.string()?.take(140).orEmpty()
                    Toast.makeText(
                        this@MascotaDetalleActivity,
                        "Error al subir imagen (${response.code()}): $detalleError",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MascotaDetalleActivity,
                    "Error al procesar imagen: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                pbSubiendoFoto.visibility = View.GONE
                btnSubirFoto.isEnabled = true
            }
        }
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.pause()
        tts?.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        exoPlayer?.release()
        exoPlayer = null
        tts?.stop()
        tts?.shutdown()
    }
}