package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TimelineAdapter;
import com.example.hotelgo.admin.viewmodel.AdminReservationDetailViewModel;

/** Pestaña "Timeline" del detalle de reserva: estados de la reserva en orden cronológico. */
public class AdminReservationTimelineFragment extends Fragment {

    private AdminReservationDetailViewModel viewModel;
    private TimelineAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reservation_timeline, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scope del host: mismo ViewModel que las demás pestañas del detalle
        viewModel = new ViewModelProvider(requireParentFragment())
                .get(AdminReservationDetailViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvTimeline);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TimelineAdapter(new java.util.ArrayList<>());
        rv.setAdapter(adapter);

        viewModel.getTimeline().observe(getViewLifecycleOwner(), steps -> {
            if (steps == null) return;
            adapter = new TimelineAdapter(steps);
            rv.setAdapter(adapter);
        });
    }
}
