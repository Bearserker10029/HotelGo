# Asistente IA de HotelGo: configuración y demo

## Estado

La integración está en el código y cubierta por pruebas con una IA simulada. **La llamada real a Gemini está
pendiente de configuración y de probarse en un celular o emulador.**

## Pasos en Firebase Console (una sola vez)

1. **AI Logic** → habilita la **Gemini Developer API** (sirve el plan Spark). No copies ninguna API key al código.
2. **Firestore → Reglas** → pega el contenido de `docs/firestore.rules` y publica. Sin esto el chat IA falla con
   `PERMISSION_DENIED`.
3. **App Check → Apps → com.example.hotelgo**:
   - Registra la app con **Play Integrity** (para builds release; pide la huella SHA-256 de tu firma).
   - Instala la app debug, abre Logcat, filtra por `DebugAppCheckProvider` y copia el token que imprime.
   - En el menú de la app, **Administrar tokens de depuración** → agrégalo. No lo guardes en el repositorio.
4. Exige App Check **solo para Firebase AI Logic**, y recién después de comprobar que el chat responde. No lo
   exijas en Firestore ni en Authentication sin probar antes: los celulares sin token registrado dejarían de
   funcionar.

El modelo se configura en un solo lugar: `ai/GeminiHotelAssistant.java` (`MODEL = "gemini-3.8-flash"`).

## Instalar

```powershell
./gradlew installDebug
```

La API de taxistas se configura con `-PtaxiApiUrl=...` (por defecto, la URL de API Gateway de `app/build.gradle`).

## Datos y cuentas a preparar antes de la presentación

- Una cuenta por rol: superadmin, admin de hotel (asignado a un hotel), cliente y taxista habilitado.
- Un hotel **Activo** cuya **dirección contenga "Surco"**, con *Admite niños* y *Admite mascotas*, foto y
  valoración (créalo desde Superadmin; las políticas las edita su admin).
- En ese hotel, habitaciones que sumen capacidad para 2 adultos y 1 niño, con precio, y algún servicio.
- Una reserva por confirmar y otra confirmada con fechas vigentes el día de la demo (chat y checkout).
- Abre la app con internet una vez en cada celular para sincronizar el catálogo.

## Guion de la demo

1. **Cliente** → botón flotante **IA**.
2. Escribe: `Busco un hotel en Surco para 2 adultos, 1 niño y una mascota.`
3. Muestra el resumen y las tarjetas → toca una → detalle del hotel.
4. Vuelve y toca **Ver todos los resultados**: Buscar aparece con Surco, 2 adultos, 1 niño, 1 mascota.
5. Entra a **Selección de habitación** (elige fechas): los huéspedes ya están cargados → Confirmar reserva.
6. Escribe `quita la mascota` y `ahora en Miraflores`: solo cambia lo mencionado.
7. Cierra la app y vuelve a abrir el chat IA: el historial sigue. En Firestore se ve en `chats_ia/{uid}`.
8. Activa el modo avión y envía un mensaje: aparece **Reintentar** y los filtros no cambian.
9. **Admin** confirma la reserva, responde el chat y registra checkout con un cargo adicional.
10. **Superadmin** muestra reporte y logs.
11. **Taxista** acepta el viaje, actualiza estados y valida el QR (requiere la API de taxistas en línea).

## Evidencia de la llamada real (pendiente)

En Logcat, filtra por `GeminiHotelAssistant`: debe aparecer `Respuesta de Gemini (gemini-3.8-flash): {...}`.
Guarda una captura de esa línea y otra de los mensajes en `chats_ia`. Si falla, `AiChatViewModel` imprime el
motivo.

## Checklist en dispositivo

| Recorrido | Estado |
|---|---|
| Superadmin: crear/asignar hotel y admin, activar/suspender, reporte y log | No verificado en dispositivo |
| Admin: hotel/habitación/servicio, confirmar reserva, chat, checkout, reporte | No verificado en dispositivo |
| Cliente: buscar, reservar sin solapamiento, chat, checkout, notificación | No verificado en dispositivo |
| Taxi: solicitar, aceptar, estados, ubicación, QR, calificar | Pendiente externo (API) |
| Chat IA con Gemini real | Pendiente de configuración |
| Rotación, reapertura, cambio de cuenta, sin red | No verificado en dispositivo |

## Cambios en las reglas que debes probar

Al publicar `docs/firestore.rules`:

- Un admin o superadmin necesita el **correo verificado** para obtener o cambiar a ese rol. Verifica los correos de
  las cuentas de la demo antes.
- El cliente ya no puede confirmar su reserva ni cambiarle hotel, habitación o fechas; sí cancelarla, completarla
  y editar servicios.

Las reglas no tienen pruebas automáticas: recorre reserva, confirmación y cancelación después de publicarlas.

## Limitaciones conocidas

- Reglas: cualquier sesión puede crear reseñas de cualquier hotel, crear registros de ocupación y leer `usuarios`;
  desactivar una cuenta (`activo=false`) no se impone desde las reglas.
- Por revisar en dispositivo: que las listas de chats de reservas no den `PERMISSION_DENIED`.
- Los filtros de valoración mínima y servicios no se conservan entre pantallas.
- El taxi toma niños y mascotas de la última búsqueda, no de la reserva.
- El rango de precio de las tarjetas considera todas las habitaciones del hotel.
- Las fotos de hotel subidas antes de este cambio quedaron como rutas locales: hay que volver a subirlas.
- Los reportes del superadmin cuentan reservas confirmadas y completadas por fecha de check-in.
