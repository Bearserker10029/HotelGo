# Cambios en el rol Administrador de hotel

> **Kent:** revisa si todo está okay. Toqué varias cosas tuyas (ViewModels, detalle de reserva y algunos modelos compartidos); abajo está el detalle de qué cambió y por qué. El APK compila, pero **no se probó en dispositivo** (el emulador no arrancó y el celular no estaba conectado).

## Resumen

1. **RecyclerView / capa de datos:** las listas del admin ya no están escritas dentro de los ViewModels; ahora vienen de repositorios en `data/`, igual que en Cliente. Se mantuvo tu patrón (hilo de fondo + LiveData).
2. **Pantallas nuevas** para cubrir lo que pide el enunciado: ubicación y lugares históricos, fotos (mín. 4), servicios, formulario de habitación, cobro de checkout con cobros adicionales, estado de taxis, reporte de servicios y mensajes.
3. **Admin y Cliente conectados:** el checkout del cliente genera la alerta en el admin, el cobro del admin notifica al cliente, y el chat es el mismo para ambos.

---

## 1. RecyclerView y datos

| ViewModel | Antes | Ahora |
|---|---|---|
| `AdminDashboardViewModel` | `Arrays.asList(...)` de actividades | `DashboardRepository.getRecentActivity()` + nuevo `LiveData` `getAlertasCheckout()` |
| `AdminBookingsViewModel` | `Arrays.asList(...)` de `Booking` | `BookingRepository.getAll()` |
| `AdminRoomsViewModel` | `Arrays.asList(...)` de `Room` | `RoomRepository.getAdminRooms()` |
| `AdminCheckinViewModel` | 2 listas fijas | Llegadas: `CheckinRepository.getArrivals()`. Salidas: `CheckinRepository.getDepartures()` (se arman desde los checkouts pendientes de cobro) |

Además:
- Dashboard, Reservas, Check-in y Cuartos recargan datos en `onResume()` (así se ven los cambios al volver de otra pantalla).
- `AdminReservationDetailFragment` usaba `ReservationRepository` (las reservas **del cliente**), por eso siempre mostraba el mismo huésped. Ahora usa `BookingRepository.findById(bookingId)`: nombre, habitación, fechas, huéspedes, teléfono y total reales de la reserva tocada.
- Los servicios adicionales del detalle ahora se muestran en fila horizontal (antes se apilaban a la izquierda).

### Repositorios nuevos (`data/`)

| Repositorio | Contenido |
|---|---|
| `BookingRepository` | Reservas del hotel vistas por el admin. La #1 (Harold Cueva, `HG-12345`) es la misma estadía que ve el cliente de la app. Estados `pending` / `confirmed` / `cancelled`, `getActive()` para el chat. |
| `CheckinRepository` | Llegadas del día; salidas derivadas de `CheckoutChargeRepository`. |
| `CheckoutChargeRepository` | Checkouts pendientes de cobro, cobros adicionales, `addFromApp(...)` (lo llama el checkout del cliente), `getAppAlerts()` para el dashboard. |
| `DashboardRepository` | Actividad reciente. |
| `AdminHotelRepository` | Ubicación, lugares históricos, fotos, servicios y reporte de ingresos por servicio. |

También se ampliaron `RoomRepository` (inventario del admin + `addAdminRoom`), `TaxiRepository` (`getHotelServices()` para el admin) y `ChatRepository` (ver punto 4).

### Adapters nuevos (`adapter/`)

`NearbyPlaceAdapter`, `HotelPhotoAdapter`, `HotelServiceAdapter`, `ServiceReportAdapter`, `AdminTaxiAdapter`, `ConversationAdapter`, `ExtraChargeAdapter`.

---

## 2. Pantallas nuevas

Se agregó una **5.ª pestaña "Mi hotel"** (`AdminHotelFragment`) en la barra inferior; también se abre desde Perfil → *Configuración del hotel*.

| Pantalla | Fragment / layout | Requisito que cubre |
|---|---|---|
| Mi hotel (menú) | `AdminHotelFragment` / `admin_hotel` | Acceso a la información y operación del hotel |
| Ubicación | `AdminLocationFragment` / `admin_location` | Registrar ubicación del hotel y **lugares históricos cercanos** (agregar / eliminar, abrir en Maps) |
| Fotos | `AdminPhotosFragment` / `admin_photos` | Fotos del hotel e instalaciones, **mínimo 4** (no deja eliminar por debajo de 4; photo picker múltiple) |
| Servicios | `AdminServicesFragment` / `admin_services` | Lista de servicios, gratis o con costo |
| Formulario de servicio | `AdminServiceFormFragment` / `admin_service_form` | **Nombre, descripción, precio, imágenes** y si tiene costo (crear y editar) |
| Reporte de servicios | `AdminServicesReportFragment` / `admin_services_report` | **Ingresos por servicios adicionales, de menor a mayor** |
| Taxis | `AdminTaxisFragment` / `admin_list_screen` | Estado del taxista: **asignado, en camino a recoger, llegó al destino** |
| Mensajes | `AdminConversationsFragment` / `admin_list_screen` | **Responder a clientes con reserva activa** |
| Chat | reutiliza `client/fragments/ChatFragment` | Mismo chat del cliente, visto desde el hotel |
| Nueva habitación | `AdminRoomFormFragment` / `admin_room_form` | Registrar habitación con **tipo, capacidad (adultos y niños) y tamaño (m²)** + precio |
| Cobro de checkout | `AdminCheckoutChargeFragment` / `admin_checkout_charge` | **Alerta de checkout**, cobro a la tarjeta registrada y **cobros adicionales con monto, motivo y observación** |

Cambios en pantallas existentes:
- **Dashboard:** tarjeta naranja de alerta cuando un cliente hace checkout desde la app → abre el cobro.
- **Check-in:** el botón *Check-out* de las salidas abre la pantalla de cobro (antes solo marcaba ✓).
- **Cuartos:** botón **"+ Nueva"**; cada fila muestra capacidad y m²; el diálogo muestra tipo, capacidad, tamaño, tarifa y estado en español.
- **Detalle de reserva:** *Confirmar reserva* (si está pendiente), *Confirmar llegada*, *Cancelar* con confirmación, *Llamar* abre el marcador y *Mensaje* abre el chat (solo si está confirmada).

Utilidades de UI compartidas: `admin/AdminUi.java` (barra superior, filas de menú, formato de moneda) y los layouts `view_top_bar`, `item_menu_row`, `view_stepper`, `dialog_three_fields`, `item_filter_chip`, `admin_list_screen`.

---

## 3. Flujo de checkout entre roles

```
Cliente: Checkout (valoración + observaciones)
   └─► CheckoutChargeRepository.addFromApp(...)
Admin: alerta en Dashboard / salida en Check-in
   └─► Cobro de checkout (+ cobros adicionales con monto, motivo y observación)
         └─► ClientNotifications.notifyCheckoutCharged(...)
Cliente: notificación "Cobro realizado" + una por cada cargo adicional
```

- Se **quitó** el cobro simulado a los 6 s que tenía el cliente (`ClientNotifications.simulateHotelCharge`): ahora el cobro lo hace el admin, como dice el enunciado.
- La notificación al cliente solo se envía si el código de reserva pertenece al cliente de la app.
- Para probarlo: Cliente → checkout → volver al selector de rol → Admin → Dashboard.

## 4. Chat compartido

- `ChatMessage` ahora guarda **quién lo envió** (`FROM_CLIENT` / `FROM_HOTEL`) y un **timestamp** (se muestra "10:05" si es de hoy o "23 sept, 10:05").
- `ChatRepository` guarda una conversación por **código de reserva**; cliente y admin leen y escriben la misma.
- `ChatAdapter` recibe quién está mirando (`new ChatAdapter(mensajes, viewer)`) para decidir qué burbuja va a la derecha.
- `ChatFragment` acepta argumentos (`reservationCode`, `viewer`, `title`, `phone`) y el admin lo reutiliza desde su grafo (`adminChatFragment`).

## 5. Modelos compartidos modificados (ojo)

| Modelo | Cambio | ¿Rompe algo? |
|---|---|---|
| `Booking` | + `codigo`, `huespedes`, `telefono`, `total`, `setEstado()`; nuevo constructor completo | No, el constructor anterior sigue |
| `Room` | + `adultos`, `ninos`, `area`, `getCapacidad()`, `setEstado()`; nuevo constructor admin | No |
| `TaxiService` | + `guestName` | No |
| `ChatMessage` | Reescrito: `(sender, texto, timestamp)` y `getTypeFor(viewer)` | Sí para quien lo construya a mano; en el repo ya está todo actualizado |

Modelos nuevos: `ExtraCharge`, `PendingCheckout`, `HotelService`, `NearbyPlace`, `HotelPhoto`.

## 6. Pendiente / limitaciones

- Todo sigue **en memoria** (se pierde al cerrar la app): se persistirá en Lab 5 (storage local) / Lab 6 (Firebase).
- Las fotos elegidas con el photo picker guardan la URI; para que sobrevivan al reinicio hay que copiarlas al almacenamiento de la app (Lab 5).
- Los datos de taxis son estáticos hasta integrar la API REST de gestión de taxistas.
- El mapa de ubicación es un placeholder que abre Google Maps (falta SDK de Maps con API key).
- *Gestión de personal* y *Editar perfil* del admin siguen en "Próximamente".
