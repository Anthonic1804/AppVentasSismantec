package com.example.acae30.controllers

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.view.View
import android.widget.Toast
import com.example.acae30.Funciones
import com.example.acae30.data.local.models.Inventario
import com.example.acae30.modelos.InventarioPrecios
import com.example.acae30.modelos.JSONmodels.HojaCargaJSON
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Reader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import androidx.core.content.edit
import com.example.acae30.AlertDialogo
import com.example.acae30.data.local.dao.InventarioDao
import com.example.acae30.data.local.entity.InventarioEntity
import com.example.acae30.data.local.entity.InventarioLotesEntity
import com.example.acae30.data.local.entity.InventarioPreciosEntity
import com.example.acae30.data.local.entity.InventarioUnidadesEntity
import com.example.acae30.Inicio
import com.example.acae30.data.remote.api.retrofit.RetrofitCliente
import com.example.acae30.Utilidades.AgregarHeaders
import com.example.acae30.Utilidades.ConsumirEndpoint
import com.example.acae30.Utilidades.CrearSslNoSeguro
import com.example.acae30.data.local.appDatabase.AppDatabase
import com.example.acae30.data.remote.api.inventario.InventarioApi
import com.example.acae30.modelos.InventarioLotesModel
import com.example.acae30.data.local.models.UnidadMedidaModelo
import timber.log.Timber
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection

class InventarioController {

    private var funciones = Funciones()
    private var hojaController = HojaCargaController()
    private lateinit var preferences: SharedPreferences
    private var instancia = "CONFIG_SERVIDOR"
    private var utilidades = CrearSslNoSeguro()
    private val agregarHeaders = AgregarHeaders()
    private val consumirEndpoint = ConsumirEndpoint()

    private lateinit var base : AppDatabase
    private lateinit var servidor : String
    private lateinit var inventarioDao : InventarioDao
    private val BLOQUE : Int = 300

    private fun iniciarlizarVariables(context: Context){
        base = AppDatabase.getInstance(context)
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        servidor = funciones.getServidor(preferences.getString("ip", ""), preferences.getInt("puerto", 0).toString(), context)

    }

    //FUNCION PARA OBTENER INFORMACION DEL PRODUCTO POR ID
    suspend fun obtenerInformacionProductoPorId(context: Context ,idInventario: Int): Inventario?{
        /*val base = funciones.obtenerInstancia(context).openHelper.readableDatabase
        var datos: Inventario? = null
        try {
            val consulta = "SELECT * FROM inventario WHERE Id=$idInventario"
            val cursor = base.query(consulta)
            cursor.use {
                if (cursor.count > 0) {
                    cursor.moveToFirst()
                    if(facExpo){
                        //FACTURA DE EXPORTACION ACTIVA
                        datos = Inventario(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(3),
                            cursor.getString(4),
                            cursor.getString(5),
                            cursor.getFloat(6),
                            cursor.getString(7),
                            cursor.getFloat(12),
                            cursor.getFloat(8),
                            cursor.getFloat(9),
                            cursor.getFloat(17),
                            cursor.getFloat(14)/1.13f,
                            cursor.getFloat(15)/1.13f,
                            cursor.getFloat(16),
                            cursor.getString(27),
                            cursor.getFloat(18),
                            cursor.getFloat(13),
                            cursor.getString(2),
                            cursor.getString(29),
                            cursor.getInt(30),
                            cursor.getInt(32),
                            cursor.getInt(34),
                            cursor.getInt(36),
                            cursor.getInt(38),
                            cursor.getInt(40),
                            cursor.getInt(42),
                            cursor.getString(44),
                            cursor.getString(45)
                        )
                    }else{
                        datos = Inventario(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(3),
                            cursor.getString(4),
                            cursor.getString(5),
                            cursor.getFloat(6),
                            cursor.getString(7),
                            cursor.getFloat(12),
                            cursor.getFloat(8),
                            cursor.getFloat(9),
                            cursor.getFloat(17),
                            cursor.getFloat(14),
                            cursor.getFloat(15),
                            cursor.getFloat(16),
                            cursor.getString(27),
                            cursor.getFloat(18),
                            cursor.getFloat(13),
                            cursor.getString(2),
                            cursor.getString(29),
                            cursor.getInt(30),
                            cursor.getInt(32),
                            cursor.getInt(34),
                            cursor.getInt(36),
                            cursor.getInt(38),
                            cursor.getInt(40),
                            cursor.getInt(42),
                            cursor.getString(44),
                            cursor.getString(45)
                        )
                    }
                }
            }
        }catch (e:Exception){
            println("ERROR: DETALLE DEL PRODUCTO -> ${e.message}")
        }
        return datos*/

        iniciarlizarVariables(context)
        inventarioDao = base.inventarioDao()

        return try {
            inventarioDao.obtenerInformacionProductoPorId(idInventario)
        }catch (e: Exception){
            Timber.e(e,"[INVENTARIO_CONTROLLER] ERROR AL OBTENER LA INFORMACION DEL PRODUCTO EN INVENTARIO")
        } as Inventario?

    }

    //FUNCION PARA OBTENER LAS ESCALAS DE PRECIO POR PRODUCTO
    fun obtenerEscalaPrecios(context: Context, idInventario: Int, facExpo: Boolean, unidadMedida: String): ArrayList<InventarioPrecios>{
        val base = funciones.obtenerInstancia(context).openHelper.readableDatabase
        val listaEscalas = ArrayList<InventarioPrecios>()

        try {
            val consulta = "SELECT * FROM Inventario_precios WHERE id_inventario = '$idInventario' AND unidad='${unidadMedida.trim()}'"
            val cursor = base.query(consulta)
            cursor.use {
                if (cursor.count > 0) {
                    cursor.moveToFirst()

                    if(facExpo){
                        //ACTIVANDO FACTURA DE EXPORTACION
                        do {
                            val escalas = InventarioPrecios(
                                cursor.getInt(0),
                                cursor.getInt(1),
                                cursor.getString(2),
                                cursor.getString(3),
                                cursor.getString(4),
                                cursor.getFloat(5),
                                cursor.getString(6),
                                cursor.getFloat(7),
                                cursor.getFloat(8),
                                cursor.getFloat(9)/1.13f,
                                cursor.getFloat(9),
                                cursor.getInt(11)
                            )
                            listaEscalas.add(escalas)
                        } while (cursor.moveToNext())
                    }else{
                        //SIN FACTURA DE EXPORTACION
                        do {
                            val escalas = InventarioPrecios(
                                cursor.getInt(0),
                                cursor.getInt(1),
                                cursor.getString(2),
                                cursor.getString(3),
                                cursor.getString(4),
                                cursor.getFloat(5),
                                cursor.getString(6),
                                cursor.getFloat(7),
                                cursor.getFloat(8),
                                cursor.getFloat(9),
                                cursor.getFloat(10),
                                cursor.getInt(11)
                            )
                            listaEscalas.add(escalas)
                        } while (cursor.moveToNext())
                    }
                }
            }
        }catch (e:Exception){
            println("ERROR: OBTENER ESCALAS DE PRECIOS -> ${e.message}")
        }
        return listaEscalas
    }

    //FUNCION PARA OBTENER LA INFORMACION DEL PRODUCTO POR CODIGO O POR NOMBRE
    fun obtenerInformacionProductoPorString(context: Context, busqueda: String, vista:String): ArrayList<Inventario>{
        val base = funciones.obtenerInstancia(context).openHelper.readableDatabase
        val lista = ArrayList<Inventario>()

        val query: String = when (vista) {
            "devolucion" -> {
                if (busqueda.isNotEmpty()) {
                    """
            SELECT * FROM inventario 
            WHERE Existencia > 0 
              AND (Descripcion LIKE '%' || ? || '%' OR Codigo LIKE '%' || ? || '%')
            """
                } else {
                    "SELECT * FROM inventario WHERE Existencia > 0 LIMIT 60"
                }
            }
            else -> {
                if (busqueda.isNotEmpty()) {
                    """
            SELECT * FROM inventario 
            WHERE Descripcion LIKE '%' || ? || '%' OR Codigo LIKE '%' || ? || '%'
            """
                } else {
                    "SELECT * FROM inventario LIMIT 60"
                }
            }
        }


        try {
            val cursor = if (busqueda.isNotEmpty()) {
                base.query(query, arrayOf(busqueda, busqueda))
            } else {
                base.query(query)
            }
            cursor.use {
                if (cursor.count > 0) {
                    cursor.moveToFirst()
                    do {
                        val arreglo = Inventario(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(3),
                            cursor.getString(4),
                            cursor.getString(5),
                            cursor.getFloat(6),
                            cursor.getString(7),
                            cursor.getFloat(12),
                            cursor.getFloat(8),
                            cursor.getFloat(9),
                            cursor.getFloat(17),
                            cursor.getFloat(14),
                            cursor.getFloat(15),
                            cursor.getFloat(16),
                            cursor.getString(27),
                            cursor.getFloat(18),
                            cursor.getFloat(13),
                            cursor.getString(2),
                            cursor.getString(29),
                            cursor.getInt(30),
                            cursor.getInt(32),
                            cursor.getInt(34),
                            cursor.getInt(36),
                            cursor.getInt(38),
                            cursor.getInt(40),
                            cursor.getInt(42),
                            cursor.getString(44),
                            cursor.getString(45)
                        )
                        lista.add(arreglo)
                    } while (cursor.moveToNext())
                    //cursor.close()
                }
            }
        }catch (e:Exception){
            println("ERROR AL REALIZAR LA BUSQUEDA EN INVENTARIO 1 -> ${e.message}")
        }
        return lista
    }

    //FUNCION PARA OBTENER LA FECHA DEL INVENTARIO
    fun obtenerFechaInventario(context: Context){
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val base = funciones.obtenerInstancia(context).openHelper.readableDatabase
        try {
            var fechaInventario: String = "NULL"
            val consulta = base.query("SELECT Fecha_inventario FROM inventario LIMIT 1")
            consulta.use {
                if(consulta.count > 0){
                    consulta.moveToFirst()
                    fechaInventario = consulta.getString(0).toString()
                }
            }
            preferences.edit {
                putString("fechaInventario", fechaInventario)
            }
        }catch (e:Exception){
            print("ERROR: ${e.message}")
        }
    }

    //FUNCION PARA ALMACENAR LOS PRECIOS EN LA BASE DE DATOS
    private fun saveInventarioPreciosDatabase(json: JSONArray, context: Context) {
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try {
            bd.beginTransaction()
            for (i in 0 until json.length()) {
                val dato = json.getJSONObject(i)
                val data = ContentValues()
                data.put("Id", dato.getInt("id"))
                data.put(
                    "id_inventario",
                    funciones.validateJsonIsnullString(dato, "id_inventario")
                )
                data.put(
                    "Codigo_producto",
                    funciones.validateJsonIsnullString(dato, "codigo_producto")
                )
                data.put(
                    "Id_inventario_unidad",
                    funciones.validateJsonIsNullInt(dato, "id_inventario_unidad")
                )
                data.put("Unidad", funciones.validateJsonIsnullString(dato, "unidad"))
                data.put("Nombre", funciones.validateJsonIsnullString(dato, "nombre"))
                data.put("Terminos", funciones.validateJsonIsnullString(dato, "terminos"))
                data.put("Plazo", funciones.validateJsonIsNullFloat(dato, "Plazo"))
                data.put("cantidad", funciones.validateJsonIsNullFloat(dato, "cantidad"))
                data.put("porcentaje", funciones.validateJsonIsNullFloat(dato, "porcentaje"))
                data.put("precio", funciones.validateJsonIsNullFloat(dato, "precio"))
                data.put("precio_iva", funciones.validateJsonIsNullFloat(dato, "precio_iva"))

                bd.insert("inventario_precios", SQLiteDatabase.CONFLICT_REPLACE, data)
            }
            bd.setTransactionSuccessful()
        } catch (e: Exception) {
            throw Exception(e.message)
        } finally {
            bd.endTransaction()
        }
    }

    //FUNCIONES PARA HOJA DE CARGA
    //FUNCION PARA OBTENER EL INVENTARIO DESDE LA HOJA DE CARGA DE ESCARRSA
    suspend fun obtenerInventarioHojaCarga(esRecarga: Boolean, numeroHoja: Int, id_vendedor: Int, context: Context) : Int {

        var hojaRegistrada: Int = 0
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val servidor = funciones.getServidor(preferences.getString("ip", ""), preferences.getInt("puerto", 0).toString(), context)
        val multiplesHojaDeCarga = preferences.getBoolean("multiplesHojaDeCarga", false)

        //OBTENIENDO FECHA
        val fecha = funciones.obtenerFecha()

        try {
            val datos = HojaCargaJSON(0, numeroHoja, id_vendedor, fecha!!)
            val objecto = Gson().toJson(datos)

            //println("OBJETO DE HOJA DE CARGA: -> " + objecto)

            //val ruta: String = servidor + "inventario/hojacarga"

            val ruta : String = if(!esRecarga){
                servidor + "inventario/hojacarga"
            }else{
                if(!multiplesHojaDeCarga){
                    servidor + "inventario/hojacarga"
                }else{
                    servidor + "inventario/recargasMultiplesHojas/$fecha/$id_vendedor"
                }
            }

            val url = URL(ruta)

            val sslContext = utilidades.crearSslInseguro()

            with(withContext(Dispatchers.IO) {
                url.openConnection()
            } as HttpURLConnection) {

                if(this is HttpsURLConnection){
                    sslSocketFactory = sslContext.socketFactory
                    hostnameVerifier = HostnameVerifier{_, _ -> true}
                }

                try {
                    connectTimeout = 20000
                    setRequestProperty(
                        "Content-Type",
                        "application/json;charset=utf-8"
                    )

                    //requestMethod = "POST"
                    requestMethod = if(!esRecarga){ "POST" }
                    else{
                        if(!multiplesHojaDeCarga){ "POST" }
                        else{ "GET" }
                    }

                    if(requestMethod.contains("POST")){
                        val or = OutputStreamWriter(outputStream, StandardCharsets.UTF_8)
                        or.write(objecto) //SE ESCRIBE EL OBJ JSON
                        or.flush() //SE ENVIA EL OBJ JSON
                    }
                    when (responseCode) {
                        200 -> {
                            BufferedReader(InputStreamReader(inputStream) as Reader?).use {
                                try {
                                    val respuesta = StringBuffer()
                                    var inpuline = it.readLine()
                                    while (inpuline != null) {
                                        respuesta.append(inpuline)
                                        inpuline = it.readLine()
                                    }
                                    it.close()
                                    val res = JSONArray(respuesta.toString())
                                    if (res.length() > 0) {

                                        if(!esRecarga){
                                            //LIMPIANDO INVENTARIO
                                            limpiarInventarioHojaCarga(context)

                                            //INSERTANDO INFORMACION EN TABLA DE INVENTARIO Y PRIMERA HOJA DE CARGA
                                            //ALMACENANDO INVENTARIO NUEVO
                                            almacenarInventarioHojaCargaSQLite(res, context, numeroHoja,false)

                                            hojaRegistrada = 1
                                        }else{
                                            val productosActualizados = hojaController.compararActualizarInventarioYHojaDeCarga(context, res)
                                            if(productosActualizados > 0){
                                                withContext(Dispatchers.Main){
                                                    Toast.makeText(context, "RECARGAR OBTENIDAS CORRECTAMENTE", Toast.LENGTH_SHORT)
                                                        .show()


                                                    val intent = Intent(context, Inicio::class.java).apply {
                                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                    }
                                                    context.startActivity(intent)
                                                    if(context is Activity){
                                                        context.finish()
                                                    }

                                                }
                                            }else{
                                                withContext(Dispatchers.Main){
                                                    Toast.makeText(context, "NO HAY RECARGAS PARA SU HOJA", Toast.LENGTH_SHORT)
                                                        .show()
                                                }
                                            }
                                        }
                                    } else {
                                        //println("ERROR: ERROR NO SE ENCONTRARON DATOS PARA ALMACENAR 222222")
                                        withContext(Dispatchers.Main){
                                            funciones.mensaje(context, "ERROR: NO SE ENCONTRO LA HOJA DE CARGA")
                                        }
                                        hojaRegistrada = 0
                                    }
                                } catch (e: Exception) {
                                    throw Exception(e.message)
                                    hojaRegistrada = 0
                                }
                            }
                        }
                        404 -> {
                            println("ERROR: NO SE ENCONTRO LA HOJA DE CARGA")
                            hojaRegistrada = 0
                        }
                        else -> {
                            println("ERROR: NO SE LOGRO CONECTAR CON EL SERVIDOR")
                            hojaRegistrada = 0
                        }
                    }
                } catch (e: Exception) {
                    println("ERROR: " + e.message)
                    hojaRegistrada = 0
                }
            }
        } catch (e: Exception) {
            println("ERROR EN LA CONEXION CON EL SERVIDOR -> " + e.message)
            hojaRegistrada = 0
        }
        return hojaRegistrada
    }

    //FUNCION PARA ALMACENAR EL INVENTARIO EN SQLITE
    private fun almacenarInventarioHojaCargaSQLite(json: JSONArray, context: Context, numeroHojaCarga:Int, esRecarga: Boolean) {
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase

        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)

        var idHojaCarga : Int = 0
        var idRutaHojaCarga : Int = 0
        var rutaHojaCarga : String = ""
        val validarHoja = preferences.getBoolean("validarHojaCarga", false)
        var productoValidado = if(validarHoja){ 0 }else{ 1 }

        if(esRecarga){
            productoValidado = 1
        }

        try {
            bd.beginTransaction()
            for (i in 0 until json.length()) {
                val dato = json.getJSONObject(i)
                val data = ContentValues()

                //******************************
                //VERIFICANDO SI MULTIPLES HOJAS ESTÁ ACTIVO
                //SI ES ASI SUMARÁ LAS EXISTENCIAS AL PRODUCTO YA REGISTRADO
                //******************************

                val idProducto = dato.getInt("id")
                val existenciaJSON = funciones.validateJsonIsNullFloat(dato, "existencia")
                val existencia_uJSON = funciones.validateJsonIsNullFloat(dato, "existencia_u")

                val consulta = "SELECT id FROM Inventario WHERE id = $idProducto"

                val cursor = bd.query(consulta)
                cursor.use {
                    if(cursor.count > 0){
                        bd.execSQL("UPDATE Inventario SET Existencia = (Existencia + $existenciaJSON), existencia_u = (existencia_u + $existencia_uJSON) WHERE Id=$idProducto")
                    }else{
                        data.put("id", dato.getInt("id"))
                        data.put("codigo", funciones.validateJsonIsnullString(dato, "codigo"))
                        data.put("codigo_de_barra", funciones.validateJsonIsnullString(dato, "codigo_de_barra"))
                        data.put("tipo", funciones.validateJsonIsnullString(dato, "tipo"))
                        data.put("descripcion", funciones.validateJsonIsnullString(dato, "descripcion"))
                        data.put(
                            "unidad_medida",
                            funciones.validateJsonIsnullString(dato, "unidad_medida")
                        )
                        data.put("fraccion", funciones.validateJsonIsNullFloat(dato, "fraccion"))
                        data.put(
                            "nombre_fraccion", funciones.validateJsonIsnullString(
                                dato,
                                "nombre_fraccion"
                            )
                        )
                        data.put("costo", funciones.validateJsonIsNullFloat(dato, "costo"))
                        data.put("costo_iva", funciones.validateJsonIsNullFloat(dato, "costo_iva"))
                        data.put("ult_costo", funciones.validateJsonIsNullFloat(dato, "ult_costo"))
                        data.put("ult_costo_iva", funciones.validateJsonIsNullFloat(dato, "ult_costo_iva"))
                        data.put("existencia", funciones.validateJsonIsNullFloat(dato, "existencia"))
                        data.put("existencia_u", funciones.validateJsonIsNullFloat(dato, "existencia_u"))
                        data.put("precio", funciones.validateJsonIsNullFloat(dato, "precio"))
                        data.put("precio_u", funciones.validateJsonIsNullFloat(dato, "precio_u"))
                        data.put("precio_u_iva", funciones.validateJsonIsNullFloat(dato, "precio_u_iva"))
                        data.put("precio_iva", funciones.validateJsonIsNullFloat(dato, "precio_iva"))
                        data.put("bonificado", funciones.validateJsonIsNullFloat(dato, "bonificado"))
                        data.put("lote", funciones.validateJsonIsnullString(dato, "lote"))
                        data.put("fecha_vencimiento", funciones.validateJsonDate(dato, "fecha_vencimiento"))
                        data.put("precio2", funciones.validateJsonIsNullFloat(dato, "precio2"))
                        data.put("precio2_iva", funciones.validateJsonIsNullFloat(dato, "precio2_iva"))
                        data.put("precio_u2", funciones.validateJsonIsNullFloat(dato, "precio_u2"))
                        data.put("precio_u2_iva", funciones.validateJsonIsNullFloat(dato, "precio_u2_iva"))
                        data.put("precio_viñeta", funciones.validateJsonIsNullFloat(dato, "precio_viñeta"))
                        data.put("precio_viñeta_iva", funciones.validateJsonIsNullFloat(dato, "precio_viñeta_iva"))
                        data.put("fecha_inventario", LocalDate.now().toString())
                        data.put("validadoHoja", productoValidado)
                        data.put("condicion_mercado", "NORMAL")
                        data.put("id_marca", funciones.validateJsonIsNullInt(dato, "id_marca"))
                        data.put("marca", funciones.validateJsonIsnullString(dato, "marca"))
                        data.put("id_sku", funciones.validateJsonIsNullInt(dato, "id_sku"))
                        data.put("sku", funciones.validateJsonIsnullString(dato, "sku"))
                        data.put("id_rubro", funciones.validateJsonIsNullInt(dato, "id_rubro"))
                        data.put("rubro", funciones.validateJsonIsnullString(dato, "rubro"))
                        data.put("id_linea", funciones.validateJsonIsNullInt(dato, "id_linea"))
                        data.put("linea", funciones.validateJsonIsnullString(dato, "linea"))
                        data.put("id_sublinea", funciones.validateJsonIsNullInt(dato, "id_sublinea"))
                        data.put("sublinea", funciones.validateJsonIsnullString(dato, "sublinea"))
                        data.put("id_productor", funciones.validateJsonIsNullInt(dato, "id_productor"))
                        data.put("productor", funciones.validateJsonIsnullString(dato, "productor"))
                        data.put("id_proveedor", funciones.validateJsonIsNullInt(dato, "id_proveedor"))
                        data.put("proveedor", funciones.validateJsonIsnullString(dato, "proveedor"))
                        data.put("metodo_gestion", funciones.validateJsonIsnullString(dato, "metodo_gestion"))
                        data.put("tipo_fiscal", funciones.validateJsonIsnullString(dato, "tipo_fiscal"))

                        idRutaHojaCarga = funciones.validateJsonIsNullInt(dato, "idRuta")
                        rutaHojaCarga = funciones.validateJsonIsnullString(dato, "ruta")

                        idHojaCarga = funciones.validateJsonIsNullInt(dato, "idHojaCarga")

                        bd.insert("inventario", SQLiteDatabase.CONFLICT_REPLACE, data)
                    }
                }
            }

            //ALAMACENANDO EN SHARED PREFERENCES EL ID DE LA HOJA DE CARGA ACTIVA SI NO ES RECARGA
            if(!esRecarga){
                preferences.edit {
                    putInt("idHojaCarga", idHojaCarga)
                    putInt("idRutaHojaCarga", idRutaHojaCarga)
                    putString("rutaHojaCarga", rutaHojaCarga)
                }
            }

            bd.setTransactionSuccessful()
        } catch (e: Exception) {
            println("ERROR AL INSERTAR EL INVENTARIO DE LA HOJA DE CARGA -> " + e.message)
        } finally {
            bd.endTransaction()
            if(!esRecarga){
                CoroutineScope(Dispatchers.IO).launch {
                    insertarHojaDeCargar(json, context, numeroHojaCarga)
                }
            }
        }
    }

    //DESCARGA DE INVENTARIO DE HOJA DE CARGA
    fun descargarProductosInventario(idPedido: Int, context: Context){
        val base = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try {
            val consulta = "SELECT ID_PRODUCTO, (CANTIDAD + BONIFICADO) AS CANTIDAD, Unidad FROM DETALLE_PEDIDOS WHERE ID_PEDIDO=$idPedido"
            val cursor = base.query(consulta)
            cursor.use {
                if (cursor.count > 0) {
                    cursor.moveToFirst()
                    do {
                        try {

                            //DESCAR DE INVENTARIO SOLO UNIDADES
                            //base.execSQL("UPDATE Inventario SET Existencia = (Existencia - ${cursor.getInt(1)}) WHERE Id=${cursor.getInt(0)}")

                            //DESCARGA DE INVENTARIO PARA HOJAS DE CARGA CON FRACCIONES Y UNIDADES DE MEDIDA
                            when(cursor.getString(2)){
                                "UNI" -> descargarUnidades(context, cursor.getInt(0), cursor.getFloat(1))
                                "FRA" -> descargarFracciones(context, cursor.getInt(0), cursor.getFloat(1))
                                else -> descargarUnidadesMedida(context,cursor.getInt(0), cursor.getFloat(1), cursor.getString(2))
                            }
                        }catch (e:Exception){
                            println("ERROR: NO SE ACTUALIZARON LAS EXITENCIAS EN INVENTARIO -> ${e.message}")
                        }
                    } while (cursor.moveToNext())
                }
            }
        }catch (e:Exception){
            println("ERROR: NO SE ENCONTRARON REGISTROS EN EL PEDIDO -> ${e.message}")
        }
    }

    //FUNCION PARA DESCARGAR UNIDADES
    private fun descargarUnidades(context: Context, idProducto: Int, cantidad: Float){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try {
            bd.execSQL("UPDATE Inventario SET Existencia = (Existencia - ${cantidad}) WHERE Id=$idProducto")
        }catch (e: Exception){
            println("ERROR NO SE PUEDE ACTUALIZAR LA EXISTENCIA DEL PRODUCTO -> " + e.message)
        }
    }

    //FUNCION PARA DESCARGAR FRACCIONES
    private fun descargarFracciones(context: Context, idProducto: Int, cantidad: Float){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try{
            val sql = "SELECT Existencia, Existencia_u, Fraccion FROM inventario WHERE id = $idProducto"
            val cursor = bd.query(sql)

            cursor.use {

                var existenciaActual : Float = 0f
                var existenciaUActual : Float = 0f
                var fraccionamiento : Int = 0
                var totalFraccionesActuales : Float = 0f


                var existenciaFinal : Float = 0f
                var existenciaUFinal : Float = 0f
                var totalFraccionesFinal : Float = 0f

                if(cursor.count > 0){
                    cursor.moveToFirst()
                    existenciaActual = cursor.getFloat(0)
                    existenciaUActual = cursor.getFloat(1)
                    fraccionamiento = cursor.getInt(2)
                }

                //CALCULANDO EL TOTAL DE FACCIONES ACTUAL EN INVENTARIO
                totalFraccionesActuales = (existenciaActual * fraccionamiento) + existenciaUActual

                totalFraccionesFinal = totalFraccionesActuales - cantidad

                existenciaFinal = totalFraccionesFinal / fraccionamiento   // cuántas unidades completas quedan
                existenciaUFinal = totalFraccionesFinal % fraccionamiento  // fracciones restantes

                bd.execSQL("UPDATE inventario SET Existencia = ${existenciaFinal.toInt()}, Existencia_u = ${existenciaUFinal.toInt()} WHERE Id = $idProducto")

            }

        }catch (e: Exception){
            println("ERROR NO SE PUEDE ACTUALIZAR LA EXISTENCIA EN FRACCION DEL PRODUCTO -> " + e.message)
        }
    }

    //FUNCION PARA VALIDAR DESCARGA DE UNIDADES DE MEDIDA
    private fun descargarUnidadesMedida(context: Context, idProducto: Int, cantidad: Float, unidadMedida: String){

        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        try {
            //SELECCIONANDO LA UNIDAD DE MEDIDA
            val sql = "SELECT Equivale, Unidades FROM inventario_unidades WHERE id_inventario = $idProducto AND Nombre_unidad = '$unidadMedida'"
            val cursor = bd.query(sql)

            cursor.use {
                var cantidadDescargar: Float = 0f

                if(cursor.count > 0){
                    cursor.moveToFirst()
                    cantidadDescargar = cantidad * cursor.getFloat(0)

                    when(cursor.getString(1)){
                        "UNI" -> descargarUnidades(context, idProducto, cantidadDescargar)
                        "FRA" -> descargarFracciones(context, idProducto, cantidadDescargar)
                    }
                }
            }
        }catch (e: Exception){
            println("ERROR NO SE PUEDE ACTUALIZAR LA EXISTENCIA DEL PRODUCTO POR UNIDAD DE MEDIDA -> " + e.message)
        }
    }

    //FUNCION PARA LIMPIAR TABLAS DE INVENTARIO Y HOJA DE CARGA
    private fun limpiarInventarioHojaCarga(context: Context){
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val multiplesHojasDeCarga = preferences.getBoolean("multiplesHojaDeCarga", false)

        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase

        val fecha = funciones.obtenerFecha()

        try {

            //VERIFICANDO SI MULTIPLES HOJAS ESTÁ ACTIVO
            if(multiplesHojasDeCarga){

                //LIMPIANDO INVENTARIO PARA MULTIPLES HOJAS DE CARGA
                val consultaTblHojaCarga = "SELECT * FROM hoja_carga WHERE Fecha != '$fecha' LIMIT 1"
                val cursor = bd.query(consultaTblHojaCarga)
                cursor.use {
                    if(cursor.count > 0){
                        limpiandoTablasInventario(context)
                    }
                }

            }else{
                //LIMPIANDO INVENTARIO PARA UNICA HOJA DE CARGA
                limpiandoTablasInventario(context)
            }
        }catch (e: Exception){
            throw Exception("ERROR LA ELIMINAR EL INVENTARIO -> " + e.message)
        }
    }

    fun limpiandoTablasInventario(context: Context){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        /*bd.execSQL("DELETE FROM Inventario")
        bd.execSQL("DELETE FROM inventario_precios")
        bd.execSQL("DELETE FROM inventario_unidades")
        bd.execSQL("DELETE FROM inventario_lotes")
        bd.execSQL("DELETE FROM hoja_carga")
        bd.execSQL("DELETE FROM hoja_carga_detalle")
        bd.execSQL("DELETE FROM hoja_detalle_recargas")*/

        try {
            bd.beginTransaction()

            bd.delete("Inventario", null, null)
            bd.delete("inventario_precios", null, null)
            bd.delete("inventario_unidades", null, null)
            bd.delete("inventario_lotes", null, null)
            bd.delete("hoja_carga", null, null)
            bd.delete("hoja_carga_detalle", null, null)
            bd.delete("hoja_detalle_recargas", null, null)

            bd.setTransactionSuccessful()
        }catch (e: Exception){
            Timber.e(e, "[INVENTARIO_CONTROLLER] ERROR AL ELIMINAR LA INFORMACIÓN DE INVENTARIO -> ${e.message}")
        }finally {
            bd.endTransaction()
        }

    }

    //FUNCION PARA INSERTAR MAESTRO HOJA CARGA
    private fun insertarHojaDeCargar(json: JSONArray, context: Context, numeroHojaCarga:Int){

        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)

        val idHojaCarga = preferences.getInt("idHojaCarga", 0)
        val idRutaHojaCarga = preferences.getInt("idRutaHojaCarga", 0)
        val rutaHojaCarga = preferences.getString("rutaHojaCarga", "")
        val fechaHojaCarga = funciones.obtenerFecha()

        try {
            bd.beginTransaction()
            val data = ContentValues()
            data.put("idHojaCarga", idHojaCarga)
            data.put("numeroHoja", numeroHojaCarga)
            data.put("Fecha_registro", fechaHojaCarga)
            data.put("Id_ruta", idRutaHojaCarga)
            data.put("Ruta", rutaHojaCarga)
            data.put("Fecha", fechaHojaCarga)
            bd.insert("hoja_carga", SQLiteDatabase.CONFLICT_REPLACE, data)

            bd.setTransactionSuccessful()
        }catch (e:Exception){
            throw Exception("ERROR AL INSERTAR HOJA DE CARGA MAESTRO -> " + e.message)
        }finally {
            bd.endTransaction()
            CoroutineScope(Dispatchers.IO).launch {
                insertarDetalleHojaCarga(json, context, numeroHojaCarga)
            }
        }
    }

    //FUNCION PARA INSERTAR DETALLE DE HOJA DE CARGA
    private fun insertarDetalleHojaCarga(json: JSONArray, context: Context, numeroHojaCarga: Int){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)

        var idHojaCarga = 0
        val multiplesHojaDeCarga = preferences.getBoolean("multiplesHojaDeCarga", false)
        val idHojaCargaMaster = preferences.getInt("idHojaCargaMaster", 0)

        if(!multiplesHojaDeCarga){
            idHojaCarga = preferences.getInt("idHojaCarga", 0)
        }

        try {
            bd.beginTransaction()
            for (i in 0 until json.length()) {
                val dato = json.getJSONObject(i)
                val data = ContentValues()

                if(!multiplesHojaDeCarga){
                    data.put("Id_hojaCarga", idHojaCarga)
                    data.put("Id_inventario", dato.getInt("id"))
                    data.put("Codigo_inventario", funciones.validateJsonIsnullString(dato, "codigo"))
                    data.put("Cantidad", funciones.validateJsonIsNullFloat(dato, "existencia"))
                    bd.insert("hoja_carga_detalle", SQLiteDatabase.CONFLICT_REPLACE, data)
                }else{
                    val idProducto = dato.getInt("id")
                    val cantidad = funciones.validateJsonIsNullFloat(dato, "existencia")

                    val consulta = "SELECT id_inventario FROM hoja_carga_detalle WHERE id_inventario = $idProducto"
                    val cursor = bd.query(consulta)
                    cursor.use {
                        if (cursor.count > 0){
                            bd.execSQL("UPDATE hoja_carga_detalle SET Cantidad = (Cantidad + $cantidad) WHERE id_inventario = $idProducto")
                        }else{
                            data.put("Id_hojaCarga", idHojaCarga)
                            data.put("Id_inventario", dato.getInt("id"))
                            data.put("Codigo_inventario", funciones.validateJsonIsnullString(dato, "codigo"))
                            data.put("Cantidad", funciones.validateJsonIsNullFloat(dato, "existencia"))
                            bd.insert("hoja_carga_detalle", SQLiteDatabase.CONFLICT_REPLACE, data)
                        }
                    }
                }

                //ACTUALIZANDO EXISTENCIAS
                /*CoroutineScope(Dispatchers.IO).launch {
                    actualizarExistenciasInventario(context, funciones.validateJsonIsNullFloat(dato, "existencia"), dato.getInt("id"))
                }*/

            }
            bd.setTransactionSuccessful()
        }catch (e:Exception){
            throw Exception("ERROR AL INSERTAR HOJA DE CARGA DETALLE -> " + e.message)
        }finally {
            bd.endTransaction()

            //OBTENIENDO FECHA DE INVENTARIO
            CoroutineScope(Dispatchers.IO).launch {
                obtenerFechaInventario(context)
            }

            preferences.edit {
                putInt("hojaCarga", numeroHojaCarga)
            }

            //funciones.mostrarMensaje("INVENTARIO CARGADO CORRECTAMENTE", context, view)
//            withContext(Dispatchers.Main){
//                funciones.mensaje(context, "INVENTARIO CARGADO CORRECTAMENTE")
//            }
        }

    }

    //FUNCION ACTUALIZAR INVENTARIO POR HOJA DE CARGA
    fun actualizarExistenciasInventario(context: Context, cantidad:Float, id:Int){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try {
            bd.execSQL("UPDATE inventario SET Existencia=(Existencia + $cantidad) WHERE id=$id")
        }catch (e:Exception){
            throw Exception("ERROR AL ACTULIZAR LA EXISTENCIA DEL INVENTARIO  -> " + e.message)
        }
    }

    //ACTUALIZAR INFORMACION DE INVENTARIO
    suspend fun actualizarInventarioHojaCarga(id: Int,  numero: Int, id_vendedor: Int, context: Context, view:View) {

        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val servidor = funciones.getServidor(preferences.getString("ip", ""), preferences.getInt("puerto", 0).toString(), context)
        val fecha = funciones.obtenerFecha()

        try {

            val datos = HojaCargaJSON(id, numero, id_vendedor, fecha!!)

            val objecto = Gson().toJson(datos)

            //println(objecto)

            val ruta: String = servidor + "inventario/hojacarga"
            val url = URL(ruta)

            val sslContext = utilidades.crearSslInseguro()

            with(withContext(Dispatchers.IO) {
                url.openConnection()
            } as HttpURLConnection) {

                if(this is HttpsURLConnection){
                    sslSocketFactory = sslContext.socketFactory
                    hostnameVerifier = HostnameVerifier{_, _ -> true}
                }

                try {
                    connectTimeout = 20000
                    setRequestProperty(
                        "Content-Type",
                        "application/json;charset=utf-8"
                    )
                    requestMethod = "POST"
                    val or = OutputStreamWriter(outputStream, StandardCharsets.UTF_8)
                    or.write(objecto) //SE ESCRIBE EL OBJ JSON
                    or.flush() //SE ENVIA EL OBJ JSON
                    when (responseCode) {
                        200 -> {
                            BufferedReader(InputStreamReader(inputStream) as Reader?).use {
                                try {
                                    val respuesta = StringBuffer()
                                    var inpuline = it.readLine()
                                    while (inpuline != null) {
                                        respuesta.append(inpuline)
                                        inpuline = it.readLine()
                                    }

                                    it.close()

                                    val res = JSONArray(respuesta.toString())
                                    if (res.length() > 0) {

                                        try{
                                            actualizarInventarioDatabase(res, context, view)
                                        }catch (e:Exception){
                                            println("ERROR AL ACTUALIZAR EL INVENTARIO -> ${e.message}")
                                        }

                                        delay(1000)

                                        try{
                                            obtenerEscalasPrecios(context)
                                        }catch (e:Exception){
                                            println("ERROR AL ACTUALIZAR LAS ESCALAS DE PRECIO -> ${e.message}")
                                        }

                                        withContext(Dispatchers.Main){
                                            Toast.makeText(context, "INFORMACION DE INVENTARIO ACTUALIZADOS", Toast.LENGTH_SHORT).show()

                                        }

                                    } else {
                                        withContext(Dispatchers.Main){
                                            Toast.makeText(context, "ERROR: NO SE ENCONTRO LA HOJA DE CARGA", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    throw Exception(e.message)
                                }
                            }
                        }
                        400 -> {
                            println("ERROR: ERROR AL CARGAR EL INVENTARIO POR HOJA DE CARGA")
                        }

                        404 -> {
                            withContext(Dispatchers.Main){
                                Toast.makeText(context, "ERROR: NO SE ENCONTRO LA HOJA DE CARGA", Toast.LENGTH_SHORT).show()
                            }
                        }

                        else -> {
                            println("ERROR: NO SE LOGRO CONECTAR CON EL SERVIDOR")
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main){
                        funciones.mensaje(context, "ERROR -> " + e.message)
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main){
                funciones.mensaje(context, "ERROR EN LA CONEXION CON EL SERVIDOR -> " + e.message)
            }
        }
    }

    private fun actualizarInventarioDatabase(json: JSONArray, context: Context, view:View) {
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase

        try {
            bd.beginTransaction()
            for (i in 0 until json.length()) {
                val dato = json.getJSONObject(i)

                val idProducto = dato.getInt("id")
                val precio = funciones.validateJsonIsNullFloat(dato, "precio")
                val precio_iva = funciones.validateJsonIsNullFloat(dato, "precio_iva")

                bd.execSQL("UPDATE inventario SET precio=$precio, precio_iva=$precio_iva WHERE id=$idProducto")
            }
            bd.setTransactionSuccessful()
        } catch (e: Exception) {
            throw Exception(e.message)
        } finally {
            bd.endTransaction()
        }
    }

    //FUNCION PARA OBTENER LAS ESCALAS DE PRECIOS
    suspend fun obtenerEscalasPrecios(context: Context){
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val servidor = funciones.getServidor(preferences.getString("ip", ""), preferences.getInt("puerto", 0).toString(), context)

        // TABLA INVENTARIO PRECIOS
        try {
            val direccionprecioscantidad = servidor + "inventario/precios/cantidad"
            val urlprecioscantidad = URL(direccionprecioscantidad)
            var cantidadPreciosRegistros = 0.toInt()

            val sslContext = utilidades.crearSslInseguro()

            with(withContext(Dispatchers.IO) {
                urlprecioscantidad.openConnection()
            } as HttpURLConnection) {

                val token = preferences.getString("token", "")
                agregarHeaders.agregarHeaders(this, token, sslContext)

                try {
                    connectTimeout = 30000
                    requestMethod = "GET"
                    if (responseCode == 200) {
                        inputStream.bufferedReader().use { data ->
                            val readline = data.readLine()

                            cantidadPreciosRegistros = readline.toInt()
                        }

                    } else {
                        throw Exception("Error de Comunicacion con el servidor:$responseCode")
                    }
                } catch (e: Exception) {
                    throw Exception("Error #5 Linea 325:$responseCode")
                }
            }

            val BLOQUE_PRECIOS = 1000.toInt()

            //Log.d("Cantidad: ", cantidadRegistros!!.toString())
            var inicioPrecios = 0.toInt()
            var longitudPrecios = 0.toInt()
            var registrosPreciosCargados = 0.toInt()

            if (cantidadPreciosRegistros < BLOQUE_PRECIOS) {
                longitudPrecios = cantidadPreciosRegistros
                registrosPreciosCargados = cantidadPreciosRegistros
            } else {
                longitudPrecios = BLOQUE_PRECIOS
                registrosPreciosCargados = BLOQUE_PRECIOS
            }

            val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
            try {
                bd.beginTransaction() //inicio la transaccion
                bd.delete("inventario_precios", null, null)

                val sql2 = "DELETE FROM SQLITE_SEQUENCE WHERE NAME =  'inventario_precios'"
                bd.execSQL(sql2)

                bd.setTransactionSuccessful()
            } catch (e: Exception) {
                throw Exception("Error #6 Linea 354")
            } finally {
                bd.endTransaction()
            }

            do {
                var porcentaje = (100 * registrosPreciosCargados) / cantidadPreciosRegistros

                if (porcentaje > 100.toInt()) {
                    porcentaje = 100.toInt()
                }

                val direccion =
                    servidor + "inventario/precios/" + inicioPrecios.toString() + "/" + longitudPrecios.toString()
                val url = URL(direccion)
                with(withContext(Dispatchers.IO) {
                    url.openConnection()
                } as HttpURLConnection) {

                    val token = preferences.getString("token", "")
                    agregarHeaders.agregarHeaders(this, token, sslContext)

                    try {
                        connectTimeout = 30000
                        requestMethod = "GET"
                        if (responseCode == 200) {

                            inputStream.bufferedReader().use { data ->
                                val response = StringBuffer()
                                var inputLine = data.readLine()
                                while (inputLine != null) {
                                    response.append(inputLine)
                                    inputLine = data.readLine()
                                }
                                data.close()
                                val respuesta = JSONArray(response.toString())
                                if (respuesta.length() > 0) {
                                    saveInventarioPreciosDatabase(respuesta, context)
                                } else {
                                    throw Exception("Servidor no Devolvio datos")
                                } //caso que la respuesta venga vacia
                            }
                        } else {
                            throw Exception("Error de Comunicacion con el servidor:$responseCode")
                        }
                    } catch (e: Exception) {
                        throw Exception("Error #7 Linea 401:$responseCode")
                    }
                }//termina de obtener los datos

                inicioPrecios += BLOQUE_PRECIOS
                registrosPreciosCargados += longitudPrecios

                if (registrosPreciosCargados > cantidadPreciosRegistros && inicioPrecios < cantidadPreciosRegistros) {
                    longitudPrecios = cantidadPreciosRegistros
                }

            } while (inicioPrecios < cantidadPreciosRegistros)

        } catch (e: Exception) {
            println("ERROR AL CARGAR LAS ESCALAS DE PRECIOS -> " + e.message)
        }
    }

    //FUNCION PARA OBTENER LA CANTIDAD DE LA ESCALA SELECCIONADA
    /*fun obtenerEscalaSeleccionada(context: Context, idProducto: Int, precio: Float, unidad : String): Float {
        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        var cantidadEscala = 0f
        try {
            /*val query = """
            SELECT Cantidad 
            FROM inventario_precios 
            WHERE id_inventario = ? 
            AND ROUND(Precio_iva, 2) = ROUND(?, 2)
            AND unidad = ?
        """.trimIndent()*/

            val query = "SELECT cantidad FROM inventario_precios WHERE id_inventario = $idProducto AND ROUND(Precio_iva, 2) = ROUND($precio, 2) AND unidad = '${unidad.trim()}'"

            //val cursor = bd.query(query, arrayOf(idProducto.toString(), precio.toString(), unidad))
            val cursor = bd.query(query)
            cursor.use {
                if (cursor.moveToFirst()) {
                    cantidadEscala = cursor.getFloat(0)
                }
            }
        } catch (e: Exception) {
            println("ERROR AL OBTENER LA CANTIDAD DE LA ESCALA SELECCIONADA: ${e.message}")
        }
        return cantidadEscala
    }*/

    //FUNCION PARA OBTENER DEL SERVIDOR LAS UNIDADES DE MEDIDA
    /*suspend fun obtenerUnidadesMedidaServidor(context: Context){
        preferences = context.getSharedPreferences(instancia, Context.MODE_PRIVATE)
        val url = funciones.getServidor(preferences.getString("ip", ""), preferences.getInt("puerto", 0).toString(), context)

        try{
            val servidor = url + "Inventario/unidades"
            val conexionServidor = URL(servidor)

            val sslContext = utilidades.crearSslInseguro()

            with(withContext(Dispatchers.IO){
                conexionServidor.openConnection()
            } as HttpURLConnection){

                val token = preferences.getString("token", "")
                agregarHeaders.agregarHeaders(this, token, sslContext)

                try {

                    connectTimeout = 10000
                    requestMethod = "GET"
                    if(responseCode == 200){
                        inputStream.bufferedReader().use { data->
                            val response = StringBuffer()
                            var inputLine = data.readLine()

                            while(inputLine != null){
                                response.append(inputLine)
                                inputLine = data.readLine()
                            }
                            data.close()

                            val respuesta = JSONArray(response.toString())
                            if(respuesta.length() > 0){
                                registrarUnidadesMedidaSQLite(respuesta, context)
                            }
                        }
                    }

                }catch (e: Exception){
                    println("ERROR NO SE OBTUVO LA RESPUESTA DEL SEVIDOR -> " + e.message)
                }
            }

        }catch (e:Exception){
            println("ERROR: LOGRO CONECTAR CON EL SERVIDOR -> " + e.message)
        }
    }*/

    //FUNCION PARA REGISTRAR LAS UNIDADES DE MEDIDA EN SQLITE
    /*private fun registrarUnidadesMedidaSQLite(json: JSONArray, context: Context) {

        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase
        try {

            bd.beginTransaction()

            bd.execSQL("DELETE FROM inventario_unidades")

            for(i in 0 until json.length()){

                val dato = json.getJSONObject(i)
                val valor = ContentValues()

                valor.put("Id", dato.getInt("id"))
                valor.put("Id_inventario", dato.getInt("id_inventario"))
                valor.put("Nombre_unidad", dato.getString("nombre_unidad")).toString().trim()
                valor.put("Equivale", dato.getInt("equivale"))
                valor.put("Unidades", dato.getString("unidades")).toString().trim()

                bd.insert("inventario_unidades", SQLiteDatabase.CONFLICT_REPLACE, valor)
            }
            bd.setTransactionSuccessful()
        }catch (e:Exception){
            println("ERROR AL ALMECENAR LAS UNIDAD DE MEDIDA EN SQLITE -> " + e.message)
        }finally {
            bd.endTransaction()
        }

    }*/

    //FUNCION PARA OBTENER EL LISTADO DE UNIDADES DE MEDIDA
    fun listadoUnidadesMedidaProductoById(context: Context, idProducto: Int, hojaCargaActiva: Boolean) : ArrayList<String>{

        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        val listado = ArrayList<String>()
        var inventarioFraccion = 0f

        listado.add("UNIDAD")

        //HABILITANDO UNIDADES DE MEDIAS Y FRACCIONES CON HOJA DE CARGA  DESACTIVADA
        /*if(!hojaCargaActiva){
            try {
                val consulta = "SELECT fraccion FROM Inventario WHERE Id=$idProducto"
                val cursor = bd.query(consulta)
                cursor.use {
                    if(cursor.count > 0){
                        cursor.moveToFirst()
                        inventarioFraccion = cursor.getFloat(0)
                    }
                }

                if(inventarioFraccion > 1){
                    listado.add("FRACCION")
                }

                //----------------------
                // CARGANDO LAS UNIDADES DE MEDIDA
                //----------------------
                val consulta2 = "SELECT Nombre_unidad FROM inventario_unidades WHERE Id_inventario=$idProducto"
                val cursor2 = bd.query(consulta2)
                cursor2.use {
                    if(cursor2.count > 0){
                        cursor2.moveToFirst()
                        do {
                            listado.add(cursor2.getString(0))
                        }while (cursor2.moveToNext())
                    }
                }
            }catch (e:Exception){
                println("ERROR NO SE ENCONTRARON UNIDADES EN INVENTARIO -> " + e.message)
            }
        }*/

        try {
            val consulta = "SELECT fraccion FROM Inventario WHERE Id=$idProducto"
            val cursor = bd.query(consulta)
            cursor.use {
                if(cursor.count > 0){
                    cursor.moveToFirst()
                    inventarioFraccion = cursor.getFloat(0)
                }
            }

            if(inventarioFraccion > 1){
                listado.add("FRACCION")
            }

            //----------------------
            // CARGANDO LAS UNIDADES DE MEDIDA
            //----------------------
            val consulta2 = "SELECT Nombre_unidad FROM inventario_unidades WHERE Id_inventario=$idProducto"
            val cursor2 = bd.query(consulta2)
            cursor2.use {
                if(cursor2.count > 0){
                    cursor2.moveToFirst()
                    do {
                        listado.add(cursor2.getString(0))
                    }while (cursor2.moveToNext())
                }
            }
        }catch (e:Exception){
            println("ERROR NO SE ENCONTRARON UNIDADES EN INVENTARIO -> " + e.message)
        }

        return listado

    }

    //OBTENER EL ID DE LA UNIDAD DE MEDIDA PARA VENTAS
    fun obtenerIdUnidadMedida(context: Context, idProducto: Int, unidadMedida: String) : UnidadMedidaModelo?{
        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        var unidad : UnidadMedidaModelo? = null
        try {
            val consulta = "SELECT * FROM inventario_unidades WHERE Id_inventario = $idProducto AND Nombre_unidad = '$unidadMedida' "
            val cursor = bd.query(consulta)
            cursor.use {
                if(cursor.count > 0){
                    cursor.moveToFirst()
                    unidad = UnidadMedidaModelo(
                        cursor.getInt(0),
                        cursor.getInt(1),
                        cursor.getString(2),
                        cursor.getFloat(3),
                        cursor.getString(4)
                    )
                }
            }
        }catch (e: Exception){
            println("Error: no se obtuvo la unidad de medida -> " + e.message)
        }
        return unidad
    }

    //-------------------------------------------
    //Funcion para obtener el Inventario General
    //-------------------------------------------
    suspend fun obtenerInventarioGeneral(context: Context, dialogo: AlertDialogo) {

        withContext(Dispatchers.Main){
            iniciarlizarVariables(context)
        }

        withContext(Dispatchers.IO) {

            val baseUrl = servidor
            inventarioDao = base.inventarioDao()
            val api = RetrofitCliente.obtenerApi<InventarioApi>(baseUrl, context)

            val limite = BLOQUE
            var lastId = 0
            var hayMas = true
            var totalInsertados = 0

            try {

                val totalRegistros = try {
                    api.obtenerTotalRegistrosInventario()
                }catch (e: Exception){
                    println("No se pudo obtener el total de inventario -> ${e.message}")
                    null
                }

                while (hayMas) {
                    val respuesta = api.obtenerInventario(lastId, limite)

                    //println("INVENTARIO -> " + respuesta)

                    if (respuesta.isNotEmpty() && respuesta.last().id != 0) {
                        val entidades = respuesta.map {
                            InventarioEntity(
                                id = it.id,
                                codigo = it.codigo ?: "",
                                codigo_de_barra = it.codigo_de_barra ?: " ",
                                tipo = it.tipo ?: "",
                                descripcion = it.descripcion ?: "",
                                unidad_medida = it.unidad_medida ?: " ",
                                fraccion = it.fraccion ?: 0f,
                                nombre_fraccion = it.nombre_fraccion ?: " ",
                                costo = it.costo ?: 0f,
                                costo_iva = it.costo_iva ?: 0f,
                                ult_costo = it.ult_costo ?: 0f,
                                ult_costo_iva = it.ult_costo_iva ?: 0f,
                                existencia = it.existencia ?: 0f,
                                existencia_u = it.existencia_u ?: 0f,
                                precio = it.precio ?: 0f,
                                precio_u = it.precio_u ?: 0f,
                                precio_u_iva = it.precio_u_iva ?: 0f,
                                precio_iva = it.precio_iva ?: 0f,
                                bonificado = it.bonificado ?: 0f,
                                lote = it.lote ?: " ",
                                fecha_vencimiento = it.fecha_vencimiento ?: " ",
                                precio2 = it.precio2 ?: 0f,
                                precio2_iva = it.precio2_iva ?: 0f,
                                precio_u2 = it.precio_u2 ?: 0f,
                                precio_u2_iva = it.precio_u2_iva ?: 0f,
                                precio_viñeta = it.precio_viñeta ?: 0f,
                                precio_viñeta_iva = it.precio_viñeta_iva ?: 0f,
                                fecha_inventario = LocalDate.now().toString(),
                                validadoHoja = 1,
                                condicion_mercado = it.condicion_mercado ?: "NORMAL",
                                id_marca = it.id_marca,
                                marca = it.marca,
                                id_sku = it.id_sku,
                                Sku = it.Sku,
                                id_rubro = it.id_rubro,
                                rubro = it.rubro,
                                id_linea = it.id_linea,
                                linea = it.linea,
                                id_sublinea = it.id_sublinea,
                                sublinea = it.sublinea,
                                id_productor = it.id_productor,
                                productor = it.productor,
                                id_proveedor = it.id_proveedor,
                                proveedor = it.proveedor,
                                metodo_gestion = it.metodo_gestion,
                                tipo_fiscal = it.tipo_fiscal
                            )
                        }

                        inventarioDao.insertarTodos(entidades)
                        totalInsertados += entidades.size

                        //Calculando el porcentaje
                        if(totalRegistros != null && totalRegistros > 0){
                            val progreso = (totalInsertados * 100) / totalRegistros

                            withContext(Dispatchers.Main){
                                dialogo.changeText("Cargando Inventario: $progreso %")
                            }
                        }

                        //lastId += limite
                        lastId = respuesta.last().id

                    } else {
                        hayMas = false
                    }
                }


            } catch (e: Exception) {
                println("Error general: ${e.message}")
            }
        }
    }

    //-------------------------------------------
    //Funcion para obtener Inventario Precios
    //-------------------------------------------
    suspend fun obtenerInventarioPrecios(context: Context, dialogo: AlertDialogo) {

        withContext(Dispatchers.Main){
            iniciarlizarVariables(context)
        }

        withContext(Dispatchers.IO){

            val baseUrl = servidor

            inventarioDao = base.inventarioDao()

            val api = RetrofitCliente.obtenerApi<InventarioApi>(baseUrl, context)

            val limite = BLOQUE
            var lastId = 0
            var hayMas = true
            var totalInsertados = 0

            try {
                val totalEscalas = try {
                    api.obtenerTotalRegistrosPrecios()
                }catch (e: Exception){
                    println("No se pudo obtener el total de Escalas -> ${e.message}")
                    null
                }

                while(hayMas){
                    val respuesta = api.obtenerEscalasPrecios(lastId, limite)

                    //println(respuesta)

                    if (respuesta.isNotEmpty() && respuesta.last().id != 0) {

                        //println("INVENTAIRO PRECIOS -> " + respuesta)

                        val entidades = respuesta.map {
                            InventarioPreciosEntity(
                                id = it.id,
                                id_inventario = it.id_inventario ?: 0,
                                codigo_producto = it.codigo_producto ?: " ",
                                nombre = it.nombre ?: "",
                                terminos = it.terminos ?: "",
                                plazo = it.plazo ?: 0f,
                                unidad = it.unidad ?: " ",
                                cantidad = it.cantidad ?: 0f,
                                porcentaje = it.porcentaje ?: 0f,
                                precio = it.precio ?: 0f,
                                precio_iva = it.precio_iva ?: 0f,
                                id_inventario_unidad = it.id_inventario_unidad ?: 0
                            )
                        }

                        inventarioDao.insertarEscalas(entidades)
                        totalInsertados += entidades.size

                        //Calculando el porcentaje
                        if(totalEscalas != null && totalEscalas > 0){
                            val progreso = (totalInsertados * 100) / totalEscalas

                            withContext(Dispatchers.Main){
                                dialogo.changeText("Cargando Escalas: $progreso %")
                            }
                        }

                        lastId = respuesta.last().id

                    } else {
                        hayMas = false
                    }
                }
            }catch (e:Exception){
                println("Error de Escalas General: ${e.message}")
            }

        }
    }

    //------------------------------------------
    //Funcion para cargar Lotes
    //------------------------------------------
    suspend fun obtenerInventarioLotes(context: Context, dialogo: AlertDialogo){

        withContext(Dispatchers.Main){
            iniciarlizarVariables(context)
        }

        withContext(Dispatchers.IO){
            val baseUrl: String = servidor
            inventarioDao = base.inventarioDao()

            val api = RetrofitCliente.obtenerApi<InventarioApi>(baseUrl, context)

            val limite = BLOQUE
            var lastId = 0
            var hayMas = true
            var totalInsertados = 0

            try {

                val totalRegistros = try {
                    api.obtenerTotalRegistroLotes()
                }catch (e:Exception){
                    println("no se puedo obtener el total de registros de lotes -> ${e.message}")
                    null
                }

                while (hayMas){

                    val respuesta = api.obtenerLotesInventario(lastId, limite)

                    //println("INVENTARIO LOTES -> " + respuesta)

                    if(respuesta.isNotEmpty() && respuesta.last().id != 0){
                        val entidades = respuesta.map {
                            InventarioLotesEntity(
                                id = it.id,
                                idProducto = it.idProducto,
                                codigoProducto = it.codigoProducto ?: "",
                                lote = it.lote ?: "",
                                fechaVencimiento = it.fechaVencimiento ?: "",
                                unidades = it.unidades ?: 0f,
                                fracciones = it.fracciones ?: 0f
                            )
                        }

                        inventarioDao.insertarLotes(entidades)
                        totalInsertados += entidades.size

                        //Calculando porcentaje
                        if(totalRegistros != null && totalRegistros > 0){
                            val progreso = (totalInsertados * 100) / totalRegistros

                            withContext(Dispatchers.Main){
                                dialogo.changeText("Cargando Inventario Lotes: $progreso %")
                            }
                        }

                        lastId = respuesta.last().id
                    }else{
                        hayMas = false
                    }
                }
            }catch (e:Exception){
                println("ERROR AL OBTENER INVENTARIO LOTES GENERAL: ${e.message}")
            }


        }

    }

    //---------------------------------------------
    //Funcion para cargar las unidades de medida
    //---------------------------------------------
    suspend fun
            obtenerInventarioUnidades( context: Context, dialogo: AlertDialogo){

        withContext(Dispatchers.Main){
            iniciarlizarVariables(context)
        }

        withContext(Dispatchers.IO){
            val baseUrl = servidor

            inventarioDao = base.inventarioDao()

            val api = RetrofitCliente.obtenerApi<InventarioApi>(baseUrl, context)

            val limite = BLOQUE
            var lastId = 0
            var hayMas = true
            var totalInsertados = 0

            try {
                val totalUnidades = try{
                    api.obtenerTotalRegistroUnidades()
                }catch (e:Exception){
                    println("ERROR: No se pudo obtener el total de registro de Unidades: ${e.message}")
                    null
                }

                while (hayMas){

                    val respuesta = api.obtenerUnidadesInventario(lastId, limite)

                    //println("INVENTARIO UNIDADES -> " + respuesta)

                    if(respuesta.isNotEmpty() && respuesta.last().id != 0){
                        val entidades = respuesta.map {
                            InventarioUnidadesEntity(
                                Id = it.id,
                                Id_inventario = it.idInventario,
                                Nombre_unidad = it.nombreUnidad ?: "",
                                Equivale = it.equivale ?: 0f,
                                Unidades = it.unidades ?: ""
                            )
                        }

                        inventarioDao.insertarUnidades(entidades)
                        totalInsertados += entidades.size

                        //Calculado el porcentaje
                        if(totalUnidades != null && totalUnidades > 0){
                            val progreso = (totalInsertados * 100) / totalUnidades

                            withContext(Dispatchers.Main){
                                dialogo.changeText("Cargando Inventario Unidades: $progreso %")
                            }
                        }

                        lastId = respuesta.last().id
                    }else{
                        hayMas = false
                    }

                }
            }catch (e:Exception){
                println("ERROR GENERAL DE INVENTARIO UNIDADES -> ${e.message}")
            }

        }
    }

    //---------------------------------------
    //Funciones para reintegrar el inventario
    //---------------------------------------
    /*fun reintegrarInventarioInvalidar(idPedido: Int, context: Context){

        val base = funciones.obtenerInstancia(context).openHelper.readableDatabase
        try {

        }catch (e:Exception){
            println()
        }

    }*/

    //------------------------------------------
    // FUNCION PARA OBTENER LAS LINEAS DEL SERVIDOR
    //------------------------------------------
    suspend fun obtenerListadoLineasServidor(context: Context){
        val response = consumirEndpoint.consumirEndpoint(context, "inventario/lineas")
        if(response != null){
            val respuesta = JSONArray(response)

            insertarLineasEnRoom(context, respuesta)
        }
    }

    //-------------------------------------------------
    // FUNCION PARA INSERTAR LAS LINEAS EN ROOM
    //-------------------------------------------------
    private fun insertarLineasEnRoom(context: Context, json: JSONArray){
        val bd = funciones.obtenerInstancia(context).openHelper.writableDatabase

        try {
            bd.beginTransaction()
            bd.delete("lineas", null, null)

            for(i in 0 until json.length()){
                val dato  = json.getJSONObject(i)
                val valor = ContentValues().apply {
                    put("id", dato.getInt("id"))
                    put("nombre", funciones.validateJsonIsnullString(dato, "nombre"))
                    put("mayoreoDetalle", funciones.validateJsonIsnullString(dato, "mayoreoDetalle"))
                    put("ordenDespacho", dato.getInt("ordenDespacho"))
                }
                bd.insert("lineas", SQLiteDatabase.CONFLICT_REPLACE, valor)
            }
            bd.setTransactionSuccessful()
        }catch (e: Exception){
            Timber.e(e, "[INVENTARIO_CONTROLLER] ERROR LA INSERTAR LAS LINEAS EN ROOM")
        }finally {
            bd.endTransaction()
        }
    }
/*
    //-------------------------------------------------
    // FUNCION PARA OBTENER LA ORDEN DE DESPACHO DE LA LINEA
    //-------------------------------------------------
    fun obtenerOrdenDespachoLinea(context: Context, idLinea: Int?) : Int{
        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        var ordenDespacho: Int = 0

        try {
            if(idLinea != null){
                val consulta = "SELECT ordenDespacho FROM lineas WHERE id = $idLinea"
                val cursor = bd.query(consulta)
                cursor.use {
                    if(cursor.count > 0){
                        cursor.moveToFirst()
                        ordenDespacho = cursor.getInt(0)
                    }
                }
            }
        }catch (e: Exception){
            Timber.e(e, "[INVENTARIO_CONTROLLER] ERROR AL OBTENER EL ORDEN DE DESPACHO DE LA LINEA")
        }

        return ordenDespacho
    }

    //------------------------------------------------------------
    // FUNCION PARA OBTENER LISTA DE LOTES POR ID DE PRODUCTO
    //------------------------------------------------------------
    fun obtenerLotesPorProducto(context: Context, idProducto: Int) : ArrayList<InventarioLotesModel>{
        val bd = funciones.obtenerInstancia(context).openHelper.readableDatabase
        val listado = ArrayList<InventarioLotesModel>()

        try {
            val consulta = "SELECT id," +
                    "idProducto," +
                    "codigoProducto," +
                    "lote," +
                    "fechaVencimiento," +
                    "unidades," +
                    "fracciones FROM inventario_lotes WHERE idProducto = $idProducto ORDER BY fechaVencimiento"

            val cursor = bd.query(consulta)
            cursor.use {
                if(cursor.count > 0){
                    cursor.moveToFirst()
                    do {
                        val item = InventarioLotesModel(
                            cursor.getInt(0),
                            cursor.getInt(1),
                            cursor.getString(2),
                            cursor.getString(3),
                            cursor.getString(4),
                            cursor.getFloat(5),
                            cursor.getFloat(6)
                        )
                        listado.add(item)
                    }while (cursor.moveToNext())
                }
            }
        }catch (e: Exception){
            Timber.e(e,"[INVENTARIO_CONTROLLER] ERROR AL OBTENER EL LISTADO DE LOTES -> ${e.message}")
        }
        return listado
    }

    //------------------------------------------------------------
    // Obtener Id Unidad Medida Seleccionada 06/07/2026
    //------------------------------------------------------------
    suspend fun obtenerIdUnidadMedidaSeleccionada(
        context: Context, idInventario: Int, unidadMedida: String): UnidadMedidaModelo?{

        iniciarlizarVariables(context)
        inventarioDao = base.inventarioDao()

        return try {
            inventarioDao.obtenerIdUnidadMedidaSeleccionada(idInventario, unidadMedida)
        }catch (e: Exception){
            Timber.e(e, "[INVENTARIO_CONTROLLER] ERROR AL OBTENER LA UNIDAD DE MEDIDA")
        } as UnidadMedidaModelo?

    }
*/
}