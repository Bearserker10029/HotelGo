# HotelGo: costo operativo (OPEX) de la solución en AWS

Región **us-east-1 (N. Virginia)**. Precios on-demand en USD, mes de 730 horas. Calculado el 12 de diciembre de 2026 con los recursos que corren hoy en la cuenta y sus tamaños reales.

## 1. Resumen

| Escenario | Costo mensual | Costo anual |
|---|---|---|
| **A. Lo desplegado, encendido 24/7** | **US$ 35,20** | **US$ 422** |
| **B. Con el apagado nocturno (ya activo)** | **US$ 21,73** | **US$ 261** |
| C. Versión escalada (balanceador, 2 servidores, base Multi-AZ, WAF), estimada | ≈ US$ 99 | ≈ US$ 1 190 |

Con la cuenta en el **plan gratuito de AWS con créditos**, lo que se cobra hoy sale de esos créditos. El gasto acumulado del mes al 12 de diciembre era de US$ 1,09. El presupuesto `hotelgo-mensual` está fijado en US$ 25 y avisa por correo al 85 %, al 100 % y cuando el pronóstico lo supere. **El escenario A (US$ 35,20) queda por encima de ese tope**; el B (US$ 21,73), que es el que está configurado, queda por debajo. Si se desactiva el apagado nocturno conviene subir el presupuesto a US$ 40.

## 2. Detalle del escenario A (lo desplegado hoy)

| Servicio | Recurso real | Cálculo | US$/mes |
|---|---|---|---|
| EC2 | `hotelgo-web`, t3.small | 0,0209 $/h × 730 h | 15,26 |
| EBS | 8 GB gp3 del servidor | 8 GB × 0,08 $/GB | 0,64 |
| IPv4 pública | IP elástica del servidor | 0,005 $/h × 730 h | 3,65 |
| RDS MySQL 8.4 | `hotelgo-db`, db.t4g.micro, sin Multi-AZ | 0,016 $/h × 730 h | 11,68 |
| RDS almacenamiento | 20 GB gp2 | 20 GB × 0,115 $/GB | 2,30 |
| RDS respaldos | 1 día de retención | Dentro del espacio de respaldo gratuito (igual al tamaño de la base) | 0,00 |
| API Gateway (HTTP API) | `hotelgo-taxi-api` | 1,00 $ por millón; unas 100 000 peticiones al mes | 0,10 |
| Lambda | `hotelgo-fotos` (128 MB, Python 3.12) | Dentro del nivel gratuito permanente (1 M peticiones) | 0,00 |
| S3 | Fotos (6 objetos, 0,26 MB) y bucket de auditoría | 0,023 $/GB; consumo mínimo | 0,05 |
| ECR | Imagen `hotelgo-taxi:2.1`, 223 MB | 0,223 GB × 0,10 $/GB | 0,02 |
| Secrets Manager | `hotelgo/app` y el secreto de la base | 2 × 0,40 $ | 0,80 |
| CloudWatch | 2 alarmas estándar | 2 × 0,10 $ (el nivel gratuito cubre hasta 10) | 0,20 |
| CloudWatch Logs | Registros de la web (grupo `/hotelgo/taxi`, retención 14 días) y de las Lambdas | ≈ 1 GB al mes × 0,50 $/GB de ingesta | 0,50 |
| SQS | `hotelgo-fotos-validar` y su cola de errores | Primeros 1 millón de peticiones gratis | 0,00 |
| Lambda (validación) | `hotelgo-fotos-validar` | Dentro del nivel gratuito permanente | 0,00 |
| EventBridge Scheduler | 4 horarios de apagado y encendido | Primeras 14 millones de invocaciones gratis | 0,00 |
| CloudTrail | Un registro de eventos de administración | La primera copia es gratuita | 0,00 |
| SNS | Avisos por correo | Primeros 1 000 gratis | 0,00 |
| Transferencia de datos | Salida a internet | Primeros 100 GB al mes gratis | 0,00 |
| **Total (24/7)** | | | **35,20** |

Servicios sin costo en esta solución: Systems Manager (Session Manager), IAM, Let's Encrypt (certificado HTTPS), `sslip.io` (nombre de dominio), OpenFreeMap (mapas) y Firebase en el plan **Spark** (Authentication, Firestore y Cloud Messaging dentro de la cuota gratuita: 50 000 lecturas, 20 000 escrituras y 1 GiB por día). No hay NAT Gateway, que habría añadido unos US$ 33 al mes.

## 3. Escenario B: apagado nocturno (activo)

EventBridge Scheduler apaga el servidor a la **01:00** y la base a la **01:05**, y los enciende a las **05:45** (base) y **06:00** (servidor), hora de Lima, todos los días. Eso reduce a la mitad el cómputo: EC2 7,63 + RDS 5,84 (13,47 en lugar de 26,94). El disco, el almacenamiento, la IP y los secretos se siguen cobrando. Ahorro: ≈ US$ 13,50 al mes.

**Riesgo:** entre la 01:00 y las 06:00 la app no responde. Para presentar o grabar en ese horario hay que pausar los horarios (`aws scheduler delete-schedule --name hotelgo-ec2-apagar` y lo mismo con `hotelgo-rds-apagar`).

## 4. Escenario C: versión escalada (estimación)

Para varios cientos de usuarios simultáneos y alta disponibilidad:

| Componente | US$/mes |
|---|---|
| 2 × EC2 t3.small en Auto Scaling | 30,52 |
| 2 × disco de 8 GB | 1,28 |
| Application Load Balancer (horas + 1 LCU) | 22,30 |
| IPv4 públicas adicionales del balanceador (2) | 7,30 |
| RDS db.t4g.micro **Multi-AZ** + 20 GB | 27,96 |
| AWS WAF (1 ACL + 3 reglas) | 8,00 |
| Secretos, alarmas, API, S3, ECR y otros | ≈ 1,20 |
| **Total aproximado** | **≈ 98** |

Es una estimación para dimensionar; no está desplegado.

## 5. Costos fuera de AWS y riesgos

- **Firebase**: US$ 0 en Spark. Si se supera la cuota diaria de Firestore, se requiere el plan Blaze (pago por uso). El proyecto no usa Cloud Storage de Firebase, que exigiría Blaze.
- **Asistente de IA** (Firebase AI Logic con la API de Gemini para desarrolladores): se factura según uso fuera de su cuota gratuita; no se incluye aquí porque depende del número de consultas.
- **Respaldo de la base**: el plan gratuito de AWS limita la retención a **1 día**. Subirla a 7 días exige un plan de pago y no cuesta casi nada extra con esta base.

## 6. Cómo mantener el costo bajo control

1. Presupuesto mensual `hotelgo-mensual` con alertas por correo (ya activo).
2. Límite de peticiones en la API: 50 por segundo, ráfaga de 100 (ya activo), para que un abuso no dispare la factura.
3. Sin NAT Gateway ni balanceador mientras una sola instancia sea suficiente.
4. Revisar el panel de costos al final de cada semana y apagar lo que no se use tras la presentación.

## 7. Fuentes de precios

- [Amazon EC2 T3](https://aws.amazon.com/ec2/instance-types/t3/): t3.small 0,0209 $/h (Linux, us-east-1).
- [Amazon RDS for MySQL](https://aws.amazon.com/rds/mysql/pricing/): db.t4g.micro 0,016 $/h según calculadoras de terceros ([Holori](https://calculator.holori.com/aws/rds/db.t4g.micro)); confirmar en la página oficial.
- [Cargo por IPv4 pública](https://aws.amazon.com/blogs/aws/new-aws-public-ipv4-address-charge-public-ip-insights/): 0,005 $ por IP por hora.
- [API Gateway](https://aws.amazon.com/api-gateway/pricing/): HTTP API a 1,00 $ por millón de peticiones.
- [Secrets Manager](https://aws.amazon.com/secrets-manager/pricing/): 0,40 $ por secreto al mes.
- [CloudWatch](https://aws.amazon.com/cloudwatch/pricing/): 0,10 $ por alarma estándar al mes.

Las cifras de EBS, almacenamiento de RDS, S3, ECR, CloudTrail y Lambda son las tarifas públicas habituales de la región y conviene confirmarlas con la [Calculadora de precios de AWS](https://calculator.aws/) antes de entregar.
