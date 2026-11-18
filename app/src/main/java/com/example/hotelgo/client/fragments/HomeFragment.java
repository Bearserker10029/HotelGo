package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelAdapter;
import com.example.hotelgo.client.HotelSearchBinder;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.profile.ProfileAvatar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        refreshProfileHeader(view);

        view.findViewById(R.id.btnAvatarHome).setOnClickListener(v -> {
            BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavClient);
            bottomNav.setSelectedItemId(R.id.profileFragment);
        });

        RecyclerView rv = view.findViewById(R.id.rvHotels);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        HotelAdapter adapter = new HotelAdapter(HotelRepository.getFeatured(), R.layout.item_hotel_featured, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.action_homeFragment_to_hotelDetailFragment, args);
        });
        rv.setAdapter(adapter);

        view.findViewById(R.id.tvSeeAll).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_searchFragment));

        TextView tvTitle = view.findViewById(R.id.tvHomeSectionTitle);
        TextView tvEmpty = view.findViewById(R.id.tvHomeEmpty);
        // Sin búsqueda ni filtros: los destacados. Con alguno: los resultados, igual que en Buscar
        HotelSearchBinder.bind(view, (resultados, activo, ciudad) -> {
            busquedaActiva = activo;
            adapter.setItems(activo ? resultados : HotelRepository.getFeatured());
            tvTitle.setText(!activo ? "Hoteles Destacados"
                    : SearchCriteria.hasDates()
                    ? resultados.size() + (resultados.size() == 1 ? " hotel disponible" : " hoteles disponibles")
                      + " • " + SearchCriteria.datesLabel()
                    : resultados.size() + (resultados.size() == 1 ? " resultado" : " resultados"));
            tvEmpty.setVisibility(activo && resultados.isEmpty() ? View.VISIBLE : View.GONE);
        });

        // Los hoteles y las habitaciones llegan de Firestore después de abrir la pantalla: se vuelve a dibujar la lista
        // de destacados (fotos, direcciones y precios) cuando cambian, salvo que haya una búsqueda en curso
        alCambiarDatos = () -> {
            if (busquedaActiva || !isAdded()) return;
            requireActivity().runOnUiThread(() -> adapter.setItems(HotelRepository.getFeatured()));
        };
        HotelRepository.addListener(alCambiarDatos);
        RoomRepository.addListener(alCambiarDatos);
    }

    private boolean busquedaActiva;
    private Runnable alCambiarDatos;

    @Override
    public void onResume() {
        super.onResume();
        // El perfil se edita en otra pantalla: al volver aquí se ven el nombre y la foto nuevos
        if (getView() != null) refreshProfileHeader(getView());
    }

    /** Saludo con el nombre del perfil y el avatar con la foto de perfil (si subió una). */
    private void refreshProfileHeader(View view) {
        ((TextView) view.findViewById(R.id.tvGreeting)).setText("Hola, "
                + ProfileRepository.get(requireContext(), ProfileRepository.ROLE_CLIENT).getFirstName() + " 👋");
        ProfileAvatar.applyHeader(view.findViewById(R.id.imgHomeAvatar), ProfileRepository.ROLE_CLIENT);
    }

    @Override
    public void onDestroyView() {
        if (alCambiarDatos != null) {
            HotelRepository.removeListener(alCambiarDatos);
            RoomRepository.removeListener(alCambiarDatos);
            alCambiarDatos = null;
        }
        super.onDestroyView();
    }
}
