package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.SuperadminLogRepository;
import com.example.hotelgo.model.SuperadminLog;

public class SuperadminLogDetailsFragment extends Fragment {

    public static final String ARG_LOG_ID = "logId";

    public static Bundle args(int logId) {
        Bundle args = new Bundle();
        args.putInt(ARG_LOG_ID, logId);
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_log_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Evento tocado en la lista
        int logId = getArguments() != null ? getArguments().getInt(ARG_LOG_ID, 1) : 1;
        SuperadminLog log = SuperadminLogRepository.findById(logId);
        if (log == null) {
            Navigation.findNavController(view).navigateUp(); return;
        }

        ((TextView) view.findViewById(R.id.tvLogType)).setText(log.getTypeLabel());
        ((TextView) view.findViewById(R.id.tvLogAction)).setText(log.getAction());
        ((TextView) view.findViewById(R.id.tvLogDescription)).setText(log.getDescription());
        ((TextView) view.findViewById(R.id.tvLogDate)).setText(log.getDateTime());
        ((TextView) view.findViewById(R.id.tvLogUser)).setText(log.getUserName() + " (" + log.getRoleLabel() + ")");
        ((TextView) view.findViewById(R.id.tvLogModule)).setText(log.getModule());

        // Punto de color según el tipo (mismos colores que la lista de logs)
        int dot;
        switch (log.getType()) {
            case SuperadminLog.TYPE_SUCCESS: dot = R.drawable.bg_dot_green; break;
            case SuperadminLog.TYPE_WARNING: dot = R.drawable.bg_dot_gold; break;
            case SuperadminLog.TYPE_SYSTEM: dot = R.drawable.bg_dot_blue; break;
            default: dot = R.drawable.bg_dot_solid_red; break;
        }
        view.findViewById(R.id.viewLogDot).setBackgroundResource(dot);

        // Volver a la lista de logs
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
    }
}
