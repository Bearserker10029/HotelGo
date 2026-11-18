# Clase 12: Introducción a los microservicios

**Curso:** 1TEL05 - Servicios y Aplicaciones para IoT · **Prof.:** Oscar Díaz
**Código de la guía:** carpeta `C:\Users\sergi\Clase12_Microservicios` (4 microservicios + 23 pruebas que se ejecutan de verdad).

> Esta guía tiene dos partes: **(1) la teoría de la clase** y **(2) cómo se usan los microservicios en la práctica**, con el código de la clase y pruebas para que veas cómo se comporta cada pieza.

---

# PARTE 1: Teoría

## 1. Patrones de arquitectura

Una arquitectura de software define cómo se organizan las partes de un sistema. La clase muestra varios patrones (por capas, cliente-servidor, orientada a eventos, etc.) y se centra en dos formas de construir una aplicación: **monolítica** y **microservicios**.

## 2. ¿Qué son los microservicios?

Existen muchas definiciones según el lenguaje, la arquitectura o la solución. La más típica, y la de la clase, es:

> Un **conjunto de componentes pequeños que son autónomos y colaboran entre sí** para llevar a cabo una gran tarea, como una aplicación o un sistema.

## 3. Monolítica vs microservicios

|  | Monolítica | Microservicios |
|---|---|---|
| Estructura | Un solo bloque: interfaz (UI) + lógica de negocio + acceso a datos | Varios servicios pequeños, cada uno con su lógica |
| Base de datos | Una sola para todo | Normalmente una por servicio |
| Despliegue | Se despliega todo junto | Cada servicio se despliega por separado |
| Si algo falla | Puede caerse toda la aplicación | Falla solo ese servicio (si hay tolerancia a fallos) |
| Escalar | Se escala la aplicación completa | Se escala solo el servicio que lo necesita |

```
 MONOLÍTICA                        MICROSERVICIOS
┌─────────────────┐                      UI
│       UI        │            ┌──────┬───┴───┬──────┐
├─────────────────┤            ▼      ▼       ▼      ▼
│ Lógica negocio  │          [MS A]  [MS B]  [MS C]  [MS D]
├─────────────────┤            │      │       │      │
│ Acceso a datos  │           (BD)   (BD)    (BD)   (BD)
└────────┬────────┘
        (BD)
```

## 4. Características de los microservicios

- **Función única:** cada servicio hace una sola cosa bien (suma, usuarios, pagos…).
- **Independientes:** se programan, prueban y despliegan sin tocar a los demás.
- **Registro y auto-descubrimiento de servicios:** se anuncian solos y se encuentran por nombre, no por IP.
- **Autoescalado y agilidad:** se puede levantar más copias de un servicio cuando hay carga.
- **Confiabilidad y tolerancia a fallos** (Hystrix de Netflix; hoy Resilience4j): un servicio caído no debe tumbar a los otros.
- **Balanceo de cargas** (Ribbon de Netflix; hoy Spring Cloud LoadBalancer): reparte las peticiones entre las copias.
- **Configuración centralizada:** la configuración vive en un solo lugar.

## 5. Repaso: servicios web REST

Un **servicio web** es una aplicación autónoma y modular que se puede describir, publicar, localizar e invocar por la red. La comunicación es **independiente del lenguaje**: un cliente en jQuery/AJAX puede llamar a un servidor en Java, PHP o Python.

### Las 6 restricciones de REST

| Restricción | Significa |
|---|---|
| **Client-Server** | Separación de responsabilidades entre cliente y servidor |
| **Stateless** | El servidor no guarda sesión; cada solicitud es independiente |
| **Cacheable** | Las respuestas se pueden guardar en caché |
| **Uniform Interface** | Cada recurso tiene un nombre en forma de URL y se usa HTTP de forma estándar |
| **Layered System** | El cliente no sabe si habla con el servidor final, un proxy o una caché |
| **Code-on-demand** | El servidor puede extender al cliente. Es la **única opcional** |

Si cumple al menos las **5 primeras**, es un servicio **RESTful**. Si no, es "REST" a secas (expone recursos sobre HTTP).

### Rutas RESTful: usar los verbos HTTP con su significado (RFC 2616)

| Verbo | Para |
|---|---|
| `GET` | Obtener un recurso |
| `POST` | Crear un recurso |
| `PUT` | Cambiar o actualizar un recurso |
| `DELETE` | Borrar un recurso |

### En Java con Spring

- **`@RestController`**: la clase que **brinda** un servicio REST.
- **`RestTemplate`**: la clase que **consume** un servicio REST desde Java.

## 6. Componentes de una arquitectura de microservicios

Los microservicios crecen en número y su gestión se complica. Para facilitarla existen componentes de apoyo:

| Componente | Para qué sirve | Herramienta |
|---|---|---|
| **Registro** | Independencia de la ubicación lógica o física | **Eureka** |
| **Servidor perimetral** | Único punto de entrada de toda llamada externa | Zuul, Spring Cloud Gateway |
| **Tolerancia a fallos** | Evita fallos en cascada | Hystrix, **Resilience4j** |
| **Balanceador** | Reparte la carga entre los servicios | Ribbon |
| **Servidor de configuración** | Entrega la configuración del sistema | Spring Cloud Config |
| **Gestión de logs** | Explotar las trazas de los servicios | Turbine |

## 7. Eureka

### Eureka Server (Discovery Server)

Contiene la información de **todos los microservicios conectados**. Cada microservicio se registra y el servidor sabe en qué **IP y puerto** corre cada uno. Se le llama también *Discovery Server* (existen otros como Apache ZooKeeper o etcd). Ayuda además con el balanceo de carga y la tolerancia a fallos.

**¿Qué hace?**
- **Registro:** los servicios se anuncian indicando dónde están (IP y puerto).
- **Descubrimiento:** otros servicios le preguntan la ubicación actualizada de lo que necesitan.
- **Monitoreo:** vigila qué servicios están activos o caídos.

**Flujo típico**

```
 1. Un microservicio arranca y registra su ubicación ──►  Eureka Server
 2. Eureka mantiene la lista actualizada de servicios activos
 3. Otro servicio consulta a Eureka: "¿dónde está X?"  ──►  Eureka Server
 4. El consumidor llama DIRECTAMENTE al proveedor (sin pasar por Eureka)
```

**Ventajas:** automatización (menos configuración manual), escalabilidad (agregar o quitar instancias fácilmente) y resiliencia (los servicios siguen funcionando ante fallos). También es posible registrar apps que **no son Java** mediante la API REST de Eureka.

## 8. Feign (OpenFeign)

Facilita escribir **clientes de servicios web** con anotaciones. Es un **cliente REST declarativo**: tú declaras una interfaz y Spring genera la implementación. Nació en Netflix y hoy lo mantiene la comunidad como *Spring Cloud OpenFeign* (que es el que se usa).

```
                 Eureka Server
                ▲ registrar  ▲ registrar
                │            │
   ┌────────────┴─┐  discover*  ┌─┴────────────┐
   │  Calculator  │────────────►│   Addition   │
   │ (Feign client)│  llama por  │(Eureka client)│
   └──────────────┘    nombre    └──────────────┘
```

---

# PARTE 2: Cómo se usan los microservicios (práctica)

Todo lo de esta parte **se ejecutó de verdad** en tu computadora: las 23 pruebas automáticas pasan y los servicios se levantaron y se llamaron entre sí. Los resultados que aparecen son salidas reales, no inventadas.

**Versiones:** Spring Boot 4.1.2 · Spring Cloud 2025.1.4 · Java 17 (compilado con el JDK 25 de Android Studio) · Maven · Tomcat 11.

## 9. El proyecto de ejemplo

```
Clase12_Microservicios/
├── pom.xml                      ← proyecto padre: versiones de Spring Boot y Spring Cloud
├── eureka-server/        :8761  ← registro y descubrimiento      (diapositivas 19-24)
├── eureka-client-hello/  :8001  ← primer Eureka Client, /greeting  (diapositivas 25-31)
├── service-addition/     :8010  ← microservicio de suma             (diapositivas 35-39)
└── service-calculator/   :8020  ← calculadora con Feign             (diapositivas 40-46)
```

```
                       ┌────────────────────┐
         registrar ───►│   Eureka Server    │◄─── registrar
        ┌──────────────┤       :8761        ├──────────────┐
        │              └─────────▲──────────┘              │
        │                        │ "¿dónde está              │
 ┌──────┴──────┐                 │  Addition?"        ┌──────┴──────┐
 │  Addition   │◄── HTTP ────────┴──────────────── ───│ Calculator  │◄── tú (navegador)
 │   :8010     │   GET /addition/1/5   (Feign)         │   :8020     │    GET /addcalculator/1/5
 └─────────────┘                                      └─────────────┘
```

**Idea clave:** `Calculator` **nunca conoce la IP ni el puerto** de `Addition`. Solo sabe su nombre (`Clase12-EurekaClient-Addition`). Eureka le dice dónde está en cada momento.

## 10. Cómo ejecutarlo

**Orden obligatorio: primero Eureka Server, después los demás.** (En la sección 12 se ve qué pasa si no se respeta.)

### Opción A: IntelliJ (como en la clase)

Abre la carpeta `Clase12_Microservicios` como proyecto Maven y ejecuta la clase `main` de cada módulo, empezando por `EurekaServerApplication`.

### Opción B: Línea de comandos

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"     # cualquier JDK 17 o superior
cd C:\Users\sergi\Clase12_Microservicios
mvn clean package -DskipTests          # genera un .jar por servicio (45 a 58 MB cada uno)

# Cada línea en una terminal distinta, en este orden:
java -jar eureka-server\target\eureka-server-1.0.0.jar
java -jar service-addition\target\service-addition-1.0.0.jar
java -jar service-calculator\target\service-calculator-1.0.0.jar
java -jar eureka-client-hello\target\eureka-client-hello-1.0.0.jar
```

> Si `mvn` no existe en tu PATH, usa el IntelliJ (panel **Maven → Lifecycle → package**) o el Maven que ya descargaron tus otros proyectos: `C:\Users\sergi\.m2\wrapper\dists\apache-maven-3.9.16-bin\...\bin\mvn.cmd`.

## 11. El código, pieza por pieza

### 11.1 Eureka Server (diapositivas 20-24)

`EurekaServerApplication.java`
```java
@SpringBootApplication
@EnableEurekaServer          // ← convierte la app en servidor de registro
public class EurekaServerApplication { ... }
```
`application.yaml`
```yaml
server:
  port: 8761                       # puerto estándar de Eureka
eureka:
  client:
    register-with-eureka: false    # el servidor NO se registra a sí mismo
    fetch-registry: false          # ni descarga el registro
```
Dependencia: `spring-cloud-starter-netflix-eureka-server`. Panel web: <http://localhost:8761>.

### 11.2 Eureka Client: `/greeting` (diapositivas 25-31)

```java
@SpringBootApplication
@RestController
public class HelloApplication {
    @Autowired @Lazy
    private EurekaClient eurekaClient;                 // el cliente de Eureka

    @Value("${spring.application.name}")
    private String appName;                            // el nombre sale del yaml

    @GetMapping("/greeting")
    public String greeting() {
        return String.format("Hello from '%s'!", eurekaClient.getApplication(appName).getName());
    }
}
```
No hace falta `@EnableDiscoveryClient`: con solo tener `spring-cloud-starter-netflix-eureka-client` en el `pom.xml`, el servicio **se registra solo** al arrancar usando su `spring.application.name`.

### 11.3 Servicio de suma (diapositivas 35-39)

```java
@RestController
public class AdditionServiceController {
    @GetMapping("/addition/{item_a}/{item_b}")
    public String addition(@PathVariable("item_a") int a, @PathVariable("item_b") int b) {
        return "(" + a + " + " + b + ") = " + operaciones.sumar(a, b);
    }
}
```
Mejoras sobre el código de la clase (para poder probarlo mejor): la lógica está en una clase aparte `Operaciones` y el desbordamiento de un `int` devuelve **400** con un mensaje claro.

`application.yaml` (lo importante)
```yaml
spring:
  application:
    name: Clase12-EurekaClient-Addition      # ← nombre con el que lo encuentran los demás
server:
  port: 8010
eureka:
  instance:
    prefer-ip-address: true
    instance-id: ${spring.cloud.client.hostname}:${spring.application.name}:${random.int}   # id único por copia
```

### 11.4 Calculadora con Feign (diapositivas 40-46)

La app principal activa Feign:
```java
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients          // ← habilita los clientes REST declarativos
public class CalculatorApplication { ... }
```
El cliente Feign es **solo una interfaz**. Spring escribe la implementación:
```java
@FeignClient(name = "Clase12-EurekaClient-Addition", fallback = ServiceAdditionFallback.class)
public interface ServiceAdditionClient {
    @GetMapping("/addition/{item_a}/{item_b}")
    String addition(@PathVariable("item_a") int a, @PathVariable("item_b") int b);
}
```
- `name` = el nombre registrado en Eureka (sin URL, sin IP).
- `@GetMapping` = la misma ruta que expone el otro servicio.
- `fallback` = qué hacer si el otro servicio no responde (tolerancia a fallos, diapositiva 14).

El controlador lo usa como si fuera una clase cualquiera:
```java
@GetMapping("/addcalculator/{item_a}/{item_b}")
public String addCalculator(@PathVariable("item_a") int a, @PathVariable("item_b") int b) {
    return "Calculator : " + serviceAdditionClient.addition(a, b);   // ← llamada HTTP a otro microservicio
}
```
El fallback (respuesta de emergencia):
```java
@Component
public class ServiceAdditionFallback implements ServiceAdditionClient {
    public static final String MENSAJE = "Servicio de suma no disponible por el momento";
    @Override public String addition(int a, int b) { return MENSAJE; }
}
```
Para que funcione hay que activarlo en el yaml y tener `spring-cloud-starter-circuitbreaker-resilience4j`:
```yaml
spring:
  cloud:
    openfeign:
      circuitbreaker:
        enabled: true
```

---

## 12. Pruebas manuales: experimentos para entender cómo se comportan

Estas pruebas se hicieron de verdad. Puedes repetirlas con un navegador o con `curl`.

### Prueba 1: Los servicios se registran solos en Eureka

Abre <http://localhost:8761>. En **Instances currently registered with Eureka** aparecen, con estado `UP`:

| Aplicación (nombre en Eureka) | Puerto |
|---|---|
| `CLASE12_EUREKACLIENT_HELLO` | 8001 |
| `CLASE12-EUREKACLIENT-ADDITION` | 8010 |
| `SERVICE-CALCULATOR` | 8020 |

Eureka guarda los nombres en **mayúsculas**. Se registraron unos 50 segundos después de arrancar todo.

### Prueba 2: El primer Eureka Client

```
GET http://localhost:8001/greeting
→ Hello from 'CLASE12_EUREKACLIENT_HELLO'!
```
El servicio le preguntó a Eureka cómo está registrado él mismo. Es el mismo resultado de la diapositiva 31.

### Prueba 3: El servicio de suma, con casos buenos y malos

| Petición | Código | Respuesta |
|---|---|---|
| `GET :8010/addition/1/21` | 200 | `(1 + 21) = 22` |
| `GET :8010/addition/2147483647/1` | **400** | `Desbordamiento: el resultado no cabe en un entero` |
| `GET :8010/addition/abc/5` | **400** | error de Spring (`abc` no es número) |

### Prueba 4: Un microservicio llama a otro (Feign + Eureka)

```
GET http://localhost:8020/addcalculator/1/5
→ Calculator : (1 + 5) = 6
```
Qué pasó por dentro:
1. Llegó la petición a **Calculator**.
2. Feign le preguntó a **Eureka**: "¿dónde está `Clase12-EurekaClient-Addition`?"
3. Eureka respondió `localhost:8010`.
4. Calculator llamó por HTTP a `localhost:8010/addition/1/5`.
5. Devolvió la respuesta con el prefijo `Calculator :`.

### Prueba 5: Tolerancia a fallos. Se cae un servicio

Se apagó `service-addition` a propósito y se volvió a llamar a la calculadora:

```
GET http://localhost:8020/addcalculator/1/5
→ Calculator : Servicio de suma no disponible por el momento     (3 de 3 veces)
```
La calculadora **siguió respondiendo** en vez de lanzar error. Llamar directo a `:8010` daba *timeout*. Esa es la función del `fallback`: **un fallo no se propaga en cascada**.

### Prueba 6: Balanceo de carga con 2 copias

Se levantaron **dos copias** del mismo servicio, cambiando solo el puerto. Esto no requiere tocar el código:

```powershell
java -jar service-addition\target\service-addition-1.0.0.jar --server.port=8010
java -jar service-addition\target\service-addition-1.0.0.jar --server.port=8011
```
Se hicieron 10 llamadas a la calculadora (`/addcalculator/0/0` … `/9/9`) y se contó qué copia recibió cada una:

| Copia | Peticiones recibidas |
|---|---|
| `:8010` | `1/1`, `3/3`, `5/5`, `7/7`, `9/9` → **5** |
| `:8011` | `0/0`, `2/2`, `4/4`, `6/6`, `8/8` → **5** |

El reparto fue **alterno** (round-robin): una a cada copia. Eso es el balanceador de carga (Spring Cloud LoadBalancer) trabajando solo, sin configurarlo. Todas las respuestas fueron correctas.

### Prueba 7: Estado de salud (Actuator)

*(Esta la verifica la prueba automática `AdditionIntegrationTest`; no se llamó a mano.)*

```
GET http://localhost:8010/actuator/health
→ {"status":"UP"}
```
Eureka usa este tipo de verificación para saber si una instancia está viva.

---

## 12.1 Lo que aprendí al ejecutarlo (importante)

Al hacer las pruebas aparecieron comportamientos reales que conviene conocer:

1. **El orden de arranque importa.** Al levantar todo a la vez, `Calculator` y `Hello` arrancaron antes de que Eureka estuviera listo. En sus logs salió `Connection refused` a `:8761` y `Discovery Client initialized ... with initial instances count: 0`. Resultado: durante un rato `/greeting` dio **500** y la calculadora respondió el **fallback** aunque `Addition` estaba `UP`. Se corrigió solo cuando refrescaron su copia del registro (cada ~30 segundos). **Regla:** Eureka primero, los demás después.
2. **El fallback puede esconder errores.** Como la calculadora respondió "servicio no disponible" aunque el servicio sí estaba vivo, a simple vista parecía que todo estaba caído. Por eso es buena idea revisar los logs y no fiarse solo de la respuesta.
3. **Eureka tarda en olvidar un servicio caído.** Tras matar `service-addition`, Eureka siguió listando la instancia muerta unos **2 a 3 minutos** (el servicio caduca por *lease expiration* de ~90 s y después un temporizador de limpieza). En ese lapso, el balanceador puede enviar llamadas a una copia muerta, y ahí es donde el fallback evita el error.
4. **El `instance-id` identifica a cada copia en Eureka.** Por defecto Spring usa `host:nombre:puerto`. El yaml le agrega `${random.int}`, así cada arranque es una instancia distinta, aunque repita el puerto. Esa es la razón de que, tras matar y relanzar `Addition` en el `8010`, Eureka mostrara **tres** instancias (la muerta, la nueva en `8010` y la de `8011`). Sin el número aleatorio, la nueva habría reemplazado a la vieja.
5. **Los servicios se descubren por nombre, no por puerto.** Cuando se cambió el puerto de `Addition` a `8011`, `Calculator` no necesitó ningún cambio.

---

## 13. Pruebas automáticas (23 pruebas, todas pasan)

Se ejecutan con:
```powershell
cd C:\Users\sergi\Clase12_Microservicios
mvn test                                   # todas, de los 4 módulos
mvn -pl service-addition test              # solo un módulo
mvn -pl service-calculator test -Dtest=CalculatorFeignIntegrationTest   # solo una clase
```

### Los 3 niveles de prueba

| Nivel | Qué es | Velocidad | Cuándo usarlo |
|---|---|---|---|
| **1. Unitaria** | Prueba una clase sola, **sin Spring** | milisegundos | Lógica de negocio |
| **2. Slice (MockMvc)** | Spring carga **solo la capa web** y simula peticiones HTTP, sin abrir puerto | ~3 s | Rutas, códigos HTTP, respuestas |
| **3. Integración** | Arranca **toda la app** en un puerto aleatorio y la llama por HTTP real | ~3 a 6 s | Que las piezas funcionen juntas |

### Todas las pruebas

| Módulo | Clase de prueba | Nivel | Pruebas | Qué verifica |
|---|---|---|---|---|
| service-addition | `OperacionesTest` | 1 | 7 | Suma de positivos, negativos y ceros (parametrizada) y desbordamiento |
| service-addition | `AdditionControllerWebTest` | 2 | 6 | 200, 400 por texto, 400 por desbordamiento, 404 y 405 (POST no permitido) |
| service-addition | `AdditionIntegrationTest` | 3 | 2 | La app completa responde la suma y `/actuator/health` dice `UP` |
| service-calculator | `ServiceAdditionFallbackTest` | 1 | 1 | El fallback devuelve siempre el mensaje de emergencia |
| service-calculator | `CalculatorControllerWebTest` | 2 | 2 | Delega en el cliente Feign (con **Mockito**) y no llama si el parámetro es inválido |
| service-calculator | `CalculatorFeignIntegrationTest` | 3 | 2 | Con un servicio de suma **falso**: llega por Feign y, si se cae, responde el fallback |
| eureka-client-hello | `HelloGreetingWebTest` | 2 | 1 | `/greeting` usa el nombre de Eureka (con `EurekaClient` simulado) |
| eureka-server | `EurekaServerIntegrationTest` | 3 | 2 | La API `/eureka/apps` y el panel web responden |
| | | | **23** | |

### Técnica 1: prueba unitaria con datos parametrizados

Una sola prueba que corre con varias filas de datos (`OperacionesTest`):
```java
@ParameterizedTest(name = "{0} + {1} = {2}")
@CsvSource({ "0, 0, 0", "-5, 5, 0", "-3, -4, -7", "100, 250, 350", "2147483646, 1, 2147483647" })
void sumaVariosCasos(int a, int b, int esperado) {
    assertEquals(esperado, operaciones.sumar(a, b));
}

@Test
void desbordamientoLanzaExcepcion() {
    assertThrows(ArithmeticException.class, () -> operaciones.sumar(Integer.MAX_VALUE, 1));
}
```

### Técnica 2: MockMvc, probar el controlador sin abrir puertos

```java
@WebMvcTest(AdditionServiceController.class)
@Import(Operaciones.class)
class AdditionControllerWebTest {
    @Autowired MockMvc mockMvc;

    @Test
    void getAdditionDevuelveElResultado() throws Exception {
        mockMvc.perform(get("/addition/1/21"))
               .andExpect(status().isOk())
               .andExpect(content().string("(1 + 21) = 22"));
    }

    @Test
    void siUnParametroNoEsNumeroResponde400() throws Exception {
        mockMvc.perform(get("/addition/abc/5")).andExpect(status().isBadRequest());
    }
}
```

### Técnica 3: Mockito, reemplazar al otro microservicio por un doble

La calculadora depende de `service-addition`. En vez de levantarlo, se **simula** su cliente (`CalculatorControllerWebTest`):
```java
@WebMvcTest(CalculatorController.class)
class CalculatorControllerWebTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean ServiceAdditionClient serviceAdditionClient;      // ← el "otro microservicio" falso

    @Test
    void laCalculadoraDelegaLaSumaEnElClienteFeign() throws Exception {
        when(serviceAdditionClient.addition(1, 5)).thenReturn("(1 + 5) = 6");   // ← "cuando te llamen con 1 y 5, responde esto"

        mockMvc.perform(get("/addcalculator/1/5"))
               .andExpect(content().string("Calculator : (1 + 5) = 6"));

        verify(serviceAdditionClient).addition(1, 5);                           // ← ¿se llamó al otro servicio? ¿con qué datos?
    }
}
```
Ventaja: la prueba corre sin red, sin Eureka y aunque `service-addition` ni exista todavía.

### Técnica 4: servicio falso real dentro de la prueba (la más completa)

`CalculatorFeignIntegrationTest` levanta un **servidor HTTP falso** (el del propio JDK, sin librerías extra) que imita a `service-addition`, y reemplaza a Eureka por una lista fija de instancias:
```java
@DynamicPropertySource
static void registrarServicioFalso(DynamicPropertyRegistry registry) throws IOException {
    servicioSumaFalso = HttpServer.create(new InetSocketAddress("localhost", 0), 0);   // puerto libre al azar
    servicioSumaFalso.createContext("/addition", exchange -> { /* responde "(a + b) = r" */ });
    servicioSumaFalso.start();

    // "Eureka falso": dónde está el servicio llamado Clase12-EurekaClient-Addition
    registry.add("spring.cloud.discovery.client.simple.instances.Clase12-EurekaClient-Addition[0].uri",
            () -> "http://localhost:" + servicioSumaFalso.getAddress().getPort());
}

@Test @Order(1)
void conElServicioVivoLaSumaLlegaPorFeign() throws Exception {
    assertEquals("Calculator : (1 + 5) = 6", get("/addcalculator/1/5"));
}

@Test @Order(2)
void conElServicioCaidoResponderElFallback() throws Exception {
    servicioSumaFalso.stop(0);                                   // ← simula que service-addition se cayó
    assertEquals("Calculator : " + ServiceAdditionFallback.MENSAJE, get("/addcalculator/1/5"));
}
```
Esta prueba ejercita **Feign + balanceador + circuit breaker + fallback** de verdad, en menos de 3 segundos.

### Técnica 5: probar el componente que depende de Eureka

`/greeting` necesita un `EurekaClient`. En la prueba se reemplaza (`HelloGreetingWebTest`):
```java
@WebMvcTest(HelloApplication.class)
class HelloGreetingWebTest {
    @MockitoBean EurekaClient eurekaClient;

    @Test
    void greetingUsaElNombreRegistradoEnEureka() throws Exception {
        Application registrada = mock(Application.class);
        when(registrada.getName()).thenReturn("CLASE12_EUREKACLIENT_HELLO");
        when(eurekaClient.getApplication("Clase12_EurekaClient_Hello")).thenReturn(registrada);

        mockMvc.perform(get("/greeting"))
               .andExpect(content().string("Hello from 'CLASE12_EUREKACLIENT_HELLO'!"));
    }
}
```

---

## 14. Ejercicios propuestos (para practicar tú)

1. **Agrega una resta.** En `service-addition` crea `GET /subtraction/{a}/{b}`. Escribe primero la prueba (nivel 2) y luego el código.
2. **Que la calculadora reste.** Agrega el método al `ServiceAdditionClient` y un endpoint `/subcalculator/{a}/{b}`. Agrégalo también al fallback.
3. **Rompe una prueba a propósito.** Cambia en `Operaciones.sumar` el `+` por un `-` y corre `mvn test`. Mira qué pruebas fallan y cómo lo reporta Maven.
4. **Prueba el desbordamiento en la calculadora.** `Addition` devuelve 400. ¿Qué hace Feign? Escríbelo como prueba de nivel 3 (el servidor falso puede responder 400).
5. **Cambia el mensaje del fallback** y observa qué pruebas se rompen. ¿Por qué `ServiceAdditionFallback.MENSAJE` es una constante?
6. **Un tercer servicio.** Crea `service-multiplication` en otro puerto y haz que la calculadora multiplique con Feign. Comprueba que aparece en Eureka sin tocar ninguna IP.
7. **Escala tú mismo.** Levanta 3 copias de `Addition` y repite la prueba 6. ¿Se reparte 3-3-4?
8. **Extra:** agrega **Spring Cloud Gateway** como "servidor perimetral" (diapositiva 14) para que todo entre por un solo puerto.

---

## 15. Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `Connection refused ... localhost:8761` en los logs | Eureka no está levantado | Levantar Eureka primero |
| `/greeting` da 500 (`NullPointerException`) | El cliente aún no descargó el registro | Esperar ~30 s y reintentar |
| La calculadora siempre responde el fallback | No ve a `Addition` en Eureka, o este está caído | Revisar el panel de Eureka y los logs. Esperar el refresco |
| `Port 8010 was already in use` | Ya hay otra copia corriendo | Cerrarla o usar otro puerto con `--server.port=` |
| No compila: `cannot find symbol WebMvcTest` | En **Spring Boot 4** cambió el paquete | Usar `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` y el starter `spring-boot-starter-webmvc-test` |
| No compila: `MockBean` no existe | En Boot 4 ya no existe | Usar `@MockitoBean` (`org.springframework.test.context.bean.override.mockito`) |
| `spring-boot-starter-web` no se encuentra | En Boot 4 se llama `spring-boot-starter-webmvc` | Cambiar la dependencia |
| Aviso de Mockito "self-attaching" | Mockito en JDK nuevos | Es solo un aviso, las pruebas pasan |

---

## 16. Resumen para repasar

| Concepto | Qué es | En el código |
|---|---|---|
| Microservicio | Componente pequeño, autónomo, de una sola función | Cada módulo Maven |
| Eureka Server | Registro y descubrimiento | `@EnableEurekaServer` |
| Eureka Client | Se registra solo al arrancar | Dependencia `...eureka-client` + `spring.application.name` |
| Feign | Cliente REST declarativo (solo interfaz) | `@EnableFeignClients` + `@FeignClient(name = "...")` |
| Balanceo de carga | Reparte entre copias del mismo servicio | Automático (round-robin) |
| Fallback / Circuit breaker | Respuesta de emergencia si el otro servicio cae | `fallback = ...` + `openfeign.circuitbreaker.enabled` |
| Actuator | Endpoints de salud y estado | `spring-boot-starter-actuator` |
| RestController | Brindar un servicio REST | `@RestController` + `@GetMapping` |
| RestTemplate / Feign | Consumir un servicio REST | Feign en esta clase |
| Prueba unitaria | Una clase sola, sin Spring | JUnit 5 |
| Prueba slice | Solo la capa web, sin puertos | `@WebMvcTest` + `MockMvc` |
| Mock | Doble de prueba de otra pieza | `@MockitoBean`, Mockito |
| Prueba de integración | App completa en puerto aleatorio | `@SpringBootTest(RANDOM_PORT)` |
