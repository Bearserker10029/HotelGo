# Prompt de implementación integral — HotelGo 100 % funcional y chatbot con Firebase AI

Copia desde **INICIO DEL PROMPT** hasta **FIN DEL PROMPT** y entrégalo al agente de programación encargado de implementar y validar tanto la funcionalidad general de la presentación como el chatbot recomendador.

---

## INICIO DEL PROMPT

Actúa como desarrollador senior Android Java, ingeniero Firebase y responsable de calidad. Implementa completamente esta funcionalidad en el proyecto HotelGo y deja los recorridos de la presentación **100 % funcionales y validados**; no te limites a describir una solución ni a crear una maqueta. Conserva la arquitectura, el estilo visual y los patrones existentes, revisa `git status` antes de empezar y no sobrescribas cambios ajenos ni modifiques archivos que no tengan relación con esta tarea.

No confundas “100 % funcional” con “la app compila”. Debes revisar los flujos reales, corregir errores bloqueantes, ejecutar pruebas y reportar con evidencia lo que se validó en dispositivo y lo que dependa de servicios externos. No declares completado un requisito que solo esté simulado, pendiente de configuración o sin probar.

### Objetivo principal: chatbot recomendador con Firebase AI

Agregar al rol Cliente un asistente conversacional que permita buscar y recomendar hoteles mediante lenguaje natural. La implementación de IA principal y obligatoria será **Firebase AI Logic usando Gemini**. No la sustituyas por un chatbot de reglas ni considers suficiente una respuesta prefabricada.

El chatbot funciona **únicamente con la IA**: no implementes intérprete local, parser de reglas ni respuestas de respaldo. Si Gemini no responde (red, cuota, disponibilidad o App Check), el chat muestra un aviso claro con opción de **Reintentar** y no modifica los filtros.

La IA remota solo debe interpretar el pedido del usuario y convertirlo en filtros estructurados. **La selección de hoteles debe hacerse localmente con los datos reales de los repositorios de la app. Gemini nunca debe inventar nombres, precios, disponibilidad, servicios ni ubicaciones.**

### Alcance transversal: dejar HotelGo listo y funcional para la presentación final

Además del chatbot, realiza una auditoría funcional de los recorridos Android existentes y corrige los bloqueos encontrados sin reescribir innecesariamente lo que ya funciona.

Comienza con una línea base:

1. Revisa el estado del repositorio y respeta cualquier trabajo previo del equipo.
2. Compila y ejecuta las pruebas existentes antes de cambiar código para distinguir fallos preexistentes de regresiones nuevas.
3. Construye una checklist por rol y por requisito, con estado `funcional`, `corregido`, `pendiente externo` o `no verificado`.
4. Prioriza primero crashes, pérdida de datos, errores de permisos, navegación rota y operaciones que impidan completar una reserva, checkout, chat o viaje.
5. No cambies comentarios o implementaciones solo porque digan `mock`: verifica primero el comportamiento real, pues puede haber comentarios desactualizados.

#### Cliente

Valida y repara, cuando corresponda, el recorrido completo:

- Registro, autenticación, cierre de sesión y acceso solamente a sus propios datos.
- Catálogo real de hoteles, búsqueda, filtros, servicios, fotos, ubicación y valoraciones.
- Selección de fechas y habitaciones con validación de capacidad y disponibilidad.
- Prevención de reservas superpuestas, tanto en una misma habitación como entre reservas del mismo cliente cuando lo exige la regla de negocio.
- Reservas en distintos hoteles, tarjeta simulada, confirmación y estados sincronizados con el hotel.
- Historial y detalle de reservas, cancelación cuando esté permitida y actualizaciones remotas.
- Checkout desde la app con valoración y observaciones obligatorias.
- Notificación del cobro y de los cargos adicionales realizados por el hotel.
- Chat privado con el hotel únicamente durante el periodo permitido y mensajes persistentes con fecha y hora.
- Solicitud opcional del taxi gratuito cuando la reserva alcance el mínimo del hotel, selección del aeropuerto, información del taxista, ubicación, QR y calificación final.
- El nuevo FAB y chatbot de Firebase AI descritos en este prompt.

#### Administrador de hotel

- Acceso limitado al hotel que le fue asignado por Superadmin.
- Registro y edición de ubicación y lugares históricos cercanos.
- Gestión de fotografías del hotel, con el mínimo exigido y persistencia real; una URI que solo funciona en un celular no cuenta como fotografía compartida funcional.
- Gestión de habitaciones: tipo, capacidad de adultos/niños, área, tarifa, estado y fotos cuando la pantalla las solicite.
- Gestión de servicios con nombre, descripción, costo e imagen cuando corresponda.
- Visualización y gestión de reservas, check-in, checkout, cobro de estadía y cargos adicionales.
- Todo cargo adicional debe registrar monto, motivo y observación.
- Reportes de ingresos y servicios adicionales con datos reales y el orden solicitado.
- Lectura y respuesta de chats de clientes con reserva activa, sin acceso a chats de otros hoteles.
- Estado del taxista asignado y avisos de checkout.

#### Superadmin

- Registro de hoteles y asignación de su administrador.
- Gestión y activación/suspensión de administradores, clientes y taxistas según las reglas existentes.
- Consulta de hoteles, reservas y reportes por hotel.
- Reportes de ventas/reservas diarios, mensuales y anuales cuando estén incluidos en las pantallas actuales; elimina datos de ejemplo o métricas desconectadas de los repositorios.
- Consulta de logs de eventos relevantes con actor, fecha y hora coherentes.
- Restricciones efectivas por rol; no soluciones basadas en ocultar únicamente botones mientras Firestore permite la operación.

#### Taxista e integración REST

- Acceso móvil solamente para taxistas habilitados.
- Consulta de solicitudes disponibles y aceptación de un viaje sin que dos taxistas puedan tomar el mismo servicio.
- Transiciones `SOLICITADO → ASIGNADO → EN CAMINO → EN TRASLADO → FINALIZADO`, sin saltos inválidos.
- Actualización periódica de ubicación durante el servicio activo y servicio en primer plano cuando corresponda.
- Información del taxista y vehículo visible para el cliente.
- Finalización mediante validación del QR del cliente y posterior calificación.
- Toda consulta o actualización de taxistas debe pasar por la API REST; nunca accedas directamente a la base de datos del sistema web.
- Si la API no está disponible, informa el fallo sin tumbar ni bloquear las demás funciones de reservas.

Este repositorio contiene la app Android, no el código de la web independiente de taxistas. No finjas implementar esa web. Valida la integración con la URL configurada y documenta como dependencia externa cualquier despliegue, credencial o repositorio faltante.

#### Reglas transversales de calidad

- Contraseñas gestionadas por Firebase Authentication, nunca almacenadas en texto plano por nuevas funciones.
- Autorización por rol y por propietario en Firestore y en la API, no solo en la interfaz.
- Un cliente solo puede acceder a sus reservas, chats, pagos y servicios de taxi.
- No debilitar reglas de Firestore ni usar `allow read, write: if true` para hacer pasar una demo.
- Registrar eventos relevantes sin incluir secretos, datos completos de tarjetas ni información sensible.
- Listeners y cargas remotas deben actualizar la UI y retirarse correctamente para evitar fugas y respuestas sobre vistas destruidas.
- Los datos esenciales deben sobrevivir a navegación, rotación y reapertura según el mecanismo de persistencia elegido.
- Ningún botón visible del recorrido de presentación debe quedar sin acción o mostrar `Próximamente`. Implementa lo exigido por el plan y oculta únicamente accesos secundarios fuera de alcance, explicando la decisión.
- No uses datos hardcodeados, tarjetas falsas, notificaciones fingidas ni respuestas prefabricadas como sustituto de una función requerida. Los pagos sí permanecen simulados porque así lo establece el proyecto.

### Flujo obligatorio del chatbot para la presentación

1. El cliente autenticado ve un botón flotante tipo WhatsApp identificado como **IA**.
2. Al tocarlo se abre una pantalla que reutiliza el diseño del chat existente.
3. El encabezado y los mensajes del asistente identifican al usuario remoto como **IA**.
4. El cliente escribe, por ejemplo:

   `Busco un hotel en Surco para 2 adultos, 1 niño y una mascota.`

5. El asistente interpreta la frase, actualiza los filtros reales de búsqueda y responde con un resumen de los criterios aplicados.
6. La respuesta muestra recomendaciones reales utilizando las tarjetas de hoteles ya existentes.
7. Al tocar una tarjeta se abre el detalle del hotel correcto.
8. Debe existir una acción **Ver todos los resultados** que abra la pantalla Buscar con los mismos filtros aplicados.
9. Al continuar hacia Detalle, Selección de habitación y Confirmar reserva, los valores de ubicación, adultos, niños y mascotas ya deben estar cargados; el usuario no debe volver a ingresarlos.
10. La conversación se guarda en Firestore como un chat; al cerrar y volver a abrir, incluso en otro dispositivo con la misma cuenta, el historial sigue disponible.

### 1. Botón flotante y navegación

Trabaja principalmente con:

- `app/src/main/res/layout/activity_client.xml`
- `app/src/main/java/com/example/hotelgo/client/ClientActivity.java`
- `app/src/main/res/navigation/nav_graph_client.xml`

Requisitos:

- Agregar un FAB o Extended FAB con el texto o distintivo **IA** y un icono coherente con el diseño actual.
- Mostrarlo solamente dentro del rol Cliente y en destinos principales donde no cubra campos, botones ni la barra inferior.
- Ocultarlo en login, registro, formularios sensibles y dentro del propio chat IA.
- Gestionar su visibilidad desde el listener de destinos de `ClientActivity`.
- Evitar duplicar destinos en la pila si el usuario abre el asistente varias veces.
- Mantener intactos los botones y la navegación existentes.

### 2. Reutilización del chat sin romper el chat cliente–hotel

La UI existente se encuentra principalmente en:

- `client_chat.xml`
- `item_chat_sent.xml`
- `item_chat_received.xml`
- `ChatFragment.java`
- `ChatAdapter.java`
- `ChatMessage.java`

El chat actual pertenece a una reserva confirmada, usa Firestore y puede derivar consultas a recepción. El nuevo chat IA no debe heredar esas restricciones ni escribir en conversaciones de reservas.

Implementa un **modo IA claramente aislado**. Puedes usar un argumento de modo en `ChatFragment` o separar el controlador/repositorio si eso reduce el acoplamiento, pero reutiliza el layout y los componentes visuales existentes en vez de diseñar otra pantalla desde cero.

En modo IA:

- No exigir `reservationCode`.
- No consultar `ReservationRepository` para habilitar el campo de texto.
- No llamar a `ChatFirestore`, `ChatRepository.send`, `AdminNotifications` ni al `HotelBot` de recepción: el modo IA usa su propia clase de Firestore (sección 9).
- Ocultar llamada, adjuntos, banner de derivación y controles exclusivos del hotel.
- Mostrar título **IA** y un subtítulo como `Asistente de búsqueda de hoteles`.
- Mantener envío, burbujas, hora, scroll al último mensaje y rotación de pantalla.
- Implementar un estado de `IA está escribiendo…` o equivalente sin bloquear el hilo principal.
- Evitar respuestas tardías sobre una vista destruida o duplicadas después de rotar.

El modo predeterminado del chat cliente–hotel debe conservar exactamente su comportamiento anterior. Agrega pruebas de regresión para el modo normal y para el modo IA.

### 3. Firebase AI Logic con Gemini

Integra el SDK oficial **Firebase AI Logic** para Android Java, aprovechando el proyecto Firebase ya configurado.

Requisitos técnicos:

- Usa el Firebase BoM y el catálogo de versiones del proyecto, sin introducir versiones incompatibles.
- Agrega las dependencias necesarias para Java solamente si el SDK las requiere.
- Configura Firebase App Check. El proveedor de depuración debe activarse únicamente en builds `debug`; nunca actives el proveedor debug en release ni guardes tokens de depuración en el repositorio.
- No incrustes claves secretas de Gemini, OpenAI u otros proveedores en el APK.
- Centraliza el nombre del modelo y la configuración del proveedor en una sola clase. Utiliza un modelo disponible en el proyecto Firebase; no inventes nombres de modelos.
- Mantén la llamada remota fuera del hilo principal y cancela o ignora resultados cuando la vista ya no exista.
- Controla errores de red, cuota, autenticación, App Check, tiempo de espera, respuesta vacía y JSON inválido.
- Si Firebase AI Logic no está habilitado todavía, la app debe compilar y el chat IA debe avisar que el asistente no está disponible; la integración quedará marcada como `pendiente de configuración`, no como completada.
- Documenta los pasos manuales de Firebase Console necesarios para habilitar AI Logic y App Check en un archivo dentro de `docs`.
- Para cerrar la tarea como 100 % funcional, realiza una prueba real contra Firebase AI Logic desde el dispositivo/emulador de la presentación, verifica que la respuesta estructurada provenga efectivamente de Gemini y registra evidencia sin exponer tokens.
- Si no tienes acceso a Firebase Console, App Check o una cuenta de prueba, implementa todo lo posible y reporta explícitamente el bloqueo; no afirmes que la IA real fue validada.

No uses Firestore como si fuera un modelo de IA y no reemplaces el backend de taxistas.

### 4. Contrato estructurado entre Gemini y la app

Solicita a Gemini una salida JSON conforme a un esquema, no una recomendación textual de hoteles. El resultado mínimo debe representar:

```json
{
  "intent": "search",
  "location": "Surco",
  "adults": 2,
  "children": 1,
  "pets": 1,
  "sort": "best_rated"
}
```

El contrato debe distinguir entre:

- Campo no mencionado: conservar el criterio anterior.
- Valor cero explícito: por ejemplo, `sin niños` o `sin mascotas` debe establecer el valor en cero.
- Valor inválido o ambiguo: pedir una aclaración sin modificar silenciosamente los filtros.

Incluye un modelo Java para la intención de búsqueda y una capa de validación que:

- Rechace JSON mal formado o campos de tipos incorrectos.
- Ignore campos desconocidos de forma segura.
- Valide los límites de adultos, niños y mascotas.
- No acepte IDs, nombres de hoteles, precios ni disponibilidad generados por Gemini como fuente de verdad.
- Permita seguimientos como `mejor 4 adultos`, `quita la mascota` o `ahora en Miraflores`, conservando los criterios no mencionados.

La respuesta conversacional visible puede generarse con plantillas locales a partir de resultados reales. No es necesario hacer una segunda llamada a Gemini para redactarla.

### 5. Comportamiento cuando la IA no responde

No existe respaldo local: toda interpretación de mensajes la hace Gemini mediante Firebase AI Logic.

- Ante error de red, cuota, App Check, tiempo de espera, respuesta vacía o JSON inválido, muestra un aviso breve (por ejemplo, `La IA no está disponible en este momento. Intenta de nuevo.`) con la acción **Reintentar**.
- No borres ni modifiques los filtros anteriores, no inventes una respuesta y no derives la conversación a un hotel.
- El mensaje del usuario se conserva; reintentar no debe duplicarlo.
- El usuario no ve excepciones técnicas; registra el motivo en Logcat sin incluir tokens.
- Si Gemini no entiende el pedido, el chat pide una aclaración con un ejemplo.

### 6. Estado compartido y motor de búsqueda

Revisa y refactoriza con cuidado:

- `SearchCriteria.java`
- `HotelSearchBinder.java`
- `SearchResultsFragment.java`
- `SearchPreferencesFragment.java`
- `SearchFragment.java`

Actualmente fechas y huéspedes están compartidos, pero otros filtros viven dentro de `HotelSearchBinder`. El chat IA y la búsqueda manual deben terminar usando **la misma fuente de estado y las mismas reglas de filtrado**.

Requisitos:

- Compartir la ubicación textual y cualquier criterio que la IA pueda modificar.
- Actualizar el texto del buscador, chips, orden y resumen de criterios al aplicar una intención.
- Sincronizar los `SeekBar` de adultos, niños y mascotas cuando el cambio provenga del chat, incluso si la vista ya existe.
- Evitar listeners que vuelvan a sobrescribir los valores mientras se actualizan los controles programáticamente.
- Unificar los límites declarados en Java y XML.
- Escuchar también los cambios del catálogo de `HotelRepository`, retirando los listeners al destruir la vista.
- Mantener los criterios durante la navegación y la rotación. Persistirlos localmente si es necesario para evitar que el usuario tenga que rellenarlos de nuevo.

No simules clicks en controles privados ni uses reflexión para manipular el buscador.

### 7. Reglas reales de filtrado y recomendación

Corrige las reglas compartidas para que el buscador manual y la IA no recomienden hoteles incompatibles con la reserva:

- Mostrar solamente hoteles visibles/activos para el cliente.
- Si `children > 0`, exigir `hotel.isChildrenAllowed()`.
- Si `pets > 0`, exigir `hotel.isPetsAllowed()`.
- Comprobar capacidad aunque el usuario todavía no haya elegido fechas.
- Con fechas y disponibilidad cargada, considerar solamente habitaciones libres durante todo el rango.
- Mantener coherencia con el flujo de reserva si permite combinar varias habitaciones.
- No declarar disponibilidad confirmada mientras `AvailabilityRepository` no tenga el rango solicitado listo.
- Si no hay fechas, usar una frase como `Coincide con la capacidad publicada; elige fechas para comprobar disponibilidad`.
- Buscar ubicaciones normalizadas en nombre, ciudad y dirección. `Surco` debe poder coincidir con una dirección de un hotel cuya ciudad sea `Lima`.
- No ampliar silenciosamente una búsqueda sin resultados en Surco a toda Lima.
- Ordenar las recomendaciones por mejor valoración, salvo que el usuario pida otro orden compatible con los filtros existentes.
- Si se muestran precios, deben provenir de habitaciones reales y ser coherentes con los criterios aplicados.
- Si el catálogo aún se está cargando, indicarlo; no confundir carga pendiente con ausencia de hoteles.

Extrae la lógica común a una clase comprobable si evita duplicación entre el chat y `HotelSearchBinder`.

### 8. Tarjetas de hoteles dentro del chat

Reutiliza:

- `HotelAdapter.java`
- `item_hotel_result.xml`

Agrega un tipo de contenido de recomendación en la conversación, con estas características:

- Texto resumen de la IA y hasta tres hoteles recomendados.
- Tarjetas con imagen, nombre, dirección, valoración y precio real cuando exista.
- Click que navegue con el `hotelId` correcto a `HotelDetailFragment`.
- Acción para abrir todos los resultados en `SearchFragment` con los mismos criterios.
- Altura y scroll que no rompan el `RecyclerView` principal del chat.

Guarda solamente los IDs de los hoteles recomendados junto al mensaje. Al restaurar el historial, vuelve a resolver esos IDs contra `HotelRepository`; omite con seguridad los hoteles que ya no existan o estén inactivos.

### 9. Persistencia en Firestore y privacidad

La conversación con la IA se guarda en Cloud Firestore igual que el chat cliente–hotel existente (ver `ChatFirestore.java`, `ChatDto.java` y `MensajeDto.java`), pero en una colección propia:

```text
chats_ia/{uid}                 → clienteUid, ultimoMensaje, ultimoEmisor, actualizadoEn
chats_ia/{uid}/mensajes/{id}   → emisor, texto, fecha, hotelIds
```

- No reutilices la colección `chats`: su id es el código de una reserva, sus reglas exigen una reserva `Confirmed` y el administrador del hotel puede leerla.
- Crea una clase separada (por ejemplo `ChatIaFirestore`) siguiendo el patrón de `ChatFirestore`: id generado antes de guardar para no duplicar mensajes, `addSnapshotListener` ordenado por `fecha` y retiro del listener en `onStop`.
- Guarda tanto los mensajes del cliente como las respuestas de la IA. Los avisos de error no se guardan.
- Agrega a `docs/firestore.rules` reglas para que solo el dueño acceda a su conversación, sin debilitar las existentes:

```text
match /chats_ia/{uid} {
  allow read, create, update: if sesion() && request.auth.uid == uid
    && (request.method == 'get' || request.resource.data.clienteUid == uid);
  allow delete: if false;
  match /mensajes/{id} {
    allow read, create: if sesion() && request.auth.uid == uid;
    allow update, delete: if false;
  }
}
```

- Documenta que las reglas deben publicarse en Firebase Console; sin ese paso el guardado falla con `PERMISSION_DENIED`.
- No mostrar el historial de un cliente a otro después de cambiar de cuenta.
- Tratar documentos incompletos o con campos inesperados sin cerrar la app.

### 10. Datos para la demostración

No agregues hoteles ficticios directamente en `HotelRepository`. Para la demostración se necesita al menos un registro real en Firestore con:

- Estado activo.
- Dirección que contenga `Surco`.
- Niños permitidos.
- Mascotas permitidas.
- Una o varias habitaciones compatibles con 2 adultos y 1 niño.
- Precio, imagen y valoración cuando estén disponibles.

Si esos datos no existen, el asistente debe informar que no hay coincidencias. Documenta cómo preparar el dato usando los flujos de Superadmin/Admin o la consola, sin introducir credenciales en el repositorio.

Prepara también una checklist de datos y cuentas para el recorrido general:

- Una cuenta de prueba por cada rol, con los permisos y asignaciones correctos.
- Un hotel activo con administrador asignado, habitaciones, servicios, fotos, políticas y precios coherentes.
- Una reserva que pueda confirmarse y otra activa para demostrar chat y checkout, cuidando que las fechas sean válidas el día de la presentación.
- Servicios adicionales y cargos que permitan comprobar los reportes sin valores hardcodeados.
- Un servicio de taxi de prueba y las condiciones necesarias de la API para mostrar asignación, seguimiento, QR y calificación, si el backend está disponible.
- Una primera sincronización previa de Firebase en el dispositivo para comprobar datos y caché; la demo no debe depender de crear toda la información en vivo.

No guardes contraseñas, tokens App Check ni datos sensibles de estas cuentas en el repositorio o en la documentación.

### 11. Limpieza funcional para la presentación

En todos los recorridos que se mostrarán, no dejes botones visibles sin comportamiento ni mensajes de `Próximamente`. Si encuentras un control fuera del alcance obligatorio del proyecto, no inventes una funcionalidad nueva: escóndelo de forma coherente o informa el bloqueo.

Haz una prueba de humo de cada rol después de los cambios y corrige los defectos bloqueantes que encuentres. Limita las modificaciones transversales a problemas comprobados y conserva el diseño y el comportamiento que ya funcionan. Si una función requerida depende de la web de taxistas, Firebase Console u otro recurso ausente, separa claramente `código terminado` de `validación externa pendiente`.

### 12. Pruebas obligatorias

Agrega pruebas unitarias para:

1. Conversión del JSON esperado para la frase de Surco (2 adultos, 1 niño, 1 mascota) en filtros, usando una respuesta de Gemini simulada.
2. Búsqueda de ubicaciones sin distinguir tildes ni mayúsculas.
3. Diferencia entre campo ausente y valor cero explícito.
4. Actualizaciones parciales que conservan los demás criterios.
5. JSON remoto inválido, incompleto o con valores fuera de rango.
6. Fallo remoto simulado: se muestra el aviso con Reintentar, los filtros no cambian y no se duplica el mensaje.
7. Hoteles de ciudad `Lima` cuya dirección contiene `Surco`.
8. Exclusión por políticas de niños y mascotas.
9. Capacidad con y sin fechas y disponibilidad pendiente/confirmada.
10. Ubicación desconocida sin fallback silencioso a otra ubicación.
11. Actualización de los controles de búsqueda con los nuevos valores.
12. Conversión de mensajes de `chats_ia` (incluidos `hotelIds`) y aislamiento entre usuarios según las reglas de Firestore.
13. Click en una recomendación con el `hotelId` correcto.
14. Regresión del chat normal de una reserva y del chat del administrador.
15. Prueba real separada de Firebase AI Logic, con red y App Check correctamente configurados; esta prueba sí deberá ejecutarse antes de declarar la IA como funcional.

Las pruebas unitarias no deben depender de una llamada real a Gemini ni de Internet.

Añade y ejecuta una checklist funcional de los cuatro roles, priorizando los siguientes recorridos:

- `Superadmin → crear/asignar hotel y administrador → activar/suspender usuario → consultar reporte/log`.
- `Admin → actualizar hotel/habitación/servicio → recibir y confirmar reserva → responder chat → checkout/cobro adicional → ver reporte`.
- `Cliente → buscar → reservar sin solapamiento → recibir confirmación → chat activo → checkout con valoración → notificación de cobro`.
- `Cliente/Admin/Taxista → solicitar → aceptar → actualizar estados y ubicación → validar QR → calificar`, condicionado a la disponibilidad real de la API.
- Rotación, cierre/reapertura, cambio de cuenta y pérdida temporal de red en las pantallas modificadas.

Para las funciones compartidas entre dos roles, valida con dos cuentas o dos dispositivos cuando sea posible. Si solo se puede automatizar una parte, distingue pruebas unitarias, pruebas en emulador y validación manual pendiente.

Ejecuta, como mínimo:

```text
./gradlew testDebugUnitTest assembleDebug lintDebug
```

Si una tarea falla, corrige los errores relacionados con el cambio y reporta por separado cualquier fallo preexistente que no puedas atribuir a esta implementación. No declares que todo funciona únicamente porque el código compila.

### 13. Validación independiente

Cuando la implementación esté terminada, utiliza un subagente validador independiente para revisar:

- Cumplimiento de cada requisito de este prompt.
- Calidad y seguridad de la integración Firebase AI Logic/App Check.
- Ausencia de hoteles inventados y de claves o tokens en el código.
- Manejo de errores cuando la IA no está disponible y ausencia de cualquier respaldo local.
- Sincronización de filtros y navegación.
- Persistencia en Firestore (`chats_ia`), reglas de seguridad y separación por usuario.
- Regresiones en el chat existente y en los flujos principales de los cuatro roles.
- Checklist completa de requisitos de Cliente, Admin, Superadmin, Taxista, seguridad e integración REST.
- Evidencia de la llamada real a Firebase AI Logic y del historial guardado en Firestore.
- Resultados reales de las pruebas, la compilación y los recorridos de presentación.

Entrega al final:

- Resumen de archivos creados y modificados.
- Configuración manual pendiente en Firebase Console y en la API de taxistas.
- Comandos ejecutados y resultados reales.
- Checklist por rol con evidencia de cada flujo validado.
- Guion ordenado para la presentación final, incluyendo qué datos y cuentas preparar antes de iniciar.
- Instrucciones de instalación y configuración necesarias para reproducir la demo.
- Limitaciones conocidas y dependencias externas no verificadas, si las hubiera.

No afirmes que la validación en dispositivo se realizó si no tienes un emulador o dispositivo disponible. No uses el resultado del subagente como sustituto de ejecutar las pruebas.

### Criterio final de aceptación

El chatbot se considera terminado únicamente cuando este recorrido funciona sin volver a ingresar datos:

`Cliente → FAB IA → frase de Surco → Firebase AI Logic interpreta el mensaje → filtros aplicados → tarjetas reales → detalle correcto → Buscar con Surco / 2 adultos / 1 niño / 1 mascota → selección de habitación con los mismos huéspedes`.

Debe comprobarse que Firebase AI Logic participó realmente en ese recorrido y que la conversación quedó guardada en `chats_ia`. Después se simulará la indisponibilidad de la IA para verificar el aviso y el reintento.

La app se considerará lista para la presentación cuando:

- El chat normal de reservas siga funcionando.
- Los recorridos principales de los cuatro roles hayan pasado su checklist o tengan cualquier dependencia externa claramente identificada y reportada.
- No existan crashes, controles falsos, datos inventados ni operaciones bloqueantes en el guion de la demo.
- Las pruebas, compilación y validaciones ejecutadas tengan resultados documentados.
- La configuración de Firebase, las cuentas y los datos de presentación estén preparados con anticipación.

Si algún punto no pudo verificarse, indícalo expresamente en vez de declarar un 100 % no comprobado.

## FIN DEL PROMPT
