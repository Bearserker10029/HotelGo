package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.DriverReviewAdapter;
import com.example.hotelgo.data.DriverReviewRepository;

public class DriverRatingsFragment extends Fragment {

    public DriverRatingsFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_ratings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Dentro del host de Historial, volver = regresar a la pestaña Ganancias
        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getParentFragment() instanceof DriverHistoryHostFragment) {
                ((DriverHistoryHostFragment) getParentFragment())
                        .showPage(DriverHistoryHostFragment.PAGE_EARNINGS);
            } else {
                Navigation.findNavController(v).navigateUp();
            }
        });

        RecyclerView rvReviews = view.findViewById(R.id.rvReviews);
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(new DriverReviewAdapter(DriverReviewRepository.getAll()));
    }
}
