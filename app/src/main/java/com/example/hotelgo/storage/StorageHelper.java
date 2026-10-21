package com.example.hotelgo.storage;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Storage local del administrador: caché JSON en el almacenamiento interno
 * (openFileOutput/openFileInput con MODE_PRIVATE). La lista de habitaciones y
 * servicios se cachea aquí hasta que en el Lab 6 se reemplace por Firebase.
 */
public final class StorageHelper {

    private static final String TAG = "StorageHelper";

    public static final String HABITACIONES_CACHE = "habitaciones_cache.json";
    public static final String SERVICIOS_CACHE = "servicios_cache.json";

    public static final String HOTELES_CACHE = "hoteles_cache.json";
    public static final String CHECKOUTS_CACHE = "checkouts_cache.json";

    private static final Gson GSON = new Gson();

    private StorageHelper() {
    }

    /** Serializa data con Gson y la escribe en el almacenamiento interno. */
    public static void guardarJsonInterno(Context context, String nombreArchivo, Object data) {
        guardarTextoInterno(context, nombreArchivo, GSON.toJson(data));
    }

    /**
     * Convierte a JSON en el hilo que llama. Sirve para tomar una "foto" de la lista antes de mandar la
     * escritura a un hilo de fondo, así otro hilo no la modifica mientras Gson la recorre.
     */
    public static String toJson(Object data) {
        return GSON.toJson(data);
    }

    /** synchronized: dos hilos que guardan a la vez no mezclan el contenido de un archivo. */
    public static synchronized void guardarTextoInterno(Context context, String nombreArchivo, String json) {
        try (FileOutputStream fos = context.openFileOutput(nombreArchivo, Context.MODE_PRIVATE);
             OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
            writer.write(json);
        } catch (IOException e) {
            Log.e(TAG, "Error al guardar " + nombreArchivo, e);
        }
    }

    /** Lee y deserializa el archivo JSON; devuelve null si no existe o está corrupto. */
    public static <T> T leerJsonInterno(Context context, String nombreArchivo, Class<T> tipo) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.openFileInput(nombreArchivo), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String linea;
            while ((linea = reader.readLine()) != null) {
                sb.append(linea);
            }
            return GSON.fromJson(sb.toString(), tipo);
        } catch (FileNotFoundException e) {
            return null;
        } catch (IOException | JsonParseException e) {
            // JsonParseException: JSON corrupto o de otra versión; se trata como "sin caché" en vez de tumbar la app
            Log.e(TAG, "Error al leer " + nombreArchivo, e);
            return null;
        }
    }

    /** Devuelve los nombres de los archivos internos, uno por línea. */
    public static String listarArchivos(Context context) {
        return String.join("\n", context.fileList());
    }

    public static boolean borrarArchivo(Context context, String nombre) {
        return context.deleteFile(nombre);
    }
}
