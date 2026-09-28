package com.example.hotelgo.data;

import com.example.hotelgo.model.Review;

import java.util.ArrayList;
import java.util.List;

public class ReviewRepository {

    private static final int REVIEWS_PER_HOTEL = 8;

    // Autor, estrellas, fecha, estadía, comentario
    private static final Object[][] POOL = {
            {"Lucía Fernández", 5, "Sep 2026", "3 noches • Doble Superior",
                    "El personal fue increíblemente atento y la habitación estaba impecable. El desayuno tiene productos locales buenísimos."},
            {"Marco Díaz", 5, "Sep 2026", "2 noches • Suite Imperial",
                    "La suite es amplia y muy cómoda. Excelente ubicación para salir a caminar."},
            {"Andrea Salas", 4, "Ago 2026", "4 noches • Doble Superior",
                    "Excelente ubicación y trato amable. Solo el wifi fallaba un poco en el segundo piso."},
            {"John Miller", 5, "Ago 2026", "3 noches • Habitación Simple",
                    "Great value, spotless room and the staff helped us book all our tours."},
            {"Rosa Huamán", 3, "Ago 2026", "1 noche • Habitación Simple",
                    "La habitación era cómoda pero se escuchaba bastante ruido de la calle por la noche."},
            {"Diego Paredes", 5, "Jul 2026", "2 noches • Doble Superior",
                    "Usamos el taxi gratis al aeropuerto al hacer checkout, súper puntual. Volvería sin duda."},
            {"Camila Torres", 4, "Jul 2026", "5 noches • Suite Imperial",
                    "Hermosa arquitectura y buena atención. El check-in tardó un poco porque había mucha gente."},
            {"Valeria Quispe", 5, "Jul 2026", "3 noches • Familiar",
                    "Viajamos con los niños y la habitación familiar fue perfecta. Nos prepararon cunas sin pedirlo."},
            {"Sebastián Rojas", 4, "Jun 2026", "2 noches • Matrimonial con Vista",
                    "La vista desde la habitación vale cada sol. La cama podría ser un poco más firme."},
            {"Emma Schneider", 5, "Jun 2026", "4 noches • Junior Suite",
                    "Wunderbar! Very clean, quiet and the breakfast was the best of our trip."},
            {"Jorge Mendoza", 2, "Jun 2026", "1 noche • Doble Estándar",
                    "El agua caliente se demoró bastante en la mañana y la habitación daba a la cocina."},
            {"Paula Gómez", 5, "May 2026", "3 noches • Doble Superior",
                    "Nos celebraron el aniversario con una decoración sorpresa. Detalles que hacen la diferencia."},
            {"Ricardo Vega", 4, "May 2026", "2 noches • Habitación Simple",
                    "Buena relación calidad-precio. El chat con el hotel respondió rápido todas mis dudas."},
            {"Mariana Castro", 5, "Abr 2026", "6 noches • Suite Imperial",
                    "El spa y la piscina estuvieron increíbles. El servicio al cuarto llegó siempre a tiempo."},
            {"Luis Paredes", 3, "Abr 2026", "2 noches • Doble Estándar",
                    "Correcto, pero esperaba más por el precio. La limpieza sí fue impecable."},
            {"Sofía Díaz", 4, "Mar 2026", "3 noches • Matrimonial con Vista",
                    "Muy lindo lugar para descansar. El restaurante del hotel tiene buena carta."},
            {"Kenji Tanaka", 5, "Mar 2026", "2 noches • Junior Suite",
                    "Everything was perfect, from check-in to the airport transfer."},
            {"Fernanda Ríos", 4, "Feb 2026", "4 noches • Familiar",
                    "Espacioso y cómodo para toda la familia. El estacionamiento es un poco pequeño."},
    };

    /** 8 reseñas del hotel, tomadas del pool a partir de una posición distinta para cada hotel. */
    public static List<Review> getReviews(int hotelId) {
        List<Review> reviews = new ArrayList<>();
        int start = (hotelId * 5) % POOL.length;
        for (int i = 0; i < REVIEWS_PER_HOTEL; i++) {
            Object[] r = POOL[(start + i) % POOL.length];
            reviews.add(new Review(i + 1, hotelId, (String) r[0], (Integer) r[1], (String) r[2], (String) r[3], (String) r[4]));
        }
        return reviews;
    }

    /** Porcentaje de reseñas por estrella; índice 0 = 1 estrella … índice 4 = 5 estrellas. */
    public static int[] getDistribution(List<Review> reviews) {
        int[] counts = new int[5];
        for (Review r : reviews) counts[r.getRating() - 1]++;
        int[] percents = new int[5];
        for (int i = 0; i < 5; i++) {
            percents[i] = reviews.isEmpty() ? 0 : Math.round(counts[i] * 100f / reviews.size());
        }
        return percents;
    }
}
