package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminLogAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.SuperadminLogRepository;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.profile.ProfileAvatar;

import java.util.List;

public class SuperadminDashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Avatar del encabezado: abre el perfil del Superadmin
        view.findViewById(R.id.imgHeaderAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.superadminProfileFragment));

        //Obtenemos todos los logs del repositorio
        List<SuperadminLog> todosLosLogs = SuperadminLogRepository.getLogs();

        //Extraemos solo los 3 primeros para el resumen del Dashboard
        List<SuperadminLog> logsRecientes = todosLosLogs.size() > 3 ?
                todosLosLogs.subList(0, 3) : todosLosLogs;

        //Configuramos el RecyclerView
        RecyclerView rvDashboardLogs = view.findViewById(R.id.rvDashboardLogs);
        rvDashboardLogs.setLayoutManager(new LinearLayoutManager(requireContext()));

        //Reutilizamos el Adapter exacto que usamos en la pestaña de Logs
        rvDashboardLogs.setAdapter(new SuperadminLogAdapter(logsRecientes, requireContext(), log ->
                Toast.makeText(requireContext(), "Evento: " + log.getAction(), Toast.LENGTH_SHORT).show()
        ));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Si el Superadmin subió una foto en su perfil, se ve también en el encabezado
        ProfileAvatar.apply(requireView().findViewById(R.id.imgHeaderAvatar), ProfileRepository.ROLE_SUPERADMIN);
    }
}