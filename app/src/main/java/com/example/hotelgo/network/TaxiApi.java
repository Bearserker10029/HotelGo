package com.example.hotelgo.network;

import com.example.hotelgo.network.dto.AceptarRequest;
import com.example.hotelgo.network.dto.CalificacionRequest;
import com.example.hotelgo.network.dto.CambiarEstadoTaxistaRequest;
import com.example.hotelgo.network.dto.CambiarEstadoViajeRequest;
import com.example.hotelgo.network.dto.DispositivoRequest;
import com.example.hotelgo.network.dto.FinalizarRequest;
import com.example.hotelgo.network.dto.FirebaseLoginResponse;
import com.example.hotelgo.network.dto.LoginRequest;
import com.example.hotelgo.network.dto.LoginResponse;
import com.example.hotelgo.network.dto.SolicitarViajeRequest;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.network.dto.UbicacionRequest;
import com.example.hotelgo.network.dto.ViajeDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Contrato de la API REST de la web de gestion de taxistas (ver API.md del repo HotelGo-TaxiService). */
public interface TaxiApi {

    // --- Sesion del taxista ---

    /** Con el ID token de Firebase en Authorization: devuelve si el taxista esta HABILITADO y su perfil. */
    @POST("api/auth/firebase")
    Call<FirebaseLoginResponse> loginFirebase();

    /** Correo y contrasena de la web (MySQL). Si esta HABILITADO devuelve el firebaseToken para abrir sesion de Firebase. */
    @POST("api/auth/login")
    Call<LoginResponse> loginConContrasena(@Body LoginRequest request);

    // --- Viajes ---

    @POST("api/viajes")
    Call<ViajeDto> solicitarViaje(@Body SolicitarViajeRequest request);

    /** estado y taxistaId son opcionales (null = sin filtro). */
    @GET("api/viajes")
    Call<List<ViajeDto>> listarViajes(@Query("estado") String estado, @Query("taxistaId") Long taxistaId);

    @GET("api/viajes/{id}")
    Call<ViajeDto> obtenerViaje(@Path("id") long id);

    @POST("api/viajes/{id}/aceptar")
    Call<ViajeDto> aceptarViaje(@Path("id") long id);

    @POST("api/viajes/{id}/aceptar")
    Call<ViajeDto> aceptarViaje(@Path("id") long id, @Body AceptarRequest request);

    @PATCH("api/viajes/{id}/estado")
    Call<ViajeDto> cambiarEstado(@Path("id") long id, @Body CambiarEstadoViajeRequest request);

    @PUT("api/viajes/{id}/ubicacion")
    Call<ViajeDto> actualizarUbicacion(@Path("id") long id, @Body UbicacionRequest request);

    @POST("api/viajes/{id}/finalizar")
    Call<ViajeDto> finalizarViaje(@Path("id") long id, @Body FinalizarRequest request);

    @POST("api/viajes/{id}/cancelar")
    Call<ViajeDto> cancelarViaje(@Path("id") long id);

    // --- Taxistas ---

    @GET("api/taxistas/{id}")
    Call<TaxistaDto> obtenerTaxista(@Path("id") long id);

    /** Todos los taxistas (solo SUPERADMIN): pestaña Usuarios del superadmin. */
    @GET("api/taxistas")
    Call<List<TaxistaDto>> listarTaxistas();

    /** Habilita o deshabilita a un taxista (solo SUPERADMIN). */
    @PATCH("api/taxistas/{id}/estado")
    Call<TaxistaDto> cambiarEstadoTaxista(@Path("id") long id, @Body CambiarEstadoTaxistaRequest request);

    @GET("api/taxistas/disponibles")
    Call<List<TaxistaDto>> taxistasDisponibles();

    /** Calificaciones recibidas por un taxista, la más reciente primero (el propio taxista o un superadmin). */
    @GET("api/taxistas/{id}/calificaciones")
    Call<List<com.example.hotelgo.network.dto.CalificacionDto>> listarCalificaciones(@Path("id") long id);

    @POST("api/taxistas/{id}/calificaciones")
    Call<Void> calificarTaxista(@Path("id") long id, @Body CalificacionRequest request);

    // --- Notificaciones push ---

    /** Asocia el token FCM de este celular a la cuenta de Firebase de quien llama. */
    @POST("api/dispositivos")
    Call<Void> registrarDispositivo(@Body DispositivoRequest request);

    /** Al cerrar sesion: este celular deja de recibir las notificaciones de esa cuenta. */
    @DELETE("api/dispositivos")
    Call<Void> eliminarDispositivo(@Query("token") String token);
}
