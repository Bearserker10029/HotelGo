package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ReviewAdapter;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Review;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Valoraciones que dejaron los clientes al hacer checkout en un hotel. */
public class HotelReviewsFragment extends Fragment {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_5 = 5;
    private static final int FILTER_4 = 4;
    private static final int FILTER_LOW = 3;

    private List<Review> reviews;
    private TextView[] chips;
    private int[] chipFilters;
    private RecyclerView rvReviews;
    private TextView tvShown;
    private View tvNoReviews;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_hotel_reviews, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(HotelDetailFragment.ARG_HOTEL_ID, 1) : 1);
        reviews = ReviewRepository.getReviews(hotel.getId());

        ((TextView) view.findViewById(R.id.tvReviewsHotel)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvAverage)).setText(String.format(Locale.US, "%.1f", hotel.getRating()));
        ((RatingBar) view.findViewById(R.id.ratingAverage)).setRating(hotel.getRating());
        ((TextView) view.findViewById(R.id.tvTotalReviews)).setText(hotel.getReviews() + " reseñas");
        bindDistribution(view);

        rvReviews = view.findViewById(R.id.rvReviews);
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        tvShown = view.findViewById(R.id.tvReviewsShown);
        tvNoReviews = view.findViewById(R.id.tvNoReviews);

        chips = new TextView[]{
                view.findViewById(R.id.chipAll), view.findViewById(R.id.chip5),
                view.findViewById(R.id.chip4), view.findViewById(R.id.chipLow)
        };
        chipFilters = new int[]{FILTER_ALL, FILTER_5, FILTER_4, FILTER_LOW};
        for (int i = 0; i < chips.length; i++) {
            final int index = i;
            chips[i].setOnClickListener(v -> applyFilter(index));
        }
        applyFilter(0);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
    }

    private void bindDistribution(View view) {
        int[] percents = ReviewRepository.getDistribution(reviews);
        LinearLayout container = view.findViewById(R.id.layoutDistribution);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int stars = 5; stars >= 1; stars--) {
            View row = inflater.inflate(R.layout.item_rating_distribution, container, false);
            ((TextView) row.findViewById(R.id.tvStars)).setText(String.valueOf(stars));
            ((ProgressBar) row.findViewById(R.id.progressStars)).setProgress(percents[stars - 1]);
            ((TextView) row.findViewById(R.id.tvPercent)).setText(percents[stars - 1] + "%");
            container.addView(row);
        }
    }

    private void applyFilter(int chipIndex) {
        for (int i = 0; i < chips.length; i++) {
            boolean active = i == chipIndex;
            chips[i].setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
            chips[i].setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.hg_ink : R.color.hg_gray_nav));
        }

        int filter = chipFilters[chipIndex];
        List<Review> filtered = new ArrayList<>();
        for (Review r : reviews) {
            if (filter == FILTER_ALL
                    || (filter == FILTER_LOW && r.getRating() <= 3)
                    || r.getRating() == filter) {
                filtered.add(r);
            }
        }

        rvReviews.setAdapter(new ReviewAdapter(filtered));
        tvShown.setText(filtered.size() + (filtered.size() == 1 ? " RESEÑA" : " RESEÑAS")
                + (filter == FILTER_ALL ? " RECIENTES" : ""));
        tvNoReviews.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
