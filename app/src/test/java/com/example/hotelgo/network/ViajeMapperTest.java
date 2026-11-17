package com.example.hotelgo.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.network.dto.ViajeDto;

import org.junit.Before;
import org.junit.Test;

/** Traduccion de la respuesta de la API al modelo que muestran las pantallas del huesped. */
public class ViajeMapperTest {

    private TaxiService servicio;

    @Before
    public void setUp() {
        Hotel hotel = new Hotel(1, "Kuntur Wasi Boutique", "Cusco", 4.8f, 10, "Calle Palacio 123", "desc", 0, -13.5147, -71.9754);
        Airport aeropuerto = new Airport(1, "Aeropuerto Internacional Alejandro Velasco Astete", "CUZ", "5 km");
        servicio = new TaxiService("TX-2026-0001", hotel, aeropuerto);
    }

    private static ViajeDto dto(String estado) {
        ViajeDto d = new ViajeDto();
        d.id = 42L;
        d.estado = estado;
        return d;
    }

    private static TaxistaDto conductor() {
        TaxistaDto c = new TaxistaDto();
        c.id = 3L;
        c.nombres = "Carlos";
        c.apellidos = "Quispe Mamani";
        c.telefono = "+51987654321";
        c.placaAuto = "V2C-452";
        c.fotoUrl = "https://ejemplo.com/carlos.jpg";
        c.valoracionPromedio = 4.5;
        return c;
    }

    @Test
    public void traduceLosEstadosDeLaApiALosDeLaApp() {
        assertEquals(TaxiService.SOLICITADO, ViajeMapper.estadoDeApp("SOLICITADO"));
        assertEquals(TaxiService.ASIGNADO, ViajeMapper.estadoDeApp("ASIGNADO"));
        assertEquals("EN CAMINO", ViajeMapper.estadoDeApp("EN_CAMINO"));
        assertEquals("EN TRASLADO", ViajeMapper.estadoDeApp("EN_TRASLADO"));
        assertEquals(TaxiService.FINALIZADO, ViajeMapper.estadoDeApp("FINALIZADO"));
        assertEquals(TaxiService.CANCELADO, ViajeMapper.estadoDeApp("CANCELADO"));
        assertEquals(TaxiService.SOLICITADO, ViajeMapper.estadoDeApp(null));
    }

    @Test
    public void respuestaSinConductorDejaElServicioEnBusqueda() {
        ViajeDto d = dto("SOLICITADO");
        d.codigoQr = "TX-ABC123";

        ViajeMapper.aplicar(servicio, d);

        assertEquals(Long.valueOf(42), servicio.getServerId());
        assertEquals("TX-ABC123", servicio.getQrCode());
        assertFalse(servicio.hasDriver());
        assertEquals(0, servicio.getEtaMinutes());
    }

    @Test
    public void copiaLosDatosDelTaxistaAsignado() {
        ViajeDto d = dto("ASIGNADO");
        d.conductor = conductor();

        ViajeMapper.aplicar(servicio, d);

        assertTrue(servicio.hasDriver());
        assertEquals("Carlos Quispe Mamani", servicio.getDriverName());
        assertEquals("Taxi HotelGo", servicio.getVehicle());
        assertEquals("V2C-452", servicio.getPlate());
        assertEquals(Long.valueOf(3), servicio.getDriverId());
        assertEquals(4.5f, servicio.getDriverRating(), 0.001f);
        assertEquals("https://ejemplo.com/carlos.jpg", servicio.getDriverPhotoUrl());
        assertEquals(TaxiService.ASIGNADO, servicio.getStatus());
    }

    @Test
    public void armaDescripcionDelVehiculoConMarcaModeloYColor() {
        ViajeDto d = dto("ASIGNADO");
        TaxistaDto c = conductor();
        c.marcaAuto = "Toyota";
        c.modeloAuto = "Yaris";
        c.colorAuto = "Blanco";
        d.conductor = c;

        ViajeMapper.aplicar(servicio, d);

        assertEquals("Toyota Yaris Blanco", servicio.getVehicle());
    }

    @Test
    public void conUbicacionRealEstimaLaLlegadaAlHotel() {
        ViajeDto d = dto("EN_CAMINO");
        d.conductor = conductor();
        d.ubicacion = new ViajeDto.Ubicacion();
        // ~1.5 km al norte del hotel
        d.ubicacion.latitud = -13.5147 + 0.0135;
        d.ubicacion.longitud = -71.9754;

        ViajeMapper.aplicar(servicio, d);

        assertTrue(servicio.hasTaxiLocation());
        // 1.5 km a 25 km/h = unos 4 minutos
        assertEquals(4, servicio.getEtaMinutes(), 1);
    }

    @Test
    public void enTrasladoLaLlegadaSeCalculaHastaElAeropuerto() {
        ViajeDto d = dto("EN_TRASLADO");
        d.conductor = conductor();
        d.ubicacion = new ViajeDto.Ubicacion();
        d.ubicacion.latitud = -13.5147;
        d.ubicacion.longitud = -71.9754; // en el hotel: el aeropuerto queda a ~5 km

        ViajeMapper.aplicar(servicio, d);

        assertEquals(12, servicio.getEtaMinutes(), 3);
    }

    @Test
    public void siElConductorDesapareceSeLimpianSusDatos() {
        ViajeDto asignado = dto("ASIGNADO");
        asignado.conductor = conductor();
        ViajeMapper.aplicar(servicio, asignado);

        ViajeMapper.aplicar(servicio, dto("SOLICITADO"));

        assertFalse(servicio.hasDriver());
        assertNull(servicio.getDriverId());
        assertFalse(servicio.hasTaxiLocation());
    }

    @Test
    public void laDistanciaHaversineEsRazonable() {
        // Hotel a aeropuerto de Cusco: unos 5 km
        double km = ViajeMapper.distanciaKm(-13.5147, -71.9754, -13.5357, -71.9388);
        assertEquals(4.5, km, 1.0);
    }
}
