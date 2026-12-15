# 🏨 HotelGo

> Aplicación Android desarrollada en Java con Firebase para reservar hoteles, pedir el traslado al aeropuerto y consultar un asistente con IA, como proyecto académico.

## 📋 Tabla de Contenidos

- [Descripción](#-descripción-del-proyecto)
- [Tecnologías](#-tecnologías-usadas)
- [Estructura](#-estructura-principal)
- [Flujo Funcional](#-flujo-funcional-implementado)
- [Cálculo](#-reglas-de-cálculo)
- [Estado](#-estado-del-proyecto)
- [Ejecución](#-cómo-ejecutar)

---

## 📝 Descripción del Proyecto

Una app móvil que reúne el hotel y el traslado, con cuatro roles:

✅ **Cliente:** busca, reserva, hace check-in con QR, pide servicios, chatea, hace checkout y pide taxi  
✅ **Administrador de hotel:** confirma reservas, hace check-in, atiende pedidos, cobra y ve reportes  
✅ **Conductor:** acepta traslados y verifica al pasajero con QR  
✅ **Superadministrador:** gestiona hoteles, usuarios y el registro de actividad

## 💻 Tecnologías Usadas

| Tecnología | Versión | Uso |
|-----------|---------|-----|
| Java | 11 | Lenguaje base |
| Android | minSdk 34 / targetSdk 37 | Plataforma |
| Android Gradle Plugin | 9.3.2 | Compilación |
| Material Components | 1.12.0 | Interfaz |
| Navigation | 2.8.5 | Navegación entre pantallas |
| Firebase (BoM) | 34.8.0 | Autenticación, Firestore, IA y App Check |
| Room | 2.7.2 | Base de datos local |
| Retrofit | 2.11.0 | API de taxis |
| MapLibre | 13.7.1 | Mapas |
| ZXing y Code Scanner | 3.5.3 / 16.1.0 | Generar y leer QR |

## 📂 Estructura Principal

```
HotelGo/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/hotelgo/
│       │   │   ├── auth/         # Inicio de sesión y roles
│       │   │   ├── client/       # Pantallas del cliente
│       │   │   ├── admin/        # Pantallas del administrador de hotel
│       │   │   ├── driver/       # Pantallas del conductor
│       │   │   ├── superadmin/   # Pantallas del superadministrador
│       │   │   ├── ai/           # Asistente con Gemini
│       │   │   ├── chatbot/      # Lógica del chatbot
│       │   │   ├── data/         # Repositorios y reglas de negocio
│       │   │   ├── firestore/    # Acceso a Cloud Firestore
│       │   │   ├── network/      # API de taxis
│       │   │   └── model/        # Modelos
│       │   └── res/
│       └── test/                 # Pruebas unitarias
├── docs/                         # Documentación y reglas de Firestore
├── gradle/
├── gradlew
└── README.md
```

## 🔄 Flujo Funcional Implementado

```
┌─────────────────────────────────────────────────────────────┐
│                     FLUJO DE UNA ESTADÍA                    │
├─────────────────────────────────────────────────────────────┤
│  1. Cliente reserva                                         │
│     ↓ La reserva queda pendiente                            │
│                                                             │
│  2. Hotel confirma                                          │
│     ↓ El cliente puede pedir servicios                      │
│                                                             │
│  3. Check-in con QR                                         │
│     ↓ El hotel escanea el código del huésped                │
│                                                             │
│  4. Checkout y calificación                                 │
│     ↓ Se ofrece el traslado al aeropuerto                   │
│                                                             │
│  5. Taxi                                                    │
│     ↓ El conductor verifica al pasajero con QR              │
│                                                             │
│  6. Hotel registra el cobro                                 │
└─────────────────────────────────────────────────────────────┘
```

| Colección de Firestore | Contenido |
|----------|-------------|
| `hoteles`, `habitaciones`, `servicios` | Catálogo |
| `reservas`, `ocupacion` | Reservas y noches ocupadas |
| `checkouts`, `consumos_servicio` | Cobros y pedidos de servicios |
| `cuentas`, `usuarios` | Roles y administradores |
| `chats`, `chats_ia` | Conversaciones |
| `logs` | Registro de actividad |

## 🧮 Reglas de Cálculo

**Total de una reserva:**

```math
total = (alojamiento + extras) \times 1.18
```

El alojamiento suma el precio de cada noche y habitación. Si la noche cae en temporada, se aplica el recargo más alto que corresponda. El 1.18 incluye el IGV.

**Traslado al aeropuerto:** es gratis si la reserva alcanza el monto mínimo del hotel o si el servicio no tiene costo; si no, se cobra el precio del servicio.

**Reembolso por cancelación:**

| Momento | Reembolso |
|----------|-------|
| Reserva pendiente | 100 % |
| 2 días o más antes del check-in | 100 % |
| 1 día antes | 50 % |
| El mismo día | 0 % |

## ✅ Estado del Proyecto

### ✔️ Implementado

- [x] Inicio de sesión con Google y correo
- [x] Reservas con control de disponibilidad
- [x] Check-in y verificación del taxi con QR
- [x] Servicios adicionales con confirmación del hotel
- [x] Chat entre cliente y hotel, y asistente con IA
- [x] Checkout, reseñas, reportes y registro de actividad

### 💡 Observaciones de Mejora

⚠️ Los **pagos y las tarjetas son de prueba**: no se cobra dinero real.  
⚠️ Las notificaciones de reservas y servicios dependen de que la app esté activa.

**Recomendación:** integrar una pasarela de pago y enviar las notificaciones desde un servidor.

## 🚀 Cómo Ejecutar

### Requisitos Previos

- Android Studio con el SDK 37
- Un dispositivo o emulador con Android 14 (API 34) o superior
- Un proyecto propio de Firebase (este repositorio **no incluye claves**)

### Configurar Firebase

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com).
2. En **Authentication**, activa Google y Correo/contraseña.
3. En **Firestore**, crea la base de datos.
4. En **AI Logic**, activa *Gemini Developer API*.
5. Agrega una app Android con el paquete `com.example.hotelgo` y tu huella SHA-1 (`./gradlew signingReport`).
6. Copia `google-services.json` en `app/`. No lo subas a Git.
7. Cambia los correos de ejemplo (`usuarioN@example.com`) por los tuyos en:
   - `docs/firestore.rules`: `sesion()` y `correosSuperadmin()`
   - `auth/LoginActivity.java`: `SUPERADMINS`
   - `auth/AliasCuentas.java`: cuentas de prueba (opcional)
8. Publica `docs/firestore.rules` en **Firestore → Reglas**. Cada cuenta debe tener el correo verificado.

### Ejecutar la Aplicación

**En Windows (PowerShell):**

```powershell
.\gradlew.bat installDebug
```

**En Linux/macOS:**

```bash
chmod +x gradlew
./gradlew installDebug
```

### Funciones Opcionales

- **Asistente con IA:** en depuración usa App Check. Busca `DebugAppCheckProvider` en Logcat y registra ese token en **App Check → Apps → Administrar tokens de depuración**. Está sujeto a las cuotas y la facturación de tu proyecto.
- **Taxis:** requieren un servidor propio. Indícalo con `-PtaxiApiUrl=https://tu-servidor/`.

### Pruebas

```powershell
.\gradlew.bat testDebugUnitTest
```

La base de datos empieza vacía: crea los hoteles y habitaciones desde la app.

---

## 📚 Recursos Adicionales

- [Documentación de Android](https://developer.android.com/docs)
- [Documentación de Firebase](https://firebase.google.com/docs)
- [MapLibre para Android](https://maplibre.org/maplibre-native/android/api/)

---

## 📄 Licencia

Este proyecto es de uso académico y educativo como parte de un curso universitario.
