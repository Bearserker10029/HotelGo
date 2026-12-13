package com.example.hotelgo.profile;

import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.R;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.databinding.ProfileEditBinding;
import com.example.hotelgo.model.UserProfile;

import java.util.Locale;

/**
 * Pantalla "Editar perfil" compartida por los 4 roles. El rol llega como argumento de navegación
 * ({@link #ARG_ROLE}, con valor por defecto en cada nav graph) y decide qué campos se muestran.
 */
public class ProfileEditFragment extends Fragment {

    public static final String ARG_ROLE = "role";
    /** true cuando el formulario va dentro de otra pantalla (pestaña Perfil): sin barra superior ni volver al guardar. */
    public static final String ARG_EMBEDDED = "embedded";

    private ProfileEditBinding binding;
    private String role;
    private boolean embedded;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) savePhoto(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = ProfileEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        role = requireArguments().getString(ARG_ROLE, ProfileRepository.ROLE_CLIENT);
        embedded = requireArguments().getBoolean(ARG_EMBEDDED, false);
        if (embedded) binding.layoutTopBar.setVisibility(View.GONE);

        binding.tvRoleLabel.setText(ProfileRepository.roleLabel(role));

        boolean hasAddress = ProfileRepository.hasAddress(role);
        binding.layoutAddress.setVisibility(hasAddress ? View.VISIBLE : View.GONE);
        String document = ProfileRepository.documentLabel(role);
        binding.layoutDocument.setVisibility(document != null ? View.VISIBLE : View.GONE);
        if (document != null) binding.tvDocument.setText(document);

        // Al recrearse (rotación) Android restaura lo que el usuario ya había escrito: no se pisa
        if (savedInstanceState == null) {
            UserProfile profile = ProfileRepository.get(requireContext(), role);
            binding.etFirstName.setText(profile.getFirstName());
            binding.etLastName.setText(profile.getLastName());
            binding.etEmail.setText(profile.getEmail());
            binding.etPhone.setText(profile.getPhone());
            binding.etAddress.setText(profile.getAddress());
        }
        boolean isClient = ProfileRepository.ROLE_CLIENT.equals(role);
        binding.layoutEmergency.setVisibility(isClient ? View.VISIBLE : View.GONE);
        if (isClient && savedInstanceState == null) {
            binding.etEmergencyName.setText(ProfileRepository.emergencyName(requireContext()));
            binding.etEmergencyPhone.setText(ProfileRepository.emergencyPhone(requireContext()));
        }
        refreshAvatar();

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.btnChangePhoto.setOnClickListener(v -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        binding.imgAvatar.setOnClickListener(v -> binding.btnChangePhoto.performClick());
        binding.tvRemovePhoto.setOnClickListener(v -> {
            ProfilePhotoStore.remove(requireContext(), role);
            refreshAvatar();
            Toast.makeText(requireContext(), "Foto eliminada", Toast.LENGTH_SHORT).show();
        });
        binding.btnSaveProfile.setOnClickListener(v -> save());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void savePhoto(Uri uri) {
        binding.btnChangePhoto.setEnabled(false);
        ProfilePhotoStore.saveFromUri(requireContext(), role, uri, success -> {
            if (!isAdded() || binding == null) return;   // la pantalla pudo cerrarse mientras se guardaba
            binding.btnChangePhoto.setEnabled(true);
            if (success) {
                refreshAvatar();
            } else {
                Toast.makeText(requireContext(), "No se pudo guardar la foto", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Pinta la foto si existe; si no, el ícono por defecto con su tinte y margen. */
    private void refreshAvatar() {
        ImageView avatar = binding.imgAvatar;
        if (ProfileAvatar.apply(avatar, role)) {
            binding.tvRemovePhoto.setVisibility(View.VISIBLE);
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int padding = (int) (24 * density);
        avatar.setImageResource(R.drawable.ic_person);
        avatar.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.hg_gold_dark)));
        avatar.setPadding(padding, padding, padding, padding);
        binding.tvRemovePhoto.setVisibility(View.GONE);
    }

    private void save() {
        String firstName = binding.etFirstName.getText().toString().trim();
        String lastName = binding.etLastName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String phone = binding.etPhone.getText().toString().trim();
        String address = binding.etAddress.getText().toString().trim();

        // Se valida en orden de pantalla y se enfoca el primer campo con error
        String error;
        if ((error = ProfileValidator.name(firstName, "tus nombres")) != null) {
            fail(binding.etFirstName, error);
            return;
        }
        if ((error = ProfileValidator.name(lastName, "tus apellidos")) != null) {
            fail(binding.etLastName, error);
            return;
        }
        if ((error = ProfileValidator.email(email)) != null) {
            fail(binding.etEmail, error);
            return;
        }
        if ((error = ProfileValidator.phone(phone)) != null) {
            fail(binding.etPhone, error);
            return;
        }
        boolean hasAddress = ProfileRepository.hasAddress(role);
        if (hasAddress && (error = ProfileValidator.address(address)) != null) {
            fail(binding.etAddress, error);
            return;
        }

        if (ProfileRepository.ROLE_CLIENT.equals(role)) {
            String contactName = binding.etEmergencyName.getText().toString().trim();
            String contactPhone = binding.etEmergencyPhone.getText().toString().trim();
            // Opcional, pero si se llena uno hace falta el otro: un nombre sin número no sirve para llamar
            if (!contactName.isEmpty() || !contactPhone.isEmpty()) {
                if (contactName.isEmpty()) {
                    fail(binding.etEmergencyName, "Ingresa el nombre del contacto");
                    return;
                }
                if ((error = ProfileValidator.phone(contactPhone)) != null) {
                    fail(binding.etEmergencyPhone, error);
                    return;
                }
                if (contactPhone.replaceAll("\\D", "").equals(phone.replaceAll("\\D", ""))) {
                    fail(binding.etEmergencyPhone, "Debe ser un número distinto al tuyo");
                    return;
                }
            }
            ProfileRepository.setEmergencyContact(requireContext(), contactName, contactPhone);
            com.example.hotelgo.firestore.ReservaFirestore.actualizarContacto(contactName, contactPhone);
        }

        ProfileRepository.save(requireContext(), role,
                new UserProfile(firstName, lastName, email, phone, hasAddress ? address : ""));
        Toast.makeText(requireContext(), "Perfil actualizado", Toast.LENGTH_SHORT).show();
        if (!embedded) NavHostFragment.findNavController(this).navigateUp();
    }

    private void fail(EditText field, String message) {
        field.setError(message);
        field.requestFocus();
    }
}
