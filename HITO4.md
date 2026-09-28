# Hito 4 — RecyclerView con datos estáticos

**Entrega:** 29 de septiembre de 2025

---

## Qué se hizo

Se reemplazaron todas las tarjetas hardcodeadas del Hito 3 por listas dinámicas usando el patrón `RecyclerView + Adapter + ViewHolder` en los cuatro roles de la app.

- **8 fragmentos** actualizados (Cliente, Admin, Superadmin, Conductor)
- **8 adapters** creados con interfaces de click
- **8 modelos POJO** creados (`Hotel`, `Room`, `Booking`, etc.)
- **6 item layouts** nuevos diseñados con el sistema de colores HotelGo
- **Filtros funcionales** por estado en habitaciones (chips) y reservas admin (tabs)
- **Navegación** conectada al hacer click en cada ítem

---

## Qué solucionó

| Problema anterior | Solución aplicada |
|---|---|
| Tarjetas hardcodeadas en XML, sin posibilidad de ser dinámicas | RecyclerView con adapter y datos en Java |
| Filtros de tabs/chips que no hacían nada real | `adapter.filtrar(estado)` + `notifyDataSetChanged()` |
| Duplicación de layout (3 includes iguales para viajes) | Un solo `item_trip_available_mock.xml` reutilizado por el adapter |
| Navegación cableada a IDs de tarjetas fijas | Click listener en el adapter que dispara `Navigation.navigate()` |
| Datos ficticios sin estructura | Modelos POJO reutilizables para conectar a Firebase en Hito 6 |

---

## Qué queda pendiente — Hito 5 (20 oct)

El Hito 5 exige **almacenamiento local** y **notificaciones**. Lo que falta:

### Almacenamiento local
- Implementar `SharedPreferences` o `Room Database` para persistir datos entre sesiones
- Guardar el estado online/offline del conductor
- Guardar preferencias del cliente (filtros, última búsqueda)
- Historial de viajes del conductor guardado localmente

### Notificaciones
- Configurar `NotificationManager` para alertas locales
- Notificación al conductor cuando llega un viaje nuevo
- Notificación al cliente cuando su reserva cambia de estado
- Programar notificaciones con `AlarmManager` o `WorkManager`

---

## Qué se puede adelantar ahora

Trabajo que no requiere Firebase y puede hacerse antes del Hito 5:

| Tarea | Beneficio |
|---|---|
| Implementar `Room Database` con las entidades ya creadas (Hotel, Booking, etc.) | Hito 5 + base para Hito 6 |
| Agregar buscador funcional en Rooms y Bookings (filtrar por texto en el adapter) | Mejora Hito 4, sin costo extra |
| Pantalla de detalle de reserva para el cliente (ya tiene el fragmento vacío) | Completa el flujo Cliente |
| Animación de transición entre fragmentos en el NavGraph | Presentación más pulida |
| Validar campos en el formulario de "Agregar Hotel" (Superadmin) | Ya tiene la pantalla, le falta lógica |

---

## Observaciones

- Los modelos POJO ya tienen la misma estructura que usará Firebase Realtime Database en el Hito 6 — la migración será reemplazar las listas mock por llamadas a `DatabaseReference`, sin tocar los adapters ni layouts.
- El proyecto **no tiene push** pendiente; todo está en local.
- La dependencia de `RecyclerView` ya estaba disponible transitivamente por `Material Design` — no se agregó nada al `build.gradle`.
