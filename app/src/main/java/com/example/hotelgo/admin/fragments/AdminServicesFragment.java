package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelServiceAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;

/** Servicios que ofrece el hotel (wifi, desayuno, spa…) y si tienen costo. */
public class AdminServicesFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Servicios", "Toca un servicio para editarlo");

        NavController nav = NavHostFragment.findNavController(this);
        RecyclerView rv = view.findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new HotelServiceAdapter(AdminHotelRepository.getServices(), service -> {
            Bundle args = new Bundle();
            args.putInt(AdminServiceFormFragment.ARG_SERVICE_ID, service.getId());
            nav.navigate(R.id.action_adminServicesFragment_to_adminServiceFormFragment, args);
        }));

        view.findViewById(R.id.btnAddService).setOnClickListener(v ->
                nav.navigate(R.id.action_adminServicesFragment_to_adminServiceFormFragment));
    }
}
