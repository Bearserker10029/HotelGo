package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.firestore.HabitacionFirestore;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.admin.viewmodel.AdminRoomFormViewModel;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.storage.StorageHelper;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host del wizard de habitación con 3 pasos: Datos básicos, Precios y Fotos.
 * El deslizamiento del pager está deshabilitado; solo se avanza con el botón
 * inferior tras validar el paso actual. El back (físico o top bar) retrocede
 * un paso antes de salir del formulario.
 */
public class AdminRoomFormFragment extends Fragment {

    private AdminRoomFormViewModel viewModel;
    private ViewPager2 pager;
    private TabLayout tabs;
    private TextView btnPrev;
    private TextView btnNext;
    private final boolean[] pasosCompletados = new boolean[3];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_form_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Alcance de este fragment (no de la Activity): cada "Nueva habitación" empieza con el formulario vacío
        viewModel = new ViewModelProvider(this).get(AdminRoomFormViewModel.class);

        // Modo edición: precargar la habitación recibida como argumento roomId
        Bundle args = getArguments();
        if (!viewModel.isEdicion() && args != null) {
            String roomId = args.getString("roomId");
            if (roomId != null && !roomId.isEmpty()) viewModel.cargar(roomId);
        }

        AdminUi.bindTopBar(view, viewModel.isEdicion() ? "Editar habitación" : "Nueva habitación",
                "Inventario del hotel");
        // bindTopBar asigna su propio listener a btnBack: lo reemplazamos para retroceder pasos
        view.findViewById(R.id.btnBack).setOnClickListener(v -> volverAtras());

        pager = view.findViewById(R.id.pagerRoomForm);
        pager.setUserInputEnabled(false); // swipe deshabilitado: solo botones
        pager.setAdapter(new RoomFormPagerAdapter(this));
        pager.setOffscreenPageLimit(2); // los 3 pasos quedan vivos para validar al guardar

        tabs = view.findViewById(R.id.tabsRoomForm);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("Datos básicos");
                    break;
                case 1:
                    tab.setText("Precios");
                    break;
                default:
                    tab.setText("Fotos");
                    break;
            }
        }).attach();

        btnPrev = view.findViewById(R.id.btnRoomFormPrev);
        btnNext = view.findViewById(R.id.btnRoomFormNext);
        btnPrev.setOnClickListener(v -> volverAtras());
        btnNext.setOnClickListener(v -> avanzarOGuardar());

        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                actualizarBarra(position);
            }
        });
        actualizarBarra(0);

        // Back físico: dentro del wizard retrocede un paso; en el paso 1 sale del formulario
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (pager.getCurrentItem() > 0) {
                            pager.setCurrentItem(pager.getCurrentItem() - 1);
                        } else {
                            setEnabled(false);
                            requireActivity().getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                });
    }

    private Fragment pasoActual() {
        return getChildFragmentManager().findFragmentByTag(
                "f" + pager.getCurrentItem());
    }

    private void avanzarOGuardar() {
        Fragment paso = pasoActual();
        if (!(paso instanceof StepValidator) || !((StepValidator) paso).validate()) return;

        int actual = pager.getCurrentItem();
        marcarCompletado(actual, true);

        if (actual < 2) {
            pager.setCurrentItem(actual + 1);
        } else {
            guardar();
        }
    }

    private void guardar() {
        // Al llegar al paso 3 ya se validaron 1 y 2; se validan de nuevo por si acaso
        for (int i = 0; i < 3; i++) {
            Fragment f = getChildFragmentManager().findFragmentByTag("f" + i);
            if (f instanceof StepValidator && !((StepValidator) f).validate()) {
                pager.setCurrentItem(i);
                return;
            }
        }

        String label = "Hab. " + viewModel.getNumero();
        String estado = "available";
        if (viewModel.isEdicion()) { // conserva el estado (p. ej. mantenimiento) de la habitación que se edita
            for (Room existente : RoomRepository.getAdminRooms()) {
                if (label.equalsIgnoreCase(existente.getNumero()) && existente.getEstado() != null) {
                    estado = existente.getEstado();
                }
            }
        }
        Room room = new Room(label, viewModel.getTipo(), "S/ " + viewModel.getPrecioBase(),
                estado, viewModel.getAdultos(), viewModel.getNinos(), viewModel.getArea());
        if (viewModel.isEdicion()) {
            RoomRepository.updateAdminRoom(room);
        } else {
            RoomRepository.addAdminRoom(room);
        }
        // Lab 5: mantener el caché local en sync con el inventario
        StorageHelper.guardarJsonInterno(requireContext().getApplicationContext(),
                StorageHelper.HABITACIONES_CACHE, RoomRepository.getAdminRooms());
        // Lab 6: también en Firestore (set con el número como id: editar reescribe el mismo documento)
        HabitacionFirestore.guardar(room);
        Toast.makeText(requireContext(), label + (viewModel.isEdicion() ? " actualizada" : " registrada"),
                Toast.LENGTH_SHORT).show();
        Navigation.findNavController(requireView()).navigateUp();
    }

    private void volverAtras() {
        if (pager.getCurrentItem() > 0) {
            pager.setCurrentItem(pager.getCurrentItem() - 1);
        } else {
            Navigation.findNavController(requireView()).navigateUp();
        }
    }

    private void actualizarBarra(int position) {
        btnPrev.setVisibility(position == 0 ? View.INVISIBLE : View.VISIBLE);
        btnNext.setText(position == 2 ? "Guardar" : "Siguiente");
    }

    private void marcarCompletado(int position, boolean completado) {
        pasosCompletados[position] = completado;
        TabLayout.Tab tab = tabs.getTabAt(position);
        if (tab != null) {
            tab.getOrCreateBadge().setVisible(completado);
        }
    }

    private static class RoomFormPagerAdapter extends FragmentStateAdapter {

        RoomFormPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new AdminRoomFormBasicsFragment();
                case 1:
                    return new AdminRoomFormPricingFragment();
                default:
                    return new AdminRoomFormPhotosFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
