# Textos corregidos para HotelGo_Documentacion_G2

Pegar en el Google Doc sustituyendo lo que corresponda. Lo marcado **[verificar]** no pude comprobarlo desde fuera y conviene confirmarlo antes de entregar.

## §6.2.4 Despliegue en la nube y puesta en funcionamiento (reemplaza la lista actual)

La web corre en AWS us-east-1 (cuenta del equipo) con esta arquitectura:

1. **RDS MySQL 8** (`hotelgo-db`), conexión cifrada (`sslMode=REQUIRED`). Entrada 3306 solo desde el grupo de seguridad de la EC2 **[verificar]**.
2. **EC2 `hotelgo-web`** (Amazon Linux, t3.small) con el grupo de seguridad `web-hotelgo`: solo abre los puertos **80 y 443** (sin SSH). Se administra con **AWS Systems Manager (SSM)**. El perfil de instancia `hotelgo-ec2-role` le permite leer el secreto y escribir logs.
3. **Docker**: la aplicación corre en el contenedor `taxi` (imagen `hotelgo-taxi:<versión>`), publicado en el puerto 8080 y arrancado por `/opt/arrancar.sh`. Caddy atiende 80/443 en la instancia.
4. **Secretos**: `/opt/arrancar.sh` lee `hotelgo/app` de **AWS Secrets Manager** (DB_USER, DB_PASSWORD, JWT_SECRET, MAIL_*, ADMIN_PASSWORD, ORIGIN_VERIFY_SECRET, FIREBASE_API_KEY) y los pasa como variables de entorno al contenedor. No hay archivo `/etc/hotelgo.env`.
5. **API Gateway** `hotelgo-taxi-api` (HTTP API, ruta `ANY /{proxy+}`, etapa `$default`) → la EC2. URL pública: `https://p89xv4wj3f.execute-api.us-east-1.amazonaws.com`.
6. **Firebase**: Correo/contraseña y Google; dominio del gateway como dominio autorizado.
7. **Lambdas** `notificar-fcm` y `procesar-foto` + bucket S3 de fotos (ver README de cada una).

Para publicar una versión nueva:
- Compilar: `./mvnw -DskipTests package`.
- Subir el `.jar` a la EC2 por SSM, construir la imagen (`docker build -t hotelgo-taxi:<n+1> .`), cambiar `IMAGEN` en `/opt/arrancar.sh` (dejando copia `.bak`) y ejecutar `bash /opt/arrancar.sh`.
- Volver atrás: restaurar la copia `.bak` y volver a ejecutar el script.

Logs: CloudWatch, grupo `/hotelgo/taxi`.

## §5.3 Pendientes de seguridad (reemplaza)

- **Hecho:** SSH (22) cerrado en el grupo de seguridad; solo 80/443. Secretos en Secrets Manager, no en el repositorio.
- **[verificar]** Que `ORIGIN_VERIFY_SECRET` esté definido en el secreto y que el gateway agregue `X-Origin-Verify`.
- **Pendiente:** el endpoint público `GET /api/taxistas/correo/{correo}?firebaseUid=` permite vincular un UID de Firebase a un taxista sin sesión, y `GET /api/taxistas/{id}` devuelve datos personales a cualquier usuario autenticado. Se corregirá exigiendo el token de Firebase para vincular y devolviendo solo datos públicos.
- **Pendiente:** el panel usa cookie de sesión también contra `/api/**`, donde CSRF está desactivado; se mitiga con cookie `Secure` y `SameSite`.

Cambiar la frase de CSRF por: "CSRF activa en formularios web; desactivada en `/api/**` (que acepta Bearer y también la sesión del panel)".

## §4.3.2 Costos de operación (filas que cambian)

| Recurso | Configuración | USD/mes aprox. |
|---|---|---|
| EC2 `hotelgo-web` | t3.small (0.0208 USD/h) | 15.18 |
| Disco EBS | **[verificar tamaño]** | — |
| IP pública | **[verificar si es elástica]** (0.005 USD/h = 3.65) | — |
| RDS `hotelgo-db` | **[verificar clase y almacenamiento]** | — |
| Secrets Manager | 1 secreto (0.40 USD/mes) | 0.40 |
| CloudWatch Logs | grupo `/hotelgo/taxi`, volumen bajo | < 1 |

Con t3.small el total sube respecto al ≈ 28 USD de la versión t3.micro.
Confirmar también en qué cuenta corre: si no es el Learner Lab, quitar "el gasto real fue 0" de §4.1 y §4.4.

## §3.3.4 Endpoints: agregar

| Método | Ruta | Para qué | Quién la usa |
|---|---|---|---|
| GET | `/api/taxistas/{id}/calificaciones` | Lista los comentarios y puntajes recibidos por un taxista | Taxista, superadmin |
| POST | `/api/auth/login-admin` | Inicio de sesión del panel web | Superadmin, admin de hotel |

Cambiar "Datos públicos de un taxista" (`GET /taxistas/{id}`) por "Datos del taxista (requiere sesión)".

## §7.2.1 Autorregistro del taxista (reemplaza los pasos 3 a 5)

3. Completar nombres, apellidos, tipo y número de documento, fecha de nacimiento, correo, teléfono, domicilio y contraseña.
4. Completar el vehículo: placa, marca, modelo y color, **pasajeros que puede llevar** y, si corresponde, **acepta niños**, **acepta mascotas** y **vehículo adaptado para personas con discapacidad**.
5. Subir la foto personal y la foto del auto (JPG o PNG, máx. 5 MB).
6. Enviar. La cuenta queda en estado **PENDIENTE** hasta que el superadmin la apruebe.

Nota: si el correo ya tiene una cuenta de HotelGo (por ejemplo creada desde la app), el formulario no falla: pide la contraseña de esa cuenta, inicia sesión con ella y vincula el expediente del conductor a la misma cuenta.

## §5.2 Reglas de Firestore (precisar)

Cambiar "el cliente no puede confirmar su propia reserva" por "el cliente no puede **cambiar** el estado de su reserva a Confirmed" mientras no se corrija la regla de creación de `reservas` (hoy no valida el estado inicial). Agregar a los riesgos reconocidos: cualquier sesión puede crear noches ocupadas (`ocupacion`) de cualquier hotel.

## §8.1 Herramientas de IA (web)

Claude Code (app de escritorio): modelo Claude Sonnet 5.5 en la sesión de revisión, despliegue y capturas. Completar con los modelos y quién usó cada herramienta.
## §4.3.2 y §6.2.4 Apagado programado (agregar)

Para ahorrar costos, la EC2 y la RDS se apagan de noche con AWS EventBridge Scheduler (zona America/Lima): `hotelgo-ec2-apagar` a la 01:00, `hotelgo-rds-apagar` a la 01:05, `hotelgo-rds-encender` a las 05:45 y `hotelgo-ec2-encender` a las 06:00. Entre la 01:00 y las 06:00 la web responde 503. Esto reduce el costo mensual de EC2 y RDS en aproximadamente un 20 % (5 de 24 horas apagadas). Para una demostración nocturna hay que encender ambas a mano: `aws rds start-db-instance --db-instance-identifier hotelgo-db` y `aws ec2 start-instances --instance-ids <id>`.