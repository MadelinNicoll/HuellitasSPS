package com.huellitassps

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.huellitassps.model.CrearMascotaRequest
import com.huellitassps.model.ImagenBase64Request
import com.huellitassps.model.MascotaDto
import com.huellitassps.network.ApiCliente
import com.huellitassps.ui.AccesoUsuarioStore
import com.huellitassps.ui.ImagenHelper
import com.huellitassps.ui.MascotaAdapter
import com.huellitassps.ui.MascotaDetalleActivity
import com.huellitassps.ui.PostulacionAdopcionActivity
import com.huellitassps.ui.SolicitudesAdopcionActivity
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private data class EspecieFiltro(
        val id: Int?,
        val nombre: String
    )

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private lateinit var btnAbrirMenu: ImageButton
    private lateinit var etBuscar: EditText
    private lateinit var btnBuscar: Button
    private lateinit var chipGroupFiltro: ChipGroup
    private lateinit var tvResumen: TextView
    private lateinit var tvEstadoVacio: TextView
    private lateinit var rvMascotas: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var fabAgregar: FloatingActionButton

    private val mascotasList = mutableListOf<MascotaDto>()
    private lateinit var adapter: MascotaAdapter

    private var filtroEspecieId: Int? = null
    private var filtroNombreEspecie: String? = null

    private var uriFotoNuevaMascota: Uri? = null
    private var ivPreviewDialogActual: ImageView? = null

    private val seleccionarFotoNuevaLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                uriFotoNuevaMascota = uri
                ivPreviewDialogActual?.load(uri) {
                    placeholder(android.R.drawable.ic_menu_gallery)
                    error(android.R.drawable.ic_menu_gallery)
                }
            }
        }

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AccesoUsuarioStore.reiniciarSesionAlIniciar(this)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawerLayoutPrincipal)
        navView = findViewById(R.id.navigationViewHuellitas)
        btnAbrirMenu = findViewById(R.id.btnAbrirMenu)
        etBuscar = findViewById(R.id.etBuscar)
        btnBuscar = findViewById(R.id.btnBuscar)
        chipGroupFiltro = findViewById(R.id.chipGroupFiltroEspecie)
        tvResumen = findViewById(R.id.tvResumenMascotas)
        tvEstadoVacio = findViewById(R.id.tvEstadoVacio)
        rvMascotas = findViewById(R.id.rvMascotas)
        progressBar = findViewById(R.id.progressBar)
        fabAgregar = findViewById(R.id.fabAgregar)

        btnAbrirMenu.setOnClickListener {
            actualizarPermisosInterfaz()
            drawerLayout.openDrawer(navView)
        }

        navView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawers()
            when (item.itemId) {
                R.id.nav_principal -> {
                    cargarMascotas(etBuscar.text.toString())
                    true
                }
                R.id.nav_nueva_mascota -> {
                    requerirEncargado("Solo el usuario encargado puede registrar mascotas.") {
                        mostrarDialogoCrearMascota("Nueva mascota")
                    }
                    true
                }
                R.id.nav_postular_adopcion -> {
                    startActivity(Intent(this, PostulacionAdopcionActivity::class.java))
                    true
                }
                R.id.nav_ver_solicitudes -> {
                    requerirEncargado("Solo el usuario encargado puede ver las solicitudes enviadas.") {
                        startActivity(Intent(this, SolicitudesAdopcionActivity::class.java))
                    }
                    true
                }
                R.id.nav_dar_adopcion -> {
                    requerirEncargado("Solo el usuario encargado puede publicar animales en adopción.") {
                        mostrarDialogoCrearMascota("Dar animal en adopción")
                    }
                    true
                }
                R.id.nav_usuario_acceso -> {
                    mostrarDialogoAccesoUsuario()
                    true
                }
                else -> false
            }
        }

        adapter = MascotaAdapter(mascotasList) { mascota ->
            val intent = Intent(this, MascotaDetalleActivity::class.java)
            intent.putExtra("MASCOTA_ID", mascota.id)
            startActivity(intent)
        }

        rvMascotas.layoutManager = LinearLayoutManager(this)
        rvMascotas.adapter = adapter

        btnBuscar.setOnClickListener {
            cargarMascotas(etBuscar.text.toString())
        }

        configurarChipsEspecies()
        actualizarPermisosInterfaz()
        cargarMascotas()
    }

    override fun onResume() {
        super.onResume()
        actualizarPermisosInterfaz()
        cargarMascotas(etBuscar.text.toString())
    }

    private fun configurarChipsEspecies() {
        val opciones = listOf(
            EspecieFiltro(null, "Todos"),
            EspecieFiltro(1, "Perros"),
            EspecieFiltro(2, "Gatos"),
            EspecieFiltro(3, "Otras especies")
        )

        chipGroupFiltro.isSingleSelection = true
        chipGroupFiltro.removeAllViews()

        opciones.forEachIndexed { index, especie ->
            val chip = Chip(this).apply {
                text = especie.nombre
                isCheckable = true
                isChecked = index == 0 && filtroEspecieId == null
                tag = especie
            }
            chipGroupFiltro.addView(chip)
        }

        chipGroupFiltro.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            val chipSeleccionado = checkedId?.let { group.findViewById<Chip>(it) }
            val especie = chipSeleccionado?.tag as? EspecieFiltro

            if (especie == null || especie.id == null) {
                filtroEspecieId = null
                filtroNombreEspecie = null
            } else {
                filtroEspecieId = especie.id
                filtroNombreEspecie = especie.nombre.lowercase()
            }
            cargarMascotas(etBuscar.text.toString())
        }

        fabAgregar.setOnClickListener {
            requerirEncargado("Solo el usuario encargado puede crear mascotas.") {
                mostrarDialogoCrearMascota("Nueva mascota")
            }
        }
    }

    private fun actualizarPermisosInterfaz() {
        val esEncargado = AccesoUsuarioStore.esEncargadoActivo(this)
        fabAgregar.visibility = if (esEncargado) View.VISIBLE else View.GONE

        val menu = navView.menu
        menu.findItem(R.id.nav_nueva_mascota)?.isVisible = esEncargado
        menu.findItem(R.id.nav_dar_adopcion)?.isVisible = esEncargado
        menu.findItem(R.id.nav_ver_solicitudes)?.isVisible = esEncargado
    }

    private fun requerirEncargado(mensajeDenegado: String, accion: () -> Unit) {
        if (AccesoUsuarioStore.esEncargadoActivo(this)) {
            accion()
        } else {
            Toast.makeText(this, mensajeDenegado, Toast.LENGTH_LONG).show()
            mostrarDialogoAccesoUsuario()
        }
    }

    private fun normalizarSexo(raw: String?): String? {
        val limpio = raw?.trim().orEmpty()
        if (limpio.isEmpty()) return null
        return when (limpio.lowercase()) {
            "femenino", "hembra", "f" -> "Hembra"
            "masculino", "macho", "m" -> "Macho"
            else -> limpio
        }
    }

    private fun cargarMascotas(searchQuery: String? = null) {
        val cleanSearch = searchQuery?.trim()?.takeIf { it.isNotEmpty() }
        val especieActiva = filtroEspecieId
        val nombreEspecieActiva = filtroNombreEspecie

        progressBar.visibility = View.VISIBLE
        tvEstadoVacio.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = ApiCliente.apiService.getMascotas(
                    search = cleanSearch,
                    especieId = null,
                    estado = null,
                    page = 1,
                    pageSize = 100
                )

                if (response.isSuccessful) {
                    val itemsRaw = response.body()?.items.orEmpty()
                    val itemsFiltrados = when {
                        especieActiva == null -> itemsRaw
                        especieActiva == 1 -> itemsRaw.filter { m ->
                            m.especieId == 1 || m.especieNombre.orEmpty().contains("perro", true)
                        }
                        especieActiva == 2 -> itemsRaw.filter { m ->
                            m.especieId == 2 || m.especieNombre.orEmpty().contains("gato", true)
                        }
                        else -> itemsRaw.filter { m ->
                            val esp = m.especieNombre.orEmpty().lowercase()
                            val esPerro = m.especieId == 1 || esp.contains("perro")
                            val esGato = m.especieId == 2 || esp.contains("gato")
                            !esPerro && !esGato
                        }
                    }

                    mascotasList.clear()
                    mascotasList.addAll(itemsFiltrados)
                    adapter.notifyDataSetChanged()

                    val etiquetaFiltro = nombreEspecieActiva?.replaceFirstChar { it.uppercase() } ?: "Todas"
                    tvResumen.text = "${mascotasList.size} mascota(s) ($etiquetaFiltro) • San Pedro Sula"
                    tvEstadoVacio.visibility = if (mascotasList.isEmpty()) View.VISIBLE else View.GONE
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Error HTTP ${response.code()} al consultar mascotas",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Error al cargar mascotas: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun mostrarDialogoCrearMascota(tituloDialogo: String) {
        if (!AccesoUsuarioStore.esEncargadoActivo(this)) return
        uriFotoNuevaMascota = null

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_crear_mascota, null)

        val tvTitulo = dialogView.findViewById<TextView>(R.id.tvTituloDialogMascota)
        val ivPreview = dialogView.findViewById<ImageView>(R.id.ivPreviewNuevaMascota)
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

        tvTitulo.text = tituloDialogo
        ivPreview.scaleType = ImageView.ScaleType.FIT_CENTER
        ivPreviewDialogActual = ivPreview

        btnElegirFoto.setOnClickListener {
            seleccionarFotoNuevaLauncher.launch("image/*")
        }

        spEspecie.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Perro", "Gato", "Otro animal")
        )

        spLugar.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            lugaresAdopcionComunes
        )

        spLugar.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                tilLugarPersonalizado.visibility =
                    if (lugaresAdopcionComunes[position].startsWith("Otro")) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        fun configurarPorEspecie(posicion: Int) {
            tilOtraEspecie.visibility = if (posicion == 2) View.VISIBLE else View.GONE
            val listaRazas = when (posicion) {
                1 -> razasGatoComunes
                2 -> tiposOtroAnimalComunes
                else -> razasPerroComunes
            }
            actvRaza.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listaRazas))
            actvRaza.setText(listaRazas.first(), false)
            tilRazaPersonalizada.visibility = View.GONE
        }

        configurarPorEspecie(0)

        spEspecie.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                configurarPorEspecie(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        actvRaza.setOnItemClickListener { _, _, position, _ ->
            val seleccionado = actvRaza.adapter?.getItem(position)?.toString().orEmpty()
            if (seleccionado.startsWith("Otra")) {
                tilRazaPersonalizada.visibility = View.VISIBLE
                etRazaPersonalizada.requestFocus()
            } else {
                tilRazaPersonalizada.visibility = View.GONE
            }
        }

        actvRaza.setOnClickListener {
            actvRaza.showDropDown()
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Cancelar") { _, _ ->
                ivPreviewDialogActual = null
                uriFotoNuevaMascota = null
            }
            .setPositiveButton("Guardar", null)
            .create()

        dialog.setOnDismissListener {
            ivPreviewDialogActual = null
        }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nombre = etNombre.text?.toString()?.trim().orEmpty()
                if (nombre.isEmpty()) {
                    etNombre.error = "Ingresa el nombre"
                    return@setOnClickListener
                }

                val posicionEspecie = spEspecie.selectedItemPosition
                val otroAnimalTexto = etOtraEspecie.text?.toString()?.trim().orEmpty()

                val especieId = when (posicionEspecie) {
                    1 -> 2
                    2 -> 3
                    else -> 1
                }

                val razaElegida = actvRaza.text?.toString()?.trim().orEmpty()
                val razaBase = if (razaElegida.startsWith("Otra") || razaElegida.isEmpty()) {
                    etRazaPersonalizada.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                        ?: if (posicionEspecie == 2) "Otro" else "Mestizo / Criollo"
                } else {
                    razaElegida
                }

                val razaFinal = if (posicionEspecie == 2 && otroAnimalTexto.isNotEmpty()) {
                    "$otroAnimalTexto - $razaBase"
                } else {
                    razaBase
                }

                val lugarElegido = spLugar.selectedItem?.toString().orEmpty()
                val lugarFinal = if (lugarElegido.startsWith("Otro")) {
                    etLugarPersonalizado.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                        ?: "San Pedro Sula"
                } else {
                    lugarElegido
                }

                val historiaBase = etHistoria.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                val historiaFinal = buildString {
                    append("Lugar de adopción: $lugarFinal")
                    if (posicionEspecie == 2 && otroAnimalTexto.isNotEmpty()) {
                        append("\nTipo de animal: $otroAnimalTexto")
                    }
                    if (historiaBase != null) {
                        append("\n$historiaBase")
                    }
                }

                val request = CrearMascotaRequest(
                    nombre = nombre,
                    especieId = especieId,
                    raza = razaFinal,
                    edadMeses = etEdadMeses.text?.toString()?.trim()?.toIntOrNull(),
                    sexo = normalizarSexo(etSexo.text?.toString()),
                    tamano = etTamano.text?.toString()?.trim()?.takeIf { it.isNotEmpty() },
                    vacunada = cbVacunada.isChecked,
                    esterilizada = cbEsterilizada.isChecked,
                    historia = historiaFinal
                )

                val fotoUriElegida = uriFotoNuevaMascota
                guardarMascotaEnApi(request, fotoUriElegida) {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun guardarMascotaEnApi(
        request: CrearMascotaRequest,
        fotoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiCliente.apiService.crearMascota(request)
                if (response.isSuccessful) {
                    val creada = response.body()
                    if (fotoUri != null && creada != null && creada.id > 0) {
                        val base64 = ImagenHelper.uriToBase64Comprimido(this@MainActivity, fotoUri)
                        if (!base64.isNullOrBlank()) {
                            val imgReq = ImagenBase64Request(
                                fileName = "mascota_${creada.id}.jpg",
                                base64Data = base64
                            )
                            val imgResp = ApiCliente.apiService.subirImagenBase64(creada.id, imgReq)
                            if (!imgResp.isSuccessful) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Mascota creada, pero falló la foto (${imgResp.code()}): ${imgResp.errorBody()?.string()?.take(120)}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "No se pudo leer la imagen seleccionada",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    Toast.makeText(
                        this@MainActivity,
                        "Mascota guardada correctamente",
                        Toast.LENGTH_SHORT
                    ).show()
                    onSuccess()
                    cargarMascotas(etBuscar.text.toString())
                } else {
                    val errMsg = response.errorBody()?.string()?.take(120).orEmpty()
                    Toast.makeText(
                        this@MainActivity,
                        "Error al guardar (${response.code()}): $errMsg",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Error de red al guardar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun mostrarDialogoAccesoUsuario() {
        if (AccesoUsuarioStore.esEncargadoActivo(this)) {
            AlertDialog.Builder(this)
                .setTitle("Usuario encargado activo")
                .setMessage("Tienes acceso para crear mascotas, gestionar estados y revisar solicitudes de adopción.")
                .setNegativeButton("Cerrar acceso") { _, _ ->
                    AccesoUsuarioStore.cerrarSesionEncargado(this)
                    actualizarPermisosInterfaz()
                    Toast.makeText(this, "Modo público activado", Toast.LENGTH_SHORT).show()
                }
                .setPositiveButton("Listo", null)
                .show()
            return
        }

        val input = EditText(this).apply {
            hint = "Ingresar la contraseña / PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("Contraseña de usuario")
            .setView(input)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Ingresar") { _, _ ->
                val pin = input.text?.toString().orEmpty()
                if (AccesoUsuarioStore.validarYActivarEncargado(this, pin)) {
                    actualizarPermisosInterfaz()
                    Toast.makeText(this, "Acceso concedido", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Contraseña incorrecta", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }
}