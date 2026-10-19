# Hito 5 — Taxista: Storage local y Notificaciones

**Entrega:** 20 de octubre (Laboratorio 5)
**Rol:** Taxista / Conductor

Este documento explica **qué se implementó, por qué se eligió cada herramienta y cómo funciona**, para que todo el grupo pueda entenderlo y explicarlo en la exposición.

---

## 1. Qué pide el Hito 5

Según el **Plan de proyecto**, el Hito 5 exige dos cosas:

1. **Storage local**: que la app guarde datos en el celular y no los pierda al cerrarse.
2. **Notificaciones**: avisos al usuario cuando pasa algo importante.

Hasta el Hito 4 los datos vivían en **memoria** (repositorios con listas fijas). Si cerrabas la app, todo volvía a su estado inicial. El Hito 5 resuelve eso.

---

## 2. Resumen de lo implementado

| Qué | Herramienta | Para qué en el taxista |
|---|---|---|
| Recordar configuraciones | **SharedPreferences** | Estado "En línea / Desconectado", los switches de Configuración y el viaje en curso |
| Guardar el historial de viajes | **Room** (base de datos) | Cada viaje finalizado queda guardado aunque se cierre la app; las ganancias y el gráfico se calculan desde ahí |
| No congelar la app | **ExecutorService** | Room trabaja en un hilo secundario |
| Actualizar la pantalla sola | **ViewModel + LiveData** | El Historial se refresca solo cuando se guarda un viaje |
| Avisar al taxista | **Notificaciones** | "Nueva solicitud de traslado" y "Viaje finalizado" |
| Simular un pedido entrante | **WorkManager** | Programa el aviso de nueva solicitud |

---

## 3. Justificación de cada herramienta

Todo se basa en las clases del curso (Prof. Oscar Díaz).

### 3.1 SharedPreferences — *Clase 07: Storage*

**Qué es:** un pequeño archivo de pares **clave → valor**, como un diccionario. Ejemplo: `online → true`.

**Por qué:** el profe lo recomienda para **datos pequeños** como configuraciones, flags o tokens (máximo ~1.42 MB). Guardar si el taxista está en línea es exactamente eso: un sí o un no.

**Regla del profe que seguimos:** guardar con `apply()` y no con `commit()`. `apply()` escribe en segundo plano; `commit()` puede congelar la pantalla.

### 3.2 Room — *Clase 07: Storage – Extra – Database*

**Qué es:** una librería oficial de Android que facilita usar **SQLite**, la base de datos que ya viene en cada celular. En vez de escribir SQL a mano, se escriben clases Java con anotaciones y Room genera el resto.

**Por qué:** el profe indica que la base de datos es *ideal para data estructurada y repetitiva*. Un historial de viajes es eso: muchas filas con la misma forma (código, ruta, monto, fecha).

**Por qué no SharedPreferences para el historial:** SharedPreferences sirve para valores sueltos, no para listas que crecen.

**Las 3 piezas que exige el profe:**

| Pieza | Qué representa | Nuestra clase |
|---|---|---|
| **Entity** | Una **tabla**; cada objeto es una fila | `DriverTripEntity` → tabla `driver_trips` |
| **DAO** | Las **operaciones**: insertar, consultar, contar | `DriverTripDao` |
| **Database** | La base completa, creada **una sola vez** (Singleton) | `HotelGoDatabase` → archivo `hotelgo.db` |

**Más el Repository:** el profe aclara que *el acceso a base de datos no se puede realizar en el UI Thread*, así que se usa una clase intermedia que trabaja en segundo plano: `DriverTripRepository`.

### 3.3 ExecutorService — *Clase 04.1: Background jobs*

**Qué es:** un grupo de hilos de trabajo listos para usar.

**Por qué:** el profe enseña dos reglas del hilo principal (UI Thread): **no bloquearlo** con tareas pesadas y **solo tocar la pantalla desde él**. Guardar en la base de datos es una tarea que no debe hacerse ahí.

**Cómo lo hicimos (patrón del profe):** el pool se crea **una sola vez** en una clase `Application` llamada `ApplicationThreads`, registrada en el `AndroidManifest.xml`. Crear hilos es costoso, por eso no se crean en cada pantalla.

### 3.4 ViewModel + LiveData — *Clase 04.1 y Clase 06.1*

**Qué es:**
- **ViewModel:** guarda los datos de una pantalla y sobrevive aunque se gire el celular.
- **LiveData:** un dato "observable". Cuando cambia, avisa a la pantalla.

**Por qué:** el PDF de Room dice que para mostrar datos de la base de datos *debe utilizar ViewModel* con el patrón **observer**. Así, cuando se guarda un viaje nuevo, el Historial se actualiza solo, sin recargar nada.

**Regla del profe que seguimos:** en un Fragment, observar con `getViewLifecycleOwner()` y no con `this`.

### 3.5 Notificaciones

**Por qué:** es la segunda mitad del Hito 5.

**Cómo funcionan:**
1. Se crea el **canal** (`hg_driver_trips`) con validación de versión `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O`, asignándole nombre ("Viajes del taxista"), importancia alta (`IMPORTANCE_HIGH`) y descripción explícita con `setDescription()` ("Alertas de solicitudes de viajes y confirmaciones de traslados") según las pautas de la Clase 08.1.
2. Se gestiona el **permiso** `POST_NOTIFICATIONS` (obligatorio desde Android 13) usando el flujo oficial del curso (código de solicitud `REQ_NOTIFICATIONS = 101` y callback `onRequestPermissionsResult` idéntico a `AdminActivity`):
   - Si se concede: se registra en el log.
   - Si se deniega temporalmente (`shouldShowRequestPermissionRationale`): se muestra un Toast educativo advirtiendo que no recibirá solicitudes de viajes.
   - Si se deniega permanentemente: se despliega un `AlertDialog` que guía al taxista a la pantalla de Ajustes del sistema (`Settings.ACTION_APP_NOTIFICATION_SETTINGS`).
3. Antes de publicar (`notify`), se valida `hasPermission()`; si falta el permiso, se emite un `Log.e` explicativo en consola y se aborta el envío de forma segura.
4. Las notificaciones respetan el switch **"Notificaciones push"** de Configuración (`DriverPreferences.isPushEnabled`). Si el taxista lo apaga, se registra en log y no se emite la notificación.
5. Al tocar la notificación, un `PendingIntent` con `NavDeepLinkBuilder` abre directamente la pantalla correspondiente en `DriverActivity` (`HomeFragment` para nuevo viaje o `HistoryFragment` para viaje finalizado).

### 3.6 WorkManager — *Clase 04.1: Background jobs*

**Qué es:** una herramienta para **programar tareas** que se ejecutan aunque la app esté minimizada.

**Por qué:** todavía no tenemos la API REST del sistema de taxistas, que llega en el Hito 6. Para demostrar la notificación de "nueva solicitud", **simulamos** que llega un pedido 10 segundos después de que el taxista se pone en línea.

**Es opcional:** el hito pide notificaciones, no WorkManager. Lo usamos porque el profe lo enseñó y hace la demo más realista. Cuando exista la API, este Worker consultará los pedidos reales.

---

## 4. Diferencias con los PDFs del profe (y por qué)

| En el PDF | Lo que usamos | Motivo |
|---|---|---|
| `AsyncTask` para insertar en Room | `ExecutorService` | En la Clase 04.1 el mismo profe indica que `AsyncTask` está **obsoleto** y no debe usarse con nuestra API mínima (34). `ExecutorService` es la alternativa que él enseña. |
| Room versión `2.2.5` | Room versión `2.7.2` | La 2.2.5 es de 2020 y puede dar errores con las herramientas actuales del proyecto. **El código es igual**: las mismas anotaciones `@Entity`, `@Dao` y `@Database`. |

Es decir: seguimos lo que enseña el profe y solo actualizamos lo que estaba desactualizado, usando sus propias alternativas.

---

## 5. ¿Room o SharedPreferences? Decisión del grupo

El Hito 5 pide **"Storage local"**, pero el Plan de proyecto **no obliga a usar Room**. Lo que define qué herramienta usar es el **tipo de dato** que se guarda.

### 5.1 El criterio del profe (Clase 07)

| Herramienta | Para qué la recomienda | Ejemplos en HotelGo |
|---|---|---|
| **SharedPreferences** | Datos **pequeños y sueltos**, tipo clave → valor (máx. ~1.42 MB) | "¿Estoy en línea?", último filtro usado, switches de configuración |
| **Room** | Datos **estructurados y repetitivos**: listas de cosas con la misma forma | Historial de viajes, reservas, notificaciones, mensajes |

**Preguntas rápidas para decidir:**

| Pregunta | Si la respuesta es sí… |
|---|---|
| ¿Guardo **muchos elementos con la misma forma** (viajes, reservas, mensajes)? | Room |
| ¿La cantidad **crece** con el uso? | Room |
| ¿Necesito **buscar, filtrar, ordenar o sumar** esos elementos? | Room |
| ¿Es **un solo valor** (en línea, idioma, último filtro)? | SharedPreferences |

Que crezca es una señal, pero la razón de fondo es que sea **una lista de registros que se consulta**. Eso es lo que el profe llama *"data estructurada y repetitiva"*.

### 5.2 Ventajas y desventajas

**SharedPreferences**

| ✅ Ventajas | ❌ Desventajas |
|---|---|
| Muy simple: 2 o 3 líneas para guardar y leer | No sirve para listas: habría que convertir todo a un texto JSON |
| No necesita dependencias extra | Para agregar **un** elemento hay que leer y reescribir **todo** |
| No requiere hilos en segundo plano (con `apply()`) | No se puede consultar ni filtrar ("ganancias de hoy" hay que calcularlo a mano) |
| Ideal para configuraciones | Límite de tamaño (~1.42 MB) |

**Room**

| ✅ Ventajas | ❌ Desventajas |
|---|---|
| Hecho para listas: insertar un elemento no toca los demás | Más código: Entity + DAO + Database + Repository |
| Consultas SQL (`@Query`) para filtrar, ordenar y sumar | Necesita dependencias (`room-runtime` + `room-compiler`) |
| Con `LiveData`, la pantalla se actualiza sola cuando cambian los datos | **Prohibido en el hilo principal**: obliga a usar hilos en segundo plano |
| Escala bien aunque haya cientos de registros | Hay que subir `version` cada vez que cambia una tabla |
| Sirve como copia local para el Hito 6 (Firebase / API) | Una base compartida exige coordinarse en el grupo |

### 5.3 Por qué el taxista usa las dos

| Dato del taxista | Tipo | Herramienta |
|---|---|---|
| En línea / desconectado | Valor suelto (sí/no) | SharedPreferences |
| Switches de Configuración | Valores sueltos | SharedPreferences |
| Viaje en curso | Un solo registro temporal | SharedPreferences |
| **Historial de viajes** | **Lista que crece** | **Room** |

**Por qué el historial de viajes va en Room:** cumple las tres condiciones.

1. **Muchos elementos con la misma forma:** cada viaje tiene código, ruta, monto y fecha.
2. **Crece:** cada viaje finalizado agrega un registro más (los datos de ejemplo ya traen ~50 viajes).
3. **Se consulta:** se ordena por fecha (`ORDER BY finished_at DESC`) y se suman montos para las ganancias de Hoy, Semana y Mes y para el gráfico semanal.

En cambio, "¿estoy en línea?" nunca crece ni se consulta: siempre es un solo sí o no. Por eso va en SharedPreferences.

Se **podría** guardar el historial en SharedPreferences como un texto JSON, pero:
- iría contra el criterio del profe, que podría observarlo en la revisión;
- cada viaje nuevo obligaría a reescribir todo el historial;
- las ganancias de Hoy, Semana y Mes, y el gráfico, tendrían que calcularse recorriendo todo a mano.

Además, usando las dos se demuestran **ambas técnicas de la Clase 07** en la exposición.

### 5.4 Decisión para el resto de roles

**Acordado:**
1. **Una sola base de datos para toda la app: `hotelgo.db`** (clase `HotelGoDatabase`). Nadie crea otra base.
2. **Cada rol agrega sus propias tablas** dentro de esa base.
3. **Room solo si el rol guarda listas.** Si solo guarda valores sueltos, basta SharedPreferences.

```
hotelgo.db
 ├── driver_trips     ← Taxista (ya implementado)
 ├── ...              ← tablas que agregue cada rol
```

**Por qué una sola base:** es lo que enseña el profe (la clase `Database` agrupa todas las entidades y es un Singleton); es la misma app en el mismo celular; y si algún día dos tablas se relacionan (un viaje con su reserva), deben estar en la misma base.

**Por completar en el grupo:**

| Rol | ¿Qué guarda localmente? | ¿Room o SharedPreferences? |
|---|---|---|
| Taxista | Historial de viajes / configuración | **Room + SharedPreferences** ✅ |
| Cliente | | |
| Admin | | |
| Superadmin | | |

### 5.5 ¿Por qué archivos internos y Storage Access Framework (SAF) NO aplican en el rol Taxista?

En la **Clase 07 (Storage)** se presentan cuatro alternativas de persistencia:
1. **SharedPreferences:** Pares clave-valor ligeros en XML privado (ideal para flags y configuraciones).
2. **Archivos en almacenamiento interno (`openFileOutput` / `openFileInput` con `MODE_PRIVATE`):** Archivos planos dentro del sandbox privado de la aplicación (usados p.ej. en el rol Administrador para cachear respuestas JSON completas de habitaciones y servicios vía `StorageHelper`).
3. **Storage Access Framework (SAF / `Intent.ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`):** Permite al usuario seleccionar un destino en el almacenamiento compartido o externo para exportar o importar archivos visibles (usado p.ej. en Cliente y Superadmin para descargar comprobantes de reserva o reportes de hoteles a la carpeta Descargas).
4. **Base de datos (Room / SQLite):** tablas estructuradas con consultas (`@Query`), ordenamiento y observación reactiva mediante `LiveData`.

**Justificación para el Taxista:**
- **No se usan archivos internos (JSON plano):** el historial de viajes es una lista que crece. En un archivo `trips.json`, cada viaje finalizado obligaría a leer el archivo completo, agregar el registro y reescribirlo todo. Con Room, `insert()` agrega solo la fila nueva, la consulta `ORDER BY finished_at DESC` entrega la lista ordenada y el `LiveData` refresca el Historial solo. Las ganancias (Hoy, últimos 7 días, Mes) y el gráfico se calculan en `DriverHistoryViewModel` a partir de esa lista.
- **No se usa SAF:** SAF sirve para que el usuario **exporte o importe** un archivo visible en su teléfono (p. ej. descargar un comprobante). El taxista no necesita exportar nada: sus datos se consultan dentro de la app. Agregar SAF aquí sería forzar una función que el rol no pide.

> En resumen: el taxista cubre el Storage local con **SharedPreferences** (valores sueltos) + **Room** (historial). Archivos internos y SAF ya se demuestran en otros roles.

### 5.6 Modo oscuro y Ahorro de datos (alcance en el Hito 5)

Los switches **Modo oscuro** (`KEY_DARK`) y **Ahorro de datos** (`KEY_DATA_SAVER`) de Configuración **solo se guardan** en SharedPreferences y se restauran al volver a la pantalla. **En este hito no cambian el comportamiento de la app**, y es a propósito:

- **Modo oscuro:** aplicar `AppCompatDelegate.setDefaultNightMode(...)` no tendría efecto visible, porque el tema `Theme.HotelGo.Client` hereda de `MaterialComponents.Light` (no de `DayNight`) y el proyecto no tiene `values-night/` con colores oscuros. Además, ese método cambia el modo de **toda la app** (los 4 roles), no solo del taxista. Para hacerlo bien se necesita un tema `DayNight` y una paleta `hg_*` nocturna, que es trabajo compartido del grupo.
- **Ahorro de datos:** hoy no hay red que ahorrar (los datos son locales). Se usará en el Hito 6, cuando el taxista consulte la API REST (p. ej. espaciar las consultas de nuevos pedidos y no cargar imágenes).

El único switch que sí actúa en el Hito 5 es **Notificaciones push** (`KEY_PUSH`).

---

## 6. Cómo fluye todo (de principio a fin)

### Flujo A — Ponerse en línea
1. El taxista activa el switch **"En línea"** en Inicio.
2. Si el permiso de notificaciones no ha sido concedido, se muestra un Toast educativo de advertencia y se solicita automáticamente el permiso. Si las notificaciones push están apagadas en Configuración, también se le advierte.
3. Se guarda `online = true` en **SharedPreferences**.
4. Se programa un **WorkManager** para simular la llegada de un pedido dentro de 10 segundos (`NewTripWorker`).
5. A los 10 segundos llega la notificación de alta prioridad **"Nueva solicitud de traslado"**.
6. Si cierra y vuelve a abrir la app, el switch **sigue encendido**.

### Flujo B — Finalizar un viaje
1. El taxista acepta un viaje en Inicio.
2. Pasa a la pantalla **"En curso"** con los datos de **ese** viaje (pasajero, origen, destino).
3. Toca "Llegué al punto de recojo" y luego "Finalizar viaje".
4. Simula el escaneo del QR.
5. El viaje se **guarda en Room** (en segundo plano, con el ExecutorService).
6. Llega la notificación **"Viaje finalizado • S/ 45.00"**.
7. En **Historial**, el viaje aparece arriba y las tarjetas **Hoy / Semana / Mes** y el **gráfico semanal** suben S/ 45, todo **automáticamente** (gracias a LiveData).
8. Si cierra y vuelve a abrir la app, el viaje **sigue ahí**.

### Flujo C — Viaje en curso que no se pierde
1. Al aceptar un viaje, sus datos (pasajero, origen, destino) se guardan en **SharedPreferences**.
2. Si el taxista cambia de pestaña o **cierra la app a mitad del viaje**, al volver a "En curso" lo recupera, incluso si ya estaba "En traslado".
3. Al finalizarlo, se borra de SharedPreferences.
4. Si no hay viaje aceptado, "En curso" muestra **"Sin viaje en curso"** y un botón para ir a los viajes disponibles.

### Flujo D — Configuración
1. En **Perfil → Configuración**, los 4 switches se guardan en **SharedPreferences**:
   - **Notificaciones push (`KEY_PUSH`):** si se apaga, `DriverNotifications` no publica notificaciones (queda registrado en Logcat).
   - **Promociones (`KEY_PROMO`), Modo oscuro (`KEY_DARK`) y Ahorro de datos (`KEY_DATA_SAVER`):** solo se guardan; se aplicarán en el Hito 6 (ver sección 5.6).
2. Al volver a entrar, los switches aparecen como se dejaron.

### Flujo E — Cierre de sesión (Logout limpio)
1. En **Perfil**, al presionar **"Cerrar sesión"**:
2. Se cambia automáticamente el estado a desconectado (`online = false` en `DriverPreferences`).
3. Se cancela cualquier tarea pendiente en `WorkManager` (`NewTripWorker.cancel()`) para evitar notificaciones huérfanas con la sesión cerrada.
4. Se finaliza la actividad de forma limpia retornando a la pantalla de selección.

---

## 7. Archivos nuevos y modificados

### Nuevos

| Archivo | Qué hace |
|---|---|
| `ApplicationThreads.java` | Crea el pool de hilos una sola vez para toda la app |
| `data/local/DriverPreferences.java` | Lee y guarda las preferencias del taxista (en línea y switches de Configuración) y su viaje en curso |
| `data/local/DriverTripEntity.java` | La tabla `driver_trips` |
| `data/local/DriverTripDao.java` | Operaciones sobre la tabla |
| `data/local/HotelGoDatabase.java` | La base de datos `hotelgo.db` (Singleton) |
| `data/DriverTripRepository.java` | Puente entre la app y Room; trabaja en segundo plano. Carga ~3 semanas de viajes de ejemplo la primera vez |
| `driver/viewmodel/DriverHistoryViewModel.java` | Entrega los 20 viajes más recientes, calcula las ganancias (Hoy, últimos 7 días, mes) y los datos del gráfico |
| `driver/DriverNotifications.java` | Canal (con `SDK_INT >= O` y `setDescription`), verificación de permiso con `Log.e` y notificaciones del taxista |
| `driver/NewTripWorker.java` | Tarea de WorkManager que simula un pedido nuevo |

### Modificados

| Archivo | Cambio |
|---|---|
| `driver/DriverActivity.java` | Crea el canal y pide el permiso con el flujo de clase (código 101 + `onRequestPermissionsResult`, igual que `AdminActivity`): aviso si se deniega y diálogo a Ajustes si es permanente |
| `driver/fragments/HomeFragment.java` | El switch "En línea" se guarda y programa el Worker; avisa si no hay permiso o si push está apagado; al aceptar un viaje envía sus datos |
| `driver/fragments/ActiveTripFragment.java` | Muestra y recuerda el viaje aceptado; al finalizar lo guarda en Room y notifica |
| `driver/fragments/HistoryFragment.java` | Ya no usa datos fijos: lista, tarjetas de ganancias y gráfico salen del ViewModel |
| `res/layout/driver_history.xml` | IDs en las tarjetas de ganancias |
| `driver/fragments/DriverSettingsFragment.java` | Los 4 switches se guardan en SharedPreferences (modo oscuro y ahorro de datos: ver sección 5.6) |
| `driver/fragments/ProfileFragment.java` | Al cerrar sesión pone `online = false` y cancela `NewTripWorker` |
| `adapter/TripHistoryAdapter.java` | Nuevo método `setTrips()` para refrescar la lista |
| `res/layout/driver_active_trip.xml` | IDs para mostrar origen y destino reales |
| `AndroidManifest.xml` | Registra `ApplicationThreads` |
| `app/build.gradle` y `gradle/libs.versions.toml` | Dependencias de Room y WorkManager |

---

## 8. Dependencias agregadas

| Librería | Versión | Para qué |
|---|---|---|
| `androidx.room:room-runtime` | 2.7.2 | Room en sí |
| `androidx.room:room-compiler` | 2.7.2 | Genera el código de Room al compilar (`annotationProcessor`) |
| `androidx.work:work-runtime` | 2.10.1 | WorkManager |

---

## 9. Para mis compañeros: al hacer PULL

**No tienen que hacer nada.** La app compila y funciona igual que antes en los demás roles. Lo único nuevo que verán es que, al entrar al rol Taxista, la app pide permiso de notificaciones.

⚠️ **Solo si van a usar Room en su rol** (ver la sección 5 para decidirlo):

1. **No creen otra base de datos.** Creen su Entity y su DAO en `data/local/`.
2. Agreguen su Entity en `@Database(entities = {DriverTripEntity.class, SuEntity.class})`.
3. Agreguen su DAO en `HotelGoDatabase`, por ejemplo `public abstract ReservationDao reservationDao();`.
4. **Suban el número de `version`** en `@Database` (de 1 a 2, etc.) cada vez que agreguen o cambien una tabla.
5. **Avisen en el grupo antes de tocar `HotelGoDatabase`.** Si dos personas suben la versión a la vez, ambas pondrán "2" y habrá conflicto al hacer merge.

**Sobre el punto 4:**

- **Por qué:** el archivo `hotelgo.db` guarda cómo eran las tablas cuando se creó. Si el código cambia y la versión no, Room detecta la diferencia y la app **crashea** con *"Room cannot verify the data integrity"*. El error solo aparece en celulares que ya tenían la app instalada, por eso es fácil que se escape.
- Al subir la versión, Room **borra la base vieja y crea la nueva** (está configurado con `fallbackToDestructiveMigration`). En desarrollo no se pierde nada importante: los datos de ejemplo se vuelven a cargar solos.

**Hilos:** si los necesitan, usen el que ya existe: `((ApplicationThreads) getApplication()).executorService`.

---

## 10. Cómo probarlo

1. Entrar como **Taxista** y aceptar el permiso de notificaciones.
2. Activar **"En línea"** → esperar 10 s → llega "Nueva solicitud de traslado".
3. Cerrar la app por completo y volver a abrirla → el switch sigue encendido.
4. Aceptar un viaje → "Llegué al punto de recojo" → "Finalizar viaje" → "Simular escaneo".
5. Llega "Viaje finalizado" → al tocarla abre **Historial** con el viaje arriba y "Hoy" aumentado en S/ 45.
6. Cerrar y abrir la app → el viaje **sigue en el Historial**.
7. Aceptar otro viaje, tocar "Llegué al punto de recojo", **cerrar la app** y volver a "En curso" → el viaje sigue "En traslado".
8. En **Configuración**, apagar "Notificaciones push" y repetir el paso 2 → ya no llega la notificación y al ponerse en línea se avisa que push está apagado.
9. **Permiso denegado:** desinstalar la app (o quitar el permiso en Ajustes), entrar como Taxista y **denegar** → aparece el Toast. Volver a entrar y denegar otra vez → aparece el diálogo **"Abrir ajustes"**, que lleva a las notificaciones de la app.
10. **En línea sin permiso:** con el permiso denegado, activar "En línea" → aparece el aviso y se vuelve a pedir el permiso. En Logcat (filtro `DriverNotifications`) aparece el `Log.e` a los 10 s.
11. **Logout:** activar "En línea" y antes de 10 s ir a Perfil → "Cerrar sesión" → no llega la notificación; al volver a entrar como Taxista el switch aparece **desconectado**.

---

## 11. Qué queda para el Hito 6

- Reemplazar la simulación del WorkManager por pedidos reales desde la **API REST** del sistema de taxistas (el plan prohíbe acceder directo a su base de datos).
- Escaneo real del QR con la cámara.
- Envío periódico de la ubicación del taxista durante el viaje.
