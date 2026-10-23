package com.example.hotelgo.admin.fragments;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.PhotoUriAdapter;
import com.example.hotelgo.admin.viewmodel.AdminRoomFormViewModel;

/** Paso 3 del wizard: selección múltiple de fotos locales de la habitación. */
public class AdminRoomFormPhotosFragment extends Fragment implements StepValidator {

    private AdminRoomFormViewModel viewModel;
    private PhotoUriAdapter adapter;

    // Selector nativo de imágenes (múltiples). Debe registrarse antes de que el
    // fragmento pase a STARTED, por eso se hace como campo de instancia.
    private final ActivityResultLauncher<String> pickPhotos = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    viewModel.agregarFotos(uris);
                    adapter.notifyDataSetChanged();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_form_step3, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Mismo ViewModel que el formulario contenedor (los pasos son fragments hijos del ViewPager2)
        viewModel = new ViewModelProvider(requireParentFragment()).get(AdminRoomFormViewModel.class);

        RecyclerView rvPhotos = view.findViewById(R.id.rvRoomPhotos);
        rvPhotos.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        adapter = new PhotoUriAdapter(viewModel.getFotos(), position -> {
            viewModel.quitarFoto(position);
            adapter.notifyDataSetChanged();
        });
        rvPhotos.setAdapter(adapter);

        view.findViewById(R.id.btnAddPhotos).setOnClickListener(v ->
                pickPhotos.launch("image/*"));

        // TODO(Firebase Lab 6): subir las URIs de viewModel.getFotos() a Firebase Storage
        // y guardar las URLs descargables en la habitación. Prohibido implementarlo en este hito.
    }

    @Override
    public boolean validate() {
        // Las fotos son opcionales en el prototipo: siempre válido
        return true;
    }
}
