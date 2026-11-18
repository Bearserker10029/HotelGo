package com.example.hotelgo.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.test.core.app.ApplicationProvider;

import com.example.hotelgo.data.ProfileRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * La foto de perfil se ve también en los encabezados de las otras pestañas (Inicio del cliente, pestañas del Admin y
 * del Superadmin): con foto se pinta recortada al círculo y, sin ella o si se eliminó, vuelve al ícono por defecto.
 */
@RunWith(RobolectricTestRunner.class)
public class ProfileAvatarTest {

    private Context context;
    private ImageView avatar;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        avatar = new ImageView(context);
        borrarFotos();
    }

    @After
    public void tearDown() {
        borrarFotos();
    }

    private void borrarFotos() {
        for (String role : new String[]{ProfileRepository.ROLE_CLIENT, ProfileRepository.ROLE_ADMIN,
                ProfileRepository.ROLE_DRIVER, ProfileRepository.ROLE_SUPERADMIN}) {
            ProfileRepository.photoFile(context, role).delete();
        }
    }

    private void guardarFoto(String role) throws IOException {
        Bitmap bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        try (FileOutputStream out = new FileOutputStream(ProfileRepository.photoFile(context, role))) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
    }

    private void assertIconoPorDefecto() {
        assertEquals(ImageView.ScaleType.FIT_CENTER, avatar.getScaleType());
        assertTrue("El ícono por defecto lleva margen", avatar.getPaddingLeft() > 0);
        assertTrue(avatar.getImageTintList() != null);
    }

    private void assertFotoPintada() {
        assertEquals(ImageView.ScaleType.CENTER_CROP, avatar.getScaleType());
        assertEquals("La foto va sin margen", 0, avatar.getPaddingLeft());
        assertEquals(null, avatar.getImageTintList());
    }

    @Test
    public void applyHeader_sinFoto_muestraElIconoPorDefecto() {
        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_CLIENT);
        assertIconoPorDefecto();
    }

    @Test
    public void applyHeader_conFoto_laPintaSinMargenNiTinte() throws IOException {
        guardarFoto(ProfileRepository.ROLE_CLIENT);

        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_CLIENT);

        assertFotoPintada();
    }

    @Test
    public void applyHeader_alVolverAVerElEncabezadoConLaFotoNueva_laActualiza() throws IOException {
        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_ADMIN);
        assertIconoPorDefecto();

        guardarFoto(ProfileRepository.ROLE_ADMIN);   // el usuario sube la foto en su perfil
        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_ADMIN);

        assertFotoPintada();
    }

    @Test
    public void applyHeader_siSeEliminaLaFoto_vuelveAlIcono() throws IOException {
        guardarFoto(ProfileRepository.ROLE_SUPERADMIN);
        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_SUPERADMIN);
        assertFotoPintada();

        ProfileRepository.photoFile(context, ProfileRepository.ROLE_SUPERADMIN).delete();
        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_SUPERADMIN);

        assertIconoPorDefecto();
    }

    @Test
    public void applyHeader_laFotoDeUnRolNoSeVeEnOtro() throws IOException {
        guardarFoto(ProfileRepository.ROLE_CLIENT);

        ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_ADMIN);

        assertIconoPorDefecto();
    }
}
