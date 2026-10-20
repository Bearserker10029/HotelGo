package com.example.hotelgo.client.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AuthRepository;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RegisterFragment extends Fragment {

    private static final int DOC_DNI = 0;
    private static final int DOC_PASSPORT = 1;
    private static final int DOC_FOREIGN_CARD = 2;

    private static final int MIN_AGE = 18;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private int docType = DOC_DNI;
    private Calendar birthDate;

    private TextView[] segments;
    private TextView tvDocNumberLabel;
    private EditText etDocNumber;
    private TextView tvBirthDate;
    private ImageView imgPhoto;
    private View imgPhotoPlaceholder;
    private TextView tvPhotoHint;

    // Photo picker del sistema: no requiere permisos de almacenamiento en Android 14+
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) return;
                imgPhoto.setImageURI(uri);
                imgPhoto.setVisibility(View.VISIBLE);
                imgPhotoPlaceholder.setVisibility(View.GONE);
                tvPhotoHint.setText("Toca para cambiar la foto");
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_register, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        imgPhoto = view.findViewById(R.id.imgPhoto);
        imgPhotoPlaceholder = view.findViewById(R.id.imgPhotoPlaceholder);
        tvPhotoHint = view.findViewById(R.id.tvPhotoHint);
        tvDocNumberLabel = view.findViewById(R.id.tvDocNumberLabel);
        etDocNumber = view.findViewById(R.id.etDocNumber);
        tvBirthDate = view.findViewById(R.id.tvBirthDate);

        segments = new TextView[]{
                view.findViewById(R.id.segDni),
                view.findViewById(R.id.segPassport),
                view.findViewById(R.id.segForeignCard)
        };
        for (int i = 0; i < segments.length; i++) {
            final int type = i;
            segments[i].setOnClickListener(v -> selectDocType(type));
        }
        selectDocType(DOC_DNI);

        view.findViewById(R.id.btnPickPhoto).setOnClickListener(v ->
                pickPhoto.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        view.findViewById(R.id.btnBirthDate).setOnClickListener(v -> showBirthDatePicker());

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.tvGoToLogin).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnRegister).setOnClickListener(v -> {
            if (!validate(view)) return;
            v.setEnabled(false);
            // El cliente queda habilitado automáticamente al registrarse
            AuthRepository.register(requireContext(), text(view.findViewById(R.id.etEmail)),
                    text(view.findViewById(R.id.etPassword)), AuthRepository.ROLE_CLIENT, buildProfile(view),
                    new AuthRepository.Callback() {
                        @Override
                        public void onSuccess() {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), "¡Cuenta creada! Bienvenido a HotelGo", Toast.LENGTH_SHORT).show();
                            Navigation.findNavController(v).navigate(R.id.action_registerFragment_to_homeFragment);
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            v.setEnabled(true);
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    /** Datos del formulario que se guardan en Firestore (la foto queda para cuando haya Firebase Storage). */
    private Map<String, Object> buildProfile(View view) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("nombres", text(view.findViewById(R.id.etFirstName)));
        profile.put("apellidos", text(view.findViewById(R.id.etLastName)));
        profile.put("tipoDocumento", docType == DOC_DNI ? "DNI" : docType == DOC_PASSPORT ? "PASAPORTE" : "CARNET_EXTRANJERIA");
        profile.put("numeroDocumento", text(etDocNumber));
        profile.put("fechaNacimiento", tvBirthDate.getText().toString());
        profile.put("telefono", text(view.findViewById(R.id.etPhone)));
        profile.put("domicilio", text(view.findViewById(R.id.etAddress)));
        return profile;
    }

    private void selectDocType(int type) {
        docType = type;
        for (int i = 0; i < segments.length; i++) {
            boolean active = i == type;
            segments[i].setBackgroundResource(active ? R.drawable.bg_segment_active : 0);
            segments[i].setTextColor(ContextCompat.getColor(requireContext(),
                    active ? R.color.hg_ink : R.color.hg_orange));
        }

        etDocNumber.setText("");
        etDocNumber.setError(null);
        switch (type) {
            case DOC_PASSPORT:
                tvDocNumberLabel.setText("NÚMERO DE PASAPORTE");
                etDocNumber.setHint("PE1234567");
                etDocNumber.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
                etDocNumber.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
                break;
            case DOC_FOREIGN_CARD:
                tvDocNumberLabel.setText("NÚMERO DE CARNET DE EXTRANJERÍA");
                etDocNumber.setHint("001234567");
                etDocNumber.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
                etDocNumber.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
                break;
            default:
                tvDocNumberLabel.setText("NÚMERO DE DNI");
                etDocNumber.setHint("72845190");
                etDocNumber.setInputType(InputType.TYPE_CLASS_NUMBER);
                etDocNumber.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
                break;
        }
    }

    private void showBirthDatePicker() {
        Calendar maxDate = Calendar.getInstance();
        maxDate.add(Calendar.YEAR, -MIN_AGE);
        Calendar initial = birthDate != null ? birthDate : maxDate;

        DatePickerDialog dialog = new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
            birthDate = Calendar.getInstance();
            birthDate.set(year, month, day);
            tvBirthDate.setError(null);
            tvBirthDate.setText(String.format(Locale.US, "%02d/%02d/%04d", day, month + 1, year));
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());
        dialog.show();
    }

    private boolean validate(View view) {
        EditText etFirstName = view.findViewById(R.id.etFirstName);
        EditText etLastName = view.findViewById(R.id.etLastName);
        EditText etEmail = view.findViewById(R.id.etEmail);
        EditText etPhone = view.findViewById(R.id.etPhone);
        EditText etAddress = view.findViewById(R.id.etAddress);
        EditText etPassword = view.findViewById(R.id.etPassword);
        EditText etPasswordConfirm = view.findViewById(R.id.etPasswordConfirm);
        CheckBox cbTerms = view.findViewById(R.id.cbTerms);

        boolean ok = true;
        ok &= required(etFirstName, "Ingresa tus nombres");
        ok &= required(etLastName, "Ingresa tus apellidos");

        String doc = text(etDocNumber);
        if (docType == DOC_DNI && !doc.matches("\\d{8}")) {
            etDocNumber.setError("El DNI debe tener 8 dígitos");
            ok = false;
        } else if (docType != DOC_DNI && !doc.matches("[A-Za-z0-9]{6,12}")) {
            etDocNumber.setError("Entre 6 y 12 caracteres alfanuméricos");
            ok = false;
        }

        if (birthDate == null) {
            tvBirthDate.setError("Selecciona tu fecha de nacimiento");
            ok = false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(text(etEmail)).matches()) {
            etEmail.setError("Correo electrónico inválido");
            ok = false;
        }
        if (!text(etPhone).matches("9\\d{8}")) {
            etPhone.setError("Celular de 9 dígitos que empiece con 9");
            ok = false;
        }
        ok &= required(etAddress, "Ingresa tu domicilio");

        if (text(etPassword).length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError("Mínimo " + MIN_PASSWORD_LENGTH + " caracteres");
            ok = false;
        } else if (!text(etPassword).equals(text(etPasswordConfirm))) {
            etPasswordConfirm.setError("Las contraseñas no coinciden");
            ok = false;
        }

        if (ok && imgPhoto.getVisibility() != View.VISIBLE) {
            Toast.makeText(requireContext(), "Agrega una foto de perfil", Toast.LENGTH_SHORT).show();
            ok = false;
        } else if (ok && !cbTerms.isChecked()) {
            Toast.makeText(requireContext(), "Debes aceptar los términos y condiciones", Toast.LENGTH_SHORT).show();
            ok = false;
        }
        return ok;
    }

    private static boolean required(EditText field, String error) {
        if (TextUtils.isEmpty(text(field))) {
            field.setError(error);
            return false;
        }
        return true;
    }

    private static String text(EditText field) {
        return field.getText().toString().trim();
    }
}
