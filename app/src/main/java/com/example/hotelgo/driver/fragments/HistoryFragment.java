package com.example.hotelgo.driver.fragments;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripHistoryAdapter;
import com.example.hotelgo.driver.viewmodel.DriverHistoryViewModel;

import java.util.ArrayList;
import java.util.Locale;

public class HistoryFragment extends Fragment {

    private static final float MAX_BAR_DP = 100f;
    private static final float MIN_BAR_DP = 4f;

    public HistoryFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Calificaciones ahora es la segunda pestaña del host de Historial
        view.findViewById(R.id.llRatingBadge).setOnClickListener(v -> {
            if (getParentFragment() instanceof DriverHistoryHostFragment) {
                ((DriverHistoryHostFragment) getParentFragment())
                        .showPage(DriverHistoryHostFragment.PAGE_RATINGS);
            }
        });

        TripHistoryAdapter adapter = new TripHistoryAdapter(new ArrayList<>(), requireContext(), trip ->
                Toast.makeText(requireContext(), "Detalle del viaje: " + trip.getCode(), Toast.LENGTH_SHORT).show());

        RecyclerView rvTripHistory = view.findViewById(R.id.rvTripHistory);
        rvTripHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTripHistory.setAdapter(adapter);

        DriverHistoryViewModel viewModel = new ViewModelProvider(this).get(DriverHistoryViewModel.class);
        viewModel.getTrips().observe(getViewLifecycleOwner(), adapter::setTrips);
        viewModel.getEarnings().observe(getViewLifecycleOwner(), earnings -> renderEarnings(view, earnings));
    }

    private void renderEarnings(View view, DriverHistoryViewModel.Earnings earnings) {
        ((TextView) view.findViewById(R.id.tvEarningsToday)).setText(money(earnings.today));
        ((TextView) view.findViewById(R.id.tvEarningsWeek)).setText(money(earnings.week));
        ((TextView) view.findViewById(R.id.tvEarningsMonth)).setText(money(earnings.month));

        double max = 0;
        for (double d : earnings.daily) max = Math.max(max, d);

        float density = getResources().getDisplayMetrics().density;
        ViewGroup chart = view.findViewById(R.id.llWeeklyChart);
        for (int i = 0; i < chart.getChildCount() && i < 7; i++) {
            ViewGroup column = (ViewGroup) chart.getChildAt(i);
            TextView value = (TextView) column.getChildAt(0);
            View bar = column.getChildAt(1);
            TextView label = (TextView) column.getChildAt(2);

            value.setText(String.format(Locale.US, "%.0f", earnings.daily[i]));
            label.setText(earnings.dailyLabels[i]);

            float heightDp = max == 0 ? MIN_BAR_DP : Math.max(MIN_BAR_DP, (float) (earnings.daily[i] / max * MAX_BAR_DP));
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            lp.height = Math.round(heightDp * density);
            bar.setLayoutParams(lp);
            bar.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                    i == 6 ? R.color.hg_gold_dark : R.color.hg_gold)));
        }
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.0f", amount);
    }
}
