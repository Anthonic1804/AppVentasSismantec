package com.example.acae30.ui.pedidos

import android.R
import android.app.Dialog
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.Spanned
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.acae30.Funciones
import com.example.acae30.controllers.ClientesController
import com.example.acae30.controllers.InventarioController
import com.example.acae30.data.local.appDatabase.AppDatabase
import com.example.acae30.data.local.entity.PedidoDetalleEntity
import com.example.acae30.data.local.models.Inventario
import com.example.acae30.data.remote.api.clientes.ClientesApi
import com.example.acae30.data.remote.api.retrofit.RetrofitCliente
import com.example.acae30.data.repository.ClientesRepository
import com.example.acae30.data.repository.InventarioRepository
import com.example.acae30.data.repository.PedidosRepository
import com.example.acae30.databinding.ActivityProductoAgregarBinding
import com.example.acae30.modelos.InventarioLotesModel
import com.example.acae30.modelos.InventarioPrecios
import com.example.acae30.ui.factories.ProductoAgregarViewModelFactory
import com.example.acae30.ui.inventario.InventarioTiempoReal
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

class Producto_agregar : AppCompatActivity() {
    private var idproducto: Int? = 0
    private var precio_iva: Float = 0.toFloat()
    private var cantidad: Float = 0.toFloat()
    private var idpedido: Int = 0
    private var idcliente: Int? = 0
    private var idpedidodetalle: Int? = 0
    private var nombrecliente: String? = ""
    private var idvisita = 0
    private var codigo = ""
    private var idapi = 0
    private var listPrecios: ArrayList<InventarioPrecios>? = null
    private var datosProducto: Inventario? = null
    private var proviene: String? = ""
    //private var total_param: Float? = null
    private var precioEditado: Float = 0.toFloat()
    private var existenciaProducto: Float = 0f
    private var getSucursalPosition: Int? = null
    private var codEmpleado: Int = 0
    //private var url: String? = null
    private var codigoProducto: String = ""

    // Variables de Arquitectura
    private lateinit var viewModel: ProductoAgregarViewModel
    private lateinit var binding : ActivityProductoAgregarBinding
    private var decPrecios: Int = 2
    private var decTotales: Int = 2

    //---------
    //VARIABLES PARA CONTROLAR LA ESCALA SELECCIONADA
    //---------
    private var cantidadEscala = 0f
    private var idEscala: Int = 0

    //---------
    //VARIABLES PARA LOS CONTROLADORES Y FUNCIONES
    //---------
    private var funciones = Funciones()
    private var inventarioController = InventarioController()
    private var clientesController = ClientesController()
    private var preferencias: SharedPreferences? = null
    private val instancia = "CONFIG_SERVIDOR"

    //---------
    //VARIABLES DE CONTROL
    //---------
    private var sinExistencias: Int = 0
    private var precioAutorizadoUtilizado: Int = 0
    private var precioAutorizado: Float = 0f
    private var modificarPrecio : Boolean = false
    //private var precioIvaPersonalizado : Float = 0f
    private var bonificacion : Float = 0f
    private var mostrarPrecioApp : Int = 0 

    private var unidadActual: String = "UNI"
    private var idUnidad = 0
    private var equivaleUni: Float = 0f
    private var equivaleFra: Float = 0f
    private var uniEquivale: String? = null

    //private var condicionMercado = ""

    //private val utilidades = CrearSslNoSeguro()
    private var inventarioTiempoReal : Boolean = false

    private lateinit var listadoLotes : ArrayList<InventarioLotesModel>
    private var lotesActivos = 0
    private var loteSeleccionado : String? = null
    private var fechaVencimientoLote : String? = null
    private var idLoteSeleccionado : Int? = null
    private var unidadesLote : Float = 0f
    private var fraccionesLote : Float = 0f

    private var tipoBonificacion: String = ""
    private var escalasPrecioAutomatico: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        binding = ActivityProductoAgregarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicialización de la arquitectura
        val db = AppDatabase.getInstance(this)
        val inventarioRepo = InventarioRepository(db.inventarioDao())
        
        // Configuramos el servidor para Retrofit
        val servidorUrl = funciones.getServidor(
            getSharedPreferences("CONFIG_SERVIDOR", MODE_PRIVATE).getString("ip", ""), 
            getSharedPreferences("CONFIG_SERVIDOR", MODE_PRIVATE).getInt("puerto", 0).toString(), 
            this
        )
        val clientesApi = RetrofitCliente.obtenerApi<ClientesApi>(servidorUrl, this)
        
        val clientesRepo = ClientesRepository(db.clienteDao(), clientesApi)
        val pedidosRepo = PedidosRepository(db.pedidosDao(), db.reporteDao())
        
        val factory = ProductoAgregarViewModelFactory(inventarioRepo, clientesRepo, pedidosRepo, servidorUrl, this)
        viewModel = ViewModelProvider(this, factory)[ProductoAgregarViewModel::class.java]

        observarViewModel()

        //-----------
        //SETEANDO LAS SHARED PREFERENCES
        //-----------
        preferencias = getSharedPreferences(instancia, MODE_PRIVATE)
        codEmpleado = preferencias!!.getInt("Idvendedor", 0)
        sinExistencias = if(preferencias!!.getString("pedidos_sin_existencia", "") == "S") 1 else 0
        modificarPrecio = preferencias!!.getBoolean("modificar_precio_app", false)
        mostrarPrecioApp = preferencias!!.getInt("precio_mostrar_app", 0)
        decPrecios = preferencias!!.getInt("decPrecios",2)
        decTotales = preferencias!!.getInt("decTotales",2)
        inventarioTiempoReal = preferencias!!.getBoolean("inventarioTiempoReal", false)
        tipoBonificacion = preferencias!!.getString("tipoBonificacion","").toString()
        escalasPrecioAutomatico = preferencias!!.getBoolean("escalasPrecioAutomatico", false)

        //-----------
        //SETEANDO LOS INTENT QUE VIENEN DESDE EL FORMULARIO ANTERIOR
        //-----------
        idproducto = intent.getIntExtra("idproducto", 0)
        idpedido = intent.getIntExtra("idpedido", 0)
        idcliente = intent.getIntExtra("idcliente", 0)
        idpedidodetalle = intent.getIntExtra("idpedidodetalle", 0)
        nombrecliente = intent.getStringExtra("nombrecliente")
        idvisita = intent.getIntExtra("visitaid", 0)
        codigo = intent.getStringExtra("codigo").toString()
        idapi = intent.getIntExtra("idapi", 0)
        // getSucursalPosition = intent.getIntExtra("sucursalPosition", 0)
        proviene = intent.getStringExtra("proviene")

        // Carga inicial del producto
        viewModel.cargarProducto(idproducto!!, idcliente!!, idpedido, unidadActual)

        // Si estamos en modo edición, cargamos el detalle desde el ViewModel
        if (proviene == "editar" && idpedidodetalle != null && idpedidodetalle!! > 0) {
            viewModel.cargarDetallePedido(idpedidodetalle!!)
        }

        cargarOpcionesGenerales()
    }

    //------------------------------------------------------------------------
     // Observar los estados del ViewModel.
     //-----------------------------------------------------------------------
    private fun observarViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar cambios en el precio final calculado
                viewModel.precioFinal.collect { p ->
                    precio_iva = p
                    // Si el precio cambia, actualizamos el texto personalizado si está visible.
                    if (binding.tvPrecioPersonalizado.visibility == View.VISIBLE) {
                        binding.tvPrecioPersonalizado.text = String.format(Locale.getDefault(), "%.${decPrecios}f", p)
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar el total de la línea
                viewModel.totalLinea.collect { total ->
                    binding.txttotal.text = String.format(Locale.getDefault(), "%.${decTotales}f", total)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar la bonificación calculada
                viewModel.bonificado.collect { regalias ->
                    binding.txtBonificados.text = regalias.toString()
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar Stock Desglosado (UNI) - Puede ser entero o decimal
                viewModel.stockUni.collect { uni ->
                    binding.txtexistencia.text = uni
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar Stock Desglosado (FRA)
                viewModel.stockFra.collect { fra ->
                    binding.txtExistenciasFra.text = fra
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Actualizar valor de validación de existencia
                viewModel.stockTotalValidacion.collect { totalFracciones ->
                    existenciaProducto = totalFracciones
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // REFACTORIZACIÓN: Observar la cantidad mínima de la escala para validar el botón
                viewModel.cantidadMinimaEscala.collect { min ->
                    cantidadEscala = min
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar respuesta de Token de Autorización
                viewModel.precioAutorizado.collect { precio ->
                    if (precio != null) {
                        precioAutorizado = precio
                        AlertaPrecio(this@Producto_agregar)
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar Detalle del Pedido (Modo Edición)
                viewModel.detallePedido.collect { detalle ->
                    if (detalle != null && proviene == "editar") {
                        // Configuramos la UI con los datos del producto ya guardado
                        configurarModoEdicion(detalle)
                        
                        // Mostramos el botón eliminar solo en edición
                        binding.btneliminar.visibility = View.VISIBLE
                    } else if (proviene != "editar") {
                        binding.btneliminar.visibility = View.GONE
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar si el precio es personalizado o si está activa la escala automática para bloquear la UI
                viewModel.esPrecioPersonalizado.collect { esEspecial ->
                    binding.apply {
                        if (esEspecial || escalasPrecioAutomatico) {
                            tvPrecioPersonalizado.visibility = View.VISIBLE
                            spprecio.visibility = View.GONE
                            btneditarprecio.visibility = View.GONE
                            tvPrecioPersonalizado.text = String.format(Locale.getDefault(), "%.${decPrecios}f", precio_iva)
                        } else {
                            tvPrecioPersonalizado.visibility = View.GONE
                            spprecio.visibility = View.VISIBLE
                            // Solo mostramos editar si no es modo edición
                            if (proviene != "editar") {
                                btneditarprecio.visibility = View.VISIBLE
                            }
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar Info del Producto
                viewModel.producto.collect { p ->
                    if (p != null) {
                        datosProducto = p
                        binding.txtcodigo.text = p.Codigo
                        binding.txtdescripcion.text = p.descripcion
                        codigoProducto = p.Codigo.toString()
                        
                        // Cargamos el listado de precios una vez que confirmamos que el producto existe
                        cargarListadoPrecios(unidadActual)

                        // REFACTORIZACIÓN: Disparamos el cálculo con la cantidad actual de la UI 
                        // (esto captura valores restaurados por Android al volver de 2do plano)
                        val cantUI = binding.txtcantidad.text.toString().toSafeDecimal()
                        if (cantUI > 0f) {
                            Totalizar(cantUI)
                        } else if (proviene != "editar") {
                            // Si es un producto nuevo y está en 0, validamos para deshabilitar botón
                            Totalizar(0f)
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar Lotes
                viewModel.listaLotes.collect { lotes ->
                    if (lotes.isNotEmpty()) {
                        binding.lyLote.visibility = View.VISIBLE
                        if(proviene == "editar"){
                            binding.spLotesAgregarProducto.visibility = View.GONE
                            binding.etLoteSeleccionado.visibility = View.VISIBLE
                        } else {
                            binding.spLotesAgregarProducto.visibility = View.VISIBLE
                            binding.etLoteSeleccionado.visibility = View.GONE
                        }
                        lotesActivos = 1
                        
                        // Mapear a modelo anterior para compatibilidad con funciones existentes
                        listadoLotes = ArrayList(lotes.map { 
                            InventarioLotesModel(it.id, it.idProducto, it.codigoProducto, it.lote, it.fechaVencimiento, it.unidades, it.fracciones) 
                        })
                        cargarLotes()

                        // Si estamos en edición, una vez cargada la lista de lotes,
                        // intentamos refrescar la info del lote seleccionado.
                        if (proviene == "editar") {
                            viewModel.detallePedido.value?.lote?.let { 
                                cargarInfoLoteSeleccionado(it)
                            }
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // REFACTORIZACIÓN: Observar el ID de la escala seleccionada
                viewModel.idEscalaSeleccionada.collect { id ->
                    idEscala = id
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar el resultado de la validación integral
                viewModel.validationResult.collect { result ->
                    binding.apply {
                        if (result.isValid) {
                            txtcantidad.error = null
                            btnagregar.isEnabled = true
                            btnagregar.isClickable = true
                            btnagregar.setBackgroundResource(com.example.acae30.R.drawable.border_btnenviar)
                            Timber.d("[UI_VALIDATION] BOTÓN AGREGAR HABILITADO")
                        } else {
                            if (txtcantidad.text.toString().isNotEmpty()) {
                                txtcantidad.error = result.error
                            }
                            btnagregar.isEnabled = false
                            btnagregar.isClickable = false
                            btnagregar.setBackgroundResource(com.example.acae30.R.drawable.border_btndisable)
                            Timber.d("[UI_VALIDATION] BOTÓN AGREGAR BLOQUEADO - Motivo: ${result.error}")
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Manejar eventos de navegación y errores
                viewModel.uiEvent.collect { event ->
                    when (event) {
                        is ProductoAgregarViewModel.UIEvent.ProductoGuardado -> {
                            provieneDetallePedido(idpedido, idcliente, nombrecliente, idvisita, codigo, "visita", idapi, null)
                        }
                        is ProductoAgregarViewModel.UIEvent.Error -> {
                            funciones.mostrarAlerta(event.mensaje, this@Producto_agregar, binding.lienzo)
                        }
                        null -> {}
                    }
                    if (event != null) viewModel.resetEvents()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()

        // Actualizar el total cuando cambie el precio
        binding.spprecio.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (viewModel.esPrecioPersonalizado.value || escalasPrecioAutomatico) return

                val nuevaCadena = parent!!.getItemAtPosition(position).toString()
                val valor = nuevaCadena.substringBefore(" ").toDoubleOrNull()

                if (nuevaCadena.last() == '*') {
                    precio_iva = precioEditado
                } else {
                    precio_iva = precioFromList(valor.toString())
                }

                Totalizar(cantidad)
            }
        }

        binding.txtcantidad.setText(String.format("%.2f".format(cantidad)))

        binding.imgbtnatras.setOnClickListener {
            if(proviene == "editar"){

                provieneDetallePedido(idpedido, idcliente, nombrecliente, idvisita, codigo, "visita", idapi, null)
                // provieneDetallePedido(idpedido, idcliente, nombrecliente, idvisita, codigo, "visita", idapi, getSucursalPosition)

            }else{
                if(inventarioTiempoReal){
                    val intento = Intent(this@Producto_agregar, InventarioTiempoReal::class.java)
                    intento.putExtra("idcliente", idcliente)
                    intento.putExtra("nombrecliente", nombrecliente)
                    intento.putExtra("busqueda", true)
                    intento.putExtra("idpedido", idpedido)
                    intento.putExtra("visitaid", idvisita)
                    intento.putExtra("codigo", codigo)
                    intento.putExtra("idapi", idapi)
                    // intento.putExtra("sucursalPosition", getSucursalPosition)
                    intento.putExtra("facturaExportacion", false)
                    startActivity(intento)
                    finish()
                }else{
                    val intento = Intent(
                        this@Producto_agregar,
                        com.example.acae30.ui.inventario.Inventario::class.java
                    )
                    intento.putExtra("idcliente", idcliente)
                    intento.putExtra("nombrecliente", nombrecliente)
                    intento.putExtra("busqueda", true)
                    intento.putExtra("idpedido", idpedido)
                    intento.putExtra("visitaid", idvisita)
                    intento.putExtra("codigo", codigo)
                    intento.putExtra("idapi", idapi)
                    // intento.putExtra("sucursalPosition", getSucursalPosition)
                    intento.putExtra("facturaExportacion", false)
                    startActivity(intento)
                    finish()
                }
            }

        }

        binding.btnagregar.setOnClickListener {

            // NDelegamos la lógica de autorización al ViewModel
            if (modificarPrecio) {
                agregarProducto()
            } else {
                if (precioAutorizadoUtilizado == 1) {
                    // Si se usó un precio autorizado, confirmamos el token en el servidor antes de guardar.
                    prepararYConfirmarToken()
                } else {
                    agregarProducto()
                }
            }
        }

        binding.btneliminar.setOnClickListener {
            // Delegamos la eliminación al ViewModel
            if (idpedidodetalle != null && idpedidodetalle!! > 0) {
                viewModel.eliminarProducto(idpedidodetalle!!, idpedido)
            }
        }

        binding.spunidad.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int,
                                        id: Long) {
                val itemSeleccionado = binding.spunidad.selectedItem.toString()

                // Reiniciamos equivalencias para evitar usar datos de la unidad anterior
                equivaleUni = 0f
                equivaleFra = 0f

                when(itemSeleccionado){
                    "UNIDAD" -> {
                        unidadActual = "UNI"
                        uniEquivale = "UNI"
                        Totalizar(binding.txtcantidad.text.toString().toSafeDecimal())
                    }
                    "FRACCION" -> {
                        unidadActual = "FRA"
                        uniEquivale = "FRA"
                        Totalizar(binding.txtcantidad.text.toString().toSafeDecimal())
                    }
                    else -> {
                        unidadActual = itemSeleccionado
                        // Buscamos la equivalencia en segundo plano
                        lifecycleScope.launch(Dispatchers.IO) {
                            val unidadMedida = inventarioController.obtenerIdUnidadMedida(this@Producto_agregar, idproducto!!, unidadActual)
                            withContext(Dispatchers.Main) {
                                if(unidadMedida != null){
                                    idUnidad = unidadMedida.id ?: 0
                                    uniEquivale = unidadMedida.unidades
                                    if (uniEquivale == "UNI") {
                                        equivaleUni = unidadMedida.equivale
                                    } else {
                                        equivaleFra = unidadMedida.equivale
                                    }
                                }
                                // Validamos SOLO cuando ya tenemos los factores de conversión actualizados
                                Totalizar(binding.txtcantidad.text.toString().toSafeDecimal())
                            }
                        }
                    }
                }
                
                cargarListadoPrecios(unidadActual)
                verificarBonificados(unidadActual)
            }
        }

        binding.btneditarprecio.setOnClickListener {
            // Delegamos la consulta de autorización al ViewModel
            if(modificarPrecio){
                AlertaPrecio(this@Producto_agregar)
            }else{
                viewModel.buscarTokenAutorizacion(codEmpleado, codigoProducto)
            }
        }

        binding.txtcantidad.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {

            }
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {

            }
            override fun afterTextChanged(s: Editable) {
                val input = s.toString()
                if(input == "."){
                    binding.txtcantidad.setText("0.")
                    binding.txtcantidad.setSelection(binding.txtcantidad.text.length)
                    return
                }
                val newVal = input.toSafeDecimal()
                cantidad = newVal // Sincronizamos la variable global
                Totalizar(newVal)
            }
        })

        binding.spLotesAgregarProducto.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val lote = parent?.getItemAtPosition(position).toString()

                cargarInfoLoteSeleccionado(lote)

            }

            override fun onNothingSelected(p0: AdapterView<*>?) {
                //NADA IMPLEMNTADO
            }

        }


        CambioCantidad()
    }

    private fun cargarOpcionesGenerales(){
        this@Producto_agregar.lifecycleScope.launch {

            // Configurar visibilidad de botones
            if (idpedidodetalle!! > 0) {
                binding.btneliminar.visibility = View.VISIBLE
            } else {
                binding.btneliminar.visibility = View.GONE
            }
            runOnUiThread {
                cargarUnidadesMedida()
            }
        }
    }

    //---------------------------------------------------------------------------------
    //Configura la interfaz cuando se entra en modo edición.
    //---------------------------------------------------------------------------------
    private fun configurarModoEdicion(detalle: PedidoDetalleEntity) {
        binding.apply {
            btnagregar.text = "ACTUALIZAR PRODUCTO"
            txttituloproducto.text = "ACTUALIZAR PRODUCTO"
            btneditarprecio.visibility = View.INVISIBLE

            // Lote
            etLoteSeleccionado.setText(detalle.lote)
            // Solo intentamos cargar info del lote si la lista ya está inicializada
            if (::listadoLotes.isInitialized) {
                detalle.lote?.let { cargarInfoLoteSeleccionado(it) }
            }

            // Cantidad y Precio
            cantidad = detalle.cantidad.toFloat()
            precio_iva = detalle.precioIva.toFloat()
            precioEditado = if (detalle.precioEditado == "*") precio_iva else 0f

            txtcantidad.setText(String.format(Locale.getDefault(), "%.0f", cantidad))
            
            // REFACTORIZACIÓN: Sincronizar la unidad seleccionada en el Spinner
            val unidadGuardada = detalle.unidad?.trim() ?: "UNI"
            val displayUnit = when(unidadGuardada) {
                "UNI" -> "UNIDAD"
                "FRA", "FRAC" -> "FRACCION"
                else -> unidadGuardada
            }

            // Buscamos la posición en el adaptador y la seteamos
            val adapter = spunidad.adapter
            if (adapter != null) {
                for (i in 0 until adapter.count) {
                    if (adapter.getItem(i).toString().uppercase() == displayUnit.uppercase()) {
                        spunidad.setSelection(i)
                        unidadActual = unidadGuardada
                        break
                    }
                }
            }

            Totalizar(cantidad)
        }
    }

    //---------------------------------------
    //FUNCION PARA CARGAR LOS LOSTES EN EL SPINNER
    //---------------------------------------
    private fun cargarLotes(){
        val listaLotes = mutableListOf<String>()
        listaLotes.add("-- SELECCIONE --")

        for(item in listadoLotes){
            listaLotes.add(item.lote + " | " + item.fechaVencimiento)
        }

        val adapter = ArrayAdapter(this@Producto_agregar, R.layout.simple_spinner_item, listaLotes)
        adapter.setDropDownViewResource(R.layout.simple_spinner_dropdown_item)
        binding.spLotesAgregarProducto.adapter = adapter
    }

    //-----------------------------------------
    // FUNCION PARA OBTENER LOS DATOS DEL LOTE SELECCIONADO
    //-----------------------------------------
    private fun cargarInfoLoteSeleccionado(lote: String){
        if(lote != "-- SELECCIONE --"){
            loteSeleccionado = lote.substringBefore(" |")

            // Verificamos que la lista de lotes esté cargada antes de filtrar.
            if (::listadoLotes.isInitialized) {
                val loteEnSeleccion = listadoLotes.filter { it.lote == loteSeleccionado }
                for(item in loteEnSeleccion){
                    fechaVencimientoLote = item.fechaVencimiento
                    idLoteSeleccionado = item.id
                    unidadesLote = item.unidades
                    fraccionesLote = item.fracciones
                }
            }
        }else{
            loteSeleccionado = null
            fechaVencimientoLote = null
            idLoteSeleccionado = null
            unidadesLote = 0f
            fraccionesLote = 0f
        }

        // Actualizamos el stock en el ViewModel enviando los valores del lote.
        datosProducto?.let {
            viewModel.actualizarStock(it, unidadesLote, fraccionesLote)
        }
    }

    //FUNCION PARA OBTENER LA BONIFICACION POR PRODUCTO O CLIENTE
    private fun verificarBonificados(unidad: String){
        // Blindaje: Si los datos del producto no se han cargado, no podemos calcular bonificación
        val p = datosProducto ?: return

        //OBTENIENDO LA BONIFICACION PERSONALIZADA POR CLIENTE
        val clienteBonificado = clientesController.obtenerBonificacionCliente(idcliente!!,
            idproducto!!,this@Producto_agregar)

        bonificacion = when(tipoBonificacion){

            "T" -> {
                if(clienteBonificado > 0) clienteBonificado else p.Bonificado ?: 0f
            }

            "BC" -> {
                if(unidad == "UNI") clienteBonificado else 0f
            }

            "BP" -> {
                if(unidad == "UNI") p.Bonificado ?: 0f else 0f
            }

            else -> {
                0f
            }

        }

    }

    private fun cargarUnidadesMedida(){
        this@Producto_agregar.lifecycleScope.launch {
            try {
                val hojaCarga = preferencias!!.getBoolean("Hoja_carga_inventario_app", false)
                val unidades = inventarioController.listadoUnidadesMedidaProductoById(this@Producto_agregar, idproducto!!, hojaCarga)
                val adapter = ArrayAdapter<String>(this@Producto_agregar, R.layout.simple_spinner_dropdown_item)

                adapter.addAll(unidades)
                binding.spunidad.adapter = adapter

                // REFACTORIZACIÓN: Si estamos en modo edición, forzamos la selección de la unidad 
                // una vez que el adaptador se ha cargado completamente.
                if (proviene == "editar") {
                    viewModel.detallePedido.value?.let { configurarModoEdicion(it) }
                }

            } catch (e:Exception){
                Timber.e(e, "[PRODUCTO_AGREGAR] ERROR AL CARGAR LAS UNIDADES DE MEDIDA")
            }
        }
    }

    private fun cargarListadoPrecios(unidadMedida : String){
        this@Producto_agregar.lifecycleScope.launch {
            val p = viewModel.producto.value ?: return@launch
            listPrecios = inventarioController.obtenerEscalaPrecios(this@Producto_agregar, idproducto!!, false, unidadMedida)
            val precioss = ArrayList<String>()

            val tipoFiscalProd = p.TipoFiscal?.trim()?.uppercase() ?: "G"
            val esNoSujeto = (tipoFiscalProd in listOf("NS", "NO SUJETO") || tipoFiscalProd.contains("NO SUJETO"))
            val esExento = !esNoSujeto && (viewModel.esClienteExento.value || tipoFiscalProd in listOf("E", "EXENTO", "EXENTA") || tipoFiscalProd.contains("EXENT"))

            // Usamos el estado del ViewModel para evitar consultas SQL manuales.
            val detalle = viewModel.detallePedido.value
            if(proviene == "editar" && detalle != null){
                val precioSeleccionado = detalle.precioIva
                precioss.add("${String.format("%.${decPrecios}f", precioSeleccionado)}")
            }

            //-----------------------
            //Agregado el precio asignado en la ficha del producto para las unidades
            //-----------------------
            if(unidadMedida == "UNI" && p != null){
                val precioBase = if (esExento) (p.Precio ?: 0f) else (p.Precio_iva ?: 0f)
                precioss.add("${String.format("%.${decPrecios}f", precioBase)}") 
            }

            //------------------------
            //Agregando el precio asignado en la ficha del producto para las fracciones.
            //------------------------
            if(unidadMedida == "FRA" && p != null){
                val precioBaseFra = if (esExento) (p.Precio_u ?: 0f) else (p.Precio_u_iva ?: 0f)
                precioss.add("${String.format("%.${decPrecios}f", precioBaseFra)}") 
            }

            listPrecios!!.forEach {
                val unidad_cantidad = " (" + "${String.format("%.0f", it.Cantidad)}" + " ${it.Unidad} )"
                val precioEscala = if (esExento) (it.Precio ?: 0f) else (it.Precio_iva ?: 0f)
                precioss.add("${String.format("%.${decPrecios}f", precioEscala)}" + " ${it.Nombre}" + unidad_cantidad)
            }

            val adapterPrecios = ArrayAdapter(this@Producto_agregar, R.layout.simple_spinner_item, precioss)
            adapterPrecios.setDropDownViewResource(com.example.acae30.R.layout.support_simple_spinner_dropdown_item)
            binding.spprecio.adapter = adapterPrecios

            if(proviene != "editar"){
                val totalIndices = binding.spprecio.adapter?.count ?: 0
                if(mostrarPrecioApp in 0 until totalIndices){
                    binding.spprecio.setSelection(mostrarPrecioApp, true)
                }else{
                    binding.spprecio.setSelection(0, true)
                }
            }
        }
    }

    private fun obtenerPrecioEscalaAutomatico(cantidad: Float): Float {
        val p = viewModel.producto.value ?: return precio_iva
        val esExento = viewModel.esClienteExento.value || (p.TipoFiscal?.trim()?.uppercase() in listOf("EXENTO", "E"))

        val escalasMedida = listPrecios?.filter {
            val itUnidad = it.Unidad?.trim()?.uppercase() ?: "UNI"
            itUnidad == unidadActual || (itUnidad.isEmpty() && unidadActual == "UNI")
        } ?: emptyList()

        val escalaCoincidente = escalasMedida
            .filter { (it.Cantidad ?: 0f) > 0f && (it.Cantidad ?: 0f) <= cantidad }
            .maxByOrNull { it.Cantidad ?: 0f }

        return if (escalaCoincidente != null) {
            if (esExento) (escalaCoincidente.Precio ?: 0f) else (escalaCoincidente.Precio_iva ?: 0f)
        } else {
            if (unidadActual == "FRA") {
                if (esExento) (p.Precio_u ?: 0f) else (p.Precio_u_iva ?: 0f)
            } else {
                if (esExento) (p.Precio ?: 0f) else (p.Precio_iva ?: 0f)
            }
        }
    }

    private fun Totalizar(cantidad: Float) {
        // No realizar cálculos si los datos aún no están listos
        if (idcliente == null || idcliente == 0 || idproducto == null || idproducto == 0) return

        var precioUi = precio_iva
        if (escalasPrecioAutomatico && !viewModel.esPrecioPersonalizado.value && proviene != "editar") {
            val precioAuto = obtenerPrecioEscalaAutomatico(cantidad)
            if (precioAuto > 0f) {
                precio_iva = precioAuto
                precioUi = precioAuto
            }
            binding.apply {
                tvPrecioPersonalizado.visibility = View.VISIBLE
                spprecio.visibility = View.GONE
                btneditarprecio.visibility = View.GONE
                tvPrecioPersonalizado.text = String.format(Locale.getDefault(), "%.${decPrecios}f", precio_iva)
            }
        }

        // Delegamos el cálculo y la validación al ViewModel.
        val (base, factor) = when(unidadActual) {
            "UNI" -> "UNI" to 1f
            "FRA" -> "FRA" to 1f
            else -> {
                if (equivaleUni > 0f) "UNI" to equivaleUni
                else if (equivaleFra > 0f) "FRA" to equivaleFra
                else "UNI" to 1f
            }
        }

        // Aseguramos que sinExistencias se pase correctamente para que el
        // ViewModel siempre tenga los parámetros de validación frescos.
        viewModel.recalcularValores(
            idCliente = idcliente!!,
            idProducto = idproducto!!,
            cantidad = cantidad,
            unidad = unidadActual,
            unidadBase = base,
            factorEquivalencia = factor,
            tipoBonif = tipoBonificacion,
            precioSeleccionadoUi = precioUi,
            sinExistencias = sinExistencias
        )
    }

    //---------------------------------------
    //Funcion utilitaria para utilizar '.' al inicio de la cantidad
    //12-03-2026
    //---------------------------------------
    private fun String.toSafeDecimal(): Float {
        val value = this.trim()
        if (value.isEmpty() || value == ".") return 0f
        
        return try {
            val formattedValue = if (value.startsWith(".")) "0$value" else value
            formattedValue.toFloat()
        } catch (e: Exception) {
            0f
        }
    }

    // MODIFICACION PARA LA PAPELERIA DM
    // EDITAR CANTIDAD DE PRODUCTO SIN BORRAR
    // 23-08-2022
    private fun CambioCantidad() {
        binding.txtcantidad.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                val currentText = binding.txtcantidad.text.toString()
                if (currentText == "0" || currentText == "0.00") {
                    binding.txtcantidad.setText("")
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
    }

    //FUNCION PARA VALIDAD SI EL INGRESO ES NUMERICO DECIMAL
    private fun isNumeric(cadena: String): Boolean {
        return try {
            cadena.toFloat()
            return true
        } catch (nfe: NumberFormatException) {
            return false
        }
    }

    //MODIFICADA LA CANTIDAD DE DECIMALES A 4
    //MODIFICADA 08/01/2024
    private fun precioFromList(cadena: String): Float {
        var nuevoValor = 0.toFloat()

        if (isNumeric(cadena)) {
            nuevoValor = cadena.toFloat()
        } else {
            listPrecios!!.forEach {
                var valorPrecio = "${String.format("%.${decPrecios}f".format(it.Precio_iva) )}"
                var unidad_cantidad = ""
                if (it.Cantidad!! > 0.toFloat()) {
                    unidad_cantidad = " (" + "${String.format("%.2f".format(it.Cantidad) )}" + ")"

                }
                if (cadena == valorPrecio + " ${it.Nombre}" + unidad_cantidad) {
                    nuevoValor = valorPrecio.toFloat()
                }
            }
        }

        return nuevoValor
    } // Busca en la lista de precios y retorna el precio que se ha encontrado

    //MODIFICADA LA CANTIDAD DE DECIMALES A 4
    private fun AlertaPrecio(contexto: Producto_agregar) {
        val dialogo = Dialog(this)
        dialogo.setContentView(com.example.acae30.R.layout.alerta_precio)
        var nuevoprecio = dialogo.findViewById<EditText>(com.example.acae30.R.id.nuevoprecio)
        nuevoprecio.isEnabled = true

        var cadena_precio = binding.spprecio.selectedItem.toString()

        var nuevo_precio = 0.toFloat()

        if (cadena_precio.last() == '*') {
            nuevo_precio =
                cadena_precio.replace(cadena_precio.substring(cadena_precio.length - 1), "")
                    .toFloat()
        } else {
            nuevo_precio = precioFromList(cadena_precio)
        }

        if(!modificarPrecio){
            nuevoprecio.isEnabled = false
            nuevoprecio!!.setText("${String.format("%.${decPrecios}f".format(precioAutorizado) )}")
        }

        // Actualizar el total cuando cambie la cantidad
        nuevoprecio.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {

            }
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {

            }
            override fun afterTextChanged(s: Editable) {
                val nuevaCantidad = s.toString()
                if (nuevaCantidad == "") {
                    nuevoprecio.error = "Campo no puede quedar Vacio"
                }
            }
        })

        // Validar los decimales
        nuevoprecio.filters = arrayOf<InputFilter>(object : InputFilter {
            var decimalFormatSymbols: DecimalFormatSymbols = DecimalFormatSymbols()
            override fun filter(
                source: CharSequence,
                start: Int,
                end: Int,
                dest: Spanned,
                dstart: Int,
                dend: Int
            ): CharSequence {
                val indexPoint: Int =
                    dest.toString().indexOf(decimalFormatSymbols.decimalSeparator)
                if (indexPoint == -1) return source
                val decimals = dend - (indexPoint + 1)
                return if (decimals < 4) source else "" //MODIFICADA LA CANTIDAD DE DECIMALES
            }
        })

        // Acccion de click al agregar precio
        dialogo.findViewById<Button>(com.example.acae30.R.id.btnguardarnuevoprecio).setOnClickListener {
            //VARIABLE PARA DETERMINAR SI EL PRECIO ES MODIFICADO O NO
            precioAutorizadoUtilizado = if(!modificarPrecio) 1 else 0

            try {
                val unidad = binding.spunidad.selectedItem.toString()

                binding.spprecio.adapter = null

                // Agregar precios a lista

                val precioss = ArrayList<String>()

                // Agregamos el nuevo precio a la lista
                var valorNuevoPrecio = nuevoprecio.text.toString()

                if (valorNuevoPrecio == "" || valorNuevoPrecio == null) {
                    precioss.add("${String.format("%.${decPrecios}f".format(0.toFloat()) )}" + "*")
                    precioEditado = 0.toFloat()
                } else {
                    precioss.add("${String.format("%.${decPrecios}f".format(valorNuevoPrecio.toFloat()) )}" + "*")
                    precioEditado = valorNuevoPrecio.toFloat()
                }

                if (listPrecios!!.size > 0) {
                    if (unidad == "UNIDAD") {
                        precioss.add("${String.format("%.${decPrecios}f".format(datosProducto!!.Precio_iva) )}")
                        listPrecios!!.forEach {
                            if (it.Unidad == "UNI" || it.Unidad == "") {
                                var unidad_cantidad = ""
                                if (it.Cantidad!! > 0.toFloat()) {
                                    unidad_cantidad =
                                        " (" + "${String.format("%.2f".format(it.Cantidad) )}" + ")"
                                }
                                precioss.add(
                                    "${
                                        String.format(
                                            "%.${decPrecios}f".format(it.Precio_iva)
                                        )
                                    }" + " ${it.Nombre}" + unidad_cantidad
                                )

                            }
                        }
                    }

                    if (unidad == "FRACCIÓN") {
                        listPrecios!!.forEach {
                            if (it.Unidad == "FRA") {
                                var unidad_cantidad = ""
                                if (it.Cantidad!! > 0.toFloat()) {
                                    unidad_cantidad =
                                        " (" + "${String.format("%.2f".format(it.Cantidad) )}" + ")"
                                }
                                precioss.add(
                                    "${
                                        String.format(
                                            "%.${decPrecios}f".format(it.Precio_iva)
                                        )
                                    }" + " ${it.Nombre}" + unidad_cantidad
                                )
                            }
                        }
                    }

                }

                // Consultar inventario precios

                var adapterPrecios = ArrayAdapter(
                    contexto,
                    R.layout.simple_spinner_item,
                    precioss
                )
                adapterPrecios.setDropDownViewResource(com.example.acae30.R.layout.support_simple_spinner_dropdown_item)
                binding.spprecio.adapter = adapterPrecios

                dialogo.dismiss()
            } catch (e: Exception) {
                dialogo.dismiss()
                val alert: Snackbar = Snackbar.make(
                    binding.lienzo,
                    e.message.toString(),
                    Snackbar.LENGTH_LONG
                )
                alert.view.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this@Producto_agregar, com.example.acae30.R.color.moderado))
                alert.show()
            }

        }//boton eliminar

        dialogo.show()

    } //muestra la alerta para agregar precio

    //---------------------------------------------------------------------------------
    // CÓDIGO NUEVO: Función auxiliar para construir el objeto PedidoDetalleEntity
    // aplicando las reglas fiscales para Gravado (G), Exento (E) y No Sujeto (NS)
    //---------------------------------------------------------------------------------
    private fun crearPedidoDetalleEntity(): PedidoDetalleEntity {
        val bonificados = binding.txtBonificados.text.toString().toIntOrNull() ?: 0
        val cantVal = binding.txtcantidad.text.toString().toSafeDecimal().toDouble()
        val precioIvaVal = viewModel.precioFinal.value.toDouble()
        val totalIvaCalculado = cantVal * precioIvaVal

        // Determinar el tipo fiscal efectivo considerando la categoría del cliente (Prioridad absoluta para No Sujeto)
        val esClienteExento = viewModel.esClienteExento.value
        val pInfo = datosProducto ?: viewModel.producto.value
        val tipoFiscalProd = pInfo?.TipoFiscal?.trim()?.uppercase() ?: "G"
        val esNoSujeto = (tipoFiscalProd in listOf("NS", "NO SUJETO") || tipoFiscalProd.contains("NO SUJETO"))
        
        val tipoFiscalEfectivo = if (esNoSujeto) {
            "NS"
        } else if (esClienteExento || tipoFiscalProd in listOf("E", "EXENTO") || tipoFiscalProd.contains("EXENT")) {
            "E"
        } else {
            "G"
        }

        // Para productos Exentos ("E") o No Sujetos ("NS"), el precio sin IVA NO se divide entre 1.13
        val precioSinIva = if (tipoFiscalEfectivo == "E" || tipoFiscalEfectivo == "NS") {
            precioIvaVal
        } else {
            (precioIvaVal / 1.13)
        }

        val totalSinIva = if (tipoFiscalEfectivo == "E" || tipoFiscalEfectivo == "NS") {
            totalIvaCalculado
        } else {
            (totalIvaCalculado / 1.13)
        }

        return PedidoDetalleEntity(
            id = idpedidodetalle ?: 0,
            idPedido = idpedido,
            idProducto = idproducto!!,
            descripcion = binding.txtdescripcion.text.toString(),
            cantidad = cantVal,
            unidad = unidadActual,
            idUnidad = idUnidad,
            precio = precioSinIva,
            precioIva = precioIvaVal,
            total = totalSinIva,
            totalIva = totalIvaCalculado,
            precioOferta = 0.0,
            bonificado = bonificados,
            descuento = 0.0,
            precioEditado = if (precioEditado > 0) "*" else "",
            idInventarioPrecios = idEscala,
            codigoBarra = pInfo?.codigo_de_barra ?: datosProducto?.codigo_de_barra ?: "",
            equivaleUni = equivaleUni.toDouble(),
            equivaleFra = equivaleFra.toDouble(),
            uniEquivale = uniEquivale,
            comentario = 0,
            tipo = if ((pInfo?.Tipo ?: datosProducto?.Tipo)?.trim() == "Producto") "PRD" else "SVC",
            metodoGestion = pInfo?.MetodoGestion ?: datosProducto?.MetodoGestion ?: "NINGUNO",
            tipoFiscal = tipoFiscalEfectivo,
            idLote = idLoteSeleccionado,
            lote = loteSeleccionado,
            fechaVencimiento = fechaVencimientoLote,
            ordenDespacho = 0
        )
    }

    //---------------------------------------------------------------------------------
    // Función de integridad que verifica que Total_iva == Cantidad * Precio_iva
    //---------------------------------------------------------------------------------
    private fun validarIntegridadDetalle(detalle: PedidoDetalleEntity): Boolean {
        val esperadoTotalIva = detalle.cantidad * detalle.precioIva
        val diferencia = abs(detalle.totalIva - esperadoTotalIva)
        if (diferencia > 0.01) {
            Timber.e("[PRODUCTO_AGREGAR] Inconsistencia detectada en el cálculo del detalle: totalIva=${detalle.totalIva} != esperado=$esperadoTotalIva")
            Toast.makeText(
                this, 
                "ERROR DE INTEGRIDAD: El total ($${String.format(Locale.US, "%.2f", detalle.totalIva)}) no coincide con Cantidad * Precio ($${String.format(Locale.US, "%.2f", esperadoTotalIva)})", 
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        return true
    }

    //---------------------------------------------------------------------------------
    // Prepara el objeto de detalle del pedido y solicita la confirmación del token al ViewModel.
    //---------------------------------------------------------------------------------
    private fun prepararYConfirmarToken() {
        val detalle = crearPedidoDetalleEntity()
        if (!validarIntegridadDetalle(detalle)) return
        Timber.d("[PRODUCTO_AGREGAR] GUARDANDO CON TOKEN - Precio: ${detalle.precioIva} | Total: ${detalle.totalIva}")
        viewModel.confirmarTokenYGuardar(codEmpleado, codigoProducto, detalle, sinExistencias)
    }

    private fun agregarProducto() {
        val detalle = crearPedidoDetalleEntity()
        if (!validarIntegridadDetalle(detalle)) return
        Timber.d("[PRODUCTO_AGREGAR] GUARDANDO PRODUCTO - Precio: ${detalle.precioIva} | Total: ${detalle.totalIva}")
        viewModel.guardarProducto(detalle, sinExistencias)
    }

    //FUNCION PARA REGRESAR AL DETALLE DEL PEDIDO
    private fun provieneDetallePedido(idpedido: Int, idcliente: Int?, nombrecliente: String?, idvisita: Int, codigo: String, visita: String,
        idapi: Int,
        sucursalPosition: Int?
    ) {
        val intento = Intent(this@Producto_agregar, Detallepedido::class.java)
        intento.putExtra("idpedido", idpedido)
        intento.putExtra("idcliente", idcliente)
        intento.putExtra("nombrecliente", nombrecliente)
        intento.putExtra("visitaid", idvisita)
        intento.putExtra("codigo", codigo)
        intento.putExtra("from", visita)
        intento.putExtra("idapi", idapi)
        //intento.putExtra("sucursalPosition", sucursalPosition)
        intento.putExtra("facturaExportacion",false)
        startActivity(intento)
        finish()
    }
}