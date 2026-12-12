package com.example.hotelgo.storage;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.firebase.auth.FirebaseAuth;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Prueba en el celular, con la sesión de Firebase que ya esté iniciada: sube una foto de perfil de prueba a S3 por
 * la Lambda, la baja a un archivo, comprueba que es una imagen y la borra. Deja la cuenta sin foto de perfil en la nube.
 * Se corre con: adb shell am instrument -w -e class com.example.hotelgo.storage.FotoStoragePerfilDispositivoTest
 *   com.example.hotelgo.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4.class)
public class FotoStoragePerfilDispositivoTest {

    private static final String ROL = "cliente";

    @Test
    public void perfil_sube_baja_y_borra() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertNotNull("Hay que iniciar sesión en la app antes de correr la prueba",
                FirebaseAuth.getInstance().getCurrentUser());

        // Imagen de prueba (franjas de colores) en el almacenamiento temporal de la app
        Bitmap bmp = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint p = new Paint();
        int[] colores = {Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA};
        for (int i = 0; i < colores.length; i++) {
            p.setColor(colores[i]);
            canvas.drawRect(0, i * 80, 480, (i + 1) * 80, p);
        }
        File origen = new File(ctx.getCacheDir(), "prueba_perfil.jpg");
        try (FileOutputStream out = new FileOutputStream(origen)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }

        // 1) Subir
        CountDownLatch subida = new CountDownLatch(1);
        AtomicReference<String> url = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        FotoStorage.subirPerfil(ctx, Uri.fromFile(origen), ROL, new FotoStorage.Resultado() {
            @Override public void ok(String u) { url.set(u); subida.countDown(); }

            @Override public void error(Exception e) { error.set(e); subida.countDown(); }
        });
        assertTrue("La subida tardó demasiado", subida.await(60, TimeUnit.SECONDS));
        assertNull("La subida falló: " + error.get(), error.get());
        assertNotNull(url.get());
        assertTrue("La URL debe ser de la API: " + url.get(), url.get().contains("/fotos/ver/perfiles/"));

        // 2) Bajar (como lo haría otro celular)
        File destino = new File(ctx.getCacheDir(), "perfil_bajado.jpg");
        destino.delete();
        assertTrue("No se pudo bajar la foto de la nube", descargar(ctx, destino));
        Bitmap bajada = BitmapFactory.decodeFile(destino.getPath());
        assertNotNull("Lo bajado no es una imagen", bajada);
        assertTrue(bajada.getWidth() > 0 && bajada.getHeight() > 0);
        // la primera franja era roja: la foto bajada no debe estar corrompida
        int px = bajada.getPixel(bajada.getWidth() / 2, bajada.getHeight() / 12);
        assertTrue("La imagen bajada no es la subida (pixel " + Integer.toHexString(px) + ")",
                Color.red(px) > 180 && Color.green(px) < 90 && Color.blue(px) < 90);

        // 3) Borrar y comprobar que ya no está
        FotoStorage.borrarPerfil(ctx, ROL);
        Thread.sleep(4000);
        File otra = new File(ctx.getCacheDir(), "perfil_bajado_2.jpg");
        otra.delete();
        assertFalse("La foto debería haberse borrado de la nube", descargar(ctx, otra));

        origen.delete();
        destino.delete();
    }

    private boolean descargar(Context ctx, File destino) throws Exception {
        CountDownLatch l = new CountDownLatch(1);
        AtomicBoolean hay = new AtomicBoolean();
        FotoStorage.descargarPerfil(ctx, ROL, destino, ok -> { hay.set(ok); l.countDown(); });
        assertTrue("La descarga tardó demasiado", l.await(60, TimeUnit.SECONDS));
        return hay.get();
    }
}
