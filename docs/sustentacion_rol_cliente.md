# Guía de sustentación — Rol Cliente (HotelGo)

Documento para explicarle al jefe de práctica qué hiciste, cómo funciona y por qué lo hiciste así. Está pensado para que lo repases antes, no para leerlo en voz alta.

---

## 1. ¿Qué hace este rol?

El Cliente es quien busca hoteles, reserva, paga (simulado), gestiona sus reservas, chatea con el hotel y pide el taxi gratuito al aeropuerto. Son **11 pantallas**:

`Login → Home → Buscar → Detalle de Hotel → Selección de Habitación → Confirmar Reserva → Mis Reservas → Detalle de Reserva → Chat → Solicitar Taxi → Perfil`

Todo vive dentro de **una sola Activity** (`ClientActivity`), que muestra una pantalla u otra según por dónde vas navegando.

---

## 2. La pregunta que más te van a hacer: "¿por qué una sola Activity?"

**Respuesta corta:** porque es el patrón que recomienda Google desde que existe el *Navigation Component* (2018), llamado **single-Activity architecture**. En vez de que cada pantalla sea una `Activity` completa, cada pantalla es un **`Fragment`** — una porción de UI reemplazable — y una sola `Activity` los va mostrando uno encima de otro.

**¿Por qué te conviene a ti en particular?**
- El rubro del Lab 3 pide explícitamente **"uso de navigation"** — literalmente el nombre del componente que usaste (`androidx.navigation`).
- El menú inferior (Inicio/Buscar/Reservas/Perfil) es un **`BottomNavigationView`** real de Android, no una barra pintada a mano — eso cubre el punto de "menús" del rubro.
- El botón "atrás" del celular funciona solo, sin que tengas que programarlo.

```
ClientActivity  (una sola, vive todo el tiempo que el Cliente usa la app)
│
├── activity_client.xml
│    ├── FragmentContainerView   ← aquí se "monta" el Fragment de turno
│    └── BottomNavigationView    ← se oculta solo en pantallas que no son tab
│
├── NavController                ← el que decide qué Fragment mostrar
│    └── lee nav_graph_client.xml
│
└── 11 Fragments (uno por pantalla, en com.example.hotelgo.client.fragments)
```

---

## 3. Cómo funciona la navegación en la práctica

### 3.1 El "mapa" de pantallas: `nav_graph_client.xml`

Es un archivo XML que declara **qué pantallas existen** (`<fragment>`) y **qué transiciones hay entre ellas** (`<action>`). Ejemplo real del proyecto:

```xml
<fragment
    android:id="@+id/homeFragment"
    android:name="com.example.hotelgo.client.fragments.HomeFragment">

    <action
        android:id="@+id/action_homeFragment_to_hotelDetailFragment"
        app:destination="@id/hotelDetailFragment" />
</fragment>
```

Esto dice: "desde Home existe una acción que lleva a Detalle de Hotel". En Java, para ejecutar esa transición:

```java
Navigation.findNavController(view)
        .navigate(R.id.action_homeFragment_to_hotelDetailFragment);
```

**Si te preguntan "¿por qué no simplemente `startActivity()`?"** — porque eso es el patrón viejo (multi-Activity). Con Navigation Component todo pasa dentro de la misma Activity, es más liviano, y Android maneja solo las animaciones y el botón atrás.

### 3.2 El truco del menú inferior: los IDs tienen que coincidir

Esto es lo más importante de explicar bien, porque es la parte "mágica" que si no entiendes, parece que no sabes lo que hiciste:

El archivo `menu_bottom_nav_client.xml` (el menú) y el `nav_graph_client.xml` (el grafo) usan **exactamente el mismo ID** para cada pantalla-tab:

```xml
<!-- en el menú -->
<item android:id="@+id/homeFragment" android:title="Inicio" />

<!-- en el grafo -->
<fragment android:id="@+id/homeFragment" ... />
```

Como coinciden, una sola línea en `ClientActivity` conecta todo:

```java
NavigationUI.setupWithNavController(bottomNav, navController);
```

Y automáticamente: tocar "Inicio" en el menú navega al Fragment `homeFragment`, sin que tengas que escribir el `onClick` de cada ícono a mano.

### 3.3 Cómo se oculta el menú en pantallas que no son "raíz"

El menú inferior solo debe verse en Home, Buscar, Reservas y Perfil — no en Detalle de Hotel, Chat, etc. Eso lo resuelve `ClientActivity` con un listener que escucha cada cambio de pantalla:

```java
private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();
static {
    TAB_ROOT_DESTINATIONS.add(R.id.homeFragment);
    TAB_ROOT_DESTINATIONS.add(R.id.searchFragment);
    TAB_ROOT_DESTINATIONS.add(R.id.reservationsFragment);
    TAB_ROOT_DESTINATIONS.add(R.id.profileFragment);
}

navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
    boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
    bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
});
```

Si el destino nuevo está en ese set de 4 pantallas, muestra el menú; si no, lo oculta.

### 3.4 `popUpTo`: limpiar el historial de pantallas a propósito

Hay dos lugares donde **no** queremos que el botón atrás regrese a donde estaba el usuario:

1. **Después de confirmar una reserva** → no tiene sentido que "atrás" regrese al formulario de pago ya confirmado. La acción tiene `app:popUpTo="@id/homeFragment"`, que borra del historial todo lo que había entre Home y la reserva confirmada.
2. **Después de cerrar sesión** → borra *todo* el historial (`popUpToInclusive="true"`) y deja como única pantalla el Login, para que atrás no regrese a una sesión ya cerrada.

Esto es exactamente lo que un jefe de práctica pregunta para ver si entiendes el manejo del *back stack*, no solo que copiaste código.

---

## 4. Recorrido pantalla por pantalla (para explicar el flujo completo)

```
Login
  │  botón "Iniciar sesión" → limpia el historial (no se puede volver al login)
  ▼
Home ──────────────┐
  │ tocar buscador   │ tocar tarjeta de hotel
  ▼                  ▼
Buscar ──────► Detalle de Hotel
                     │ "Ver todas las habitaciones"
                     ▼
              Selección de Habitación
                     │ "Seleccionar"
                     ▼
              Confirmar Reserva
                     │ "Confirmar reserva" → limpia el historial hasta Home
                     ▼
              Mis Reservas
                     │ "Ver detalles de reserva"
                     ▼
              Detalle de Reserva ──────┬──────────┐
                                        │          │
                              "Contactar hotel"  "¿Necesitas transporte?"
                                        ▼          ▼
                                      Chat    Solicitar Taxi

Perfil ── "Cerrar sesión" → limpia TODO el historial → vuelve a Login
```

---

## 5. El sistema de diseño (por si preguntan cómo mantuviste consistencia visual)

Todo el rol usa una paleta central definida en `res/values/colors.xml` con prefijo `hg_` (HotelGo): `hg_bg`, `hg_ink`, `hg_gold`, `hg_orange`, etc. Y drawables reutilizables en vez de repetir código: `bg_card` (tarjeta blanca redondeada), `bg_btn_gold` (botón dorado), `bg_chip_cream` (chip inactivo), etc.

**Por qué importa decirlo:** demuestra que no copiaste 11 pantallas sueltas sin pensar — hay un sistema, y cuando tus compañeros hicieron sus roles (Admin, Superadmin, Taxista) reutilizaron la misma paleta y los mismos drawables, lo que mantiene toda la app visualmente coherente.

---

## 6. Funcionalidades con lógica real (no solo mover de pantalla)

Vale la pena mencionar estas porque muestran que no es solo "clic → cambia de pantalla", hay comportamiento real:

| Dónde | Qué hace |
|---|---|
| Login | El ícono del ojo cambia el `InputType` del campo de contraseña para mostrarla/ocultarla de verdad |
| Chat | Escribir y enviar agrega un globo de mensaje **nuevo, creado por código** (`new TextView(...)`), limpia el campo y hace scroll automático al final |
| Mis Reservas | El selector "Próximas / Pasadas" cambia de estilo (fondo, color, negrita) al tocarlo |
| Detalle de Reserva | El recuadro del mapa abre **Google Maps de verdad** con un `Intent` (`geo:` URI), con reserva por si el usuario no tiene la app instalada (usa el navegador) |
| Cualquier botón sin pantalla de destino todavía | Muestra un `Toast` de "Próximamente" en vez de no responder — para que nada se sienta roto |

---

## 7. Preguntas típicas del jefe de práctica y cómo responderlas

**"¿Por qué Fragments y no Activities separadas?"**
→ Es el patrón recomendado actualmente por Android (single-Activity architecture), se integra nativo con el menú inferior, y maneja el botón atrás automáticamente. Ver sección 2.

**"¿Cómo pasas datos entre pantallas? Por ejemplo, ¿qué hotel exacto se tocó?"**
→ Honestamente: **todavía no** — cada pantalla muestra datos fijos (siempre "Kuntur Wasi Boutique"). Eso se resuelve cuando se conecte con datos reales (`RecyclerView` en el Lab 4, pasando el ID del hotel como argumento de la acción de navegación). No hay que inventar que ya está — es la siguiente etapa del proyecto.

**"¿Cómo funciona el login, valida contra algo?"**
→ Todavía no — cualquier clic en "Iniciar sesión" entra. La autenticación real (Firebase Authentication) es parte del Lab 6 del cronograma.

**"¿Por qué la app móvil no accede directo a la base de datos de taxistas?"**
→ Porque el sistema de taxistas es un **repositorio y backend completamente separado** (Spring Boot + MySQL, en `HotelGo-TaxiService`), que expone una API REST. El plan de proyecto lo exige explícitamente: la app móvil solo puede hablar con ese sistema a través de la API, nunca tocando su base de datos.

**"¿Qué pasa si dos taxistas... o dos clientes reservan la misma habitación las mismas fechas?"**
→ Esa regla de negocio (no permitir fechas superpuestas) todavía no está implementada porque no hay base de datos real conectada — hoy todo es contenido fijo en el XML. Se implementará junto con Firebase Database.

**"¿Cómo probaste que esto funciona?"**
→ Se compiló el proyecto completo (`./gradlew assembleDebug`, sin errores) y se instaló en un dispositivo físico real por USB, donde se probó el flujo completo tocando cada botón (Login → Home → tarjeta de hotel → Detalle), confirmando que las transiciones y el diseño se ven exactamente como los mockups.

---

## 8. Qué falta (para no prometer de más si te preguntan)

- Pasar datos reales entre pantallas (todo el contenido es fijo por ahora)
- Persistencia — nada se guarda todavía (Storage Local es Lab 5, Firebase es Lab 6)
- Autenticación real
- El escaneo de código QR del taxi (por ahora simulado con un diálogo)
- Conexión real con la API REST del sistema de taxistas

Esto no es un defecto — es exactamente lo que le corresponde a cada Lab del cronograma del curso. Lo que se pidió para el Lab 3 (navigation, menús, elementos UI) está completo.
