# Aprendo IA Jugando en Santiago

App Android desarrollada para Triskeledu SpA como proyecto del ramo
Desarrollo de Aplicaciones Móviles (DSY1105), Duoc UC, sección 006.

Los estudiantes recorren puntos turísticos de Santiago, escanean un código QR en cada
lugar, ven una cápsula de video sobre un concepto de inteligencia artificial y suman
puntos en un ranking. La app consume tres microservicios propios (Spring Boot) a través
de un **API Gateway** con **Eureka**, y una API externa de búsqueda de direcciones (Photon).

## Equipo

| Integrante | GitHub |
| --- | --- |
| Alan Ojeda | [@AuDrakz](https://github.com/AuDrakz) |
| Nayeli Leiva | [@Raccxon](https://github.com/Raccxon) |
| Luna Cortes | [@luncortes](https://github.com/luncortes) |

- **Repositorio:** <https://github.com/AuDrakz/AprendoIASantiago>
- **Tablero Trello (tareas por integrante):** [Aprendo con IA](https://trello.com/b/tqvbrXBb/mi-tablero-de-trello)

![Tablero de Trello](docs/capturas/trello.png)

## 1. La app

Kotlin + Jetpack Compose (Material 3), arquitectura MVVM con repositorio, Room como
caché local y Navigation Compose con diseño adaptable (barra inferior / riel lateral).

| Rol | Qué puede hacer |
| --- | --- |
| **Cliente** | Se registra, inicia sesión, ve los puntos en lista y mapa, escanea el QR, ve la cápsula de video, toma una selfie (bonus), edita su perfil, ve el ranking y recibe notificaciones. |
| **Creador de Contenido** | Gestiona puntos de interés y sus cápsulas (crear, editar, eliminar) y recibe sus notificaciones. |
| **Administrador** | Lo anterior, más la gestión de jugadores (editar y eliminar clientes) y el envío de mensajes, anuncios y alertas al resto de los usuarios. |

**Reglas del juego**

- Cada visita exige estar a **50 m o menos** del punto, medido con la ubicación del teléfono.
- Cada punto visitado suma **10 puntos**; la selfie de validación suma **100** extra.
- Un punto no se puede visitar dos veces con el mismo jugador.

**Notificaciones**

- Cada rol ve sus propias notificaciones en una pantalla dedicada.
- El administrador envía **mensajes**, **anuncios** o **alertas** a todos, solo a clientes, solo a creadores, solo a administradores o a una persona.
- Cada usuario puede marcar una notificación como leída; solo quien la envió puede eliminarla. Puede tener fecha de expiración.

**Cuentas de prueba** (se crean al abrir la app por primera vez; el login acepta nombre, alias o correo)

| Rol | Usuario | Correo | Contraseña |
| --- | --- | --- | --- |
| Administrador | `Admin` | <admin@aprendoia.cl> | `123` |
| Creador de Contenido | `GenCont` | <contenido@aprendoia.cl> | `123` |

**Códigos QR de los puntos iniciales:** `QR_LAMONEDA_01` (Palacio de La Moneda),
`QR_PLAZA_02` (Plaza de Armas) y `QR_FORESTAL_03` (Parque Forestal).

### Arquitectura

```
Room / Microservicios → PuntoRepository → ViewModel → estado de UI → pantalla
```

Las pantallas no hablan con la red ni con la base de datos: solo observan el estado del
ViewModel. Room guarda una copia local y los microservicios son la fuente compartida.

| ViewModel | Pantallas | Responsabilidad |
| --- | --- | --- |
| `PuntosViewModel` | Lista, mapa, detalle y gestión de puntos | Puntos, filtro y CRUD de puntos. Siembra y sincroniza los datos iniciales. |
| `PerfilViewModel` | Perfil, edición y ranking | Perfil del usuario y ranking. |
| `EscanerViewModel` | Escáner QR | Validación del QR y registro de visitas. |
| `SesionViewModel` | Acceso, registro y gestión de jugadores | Sesión, registro y CRUD de jugadores. |
| `NotificacionesViewModel` | Notificaciones | Lista, lectura, borrado y envío de notificaciones. |

Cada ViewModel expone un `EstadoRed` con el estado de carga y el último error de red
(sin conexión, tiempo agotado, conflicto, servicio no disponible, etc.).

### Estructura del repositorio

```
AprendoIASantiago/
├── app/src/main/java/com/aprendoiasantiago/
│   ├── data/local/     Entidades, DAOs y base de datos Room
│   ├── data/remote/    Retrofit: API externa, microservicios, DTOs y mappers
│   ├── model/          Modelos de dominio
│   ├── repository/     Repositorio (fuente única de datos)
│   ├── viewmodel/      ViewModels y estados de la UI
│   ├── navigation/     Rutas y navegación
│   ├── service/        Servicio de ubicación GPS
│   ├── util/           Validaciones, seguridad y errores de red
│   └── ui/             Pantallas, componentes y tema
├── app/src/test/       Pruebas unitarias de la app (MockK + coroutines-test)
├── backend/
│   ├── eureka-server/      Registro de servicios Eureka (puerto 8761)
│   ├── api-gateway/        API Gateway, puerta de entrada (puerto 8080)
│   ├── ms-puntos/          Microservicio de puntos de interés (puerto 8081)
│   ├── ms-jugadores/       Microservicio de jugadores, visitas y ranking (puerto 8082)
│   └── ms-notificaciones/  Microservicio de notificaciones (puerto 8083)
├── release/            APK firmado
├── docs/capturas/      Capturas de la documentación
├── INICIAR.bat         Levanta el proyecto con un clic
└── DETENER.bat         Detiene el proyecto
```

## 2. Microservicios (Spring Boot)

Java 17, Spring Boot 3.5, Spring Cloud 2025.0, Maven, Spring Data JPA y H2 en archivo.
Cada microservicio tiene su propia base de datos y se despliega por separado.

| Servicio | Puerto | Responsabilidad |
| --- | --- | --- |
| `eureka-server` | 8761 | Registro de servicios: cada microservicio se registra con su nombre. Panel en `http://localhost:8761`. |
| `api-gateway` | 8080 | Única puerta de entrada. La app llama solo a este puerto y el gateway reparte cada petición al microservicio correcto. |
| `ms-puntos` | 8081 | Catálogo de puntos de interés (CRUD) |
| `ms-jugadores` | 8082 | Jugadores, visitas y ranking. Consulta a `ms-puntos` la recompensa de cada punto. |
| `ms-notificaciones` | 8083 | Mensajes, anuncios y alertas por rol. Consulta a `ms-jugadores` para validar que quien envía sea administrador y que el destinatario exista. |

### Eureka y API Gateway

```
App móvil → api-gateway (8080) → ms-puntos / ms-jugadores / ms-notificaciones
                  ↑                         ↑
                  └──── eureka-server (8761) ────┘
```

Rutas del gateway (`backend/api-gateway/src/main/resources/application.yml`):

| Ruta | Microservicio destino |
| --- | --- |
| `/api/puntos/**` | `ms-puntos` |
| `/api/jugadores/**` y `/api/ranking` | `ms-jugadores` |
| `/api/notificaciones/**` | `ms-notificaciones` |

Los microservicios se llaman entre sí por nombre y no por puerto: `ms-jugadores` usa
`http://ms-puntos` y `ms-notificaciones` usa `http://ms-jugadores`. Eureka resuelve el nombre
a la dirección real.

**Orden de arranque** (cada servicio en su propia terminal, desde su carpeta en `backend/`):

```bash
cd backend/eureka-server      && mvn spring-boot:run     # 1º  http://localhost:8761
cd backend/ms-puntos          && mvn spring-boot:run     # 2º  http://localhost:8081
cd backend/ms-jugadores       && mvn spring-boot:run     # 3º  http://localhost:8082
cd backend/ms-notificaciones  && mvn spring-boot:run     # 4º  http://localhost:8083
cd backend/api-gateway        && mvn spring-boot:run     # 5º  http://localhost:8080
```

`INICIAR.bat` hace todo esto solo (ver sección 7). Para comprobar que están activos,
abre `http://localhost:8761`: deben aparecer `MS-PUNTOS`, `MS-JUGADORES`, `MS-NOTIFICACIONES`
y `API-GATEWAY` en estado `UP`.

### Endpoints propios

Se consumen desde la app a través del gateway (`http://IP_DEL_PC:8080`).

| Servicio | Método y ruta | Descripción | Respuestas |
| --- | --- | --- | --- |
| ms-puntos | `GET /api/puntos` · `GET /api/puntos/{id}` | Listar / obtener | 200, 404 |
| ms-puntos | `POST /api/puntos` · `PUT /api/puntos/{id}` | Crear / actualizar | 200-201, 400, 404, 409 (QR repetido) |
| ms-puntos | `DELETE /api/puntos/{id}` | Eliminar | 204, 404 |
| ms-jugadores | `GET/POST /api/jugadores` · `GET/PUT/DELETE /api/jugadores/{id}` | CRUD de jugadores | 200, 201, 204, 400, 404, 409 |
| ms-jugadores | `POST /api/jugadores/{id}/visitas` | Registra visita (`{"puntoId": 1}`) y suma puntos | 201, 404, 409 (ya visitado), 503 (ms-puntos caído) |
| ms-jugadores | `GET /api/ranking` | Ranking ordenado por puntos | 200 |
| ms-notificaciones | `GET /api/notificaciones?jugadorId=&rol=` | Notificaciones visibles para ese usuario según su rol (`CLIENTE`, `GENERADOR` o `ADMINISTRADOR`) | 200 |
| ms-notificaciones | `POST /api/notificaciones` | Envía un mensaje, anuncio o alerta (tipo `MENSAJE`, `ANUNCIO` o `ALERTA`; audiencia `TODOS`, `CLIENTES`, `CREADORES`, `ADMINS` o `INDIVIDUAL`). Solo un administrador puede enviar. | 201, 400, 403, 404, 503 |
| ms-notificaciones | `POST /api/notificaciones/{id}/leida?jugadorId=` | Marca como leída | 204, 404 |
| ms-notificaciones | `DELETE /api/notificaciones/{id}?jugadorId=` | Elimina (solo quien la envió) | 204, 403, 404 |

Los errores siempre son JSON: `{ "estado": 400, "mensaje": "...", "detalles": ["campo: motivo"] }`.
La documentación completa de endpoints y las decisiones de diseño están en [`backend/README.md`](backend/README.md).

### Endpoint externo

| API | Método y ruta | Uso |
| --- | --- | --- |
| [Photon](https://photon.komoot.io/) (OpenStreetMap) | `GET https://photon.komoot.io/api/?q=...` | Búsqueda de direcciones al crear o editar un punto |

## 3. Integración de la app con los microservicios (CRUD)

La app usa **Retrofit + OkHttp + Gson** (`data/remote/`). El repositorio coordina los
microservicios con Room:

| Acción en la app | Llamada | Qué pasa en Room |
| --- | --- | --- |
| Registrar jugador | `POST /api/jugadores` | Guarda el perfil con el mismo id que devolvió el backend y abre la sesión. |
| Editar perfil / jugador | `PUT /api/jugadores/{id}` | Actualiza el perfil local. Un 409 se muestra como "correo ya usado". |
| Eliminar jugador | `DELETE /api/jugadores/{id}` | Borra el jugador, sus visitas y sus fotos. |
| Crear / editar punto | `POST` / `PUT /api/puntos` | Guarda el punto sin perder las visitas locales. Un 409 se muestra como "QR repetido". |
| Eliminar punto | `DELETE /api/puntos/{id}` | Borra el punto, sus visitas y sus selfies. |
| Abrir la app | `GET /api/puntos` y `GET /api/ranking` | Sincroniza la caché local. |
| Escanear un QR válido | `POST /api/jugadores/{id}/visitas` | Guarda la visita local y refresca el ranking. Si el backend no responde, la visita local se mantiene. |
| Abrir notificaciones | `GET /api/notificaciones` | Muestra las notificaciones del rol del usuario. |
| Enviar notificación (Administrador) | `POST /api/notificaciones` | Llega a los usuarios de la audiencia elegida. |
| Marcar leída / eliminar | `POST .../leida` · `DELETE /api/notificaciones/{id}` | Actualiza la lista del usuario. |

Todas las llamadas van al **API Gateway (puerto 8080)**. Las URL base salen de `BuildConfig`
(`app/build.gradle.kts`): `10.0.2.2` en el emulador. Con un teléfono físico, `INICIAR.bat`
detecta la IP del PC y la escribe sola en `local.properties` (archivo que no se sube a git).

## 4. API externa con Retrofit (Photon)

Al crear o editar un punto en **Gestión de puntos**, el campo de dirección busca lugares
y calles de Chile mientras se escribe, usando la API pública de
[Photon](https://photon.komoot.io/) (datos de OpenStreetMap) a través de la interfaz
`RetrofitService`. Al elegir una sugerencia se completan las coordenadas del punto.
Los resultados fuera de Chile se descartan y, si la red falla, la lista queda vacía en
vez de cerrar la app.

![API externa Photon en la pantalla de gestión de puntos](docs/capturas/api-externa-photon.png)

## 5. Pruebas y cobertura

| Componente | Herramientas | Cobertura medida |
| --- | --- | --- |
| App (ViewModels, repositorio, API externa, mappers y utilidades) | JUnit 4, MockK, kotlinx-coroutines-test, JaCoCo | **90,5 % de líneas**, 86 % de instrucciones, 84 % de ramas |
| `ms-puntos` | JUnit 5, Mockito, MockMvc, JaCoCo | 84,3 % de instrucciones |
| `ms-jugadores` | JUnit 5, Mockito, MockMvc, `MockRestServiceServer`, JaCoCo | 86,5 % de instrucciones |

La cobertura de la app excluye las pantallas Compose, la navegación, el servicio de GPS,
`MainActivity`, `ArchivosFoto`, `AppDatabase` y `UserPreferencesRepository` (ver
`jacocoTestReport` en `app/build.gradle.kts`): se mide la lógica de ViewModels, repositorio,
red y utilidades.

**Ejecutar**

```bash
# App (desde la raíz; en PowerShell usar .\gradlew)
gradlew testDebugUnitTest jacocoTestReport
# Reporte: app/build/reports/jacoco/jacocoTestReport/html/index.html

# Backend (en cada carpeta de microservicio)
mvn test
# Reporte: target/site/jacoco/index.html
```

![Reporte de cobertura JaCoCo de la app](docs/capturas/cobertura-app.png)

## 6. APK firmado

- **APK:** [`release/AprendoIASantiago-release.apk`](release/AprendoIASantiago-release.apk)
- **Keystore:** `app/aprendoia-release.jks` (alias `aprendoia`, RSA 2048 bits, válido hasta 2054).
- **Configuración de firma:** bloque `signingConfigs` de `app/build.gradle.kts`. Si el `.jks`
  no está en `app/`, el build `release` sale sin firmar en vez de fallar.

Las credenciales del keystore están en el repositorio solo porque es un trabajo académico;
no se deben reutilizar en una app real.

**Generar de nuevo**

```bash
keytool -genkeypair -v -keystore app/aprendoia-release.jks -alias aprendoia -keyalg RSA -keysize 2048 -validity 10000
gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

**Verificar la firma**

```bash
apksigner verify --verbose release/AprendoIASantiago-release.apk
```

![Verificación del APK firmado](docs/capturas/apk-firmada.png)

![Contenido del keystore](docs/capturas/jks.png)

## 7. Cómo ejecutar el proyecto completo

**Requisitos (Windows)**

- Android Studio instalado (incluye `adb`).
- Un JDK 17 o superior. Si falta, `INICIAR.bat` indica el comando para instalarlo.
- Maven: si no hay uno instalado, `INICIAR.bat` descarga uno portátil la primera vez.
- Celular con **Depuración USB** activada, conectado por cable y al **mismo wifi** que el PC.

**Pasos**

1. Conecta el celular por USB y acepta el aviso de depuración en su pantalla.
2. Haz doble clic en **`INICIAR.bat`**. El script hace todo solo:
    1. Abre los puertos 8080 a 8083 y 8761 en el firewall (si se ejecuta como administrador).
    2. Busca el celular por USB.
    3. Detecta la IP del PC y la guarda en `local.properties`.
    4. Levanta `eureka-server`, `ms-puntos`, `ms-jugadores`, `ms-notificaciones` y `api-gateway`.
    5. Comprueba que el celular llegue al backend por el puerto 8080.
    6. Compila e instala la app, le da los permisos y la abre.
    7. Abre el panel web de `ms-puntos` en el navegador (`http://localhost:8081/`).
3. Comprueba en `http://localhost:8761` que los 4 servicios estén en `UP`.
4. Entra a la app con `Admin` y contraseña `123`.
5. Para registrar una visita, escanea `QR_LAMONEDA_01` a menos de 50 m del punto (o simula la ubicación).
6. Comprueba los datos en el backend por el gateway: `GET http://localhost:8080/api/ranking`.
7. Para cerrar todo, haz doble clic en **`DETENER.bat`**: detiene Eureka, el gateway y los 3 microservicios, cierra la vista del celular y quita la conexión con el celular.

**Sin celular:** levanta el backend con los comandos de la sección 2 (en orden) y abre la app
desde Android Studio en el emulador.

También se puede instalar directamente el APK de `release/`, pero los microservicios
deben estar corriendo para registrar visitas y recibir notificaciones.

## 8. Gestión del proyecto y trabajo colaborativo

- **GitHub:** flujo con ramas `feature/*` y pull request a `master`. Commits pequeños con
  prefijos `feat`, `test`, `build` y `docs`.
- **Commits por persona:** <https://github.com/AuDrakz/AprendoIASantiago/graphs/contributors>
  (también con `git shortlog -sn`).
- **Trello:** tablero con las tareas repartidas por integrante, enlazado al inicio de este
  documento.