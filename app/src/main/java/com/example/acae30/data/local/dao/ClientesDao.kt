package com.example.acae30.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.acae30.data.local.entity.ClientePreciosEntity
import com.example.acae30.data.local.entity.ClienteSucursalEntity
import com.example.acae30.data.local.entity.ClientesEntity
import com.example.acae30.data.local.entity.CuentasEntity
import com.example.acae30.data.local.models.UnidadMedidaModelo

@Dao
interface ClientesDao {

    //--------------------------------------------------
    //Insertando Clientes
    //--------------------------------------------------
    @Insert(onConflict = OnConflictStrategy.Companion.IGNORE)

    suspend fun insertarClientes(item: List<ClientesEntity>)

    //--------------------------------------------------
    //Eliminando Clientes
    //--------------------------------------------------
    @Query("DELETE FROM clientes")
    suspend fun eliminarClientes()

    //--------------------------------------------------
    //Insertando Sucursales
    //--------------------------------------------------
    @Insert(onConflict = OnConflictStrategy.Companion.IGNORE)
    suspend fun insertarSucursales(item: List<ClienteSucursalEntity>)

    //--------------------------------------------------
    //Eliminando Sucursales
    //--------------------------------------------------
    @Query("DELETE FROM cliente_sucursal")
    suspend fun eliminarSucursales()

    //--------------------------------------------------
    //Insertando Precios Personalizado
    //--------------------------------------------------
    @Insert(onConflict = OnConflictStrategy.Companion.IGNORE)
    suspend fun insertarPreciosPersonalizados(item: List<ClientePreciosEntity>)

    //--------------------------------------------------
    //Eliminando Precios Personalizados
    //--------------------------------------------------
    @Query("DELETE FROM cliente_precios")
    suspend fun eliminarPreciosPersonalizados()

    //--------------------------------------------------
    //Insertando CxC Pendientes
    //--------------------------------------------------
    @Insert(onConflict = OnConflictStrategy.Companion.IGNORE)
    suspend fun insertarCuentasPendientes(item: List<CuentasEntity>)

    //----------------------------------------------------
    //Eliminando CxC
    //----------------------------------------------------
    @Query("DELETE FROM cuentas")
    suspend fun eliminarCuentasClientes()

    //-----------------------------------------------------
    //  Obtener Precio Personalizado del Cliente 06/07/2026
    //-----------------------------------------------------
    @Query("SELECT precio_p_iva " +
            "FROM cliente_precios " +
            "WHERE id_cliente = :idCliente " +
            "AND id_inventario = :idInventario")
    suspend fun obtenerPrecioPersonalizadoCliente(
        idCliente: Int,
        idInventario: Int
    ) : Float?

    //------------------------------------------------------
    // Obtener Bonificados de Clientes 06/07/2026
    //------------------------------------------------------
    @Query("SELECT bonificado " +
            "FROM cliente_precios " +
            "WHERE id_cliente = :idCliente " +
            "AND id_inventario = :idInventario")
    suspend fun obtenerCantidadBonificadoClientePorIdProducto(
        idCliente: Int,
        idInventario: Int
    ) : Float?

    //------------------------------------------------------
    // Obtener información de un cliente por su ID
    //------------------------------------------------------
    @Query("SELECT * FROM clientes WHERE Id = :idCliente")
    suspend fun obtenerClientePorId(idCliente: Int): ClientesEntity?

    //------------------------------------------------------
    // Actualizar el estado del pagaré firmado localmente
    //------------------------------------------------------
    @Query("UPDATE clientes SET Firmar_pagare_app = 1 WHERE Id = :idCliente")
    suspend fun actualizarEstadoPagareFirmado(idCliente: Int)

    //------------------------------------------------------
    // Listado de clientes dinámico
    //------------------------------------------------------
    @Query("""
        SELECT * FROM clientes 
        WHERE (cliente LIKE '%' || :filtro || '%' OR codigo LIKE '%' || :filtro || '%' OR Nombre_Comercial LIKE '%' || :filtro || '%')
        AND (:idRuta = 0 OR id_ruta = :idRuta)
        ORDER BY cliente ASC
    """)
    suspend fun obtenerListaClientes(filtro: String, idRuta: Int): List<ClientesEntity>

    //------------------------------------------------------
    // Obtener sucursales por ID de cliente
    //------------------------------------------------------
    @Query("SELECT * FROM cliente_sucursal WHERE id_cliente = :idCliente")
    suspend fun obtenerSucursalesPorCliente(idCliente: Int): List<ClienteSucursalEntity>

    //------------------------------------------------------
    // Obtener información de una sucursal específica por nombre e ID de cliente
    //------------------------------------------------------
    @Query("SELECT * FROM cliente_sucursal WHERE id_cliente = :idCliente AND nombre_sucursal = :nombreSucursal LIMIT 1")
    suspend fun obtenerSucursalPorNombre(idCliente: Int, nombreSucursal: String): ClienteSucursalEntity?
}