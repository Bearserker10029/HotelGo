# HotelGo — Hito 5: Storage local y Notificaciones (instrucciones para Gemini CLI)

> Lee este documento COMPLETO antes de escribir una sola línea de código.
> Tu trabajo es **IMPLEMENTAR en el proyecto Android existente** (NO crear uno nuevo) la funcionalidad
> "Storage local y Notificaciones" del curso **1TEL05 – Servicios y Aplicaciones para IoT (PUCP)**.

---

## 0. PARÁMETROS (edítalos antes de ejecutar)

| Parámetro | Valor |
|---|---|
| **Rol a implementar** | **ADMINISTRADOR DE HOTEL — alcance TOTAL** (todo lo obligatorio de §6.0 **y** todos sus opcionales). |
| **Roles ya hechos por el grupo** | **Cliente, Taxista y Superadmin YA tienen su Hito 5.** **NO los modifiques** (solo léelos como referencia de patrón y para evitar colisiones). |
| **Si algo del rol Admin ya existe** | Reutilízalo y complétalo; no lo dupliques ni lo reescribas sin motivo. |
| **Rama de trabajo** | la rama actual (no cambies de rama) |
| **¿Hacer commit/push?** | **NO**, salvo que el usuario lo pida explícitamente |
| **Idioma de textos de UI** | Español (igual que el resto de la app) |

---

## 1. CONTEXTO DEL PROYECTO

**HotelGo** es un sistema de reservas de alojamiento en hoteles vía app móvil Android **nativa en Java**.
Una misma app sirve a cuatro roles; las funciones dependen del rol autenticado:

| Rol | Qué hace (resumen) |
|---|---|
| **Cliente** | Busca hoteles, reserva (con tarjeta simulada), chatea con el hotel, hace checkout con valoración, pide taxi al aeropuerto (mapa, QR, calificación), ve su historial. **Debe recibir una alerta cuando se le cobra.** |
| **Administrador de hotel** | Gestiona ubicación, fotos, habitaciones y servicios; ve reservas; recibe **alerta de checkout** de un cliente y realiza el cobro (con cargos adicionales: monto, motivo y observación); responde el chat; ve reportes. |
| **Taxista** | Ve y acepta pedidos de taxi, actualiza estados (SOLICITADO → ASIGNADO → EN CAMINO → EN TRASLADO → FINALIZADO), valida el QR del cliente al finalizar. |
| **Superadmin** | Registra hoteles y asigna administrador, activa/desactiva usuarios, ve reportes de reservas por hotel y logs de eventos. |

**Hitos del curso:** …4 RecyclerView → **5 Storage local + notificaciones (este)** → 6 Firebase Auth + Database.
Hoy los datos viven en repositorios en memoria (listas estáticas); en el Hito 6 se reemplazarán por Firebase.
Por eso este hito debe dejar el código **fácil de reemplazar** (marca con `// TODO(Lab6-Firebase)` los puntos que cambiarán).

---

## 2. PASO 0 — EXPLORACIÓN (obligatorio, antes de codificar)

1. Localiza `app/build.gradle` (Module), `AndroidManifest.xml`, la Activity de cada rol y su NavGraph/layouts.
2. **Reporta brevemente al usuario**: `applicationId`/package, `minSdk/targetSdk/compileSdk`, si **View Binding** está habilitado,
   lista de Activities, cómo se organizan los datos (¿repositorios estáticos? ¿ViewModel? ¿Room?) y **qué ya existe** de
   SharedPreferences / archivos / canales / permisos / notificaciones (haz `grep` de `SharedPreferences`, `openFileOutput`,
   `NotificationChannel`, `POST_NOTIFICATIONS`, `Gson`, `Room`).
3. **No dupliques ni rompas lo que ya existe.** Si un rol ya implementó parte (p. ej. un canal), reutilízalo y complétalo.
   **Estudia cómo el grupo resolvió Cliente, Taxista y Superadmin** (sus clases `*Notifications`, `*Session`, el helper de archivos,
   cómo piden el permiso y qué **ids de notificación** usan) y haz el Admin **con el MISMO patrón, nombres y estilo**.
   Antes de elegir ids de notificación para el Admin ejecuta `grep -rn "notify(" app/src/main/java` y evita cualquier id ya usado.
4. Si hay **Firebase** configurado: NO toques `google-services.json`, dependencias de Firebase ni clases que ya lo usen. Tu código debe coexistir.
5. Identifica **dónde integrar en el rol Admin** la UI/lógica nueva (panel, reservas, habitaciones, servicios, hotel, perfil/configuración).
   Si la pantalla ya tiene funciones, **agrega sin eliminar**.
6. Si algo es ambiguo, **elige el default razonable, documéntalo y sigue**. No te bloquees preguntando.

---

## 3. RESTRICCIONES DURAS

- **Java 100 %.** Prohibido crear `.kt` o usar sintaxis Kotlin.
- Prohibido cambiar `applicationId`, el package o el nombre del proyecto. **No subas `minSdk`.**
- **View Binding:** si ya está habilitado, úsalo en las vistas NUEVAS. Si no, actívalo (`buildFeatures { viewBinding true }`) y úsalo solo en lo nuevo.
  No migres pantallas existentes que usan `findViewById`.
- **No agregues librerías pesadas sin necesidad.** Permitidas: **Gson** (JSON), Room y WorkManager solo si el proyecto ya las usa o el rol lo justifica.
  Si añades una dependencia, usa el catálogo de versiones si el proyecto lo tiene (`gradle/libs.versions.toml`).
- Respeta el estilo del código existente (nombres, idioma de comentarios, estructura de paquetes, colores/estilos de los layouts).
- Textos de usuario en español. No hardcodees secretos ni tokens.
- Si editas XML con scripts en Windows, **conserva los finales de línea** del archivo (CRLF/LF) y nunca dejes un `\r` suelto.

---

## 4. CONVENCIONES DEL CURSO (lo que el profesor espera ver)

### 4.1 Storage (Clase 07)

- **SharedPreferences** para datos pequeños (flags, filtros, contadores, tokens, estado de UI).
  `getPreferences()` si es de UNA sola Activity; `getSharedPreferences("nombre", MODE_PRIVATE)` si se comparte.
  Tipos: `boolean, float, int, long, String, Set<String>`. **Guarda SIEMPRE con `edit()....apply()`.**
  **NUNCA `commit()` en el hilo de UI.** Siempre da valor por defecto al leer.
- **Almacenamiento interno** (archivos): `openFileOutput(nombre, Context.MODE_PRIVATE)` (+ `FileOutputStream`/`FileWriter`),
  lectura con `openFileInput` + `BufferedReader`. Para objetos: **JSON con Gson** (`toJson` / `fromJson`) o `ObjectOutputStream`
  (clases `Serializable`). Usa **try-with-resources**. `fileList()` para listar, `deleteFile()` para borrar.
- **Shared storage (texto): Storage Access Framework** — `Intent.ACTION_CREATE_DOCUMENT` + `CATEGORY_OPENABLE` + `setType("text/plain")`
  + `EXTRA_TITLE`, lanzado con `registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), …)`.
  Al volver con `RESULT_OK`: `getContentResolver().openFileDescriptor(uri, "w")` + `FileWriter(pfd.getFileDescriptor())`.
  **No requiere permisos** de escritura desde API 29.
- **Base de datos (Room)**: solo para datos estructurados y repetitivos (p. ej. historial). **Nunca en el UI thread**
  (usa un `ExecutorService` único creado una sola vez + ViewModel/LiveData observando con `getViewLifecycleOwner()`).
  `AsyncTask` está obsoleto: no lo uses.

### 4.2 Notificaciones (Clase 08.1)

1. Manifest: `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`
2. **Canal** (obligatorio ≥ API 26) creado en `onCreate()` con `setDescription()`. Recrearlo es seguro.
3. **Permiso en runtime** (API 33+): `checkSelfPermission == PERMISSION_DENIED` → `ActivityCompat.requestPermissions(this, …, 101)`
   y manejar `onRequestPermissionsResult` con `requestCode == 101` (concedido / denegado una vez / **denegado permanentemente**).
4. `NotificationCompat.Builder`: `setSmallIcon`, `setContentTitle`, `setContentText`, `setPriority`,
   `setContentIntent(PendingIntent … FLAG_IMMUTABLE)`, `setAutoCancel(true)`.
5. Publicar con `NotificationManagerCompat.from(ctx).notify(id, notif)` **SOLO tras verificar `PERMISSION_GRANTED`**;
   si no hay permiso → `Log.e(...)` **sin crashear**.

---

## 5. PATRONES DE CÓDIGO DE REFERENCIA (adáptalos al estilo del proyecto)

### 5.1 Helper de archivos JSON (robusto)

```java
public final class StorageHelper {
    private static final String TAG = "StorageHelper";
    private static final Gson GSON = new Gson();
    private StorageHelper() {}

    public static void guardarJson(Context ctx, String archivo, Object data) {
        String json = GSON.toJson(data);
        try (FileOutputStream fos = ctx.openFileOutput(archivo, Context.MODE_PRIVATE);
             OutputStreamWriter w = new OutputStreamWriter(fos)) {
            w.write(json);
        } catch (IOException e) {
            Log.e(TAG, "Error al guardar " + archivo, e);
        }
    }

    /** Devuelve null si no existe, está vacío o está corrupto (NUNCA debe tumbar la app). */
    public static <T> T leerJson(Context ctx, String archivo, Class<T> tipo) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(ctx.openFileInput(archivo)))) {
            StringBuilder sb = new StringBuilder();
            String linea;
            while ((linea = r.readLine()) != null) sb.append(linea);
            return GSON.fromJson(sb.toString(), tipo);
        } catch (FileNotFoundException e) {
            return null;
        } catch (IOException | JsonParseException e) {   // JsonParseException NO es IOException
            Log.e(TAG, "Error al leer " + archivo, e);
            return null;
        }
    }
}
```

> Modelos serializados con Gson: constructor sin argumentos (puede ser `private`) y **sin `LocalDate`/`Uri`** como campos
> (guarda `long` epoch o `String`).

### 5.2 SharedPreferences por rol (patrón)

```java
public final class RolSession {            // p. ej. AdminSession, ClienteSession
    private static final String PREFS = "rol_prefs";
    private RolSession() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public static int incrementarAperturas(Context c) {
        int n = p(c).getInt("aperturas", 0) + 1;
        p(c).edit().putInt("aperturas", n).apply();
        return n;
    }
    public static void guardarFiltro(Context c, String v) { p(c).edit().putString("filtro", v).apply(); }
    public static String filtro(Context c) { return p(c).getString("filtro", "all"); }
}
```

### 5.3 Canal + permiso + respuesta (en la Activity del rol)

```java
private static final int REQ_NOTIFICATIONS = 101;

private void createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        NotificationChannel ch = new NotificationChannel("channelDefaultPri",
                "Canal notificaciones default", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Avisos generales de la app");
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
}

private void askPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_DENIED) {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
    }
}

@Override
public void onRequestPermissionsResult(int code, @NonNull String[] perms, @NonNull int[] results) {
    super.onRequestPermissionsResult(code, perms, results);
    if (code != REQ_NOTIFICATIONS) return;
    if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) return;          // concedido
    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) {
        Toast.makeText(this, "Sin notificaciones no recibirás las alertas", Toast.LENGTH_LONG).show();   // denegado 1 vez
    } else {
        new AlertDialog.Builder(this)                                                             // denegado permanente
            .setTitle("Activar notificaciones")
            .setMessage("El permiso está bloqueado. Actívalo en Ajustes para recibir las alertas.")
            .setPositiveButton("Abrir ajustes", (d, w) -> startActivity(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())))
            .setNegativeButton("Ahora no", null).show();
    }
}
```

### 5.4 Publicar una notificación (clase `RolNotifications`)

```java
public static void notificar(Context ctx, int id, String titulo, String texto, Intent destino) {
    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra la notificación");
        return;                                                   // sin crashear
    }
    // UPDATE_CURRENT: con el mismo requestCode, sin esto los extras del primer intent quedan fijos
    PendingIntent pi = PendingIntent.getActivity(ctx, id, destino,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, "channelDefaultPri")
            .setSmallIcon(R.drawable.ic_launcher_foreground)       // usa un ícono existente
            .setContentTitle(titulo).setContentText(texto)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi).setAutoCancel(true);
    try {
        NotificationManagerCompat.from(ctx).notify(id, b.build());
    } catch (SecurityException e) {
        Log.e(TAG, "El permiso se revocó antes de publicar", e);
    }
}
```

### 5.5 Exportar con SAF

```java
private final ActivityResultLauncher<Intent> crearDoc = registerForActivityResult(
    new ActivityResultContracts.StartActivityForResult(), r -> {
        if (r.getResultCode() != Activity.RESULT_OK || r.getData() == null || r.getData().getData() == null) return;
        if (!isAdded()) return;                                   // si es Fragment: puede llegar desacoplado
        try (ParcelFileDescriptor pfd = requireContext().getContentResolver().openFileDescriptor(r.getData().getData(), "w");
             FileWriter w = new FileWriter(pfd.getFileDescriptor())) {
            w.write(textoPendiente);
            // éxito → toast + (opcional) notificación "Archivo guardado"
        } catch (IOException | NullPointerException e) { Log.e(TAG, "Error al exportar", e); }
    });

Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TITLE, "reporte.txt");
crearDoc.launch(i);
```

---

## 6. QUÉ IMPLEMENTAR

### 6.0 ADMINISTRADOR DE HOTEL — ALCANCE TOTAL (esto es lo que debes hacer)

Haz primero lo **OBLIGATORIO** y luego **todo lo OPCIONAL**. Adapta nombres/pantallas a lo que exista en el proyecto.

**A) SharedPreferences (clase `AdminSession` o equivalente, solo `apply()`):**
- **OBLIGATORIO:** rol activo + hotel administrado (id y nombre), contador de aperturas (solo si `savedInstanceState == null`),
  **filtros** de Reservas (estado **y rango de fechas**) y de Habitaciones (estado/búsqueda), todos restaurados al abrir la pantalla.
- Opcional: última pestaña visitada (nombre/índice estable, **nunca un `R.id`**) y estado de pestañas internas (ViewPager/TabLayout si existen).

**B) Archivos internos JSON con Gson (hidrata el repositorio, ver §7.1):**
- **OBLIGATORIO:** caché de **habitaciones** (número, tipo, capacidad adultos/niños, área m², precio, estado) y de **servicios**
  del hotel (nombre, descripción, precio, si tiene costo, imágenes). Al abrir la Activity, los repositorios se cargan desde el archivo
  y TODAS las pantallas leen del repositorio. Crear/editar/eliminar vuelve a guardar el archivo.
- **OBLIGATORIO:** **cobros de checkout y cargos adicionales** (monto, motivo y observación de cada cargo; qué checkouts ya se cobraron),
  para que no se pierdan al reiniciar y el reporte de ingresos por servicios siga correcto.
- Opcional: información del hotel (dirección, latitud/longitud, **lugares históricos cercanos**) y **estado de check-in** de huéspedes.
- Si el **chat** cliente↔hotel aún no persiste, persístelo (cada mensaje con **fecha y hora**: es requisito del plan). Revisa primero
  cómo lo dejó el rol Cliente y reutiliza el mismo modelo/archivo para no duplicar.
- **Fotos del hotel/servicios:** las URIs que entrega el *Photo Picker* (`PickVisualMedia`) **no son persistentes** (dejan de abrir
  tras reiniciar). Si el proyecto guarda esas URIs, **copia la imagen** a `getFilesDir()/fotos/` (fuera del hilo de UI, try-with-resources)
  y guarda la **ruta del archivo** en el JSON. Respeta el mínimo de 4 fotos del hotel.

**C) Notificaciones (clase `AdminNotifications` o equivalente):**
- **Canales (con descripción):** uno de **alertas urgentes** (`IMPORTANCE_HIGH`) y uno **general** (`IMPORTANCE_DEFAULT`), creados en `onCreate`.
- **OBLIGATORIO — eventos:**
  1. **Checkout de un cliente** → *"Checkout pendiente de cobro"*: al tocarla abre **la pantalla de cobro de ESE checkout** (extra con su id).
  2. **Mensaje de un cliente con reserva activa** → abre **ese chat** (extra con el código de reserva).
  3. **Nueva reserva recibida** → abre el detalle de esa reserva.
- **Opcional — eventos:** reserva cancelada; **estado del taxista** de un cliente del hotel (*asignado*, *en camino*, *llegó al destino*).
- Permiso 101 con los 3 casos (concedido / denegado una vez / **denegado permanente** → diálogo "Abrir ajustes"), pedido al llegar al
  panel principal; guarda en `onSaveInstanceState` que ya se pidió.
- **Deep link de la notificación:** la Activity del Admin debe ser `singleTop` y manejar `onNewIntent`. En `onCreate`
  procesa el intent **solo si `savedInstanceState == null`** (si no, al rotar vuelve a navegar a la misma pantalla).
- `PendingIntent` con `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`; ids únicos y sin colisión (ver §6.5).

**D) Storage compartido (SAF) — OPCIONAL pero incluido en "total":**
- **Exportar reportes** como `.txt` (o `.csv`) con `ACTION_CREATE_DOCUMENT`: (1) **reporte de ventas** diario/mensual/anual por hotel y
  (2) **reporte de ingresos por servicios adicionales ordenado de menor a mayor monto**. Usa la fecha real (`LocalDate.now()`).
  Al terminar con éxito muestra un Toast y, si el permiso está concedido, una notificación *"Reporte guardado"* que abre un detalle/confirmación.
- Una opción **"Limpiar caché"** (en Perfil/Configuración del Admin) que use `fileList()` + `deleteFile()` y avise cuántos archivos borró
  (confirmación antes de borrar).

**E) Limpieza y calidad (parte del "total"):**
- Mueve cualquier lectura/escritura de archivo que hoy ocurra en el **hilo de UI** a un `ExecutorService` único (o al ViewModel).
- Las escrituras de un mismo archivo van por **un solo hilo** (`newSingleThreadExecutor`) para no desordenarse.
- Si hay **switches de configuración** del Admin que solo se guardan y nada los aplica, aplícalos o quítalos.
- Marca con `// TODO(Lab6-Firebase)` cada punto que migrará a Firebase.

> **Criterio de "total":** tras `force-stop` y reabrir, el Admin conserva habitaciones, servicios, cobros/cargos, filtros y contador;
> recibe las 3 notificaciones obligatorias (con permiso concedido); y con permiso denegado nunca crashea.

### REFERENCIA (NO implementar: estos roles ya los hizo el grupo; úsalos para copiar su patrón y evitar colisiones)

Resumen de lo que debería tener cada uno, por si necesitas compararlo con lo que ya existe en el proyecto:

### 6.1 Cliente
- **SharedPreferences:** última pestaña/filtro usado (p. ej. en "Mis reservas"), **favoritos** (`Set<String>` de ids de hotel —
  ¡copia el set antes de modificarlo!), contador de aperturas.
- **Archivo interno (JSON/Gson):** la **bandeja de notificaciones** (solo las generadas en la app) + estado leído/no leído.
- **Notificaciones:** *"Cobro realizado"* (monto, tarjeta), *"Cargo adicional"* (monto, motivo, observación), *"Reserva confirmada"*,
  *"Taxista asignado / en camino / finalizado"*, *"Mensaje del hotel"*. Al tocar → abrir la pantalla relacionada (deep link).
- **Opcional:** pantalla "Almacenamiento local" de demostración (guardar interno, guardar compartido SAF, listar archivos) y/o exportar
  el historial de reservas con SAF.

### 6.2 Administrador de hotel
**Es el rol que TÚ implementas: ver §6.0 (alcance total).**

### 6.3 Taxista
- **SharedPreferences:** estado *En línea/Desconectado*, **viaje en curso**, switches de configuración (notificaciones push, etc.).
  Si un switch se guarda, **debe tener efecto real** (o no lo muestres).
- **Room (o JSON si el proyecto no usa Room):** historial de viajes finalizados; las ganancias y gráficos salen de ahí.
- **Notificaciones:** *"Nueva solicitud de traslado"* (puede simularse con **WorkManager** a los ~10 s de ponerse en línea;
  cancelarlo al desconectarse y al cerrar sesión) y *"Viaje finalizado"*. Respeta el switch "notificaciones push".
- Al ponerse "En línea" sin permiso: avisar y pedirlo de nuevo.

### 6.4 Superadmin
- **SharedPreferences:** contador de aperturas, **última pestaña** (guarda un **nombre/índice estable, NO un `R.id`**), último filtro de hoteles.
- **Archivo interno (JSON):** lista de **hoteles registrados** (restaurar al abrir) y, si se puede, el **estado de usuarios** (activo/suspendido).
- **Notificaciones:** *"Nuevo hotel registrado"* y *"Usuario activado/suspendido"*.
- **SAF:** el botón "Extraer reporte" de un hotel debe **exportar un `.txt` real** (no solo un Toast). Usa la fecha real (`LocalDate.now()`), no una fija.

### 6.5 Transversal (aplícalo al Admin; los demás roles son referencia)
- **Contador de aperturas:** increméntalo solo cuando `savedInstanceState == null` (si no, cuenta rotaciones).
- **Pide el permiso** al llegar a la **primera pantalla principal** del rol (no sobre el login).
  Guarda en `onSaveInstanceState` el flag "ya pedí el permiso" para no volver a pedirlo al rotar.
- **Ids de notificación sin colisiones.** Todos los roles comparten UN solo proceso: un `id` repetido **reemplaza** la notificación anterior.
  Cliente, Taxista y Superadmin de ESTE proyecto **ya usan ids**: descúbrelos con `grep -rn "notify(\|NOTIF_\|ID_" app/src/main/java`,
  elige para el Admin un **rango libre** (p. ej. un bloque propio como 4001-4999, o el id del checkout si es único y no choca) y documenta el
  mapa completo de rangos en un comentario de `AdminNotifications`. (Como ejemplo de otro repo: admin desde 100 · taxista 2001-2002 ·
  superadmin 3001-3002 · cliente 9001 y 10000+; **no los asumas, verifica los de este proyecto**.)
- Deja `// TODO(Lab6-Firebase)` donde los datos se vayan a migrar.

---

## 7. ERRORES REALES YA COMETIDOS (NO LOS REPITAS)

1. **Caché que se leía en la pantalla pero el repositorio en memoria seguía con la data semilla.** Resultado: al crear algo tras reiniciar,
   se guardaba "semilla + lo nuevo" y **se perdía lo anterior**; además editar un ítem cacheado creaba un **duplicado** (`findById` devolvía `null`)
   y el siguiente id se repetía. **Solución:** *hidratar el repositorio UNA vez desde el archivo* (`init(Context)` idempotente y `synchronized`,
   llamado en `onCreate` de la Activity) y que TODAS las pantallas lean del repositorio. Recalcula el `nextId` como `max(id)+1`.
2. **`JsonParseException` no es `IOException`:** un JSON corrupto tumbaba la app al abrir. Captúralo en el helper y devuelve `null`.
3. **Ids de notificación repetidos entre roles** (dos roles usando 2001/2002). Ver §6.5.
4. **`PendingIntent` con el mismo `requestCode` y extras distintos** mostraba el texto de la primera notificación. Usa
   `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`.
5. **Permiso pedido de nuevo al rotar** (el flag era un campo no persistido). Guárdalo en `onSaveInstanceState`.
6. **Contador de aperturas inflado por rotaciones.** Guard `savedInstanceState == null`.
7. **Guardar un `R.id` en SharedPreferences:** los ids cambian entre builds. Guarda un nombre o un índice.
8. **`getStringSet()` devuelve la instancia interna:** modificarla directamente corrompe el guardado. Copia: `new HashSet<>(prefs.getStringSet(...))`.
9. **Dos escrituras de archivo seguidas desde hilos distintos** (cobro + cargo adicional) podían terminar desordenadas.
   Usa un `Executors.newSingleThreadExecutor()` para las escrituras de ese archivo.
10. **Hora fija en notificaciones guardadas** ("Ahora" para siempre). Guarda el timestamp y recalcula la etiqueta al restaurar.
11. **Switches de configuración que se guardaban pero nada los aplicaba.** O los aplicas o los quitas.
12. **Fallbacks silenciosos** (`findById` que devuelve el primer elemento si no halla el id). Devuelve `null` y maneja el caso.
13. **Leer/escribir archivos grandes en el hilo de UI.** Para pocos KB es tolerable; si crece, usa un executor.

---

## 8. PLAN DE TRABAJO SUGERIDO

1. **Paso 0** (exploración + reporte breve).
2. **Infraestructura:** reutiliza el `StorageHelper` que el grupo ya hizo para los otros roles (si no existe, créalo según §5.1; verifica que
   capture `JsonParseException`), `build.gradle` (Gson si falta), y define los ids de notificación del Admin sin colisión.
3. **Solo el rol Admin**, en este orden: `AdminSession`/prefs (§6.0-A) → caché JSON con hidratación de repositorios (§6.0-B, incluye cobros/cargos
   y fotos) → canales + permiso 101 + deep link `singleTop` (§6.0-C) → los 3 eventos obligatorios y luego los opcionales →
   SAF de reportes y "Limpiar caché" (§6.0-D) → limpieza de hilos y switches (§6.0-E).
4. **Compila** (`./gradlew assembleDebug`; en Windows `gradlew.bat`) y corrige hasta que pase. Si hay tests, ejecútalos.
5. **Verifica en emulador** (API ≥ 34) con los casos de §9.
6. **Reporte final** (§10).

---

## 9. VERIFICACIÓN MANUAL (emulador / dispositivo)

Reemplaza `<APP_ID>` por el `applicationId`. Comandos útiles (`adb`):

```bash
adb shell pm clear <APP_ID>                                          # datos limpios
adb shell pm grant  <APP_ID> android.permission.POST_NOTIFICATIONS   # conceder
adb shell pm revoke <APP_ID> android.permission.POST_NOTIFICATIONS   # revocar
adb shell am force-stop <APP_ID>                                     # cierre real (prueba persistencia)
adb shell run-as <APP_ID> ls files                                   # archivos internos creados
adb shell run-as <APP_ID> cat files/<archivo>.json                   # contenido del caché
adb shell run-as <APP_ID> cat shared_prefs/<prefs>.xml               # contenido de SharedPreferences
adb shell dumpsys notification --noredact | grep -A3 "pkg=<APP_ID>"  # notificaciones publicadas
adb logcat -s <TAG>:*                                                # logs de tus clases
```

Casos obligatorios:
1. **Permiso concedido:** la notificación aparece, al tocarla abre la pantalla correcta y se descarta sola (`setAutoCancel`).
2. **Permiso denegado una vez:** Toast de aviso; el evento ocurre, `Log.e` "Sin permiso…", **sin notificación y sin crash**.
3. **Denegado permanentemente** (negar 2 veces): aparece tu diálogo con **"Abrir ajustes"** y este abre los ajustes de notificaciones de la app.
4. **Persistencia:** crea datos → `force-stop` → reabre → los datos siguen ahí; el contador de aperturas sube de 1 en 1.
5. **Rotación:** gira la pantalla (`adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1`):
   no se vuelve a pedir el permiso ni se infla el contador.
6. **Caché + repositorio:** inyecta/crea un ítem en una sesión, reinicia, crea otro: **deben existir ambos**, sin duplicados ni ids repetidos.
7. **Archivo corrupto:** escribe basura en un JSON de caché y abre la app: **no debe crashear**.

---

## 10. DEFINICIÓN DE "TERMINADO" Y REPORTE FINAL

Terminado = compila ✔ · casos §9 probados (o explícitamente marcados como NO probados) ✔ · sin `commit()` en UI ✔ ·
sin `.kt` ✔ · Firebase intacto ✔ · ids de notificación sin colisión ✔.

Entrega al final, en español y conciso:
1. **Archivos creados/modificados** (1 línea cada uno).
2. **Qué implementaste en el Admin** (tabla: ítem de §6.0 A/B/C/D/E · hecho / parcial / no hecho · archivo clave). Indica cuáles opcionales NO hiciste y por qué.
3. **Decisiones de integración** (qué reutilizaste, qué dejaste con `TODO(Lab6-Firebase)`).
4. **Cómo probarlo manualmente** (los casos de §9 aplicados a esta app).
5. **Lo que NO pudiste verificar o quedó pendiente**, con honestidad. No afirmes que algo funciona si no lo ejecutaste.

> Prohibido: inventar APIs, dejar código sin compilar, borrar funcionalidades existentes, hacer commit/push sin permiso.
