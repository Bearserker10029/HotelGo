package com.example.hotelgo.admin.fragments;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelPhotoAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.HotelPhoto;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.storage.StorageHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Alta o edición de un servicio: nombre, descripción, precio (o gratuito) e imágenes. */
public class AdminServiceFormFragment extends Fragment {

    public static final String ARG_SERVICE_ID = "serviceId";

    private static final int MAX_IMAGES = 6;

    private final List<String> imageUris = new ArrayList<>();
    private RecyclerView rvImages;
    private View root;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImages =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES), uris -> {
                if (uris == null) return;
                for (Uri uri : uris) {
                    if (imageUris.size() >= MAX_IMAGES) break;
                    try {
                        // Sin esto, tras reiniciar la app la URI guardada en el caché ya no se puede abrir
                        requireContext().getContentResolver().takePersistableUriPermission(uri,
                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException e) {
                        android.util.Log.w("AdminServiceForm", "La URI no admite permiso persistente: " + uri, e);
                    }
                    imageUris.add(uri.toString());
                }
                showImages();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_service_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        int serviceId = getArguments() != null ? getArguments().getInt(ARG_SERVICE_ID, -1) : -1;
        HotelService editing = serviceId >= 0 ? AdminHotelRepository.findService(serviceId) : null;
        AdminUi.bindTopBar(view, editing == null ? "Nuevo servicio" : "Editar servicio",
                editing == null ? null : editing.getName());

        EditText etName = view.findViewById(R.id.etServiceName);
        EditText etDescription = view.findViewById(R.id.etServiceDescription);
        EditText etPrice = view.findViewById(R.id.etServicePrice);
        SwitchMaterial switchPaid = view.findViewById(R.id.switchPaid);
        View layoutPrice = view.findViewById(R.id.layoutPrice);
        TextView tvPaidHint = view.findViewById(R.id.tvPaidHint);

        switchPaid.setOnCheckedChangeListener((button, paid) -> {
            layoutPrice.setVisibility(paid ? View.VISIBLE : View.GONE);
            tvPaidHint.setText(paid ? "Se cobra aparte de la estadía" : "Incluido gratis para los huéspedes");
        });
        view.findViewById(R.id.rowPaid).setOnClickListener(v -> switchPaid.toggle());

        if (editing != null && imageUris.isEmpty()) {
            etName.setText(editing.getName());
            etDescription.setText(editing.getDescription());
            if (editing.isPaid()) etPrice.setText(String.format(Locale.US, "%.2f", editing.getPrice()));
            imageUris.addAll(editing.getImageUris());
        }
        switchPaid.setChecked(editing == null || editing.isPaid());
        layoutPrice.setVisibility(switchPaid.isChecked() ? View.VISIBLE : View.GONE);

        rvImages = view.findViewById(R.id.rvServiceImages);
        rvImages.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        showImages();

        view.findViewById(R.id.btnAddImages).setOnClickListener(v -> {
            if (imageUris.size() >= MAX_IMAGES) {
                Toast.makeText(requireContext(), "Máximo " + MAX_IMAGES + " imágenes por servicio", Toast.LENGTH_SHORT).show();
                return;
            }
            pickImages.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        view.findViewById(R.id.btnSaveService).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            boolean paid = switchPaid.isChecked();
            double price = 0;

            if (name.isEmpty()) {
                etName.setError("Ingresa el nombre del servicio");
                return;
            }
            if (description.isEmpty()) {
                etDescription.setError("Describe el servicio");
                return;
            }
            if (paid) {
                try {
                    price = Double.parseDouble(etPrice.getText().toString().trim());
                } catch (NumberFormatException e) {
                    price = 0;
                }
                if (price <= 0) {
                    etPrice.setError("Ingresa un precio mayor a 0");
                    return;
                }
            }

            HotelService service = editing != null ? editing : AdminHotelRepository.addService(name, description, price, paid);
            service.setName(name);
            service.setDescription(description);
            service.setPaid(paid);
            service.setPrice(price);
            service.getImageUris().clear();
            service.getImageUris().addAll(imageUris);

            // Lab 5: mantener el caché local en sync con los servicios
            StorageHelper.guardarJsonInterno(requireContext().getApplicationContext(),
                    StorageHelper.SERVICIOS_CACHE, AdminHotelRepository.getServices());
            // Y se publican para que los clientes los vean al reservar en este hotel
            AdminHotelRepository.publishServices();

            Toast.makeText(requireContext(), editing == null ? "Servicio creado" : "Servicio actualizado",
                    Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    private void showImages() {
        List<HotelPhoto> photos = new ArrayList<>();
        for (int i = 0; i < imageUris.size(); i++) {
            photos.add(new HotelPhoto(imageUris.get(i), "Imagen " + (i + 1)));
        }
        rvImages.setAdapter(new HotelPhotoAdapter(photos, photo -> {
            imageUris.remove(photo.getUri());
            showImages();
        }));
        root.findViewById(R.id.tvNoImages).setVisibility(imageUris.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) root.findViewById(R.id.tvImagesTitle)).setText("Imágenes (" + imageUris.size() + "/" + MAX_IMAGES + ")");
    }
}
