package com.example.hotelgo.data;

import com.example.hotelgo.model.Review;

import java.util.ArrayList;
import java.util.List;

public class ReviewRepository {

    public static List<Review> getReviews(int hotelId) {
        List<Review> reviews = new ArrayList<>();
        reviews.add(new Review(1, hotelId, "Lucía Fernández", 5, "Oct 2023", "3 noches • Doble Superior",
                "El patio colonial es precioso y el desayuno buffet tiene productos locales. El personal nos ayudó a organizar el tour a Machu Picchu."));
        reviews.add(new Review(2, hotelId, "Marco Díaz", 5, "Oct 2023", "2 noches • Suite Imperial",
                "Muy cerca de la Plaza de Armas. La suite es amplia y la calefacción funciona perfecto en las noches frías."));
        reviews.add(new Review(3, hotelId, "Andrea Salas", 4, "Sep 2023", "4 noches • Doble Superior",
                "Excelente ubicación y trato amable. Solo el wifi fallaba un poco en el segundo piso."));
        reviews.add(new Review(4, hotelId, "John Miller", 5, "Sep 2023", "3 noches • Habitación Simple",
                "Great value, spotless room and the coca tea at the lobby helped a lot with the altitude."));
        reviews.add(new Review(5, hotelId, "Rosa Huamán", 3, "Ago 2023", "1 noche • Habitación Simple",
                "La habitación era cómoda pero se escuchaba bastante ruido de la calle por la noche."));
        reviews.add(new Review(6, hotelId, "Diego Paredes", 5, "Ago 2023", "2 noches • Doble Superior",
                "Usamos el taxi gratis al aeropuerto al hacer checkout, súper puntual. Volvería sin duda."));
        reviews.add(new Review(7, hotelId, "Camila Torres", 4, "Jul 2023", "5 noches • Suite Imperial",
                "Hermosa arquitectura y buena atención. El check-in tardó un poco porque había mucha gente."));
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
