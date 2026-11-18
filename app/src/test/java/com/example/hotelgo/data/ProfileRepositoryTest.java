package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.hotelgo.model.UserProfile;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.File;

/**
 * Robolectric: el perfil de cada rol se guarda en SharedPreferences y no se mezcla con el de otros roles.
 * Los valores iniciales salen de la cuenta autenticada en Firebase (sin sesión, vacíos): aquí se usa un
 * FirebaseApp de mentira (sin red).
 */
@RunWith(RobolectricTestRunner.class)
public class ProfileRepositoryTest {

    private static final String[] ROLES = {ProfileRepository.ROLE_CLIENT, ProfileRepository.ROLE_ADMIN,
            ProfileRepository.ROLE_DRIVER, ProfileRepository.ROLE_SUPERADMIN};

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef")
                    .setApiKey("clave-de-prueba")
                    .setProjectId("proyecto-de-prueba")
                    .build());
        }
        FirebaseAuth.getInstance().signOut();
        for (String role : ROLES) {
            context.getSharedPreferences("perfil_" + role, Context.MODE_PRIVATE).edit().clear().commit();
        }
    }

    @Test
    public void sinSesionYSinEditar_losDatosInicialesVanVacios() {
        for (String role : ROLES) {
            UserProfile p = ProfileRepository.get(context, role);
            assertEquals("", p.getFirstName());
            assertEquals("", p.getLastName());
            assertEquals("", p.getEmail());
            assertEquals("", p.getPhone());
            assertEquals("", p.getAddress());
        }
    }

    @Test
    public void save_persisteElPerfilEditado() {
        UserProfile edited = new UserProfile("María", "Núñez", "maria@correo.com", "999 111 222", "Jr. Cusco 456");
        ProfileRepository.save(context, ProfileRepository.ROLE_CLIENT, edited);

        UserProfile loaded = ProfileRepository.get(context, ProfileRepository.ROLE_CLIENT);
        assertEquals("María", loaded.getFirstName());
        assertEquals("Núñez", loaded.getLastName());
        assertEquals("maria@correo.com", loaded.getEmail());
        assertEquals("999 111 222", loaded.getPhone());
        assertEquals("Jr. Cusco 456", loaded.getAddress());
    }

    @Test
    public void save_enUnRolNoCambiaElPerfilDeOtroRol() {
        ProfileRepository.save(context, ProfileRepository.ROLE_CLIENT,
                new UserProfile("María", "Núñez", "maria@correo.com", "999 111 222", "Jr. Cusco 456"));

        assertEquals("", ProfileRepository.get(context, ProfileRepository.ROLE_ADMIN).getEmail());
        assertNotEquals("María", ProfileRepository.get(context, ProfileRepository.ROLE_DRIVER).getFirstName());
    }

    @Test
    public void soloClienteYTaxistaRegistranDomicilio() {
        assertTrue(ProfileRepository.hasAddress(ProfileRepository.ROLE_CLIENT));
        assertTrue(ProfileRepository.hasAddress(ProfileRepository.ROLE_DRIVER));
        assertFalse(ProfileRepository.hasAddress(ProfileRepository.ROLE_ADMIN));
        assertFalse(ProfileRepository.hasAddress(ProfileRepository.ROLE_SUPERADMIN));
    }

    @Test
    public void documentLabel_yaNoSeMuestraEnNingunRol() {
        for (String role : ROLES) assertNull(ProfileRepository.documentLabel(role));
    }

    @Test
    public void roleLabel_usaElNombreDelRolParaElUsuario() {
        assertEquals("Cliente", ProfileRepository.roleLabel(ProfileRepository.ROLE_CLIENT));
        assertEquals("Administrador de hotel", ProfileRepository.roleLabel(ProfileRepository.ROLE_ADMIN));
        assertEquals("Taxista", ProfileRepository.roleLabel(ProfileRepository.ROLE_DRIVER));
        assertEquals("Superadministrador", ProfileRepository.roleLabel(ProfileRepository.ROLE_SUPERADMIN));
    }

    @Test
    public void photoFile_esUnArchivoPorRolEnElAlmacenamientoInterno() {
        File client = ProfileRepository.photoFile(context, ProfileRepository.ROLE_CLIENT);
        File admin = ProfileRepository.photoFile(context, ProfileRepository.ROLE_ADMIN);

        assertEquals("perfil_cliente.jpg", client.getName());
        assertNotEquals(client, admin);
        assertEquals(context.getFilesDir(), client.getParentFile());
    }
}
