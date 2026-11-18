# Revisión Hito 5 (Storage local + Notificaciones) por rol

Revisado sobre `developer` @ `03d9c0a` (18-oct-2026). **Entrega: Lab 5, 20-oct.**
Solo lectura; lo marcado ✔ se verificó además en el código/emulador.

## Estado por rol

| Rol | SharedPreferences | Archivo interno (Gson) | SAF (opcional) | Room | Canal + permiso 101 | Notificaciones reales |
|---|---|---|---|---|---|---|
| **Cliente** | ✅ | ✅ | ✅ | n/a | ✅ | ⚠️ |
| **Admin** | ✅ | ⚠️ (bug de caché) | ❌ | n/a | ✅ | ⚠️ (2 eventos) |
| **Taxista** | ⚠️ | ❌ (usa Room) | ❌ | ✅ | ⚠️ | ⚠️ |
| **Superadmin** | ❌ | ❌ | ❌ | n/a | ❌ | ❌ |

**El Superadmin no tiene nada del Hito 5: es lo más urgente.**

## Pendientes por rol (de mayor a menor prioridad)

### Superadmin (responsable: por definir) — nada hecho
1. Crear `SuperadminNotifications.java` (copiar patrón de `AdminNotifications`): canal con descripción, `FLAG_IMMUTABLE`, `setAutoCancel(true)`, `hasPermission` + `Log.e`. Eventos: hotel registrado (`SuperadminAddHotelFragment:50`), usuario suspendido/activado (`SuperadminUserDetailsFragment:65`).
2. En `SuperadminActivity.onCreate`: crear canal y pedir permiso con código 101 + `onRequestPermissionsResult` (copiar `AdminActivity:100-140`).
3. `SuperadminSession` (SharedPreferences, solo `apply()`): contador de aperturas, último filtro/tab. Restaurar al iniciar.
4. Archivo interno con `StorageHelper`: añadir `HOTELES_CACHE`; ojo, la lista de `SuperadminHotelRepository` es `Arrays.asList` (inmutable), envolver en `ArrayList`.
5. Opcional: `btnExtractReport` (`SuperadminHotelDetailsFragment:83`) hoy solo muestra un Toast; usar SAF `ACTION_CREATE_DOCUMENT` como en `client/fragments/StorageFragment`.

### Admin (Jairo) — casi listo
1. **Bug de caché (alto) ✔**: `AdminRoomsViewModel`/`AdminServicesFragment` leen el JSON, pero `RoomRepository` y `AdminHotelRepository` no se rehidratan. Al crear una habitación/servicio tras reiniciar, `AdminRoomFormFragment:104` y `AdminServiceFormFragment:143` sobrescriben el JSON con la semilla + el nuevo y se pierde lo anterior. Falta un `setAdminRooms(...)`/`setServices(...)` que cargue el caché al repositorio.
2. `AdminServicesFragment:61/67` lee y escribe archivo en el hilo de UI; moverlo a `ApplicationThreads` (como ya se hizo con habitaciones).
3. Más eventos de notificación: nueva reserva (`ConfirmReservationFragment`), cancelación, solicitud de taxi.
4. `AdminActivity:84`: `handleNotificationIntent(getIntent())` sin guard `savedInstanceState == null` (re-navega al rotar).
5. Opcional: usar `listarArchivos`/`borrarArchivo` ("Limpiar caché") y SAF para exportar reporte.

### Taxista (Jairo) — Room y worker bien; faltan detalles de permiso
1. `DriverActivity:35-47`: el callback del permiso está vacío (`granted -> { }`). Falta mensaje al denegar y guía a Ajustes si es permanente (ver `AdminActivity:110-140`). Solo se pide en la primera apertura.
2. `DriverNotifications:55`: retorna sin `Log.e` cuando falta el permiso.
3. Canal sin `setDescription` ni validación `SDK_INT >= O` (el curso lo pide).
4. Switches de Configuración sin efecto: `KEY_DARK` y `KEY_DATA_SAVER` se guardan pero nada los aplica (aplicar con `AppCompatDelegate.setDefaultNightMode` o quitarlos).
5. Al ponerse "En línea" sin permiso no se avisa; `ProfileFragment` (logout) no cancela `NewTripWorker`.
6. Documentar que archivos internos y SAF no aplican en este rol (usa Room).

### Cliente (Sergio) — demo hecha, falta persistencia real
Hecho (`97c0974`): pantalla Almacenamiento local (JSON interno, SAF, listar), SharedPreferences, canal `channelDefaultPri`, permiso 101 (concedido / denegado / permanente probados en emulador), notificación "Archivo guardado" → `SegundaActivity`.
1. **Persistir la bandeja de notificaciones y su leído/no leído**: hoy se pierde al cerrar la app (`NotificationRepository`). Guardar con `StorageHelper` + ids leídos en SharedPreferences.
2. **Colisión de IDs ✔**: `NotificationRepository` y `CheckoutChargeRepository` parten de 100 y `AdminNotifications` usa `checkout.getId()` como id de notificación; en el mismo proceso una notificación puede reemplazar a otra. Usar rangos distintos.
3. Canales `hg_*` sin `setDescription` y `notify()` sin `Log.e` cuando falta el permiso.
4. Persistir reservas nuevas/canceladas (si no, la bandeja apunta a códigos que ya no existen) y favoritos.
5. Notificar mensaje del hotel, cancelación, taxi en camino/finalizado.

## Cambios recientes de Admin (c022247, 03d9c0a)
SharedPreferences para filtros de Reservas (estado + rango de fechas), FABs en Habitaciones/Servicios/Reservas (con badge de checkout pendiente), y el cobro de checkout ahora vuelve a la lista.

## Observación de repo
`.idea/misc.xml` y `.idea/deploymentTargetSelector.xml` están versionados: conviene no commitear `.idea/*`.
