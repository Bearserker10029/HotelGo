package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.firestore.HotelDto;
import com.example.hotelgo.firestore.ServicioDto;
import com.example.hotelgo.model.ExtraService;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Servicios adicionales al reservar: salen del hotel que se reserva (los publica su admin en Firestore) y, mientras
 * el hotel no publique los suyos, se muestran los estándar.
 */
public class ExtraServiceRepositoryTest {

    private static Hotel hotel(List<HotelService> services) {
        Hotel hotel = new Hotel(11, "Palacio Inka Cusco", "Cusco", 4.8f, 10, "Plazoleta Santo Domingo 259", "", 0,
                -13.5199, -71.9753);
        hotel.setServices(services);
        return hotel;
    }

    private static ServicioDto dto(int id, String nombre, double precio, boolean conCosto) {
        ServicioDto dto = new ServicioDto();
        dto.setId(id);
        dto.setNombre(nombre);
        dto.setDescripcion("Descripción de " + nombre);
        dto.setPrecio(precio);
        dto.setConCosto(conCosto);
        return dto;
    }

    // ---- qué servicios se ofrecen en cada hotel ----

    @Test
    public void unHotelQueNoPublicoSusServicios_muestraLosEstandar() {
        List<HotelService> services = ExtraServiceRepository.forHotel(hotel(null));

        assertEquals(8, services.size());
        assertEquals("Wifi", services.get(0).getName());
        assertEquals("Desayuno buffet", services.get(1).getName());
        assertEquals("Piscina climatizada", services.get(7).getName());
    }

    @Test
    public void unHotelQueSiPublicoSusServicios_muestraSoloLosSuyos() {
        List<HotelService> own = new ArrayList<>();
        own.add(new HotelService(1, "Late checkout", "Hasta las 16:00", 60, true, 0, 0));

        List<HotelService> services = ExtraServiceRepository.forHotel(hotel(own));

        assertEquals(1, services.size());
        assertEquals("Late checkout", services.get(0).getName());
    }

    @Test
    public void unHotelQuePublicoQueNoOfreceNingunoServicio_noMuestraNinguno() {
        assertTrue(ExtraServiceRepository.forHotel(hotel(new ArrayList<>())).isEmpty());
    }

    @Test
    public void sinHotel_muestraLosEstandar() {
        assertEquals(8, ExtraServiceRepository.forHotel(null).size());
    }

    @Test
    public void laListaDevueltaEsUnaCopia() {
        Hotel hotel = hotel(new ArrayList<>(Collections.singletonList(
                new HotelService(1, "Wifi", "", 0, false, 0, 0))));

        ExtraServiceRepository.forHotel(hotel).clear();

        assertEquals(1, hotel.getServices().size());
    }

    // ---- fila de servicios del detalle de la reserva ----

    @Test
    public void getServices_ponePrecioOGratis() {
        List<HotelService> own = new ArrayList<>();
        own.add(new HotelService(1, "Wifi", "", 0, false, 0, 0));
        own.add(new HotelService(2, "Spa andino", "", 120, true, 0, 0));

        List<ExtraService> row = ExtraServiceRepository.getServices(hotel(own));

        assertEquals(2, row.size());
        assertEquals("Gratis", row.get(0).getPrice());
        assertEquals("S/ 120.00", row.get(1).getPrice());
    }

    // ---- cómo llegan desde Firestore ----

    @Test
    public void servicesFromDto_sinCampoServiciosEsNull() {
        assertNull(HotelRepository.servicesFromDto(null));
    }

    @Test
    public void servicesFromDto_convierteCadaServicioYSaltaLosSinNombre() {
        List<ServicioDto> dtos = new ArrayList<>();
        dtos.add(dto(1, "Wifi", 0, false));
        dtos.add(dto(2, "Desayuno buffet", 35, true));
        dtos.add(dto(3, "  ", 10, true));      // sin nombre: se ignora
        dtos.add(dto(4, null, 10, true));

        List<HotelService> services = HotelRepository.servicesFromDto(dtos);

        assertNotNull(services);
        assertEquals(2, services.size());
        assertEquals("Desayuno buffet", services.get(1).getName());
        assertEquals(35.0, services.get(1).getPrice(), 0.001);
        assertTrue(services.get(1).isPaid());
        assertEquals(false, services.get(0).isPaid());
    }

    @Test
    public void fromDto_elHotelTrae_losServiciosPublicados() {
        HotelDto hotelDto = new HotelDto();
        hotelDto.setId(11);
        hotelDto.setNombre("Palacio Inka Cusco");
        hotelDto.setServicios(Collections.singletonList(dto(1, "Spa andino", 120, true)));

        Hotel hotel = HotelRepository.fromDto(hotelDto);

        assertNotNull(hotel.getServices());
        assertEquals("Spa andino", hotel.getServices().get(0).getName());
    }

    @Test
    public void fromDto_unHotelSinServiciosPublicados_dejaLaListaEnNull() {
        HotelDto hotelDto = new HotelDto();
        hotelDto.setId(1);
        hotelDto.setNombre("Kuntur Wasi Boutique");

        assertNull(HotelRepository.fromDto(hotelDto).getServices());
    }
}
