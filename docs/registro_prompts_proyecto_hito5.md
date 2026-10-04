# Registro de Prompts — Proyecto: Sistema de gestión de reservas de alojamiento en hoteles vía aplicación móvil

**Curso:** 1TEL05 — Servicios y Aplicaciones para IoT
**Proyecto:** Sistema para la gestión de reservas de alojamiento en hoteles vía aplicación móvil
**Hito del plan de proyecto:** 5 — Implementación de Storage Local y notificaciones (entrega: 20/10/2026)
**Grupo:** 2 — Líder: Luis Araujo · Integrantes: Kent Lin, Sergio Meneses, Jairo Cuadros, Daniel Villalta
**Alcance:** Rol Administrador de hotel únicamente
**Fecha de registro:** 04/10/2026
**Herramientas:** Kimi Chat (diseño de prompts), Kimi CLI (implementación en el proyecto) plan mode

---

## Resumen ejecutivo

Se utilizaron prompts en dos etapas: (1) diseño iterativo del prompt en Kimi Chat, anclado en las diapositivas del curso (Clase 07 – Storage, Clase 08.1 – Notificaciones) y en el plan de proyecto; (2) ejecución del prompt final en Kimi CLI sobre el proyecto Android existente (`com.example.hotelgo`, Java, minSdk 34). El resultado fue **BUILD SUCCESSFUL con 0 errores**, con la funcionalidad integrada sin romper código existente.

**Veredicto general: los prompts sirvieron.** El prompt final logró que el agente implementara el alcance completo del hito en el rol admin, reutilizando los flujos ya existentes (checkout del cliente, pantalla de cobro del admin, chat) en lugar de simularlos.

---

## Prompt (solo rol Administrador de hotel) ⭐

| Campo | Detalle |
| --- | --- |
| **Objetivo** | Implementar el hito 5 del plan de proyecto (Storage Local y notificaciones) en Kimi CLI, únicamente en el flujo del rol Administrador de hotel |
| **Destinado a** | Kimi CLI (agente de codificación) — **prompt efectivamente ejecutado** |
| **Contenido** | Igual estructura de agente que el Prompt 3, con los cambios clave: (a) alcance exclusivo al rol admin, omitiendo flujos de Cliente/Taxista/Superadmin; (b) notificación al admin anclada al requerimiento del plan *"Alerta de checkout de un cliente, a partir de este punto puede realizar el cobro"*; (c) **dos canales con distinta importancia** (`channelDefaultPri` DEFAULT y `channelAdminAlerts` HIGH) para demostrar los niveles de importancia de la Clase 08.1; (d) PendingIntent con id de reserva como extra para abrir la reserva correcta; (e) validación del cobro adicional (monto/motivo/observación) según el plan; (f) bonus condicional de notificación por mensaje de chat |
| **¿Sirvió?** | ✅ **Sí — prompt definitivo** |
| **Evidencia** | Ver sección "Resultado de la implementación" más abajo |

---

## Resultado de la implementación (Prompt 4)

### Diagnóstico del agente (Paso 0)

- **applicationId:** `com.example.hotelgo` · **minSdk 34** · target/compileSdk 37 · Java 11
- `POST_NOTIFICATIONS` ya estaba declarado en el manifest; sin Firebase (correcto para Lab 5)
- View Binding no activo y no se activó (no se crearon layouts nuevos)
- El checkout del cliente **ya existía** (`CheckoutFragment` → `CheckoutChargeRepository.addFromApp`) y la pantalla de cobro del admin también (`AdminCheckoutChargeFragment`) → se reutilizaron, no se simularon
- El chat cliente-hotel ya existía → el bonus se implementó

### Archivos creados

| Archivo | Descripción |
| --- | --- |
| `storage/StorageHelper.java` | Caché JSON interno (Gson, try-with-resources, MODE_PRIVATE), `listarArchivos`, `borrarArchivo` |
| `admin/AdminSession.java` | SharedPreferences `admin_session_prefs`: rol, hotel, último filtro, contador de aperturas (solo `apply()`) |
| `admin/AdminNotifications.java` | Canales DEFAULT y HIGH; `notifyCheckoutAlert` y `notifyNewChatMessage` con guard de permiso |

### Archivos modificados

`gradle/libs.versions.toml`, `app/build.gradle` (Gson 2.10.1) · `model/Room.java`, `model/HotelService.java` (no-arg constructor para Gson) · `data/CheckoutChargeRepository.java` (marcador Lab 6) · `client/fragments/CheckoutFragment.java` (disparador de la alerta) · `client/fragments/ChatFragment.java` (bonus) · `admin/AdminActivity.java` (canales, permiso 101, sesión, navegación desde notificación) · `AndroidManifest.xml` (`singleTop`) · `AdminRoomsViewModel.java`, `RoomsFragment.java`, `AdminRoomFormFragment.java`, `AdminServiceFormFragment.java`, `AdminServicesFragment.java` (caché habitaciones/servicios + filtro persistido)

### Verificación

- ✅ `BUILD SUCCESSFUL` (`./gradlew assembleDebug`, 0 errores). Única nota: deprecation preexistente en `ChatMessage`, no relacionada.
- Plan de pruebas manual en emulador API 34 documentado por el agente (permiso concedido / denegado / denegado permanentemente / restauración tras matar la app / navegación desde notificación).

---

## Lecciones aprendidas

1. **Anclar el prompt en el contenido real de clase.** Diseñar el prompt sobre las diapositivas reales del curso (Clase 07 y 08.1) fijó decisiones concretas que un prompt genérico hubiera errado: flujo de permisos con `requestPermissions(..., 101)`, `MODE_PRIVATE` obligatorio en API ≥ 24, y `apply()` en lugar de `commit()` en el UI thread.
2. **Acotar el scope por rol desde el inicio.** El alcance exclusivo del rol Administrador de hotel evitó trabajo innecesario y alineó la implementación con lo que el grupo realmente desarrollará.
3. **Incluir un Paso 0 de exploración obligatorio en el prompt de agente.** Esto hizo que Kimi CLI reutilizara flujos existentes (checkout, cobro, chat) en lugar de duplicarlos — la exploración previa fue el factor que más redujo el riesgo de romper el proyecto.
4. **Pedir compilación como criterio de aceptación** (`assembleDebug` + 0 errores) dio una verificación objetiva de que el prompt sirvió, no solo un reporte del agente.

## Anexo — Prompt 4 (texto completo enviado a Kimi CLI)

> Ver conversación de diseño del 04/10/2026 (Kimi Chat). El prompt incluye: rol y objetivo; contexto del plan de proyecto; Paso 0 de exploración; restricciones duras (Java 100%, sin cambiar applicationId/minSdk, View Binding solo en vistas nuevas, try-with-resources, sin bloqueo del UI thread); convenciones de Clase 07 y 08.1 resumidas; funcionalidad en 3 bloques (caché local con `StorageHelper`, notificación de checkout al admin con dos canales y PendingIntent por reserva, bonus de chat); y verificación con compilación y plan de pruebas en emulador API 34.