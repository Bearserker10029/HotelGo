# Unificación del diseño de los roles con el de Admin

Rama `firebase_avanzadito`. Diff completo de este cambio: [UNIFICACION_DISENO_ROLES.diff](UNIFICACION_DISENO_ROLES.diff)
(comparado contra una copia del código tomada justo antes de empezar).

## Patrón de Admin (referencia, no se modificó)

| Elemento | Admin |
|---|---|
| Activity | `ConstraintLayout` con `NavHostFragment` y `BottomNavigationView` (fondo `hg_bg`, ícono y texto `hg_gold_dark`). La barra inferior solo se ve en las pestañas raíz. **Sin DrawerLayout ni Toolbar** (encabezados propios). |
| Navegación con pestañas | Fragments *Host*: encabezado (título 22sp, subtítulo dorado 13sp, avatar 44dp hacia el perfil) + `TabLayout` (indicador `hg_gold`) + `ViewPager2` con `private static class … extends FragmentStateAdapter` y `TabLayoutMediator` (texto + ícono). |
| FAB | `FloatingActionButton` de Material, **solo ícono**, `backgroundTint=hg_gold_dark`, ícono blanco, margen 20dp. |

## Mapeo por rol

### Cliente
| Pestaña inferior | Antes | Después |
|---|---|---|
| Inicio, Buscar | Pantallas simples | Sin cambios |
| Reservas | ViewPager2 con estilo propio | Mismo ViewPager2 con el estilo de Admin: encabezado, pestañas con ícono y el contador de cada pestaña en un badge |
| Perfil | ProfileFragment; Estadísticas y Almacenamiento se abrían encima | **`ProfileHostFragment`**: pestañas **Cuenta** (ProfileFragment) / **Resumen** (ClientStatsFragment) / **Archivos** (StorageFragment) |

### Taxista
| Pestaña inferior | Antes | Después |
|---|---|---|
| Viajes | HomeFragment | Mismo fragment, encabezado con el estilo de Admin |
| En curso | ActiveTripFragment | Sin cambios |
| Historial | HistoryFragment (Calificaciones se abría encima) | **`DriverHistoryHostFragment`**: pestañas **Ganancias** / **Calificaciones** |
| Perfil | ProfileFragment (Vehículo y Configuración se abrían encima) | **`DriverProfileHostFragment`**: pestañas **Perfil** / **Vehículo** / **Ajustes** |

### Superadmin
| Pestaña inferior | Antes | Después |
|---|---|---|
| Sistema | SuperadminDashboardFragment | **`SuperadminSystemHostFragment`**: pestañas **Resumen** (dashboard) / **Logs** |
| Logs | Pestaña inferior propia | Ahora es la 2.ª pestaña de Sistema (como Actividad dentro del dashboard de Admin) |
| Hoteles, Usuarios | Pantallas simples | Mismas pantallas; FAB solo ícono |

FAB convertidos (misma acción e id): `fabAddHotel` (+ Agregar hotel → `ic_add`), `fabAddAdmin` (+ Nuevo admin → `ic_add`),
`btnExtractReport` (Extraer Reporte → `ic_document`). Cliente y Taxista no tenían FAB.

## Checklist antes vs después (ninguna funcionalidad agregada ni eliminada)

### Cliente
| Funcionalidad | Antes | Después |
|---|---|---|
| Login / registro (Firebase de la rama) y barra oculta ahí | ✔ | ✔ |
| Inicio: saludo, búsqueda, avatar → Perfil, hoteles destacados | ✔ | ✔ |
| Buscar, detalle de hotel, reseñas, habitaciones, confirmar reserva | ✔ | ✔ |
| Reservas: 3 pestañas, contadores, última pestaña guardada, campana con badge → bandeja | ✔ | ✔ (contadores en badge) |
| Detalle de reserva: chat, checkout, taxi, mapa, QR, calificar taxista | ✔ | ✔ |
| Bandeja de notificaciones (desde campana, Perfil y toque de notificación) | ✔ | ✔ |
| Perfil: foto, editar perfil, datos personales, logout | ✔ | ✔ |
| Mis estadísticas (gráficos) | Pantalla encima | Pestaña "Resumen" (la fila del perfil abre esa pestaña) |
| Almacenamiento local (JSON, SAF, listar, preferencias, notificación) | Pantalla encima | Pestaña "Archivos" (la fila del perfil abre esa pestaña) |
| Atrás desde Estadísticas/Almacenamiento vuelve a Perfil | ✔ | ✔ (vuelve a la pestaña Cuenta) |

### Taxista
| Funcionalidad | Antes | Después |
|---|---|---|
| Switch en línea + Worker + avisos de permiso | ✔ | ✔ |
| Lista de viajes (Firestore + Room), aceptar, bloqueo si hay viaje en curso | ✔ | ✔ |
| Viaje en curso: llamar, mapa, a bordo, finalizar con QR, notificación | ✔ | ✔ |
| Historial: ganancias, gráfico semanal, viajes recientes | ✔ | ✔ (pestaña Ganancias) |
| Calificaciones | Pantalla encima | Pestaña (el badge de calificación abre esa pestaña) |
| Vehículo (editar y guardar) | Pantalla encima | Pestaña (la fila del perfil abre esa pestaña) |
| Configuración: push, promociones, datos de uso, modo oscuro (deshabilitado), eliminar cuenta | Pantalla encima | Pestaña "Ajustes" |
| Perfil: información personal → editar, logout | ✔ | ✔ |
| Toque de notificaciones (Viajes / Historial) | ✔ | ✔ |
| Atrás desde Calificaciones/Vehículo/Ajustes vuelve a la pantalla anterior | ✔ | ✔ (vuelve a la 1.ª pestaña) |

### Superadmin
| Funcionalidad | Antes | Después |
|---|---|---|
| Dashboard: tarjetas, gráfico, alertas; avatar → perfil | ✔ | ✔ (pestaña Resumen; avatar en el encabezado) |
| Hoteles: lista, búsqueda, filtros (chip guardado), agregar hotel | ✔ | ✔ (FAB solo ícono) |
| Detalle de hotel (Firestore), reservas, editar hotel y administrador, exportar reporte SAF | ✔ | ✔ (FAB solo ícono) |
| Usuarios: lista, búsqueda, filtros, sync de admins con Firestore | ✔ | ✔ |
| Detalle de usuario: suspender/activar, CRUD de admins (crear, editar, eliminar) | ✔ | ✔ (FAB solo ícono) |
| Logs: lista, búsqueda, filtros, Firestore, detalle | Pestaña inferior | Pestaña Logs dentro de Sistema |
| Perfil, editar perfil, logout | ✔ | ✔ |
| Notificaciones 3001/3002 (abren Hoteles / detalle de usuario) | ✔ | ✔ |
| Sesión: contador de aperturas, última pestaña, permiso 101 | ✔ | ✔ |

## Diferencias visuales a tener en cuenta (no son funcionalidad)
- Superadmin pasa de 4 a 3 pestañas inferiores: Logs ahora vive dentro de Sistema. Si la última pestaña guardada era Logs, la app abre en Sistema/Resumen.
- Las pantallas que antes se abrían encima (Estadísticas, Almacenamiento, Calificaciones, Vehículo, Configuración) ahora muestran la barra inferior, como las pestañas de Admin.
- Etiquetas de pestaña cortas para que quepan con el estilo de Admin: Cliente "Resumen"/"Archivos", Taxista "Ajustes".

## Verificación
- `assembleDebug` y tests unitarios: OK (API 34, Java, sin Kotlin ni KTX).
- Emulador: pantallas host de los 3 roles, cambio de pestaña desde filas/badges, Atrás a la 1.ª pestaña, detalle de log desde dentro del pager, FAB de agregar hotel / nuevo admin / reporte, editar perfil del taxista.
