package com.example.hotelgo.data;

import com.example.hotelgo.model.DriverReview;
import java.util.ArrayList;
import java.util.List;

/** Calificaciones reales recibidas por el conductor; vacío hasta sincronizar la API. */
public final class DriverReviewRepository {
    private DriverReviewRepository() {}
    public static List<DriverReview> getAll() { return new ArrayList<>(); }
    public static float getAverage() {
        List<DriverReview> reviews = getAll();
        if (reviews.isEmpty()) return 0;
        float total = 0;
        for (DriverReview review : reviews) total += review.getRating();
        return total / reviews.size();
    }
    public static int getTotal() { return getAll().size(); }
    public static int[] getDistribution() {
        int[] values = new int[5];
        for (DriverReview review : getAll()) {
            int rating = review.getRating();
            if (rating >= 1 && rating <= 5) values[5 - rating]++;
        }
        return values;
    }
}
