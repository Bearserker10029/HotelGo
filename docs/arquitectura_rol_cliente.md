# ADR-001: Arquitectura del rol Cliente — HotelGo

**Estado:** Aceptada e implementada
**Fecha:** 2026-09-12
**Responsable:** Sergio (Grupo 2, Laboratorio 0891)
**Alcance:** Todo lo construido para el rol **Cliente** de la app móvil (11 pantallas, sistema de diseño, navegación).

---

## Contexto

El plan de proyecto (`1TEL05 - Servicios y Aplicaciones para IoT`) exige que la app móvil se desarrolle **nativa en Java**, mínimo Android 14 (API 34), con persistencia NoSQL (Firebase, Lab 6) y roles distintos por usuario. El cronograma del curso pide, en el **Lab 3** (15/sep/2026):

> "Implementación de mockups — uso de navigation, menús y elementos UI."

Antes de esta iteración, el rol Cliente solo tenía **11 archivos XML estáticos** (el diseño visual) sin ninguna lógica de Java que los conectara. No existía forma de pasar de una pantalla a otra dentro de la app.

Había que decidir cómo conectar esas 11 pantallas cumpliendo los tres puntos del rubro: navigation, menús, y elementos UI funcionales.

## Decisión

Se implementó **Android Jetpack Navigation Component** sobre una arquitectura de **una sola Activity + múltiples Fragments**, con un **`BottomNavigationView`** real (no hecho a mano) sincronizado automáticamente con el grafo de navegación.

### Opciones consideradas

| Dimensión | A. Navigation Component + Fragments (elegida) | B. Activities separadas + Intents |
|---|---|---|
| Coincide con el rubro del curso | Exacta — es literalmente el componente "Navigation" | Parcial — no usa el paquete `androidx.navigation` |
| Integración con menú inferior | Nativa (`NavigationUI.setupWithNavController`) | Manual, con riesgo de duplicar Activities en la pila |
| Manejo del botón atrás | Automático | Manual |
| Curva de aprendizaje | Media (ciclo de vida de Fragment) | Baja |
| Dependencias nuevas | Sí (`navigation-fragment`, `navigation-ui`, `fragment`, `appcompat`, `material`) | Ninguna |
| Costo de agregar una pantalla nueva | Bajo (1 `<fragment>` + 1 clase Java) | Bajo (1 Activity + entrada en el manifest) |

**Por qué ganó A:** el rubro pide explícitamente "navigation", y además necesitábamos el punto de "menús" resuelto con un componente real. Navigation Component resuelve ambos con una sola pieza de arquitectura, y evita que cada Fragment tenga que reimplementar su propia barra inferior (que es justo el problema que tenían los 11 XML antes de este cambio: cada uno traía su propio bottom nav pintado a mano).

---

## Arquitectura

```
ClientActivity  (AppCompatActivity, tema Theme.HotelGo.Client)
│
├── activity_client.xml
│    ├── FragmentContainerView (NavHostFragment) ── controla qué Fragment se ve
│    └── BottomNavigationView  ── oculto/visible según el destino actual
│
├── NavController
│    └── nav_graph_client.xml  ── el mapa de las 11 pantallas y sus transiciones
│
└── 11 Fragments (com.example.hotelgo.client.fragments.*)
     cada uno infla su layout ya existente (client_*.xml) y conecta
     los botones/tarjetas con Navigation.findNavController(view).navigate(...)
```

`ClientActivity` escucha los cambios de destino (`NavController.OnDestinationChangedListener`) y **oculta el `BottomNavigationView`** en las pantallas que no son raíz de un tab (detalle de hotel, selección de habitación, confirmar reserva, detalle de reserva, chat, solicitar taxi) — solo se muestra en Home, Buscar, Reservas y Perfil.

### Grafo de navegación

```
loginFragment (inicio)
   │ login exitoso (limpia el back stack)
   ▼
┌─────────────────────────────────────────────┐
│  Tabs (BottomNavigationView)                 │
│  homeFragment ⇄ searchFragment ⇄             │
│  reservationsFragment ⇄ profileFragment      │
└─────────────────────────────────────────────┘
   │                    │                    │
   │ tarjeta hotel       │ tarjeta hotel       │ "Ver detalles"
   ▼                    ▼                    ▼
hotelDetailFragment ◄────┘          reservationDetailFragment
   │ "Ver todas las habitaciones"             │        │
   ▼                                "Contactar"  "¿Necesitas
roomSelectionFragment                    │        transporte?"
   │ "Seleccionar"                       ▼        ▼
   ▼                                chatFragment  requestTaxiFragment
confirmReservationFragment
   │ "Confirmar reserva"
   │ (popUpTo homeFragment — limpia todo el flujo de reserva)
   ▼
reservationsFragment

profileFragment ── "Cerrar sesión" ──► loginFragment
                    (popUpTo homeFragment inclusive — limpia toda la sesión)
```

11 destinos, 11 `<action>` (transiciones), 2 con `popUpTo` para limpiar el back stack en los puntos donde tiene sentido (después de confirmar una reserva, y al cerrar sesión).

### Estructura de paquetes (Java)

```
com.example.hotelgo.client/
├── ClientActivity.java
└── fragments/
    ├── LoginFragment.java
    ├── HomeFragment.java
    ├── SearchFragment.java
    ├── HotelDetailFragment.java
    ├── RoomSelectionFragment.java
    ├── ConfirmReservationFragment.java
    ├── ReservationsFragment.java
    ├── ReservationDetailFragment.java
    ├── ChatFragment.java
    ├── RequestTaxiFragment.java
    └── ProfileFragment.java
```

### Recursos nuevos para soportar la navegación

- `res/navigation/nav_graph_client.xml` — el grafo
- `res/menu/menu_bottom_nav_client.xml` — ítems del `BottomNavigationView` (sus IDs coinciden 1:1 con los IDs de los Fragments para que `NavigationUI` los sincronice solo)
- `res/color/nav_item_color.xml` — selector de color (activo = `hg_gold`, inactivo = `hg_gray_nav`)
- `res/values/themes.xml` → `Theme.HotelGo.Client` (tema Material Components, aislado del tema Compose que usa `MainActivity` para no romper nada de tus compañeros)
- `res/layout/activity_client.xml` — el layout raíz que aloja el `NavHostFragment` + `BottomNavigationView`

### Cambios sobre los 11 XML existentes

- Se **quitó el bottom nav pintado a mano** de `client_home.xml`, `client_search.xml`, `client_reservations.xml` y `client_profile.xml` (ahora lo provee `activity_client.xml` una sola vez, no 4 veces duplicado).
- Se agregaron **`android:id` + `clickable="true"`** a los elementos que antes eran solo visuales: tarjetas de hoteles en Home, tarjetas de resultados en Buscar, tarjetas de reserva en "Mis Reservas" — todo lo que ahora dispara una navegación real.

### Elementos UI funcionales (no solo navegación)

Más allá de mover de pantalla en pantalla, algunos botones ya tienen lógica real:

- **Login**: el ícono del ojo alterna mostrar/ocultar la contraseña de verdad (`InputType`).
- **Chat**: escribir y tocar enviar agrega un globo de mensaje nuevo a la conversación en vivo (View creada por código), limpia el campo y hace scroll automático.
- **Mis Reservas**: el selector "Próximas / Pasadas" cambia de estilo visual al tocarlo (fondo, color, negrita).
- **Detalle de reserva**: el recuadro del mapa abre Google Maps con un `Intent` (`geo:` URI, con fallback a la versión web si no hay la app instalada) — sin necesitar API key, tal como se discutió antes.
- Todo botón sin pantalla de destino aún (editar perfil, métodos de pago, adjuntar archivo, etc.) muestra un `Toast` de "Próximamente" en vez de no hacer nada — así ningún elemento de la UI se siente roto.

### Dependencias agregadas (`build.gradle` / `libs.versions.toml`)

| Librería | Para qué |
|---|---|
| `androidx.appcompat:appcompat` | Base de `ClientActivity` |
| `com.google.android.material:material` | `BottomNavigationView` y el tema Material |
| `androidx.fragment:fragment` | Los 11 Fragments |
| `androidx.navigation:navigation-fragment` | `NavHostFragment`, `NavController` |
| `androidx.navigation:navigation-ui` | `NavigationUI.setupWithNavController(...)` |

---

## Verificación

Se corrió `./gradlew :app:assembleDebug` de forma completa (compilación de recursos, del grafo de navegación, generación de `R.java`, compilación de los 11 Fragments + `ClientActivity`, dexing y empaquetado) — **`BUILD SUCCESSFUL`**, sin errores. Esto confirma que cada `R.id.*` referenciado en Java existe en los XML, y que el grafo de navegación es válido.

*(Pendiente: prueba visual en emulador — se inició el arranque del emulador `Pixel_4` para hacer clicks reales y confirmar el flujo pantalla por pantalla, pero se interrumpió antes de terminar de bootear. Recomendado correrlo desde Android Studio para verlo funcionando.)*

---

## Consecuencias

**Lo que se vuelve más fácil:**
- Agregar una pantalla nueva del Cliente = 1 `<fragment>` en el grafo + 1 clase Java + (si aplica) 1 `<action>`. No hay que tocar `ClientActivity` ni el bottom nav.
- El botón "atrás" del sistema funciona solo en las 11 pantallas, sin código adicional.
- Cualquier compañero de equipo puede ver visualmente el flujo completo abriendo `nav_graph_client.xml` en el editor de Android Studio (vista de diagrama).

**Lo que se vuelve más difícil / queda pendiente:**
- **Pasar datos reales entre pantallas** (ej. qué hotel exacto se tocó en Home) todavía no está implementado — todas las pantallas muestran contenido fijo ("Kuntur Wasi Boutique" siempre). Cuando haya datos reales (Lab 4, RecyclerView), hay que pasar argumentos vía `Bundle`/Safe Args en las `<action>`.
- El chat, las reservas y el perfil son **solo visuales por ahora** — no hay persistencia (eso es Lab 5: Storage Local, y Lab 6: Firebase Database/Auth).
- El login no valida nada todavía (cualquier clic en "Iniciar sesión" entra) — se conectará a Firebase Authentication en el Lab 6.
- El taxi usa un `Intent` externo a Google Maps para "cómo llegar" (sin costo, sin API key). El **mapa en vivo del taxista** (posición en tiempo real) sí va a necesitar el SDK de Google Maps + API key más adelante — son necesidades distintas, no reutiliza esta misma solución.

## Próximos pasos (alineados al cronograma del curso)

1. **Lab 4** (29/sep): reemplazar el contenido fijo de las listas (hoteles, resultados de búsqueda, reservas) por `RecyclerView` + `Adapter` con datos estáticos en un arreglo/lista Java.
2. **Lab 5** (20/oct): guardar sesión/preferencias en Storage Local; notificaciones locales (ej. alerta de cobro al cliente, que ya pide el plan de proyecto).
3. **Lab 6** (03/nov): Firebase Authentication (reemplaza el login de mentira) y Firebase Database (reemplaza los datos fijos de hoteles/reservas/chat).
4. Coordinar con tus compañeros de equipo (Grupo 2: Kent, Luis, Jairo, Villalta) la integración de sus roles (Admin, Taxista, Superadmin) bajo la misma lógica de `ClientActivity` — probablemente cada rol termine con su propia `XxxActivity` + grafo propio, eligiendo cuál mostrar según el rol autenticado en Lab 6.
