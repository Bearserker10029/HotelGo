package com.example.hotelgo.auth;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.text.InputType;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.test.core.app.ApplicationProvider;

import com.example.hotelgo.R;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Las pantallas de login reemplazan layouts de FirebaseUI (mismo nombre): la librería las usa con findViewById y
 * convierte cada vista a un tipo concreto, así que si falta un id o cambia su tipo la app se cierra al abrirlas.
 * Estas pruebas inflan cada layout con el tema del login y comprueban ese contrato.
 */
@RunWith(RobolectricTestRunner.class)
public class AuthLayoutsTest {

    private LayoutInflater inflater;

    @Before
    public void setUp() {
        Context app = ApplicationProvider.getApplicationContext();
        inflater = LayoutInflater.from(new ContextThemeWrapper(app, R.style.Theme_HotelGo_Auth));
    }

    private View inflate(@LayoutRes int layout) {
        return inflater.inflate(layout, null, false);
    }

    private static <T extends View> T find(View root, @IdRes int id, Class<T> type) {
        View view = root.findViewById(id);
        assertNotNull("Falta la vista " + root.getResources().getResourceEntryName(id), view);
        assertTrue(root.getResources().getResourceEntryName(id) + " debe ser " + type.getSimpleName()
                + " pero es " + view.getClass().getSimpleName(), type.isInstance(view));
        return type.cast(view);
    }

    private static boolean isEmailInput(EditText field) {
        return (field.getInputType() & InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) != 0;
    }

    private static boolean isPasswordInput(EditText field) {
        return (field.getInputType() & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0;
    }

    @Test
    public void selector_tieneLosDosBotonesQueFirebaseUiConecta() {
        View root = inflate(R.layout.auth_picker);
        find(root, R.id.btnAuthEmail, View.class);
        find(root, R.id.btnAuthGoogle, View.class);
    }

    @Test
    public void correo_primeraPantalla() {
        View root = inflate(R.layout.fui_check_email_layout);
        find(root, R.id.top_progress_bar, LinearProgressIndicator.class);
        find(root, R.id.header_text, TextView.class);
        find(root, R.id.email_layout, TextInputLayout.class);
        assertTrue("El campo de correo debe pedir teclado de correo", isEmailInput(find(root, R.id.email, EditText.class)));
        find(root, R.id.button_sign_in, Button.class);
        find(root, R.id.button_sign_up, Button.class);
        find(root, R.id.email_tos_and_pp_text, TextView.class);
        find(root, R.id.email_footer_tos_and_pp_text, TextView.class);
    }

    @Test
    public void correo_crearCuenta() {
        View root = inflate(R.layout.fui_register_email_layout);
        find(root, R.id.top_progress_bar, LinearProgressIndicator.class);
        find(root, R.id.email_layout, TextInputLayout.class);
        assertTrue(isEmailInput(find(root, R.id.email, EditText.class)));
        find(root, R.id.name_layout, TextInputLayout.class);
        find(root, R.id.name, EditText.class);
        find(root, R.id.password_layout, TextInputLayout.class);
        assertTrue("La contraseña debe ocultarse al escribir", isPasswordInput(find(root, R.id.password, EditText.class)));
        find(root, R.id.button_create, Button.class);
        find(root, R.id.email_footer_tos_and_pp_text, TextView.class);
    }

    @Test
    public void correo_contrasenaDeUnaCuentaExistente() {
        View root = inflate(R.layout.fui_welcome_back_password_prompt_layout);
        find(root, R.id.top_progress_bar, LinearProgressIndicator.class);
        find(root, R.id.heading, TextView.class);
        find(root, R.id.welcome_back_password_body, TextView.class);
        find(root, R.id.password_layout, TextInputLayout.class);
        assertTrue(isPasswordInput(find(root, R.id.password, EditText.class)));
        find(root, R.id.trouble_signing_in, TextView.class);
        find(root, R.id.button_done, Button.class);
        find(root, R.id.email_footer_tos_and_pp_text, TextView.class);
    }

    @Test
    public void correo_recuperarContrasena() {
        View root = inflate(R.layout.fui_forgot_password_layout);
        find(root, R.id.top_progress_bar, LinearProgressIndicator.class);
        find(root, R.id.email_layout, TextInputLayout.class);
        assertTrue(isEmailInput(find(root, R.id.email, EditText.class)));
        find(root, R.id.button_done, Button.class);
        find(root, R.id.email_footer_tos_and_pp_text, TextView.class);
    }
}
