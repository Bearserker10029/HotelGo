package com.example.hotelgo.data;

import com.example.hotelgo.model.Review;
import java.util.ArrayList;
import java.util.List;

public final class ReviewRepository {
    private ReviewRepository() {}
    public static List<Review> getReviews(int hotelId) { return new ArrayList<>(); }
    public static int[] getDistribution(List<Review> reviews) {
        int[] counts = new int[5];
        for (Review r : reviews) if (r.getRating() >= 1 && r.getRating() <= 5) counts[r.getRating() - 1]++;
        int[] percents = new int[5];
        for (int i = 0; i < 5; i++) percents[i] = reviews.isEmpty() ? 0 : Math.round(counts[i] * 100f / reviews.size());
        return percents;
    }
}
