package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.HotelPhoto;
import com.example.hotelgo.model.HotelService;

import org.junit.Test;

import java.util.List;

/**
 * Requerimientos del administrador de hotel: mínimo 4 fotos, registro de servicios (con o sin costo) y
 * reporte de ingresos por servicios adicionales ordenado de menor a mayor. El repositorio arranca sin datos de
 * ejemplo: cada prueba crea lo que necesita (y el estado se comparte entre pruebas, por eso no se cuentan totales).
 */
public class AdminHotelRepositoryTest {

    // ---- fotos ----

    @Test
    public void elMinimoDeFotosDelHotelEsCuatro() {
        assertEquals(4, AdminHotelRepository.MIN_PHOTOS);
    }

    @Test
    public void addPhotoYRemovePhoto_agreganYQuitanLaFoto() {
        int antes = AdminHotelRepository.getPhotos().size();
        HotelPhoto foto = new HotelPhoto("content://fotos/fachada", "Fachada");

        AdminHotelRepository.addPhoto(foto);
        assertEquals(antes + 1, AdminHotelRepository.getPhotos().size());
        assertTrue(AdminHotelRepository.getPhotos().contains(foto));

        AdminHotelRepository.removePhoto(foto);
        assertEquals(antes, AdminHotelRepository.getPhotos().size());
    }

    @Test
    public void getPhotos_devuelveUnaCopia() {
        int antes = AdminHotelRepository.getPhotos().size();
        AdminHotelRepository.getPhotos().add(new HotelPhoto("content://x", "x"));
        assertEquals(antes, AdminHotelRepository.getPhotos().size());
    }

    // ---- servicios ----

    @Test
    public void addService_registraNombreDescripcionPrecioYCosto() {
        HotelService nuevo = AdminHotelRepository.addService("Late checkout", "Salida hasta las 16:00", 60.0, true);

        assertNotNull(AdminHotelRepository.findService(nuevo.getId()));
        assertEquals("Late checkout", nuevo.getName());
        assertEquals("Salida hasta las 16:00", nuevo.getDescription());
        assertEquals(60.0, nuevo.getPrice(), 0.001);
        assertTrue(nuevo.isPaid());
    }

    @Test
    public void addService_cadaServicioNuevoRecibeUnIdDistinto() {
        HotelService a = AdminHotelRepository.addService("A", "a", 0, false);
        HotelService b = AdminHotelRepository.addService("B", "b", 0, false);
        assertTrue(b.getId() > a.getId());
    }

    @Test
    public void findService_conIdInexistenteDevuelveNull() {
        assertNull(AdminHotelRepository.findService(-1));
    }

    // ---- reporte de ingresos por servicios adicionales ----

    @Test
    public void getRevenueReport_incluyeSoloServiciosConCosto() {
        HotelService gratis = AdminHotelRepository.addService("Wifi (prueba)", "Internet", 0, false);
        HotelService conCosto = AdminHotelRepository.addService("Spa (prueba)", "Masajes", 120, true);

        List<HotelService> reporte = AdminHotelRepository.getRevenueReport();

        assertTrue(reporte.contains(conCosto));
        assertFalse(reporte.contains(gratis));
        for (HotelService s : reporte) assertTrue(s.getName() + " debería tener costo", s.isPaid());
    }

    @Test
    public void getRevenueReport_estaOrdenadoDeMenorAMayorIngreso() {
        AdminHotelRepository.addService("Tour (prueba)", "Valle", 180, true);
        AdminHotelRepository.addService("Lavandería (prueba)", "Ropa", 25, true);

        List<HotelService> reporte = AdminHotelRepository.getRevenueReport();

        assertTrue(reporte.size() >= 2);
        for (int i = 1; i < reporte.size(); i++) {
            assertTrue("El reporte debe ir de menor a mayor",
                    reporte.get(i - 1).getRevenue() <= reporte.get(i).getRevenue());
        }
    }

    // ---- ingreso de un servicio (modelo): precio por veces usado, solo si tiene costo ----

    @Test
    public void getRevenue_esPrecioPorVecesUsado() {
        HotelService spa = new HotelService(4, "Spa andino", "Masajes", 120, true, 0, 21);
        assertEquals(120.0 * 21, spa.getRevenue(), 0.001);
    }

    @Test
    public void getRevenue_unServicioGratuitoNoGeneraIngresosAunqueSeUse() {
        HotelService wifi = new HotelService(1, "Wifi", "Internet", 0, false, 0, 500);
        assertEquals(0.0, wifi.getRevenue(), 0.001);
    }
}
