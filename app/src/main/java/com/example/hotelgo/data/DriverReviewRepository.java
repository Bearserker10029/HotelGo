package com.example.hotelgo.data;

import com.example.hotelgo.model.DriverReview;

import java.util.Arrays;
import java.util.List;

public class DriverReviewRepository {

    public static List<DriverReview> getAll() {
        return Arrays.asList(
            new DriverReview("Ana Castillo",  "TX-2025-0851", 5,
                "Excelente conductor, puntual y muy amable. El auto estaba limpio y llegamos antes de lo esperado.",
                "Hoy, 14:30", "Aeropuerto Velasco Astete"),
            new DriverReview("Harold Cueva",  "TX-2025-0853", 5,
                "Muy profesional, me ayudó con las maletas sin que se lo pidiera. Lo recomiendo ampliamente.",
                "Ayer, 09:15", "Aeropuerto Velasco Astete"),
            new DriverReview("Sofía Ramírez", "TX-2025-0855", 4,
                "Buen servicio, llegó a tiempo. El aire acondicionado no funcionaba muy bien pero por lo demás todo correcto.",
                "27 sept, 18:00", "Aeropuerto Chinchero"),
            new DriverReview("Luis Paredes",  "TX-2025-0849", 5,
                "Perfecto. Conoce bien las rutas, nos evitó el tráfico de la avenida principal. Totalmente recomendado.",
                "26 sept, 11:45", "Aeropuerto Chinchero"),
            new DriverReview("Diego Flores",  "TX-2025-0856", 5,
                "Servicio de primera. Muy puntual y con muy buena actitud durante todo el trayecto.",
                "25 sept, 07:20", "Aeropuerto Velasco Astete"),
            new DriverReview("Camila Torres", "TX-2025-0838", 4,
                "Bien en general, aunque tardó un poco más de lo indicado en llegar al punto de recojo.",
                "24 sept, 16:50", "Aeropuerto Velasco Astete"),
            new DriverReview("Roberto Díaz",  "TX-2025-0842", 5,
                "Viaje muy cómodo. El conductor fue atento y el vehículo estaba en perfectas condiciones.",
                "23 sept, 10:00", "Aeropuerto Velasco Astete")
        );
    }

    public static float getAverage() { return 4.9f; }
    public static int   getTotal()   { return 127; }

    /** Conteo por estrella del 5 al 1. */
    public static int[] getDistribution() {
        return new int[]{112, 11, 3, 1, 0};
    }
}
