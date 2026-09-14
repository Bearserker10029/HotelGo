package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class SuperadminLogsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_logs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Evento para abrir el detalle del log
        View.OnClickListener openLogDetails = v ->
                Navigation.findNavController(v).navigate(R.id.action_logs_to_logDetails);

        view.findViewById(R.id.cardLog1).setOnClickListener(openLogDetails);
        view.findViewById(R.id.cardLog2).setOnClickListener(openLogDetails);
        view.findViewById(R.id.cardLog3).setOnClickListener(openLogDetails);
        view.findViewById(R.id.cardLog4).setOnClickListener(openLogDetails);
        view.findViewById(R.id.cardLog5).setOnClickListener(openLogDetails);
        view.findViewById(R.id.cardLog6).setOnClickListener(openLogDetails);
    }
}