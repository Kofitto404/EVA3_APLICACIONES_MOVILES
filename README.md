# PanalSuite 🐝

## 1. Nombre del proyecto

**PanalSuite**: app de tickets.

## 2. Integrantes

| Integrante | Usuario GitHub | 
|---|---|
| _Davo González_ | _Kofitto404_ |
| _Sebastián Olivares_ | _Redsywiwi_ |


## 3. Funcionalidades

**Comunes**
- Login contra el microservicio de usuarios (correo y contraseña, validados en el servidor) y sesión persistente.
- Interfaz con Material 3, navegación con Navigation Compose, formularios con validación y animaciones.
- Tarjeta de clima de Santiago (API externa), visible en el Home.
- Cache local en el teléfono: la app sigue mostrando datos si el servidor no responde y se vuelve a sincronizar al iniciar sesión.

**Por rol**

| Rol | Qué puede hacer |
|---|---|
| `CommonUser` | Crear tickets y ver solo los suyos; filtros por estado, prioridad y fecha; búsqueda por texto en título o descripción. |
| `Operator` | Ver todos los tickets, cambiar estado, comentar, fijar (pin), eliminar; sección de tickets asignados; historial de cambios. |
| `Supervisor` | Home con resumen; mismas acciones sobre tickets; asignar tickets a operadores; CRUD de equipos (Teams). |
| `Management` | Dashboard de carga y cumplimiento y sección Summary (sin tickets). |
| `Administrator` | CRUD de usuarios, categorías y ubicaciones (parámetros) y permisos por rol. |

**CRUD desde la interfaz (persistencia remota):** tickets, comentarios, usuarios, equipos, categorías y ubicaciones.

## 4. Endpoints utilizados

### 4.1 API externa (Retrofit)

| Método | URL | Uso |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude=-33.4489&longitude=...&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto` | Clima actual mostrado en el Home. Sin clave, solo uso no comercial. No toca los datos locales ni los microservicios. |

### 4.2 Microservicio `users-service` (puerto 8081, base `panalsuite_users`)

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión (`identifier`, `password`) |
| GET | `/api/users` | Listar usuarios |
| GET | `/api/users/{id}` | Obtener un usuario |
| POST | `/api/users` | Crear usuario |
| PUT | `/api/users/{id}` | Actualizar usuario |
| DELETE | `/api/users/{id}` | Eliminar usuario |
| GET | `/api/teams` | Listar equipos |
| GET | `/api/teams/{id}` | Obtener un equipo |
| POST | `/api/teams` | Crear equipo |
| PUT | `/api/teams/{id}` | Actualizar equipo (nombre y miembros) |
| DELETE | `/api/teams/{id}` | Eliminar equipo |

**Entidades:** `User` (idUser, name, lastName, email, passwordHash, role, active) y `Team` (idTeam, name, memberIds). Roles: `CommonUser`, `Operator`, `Supervisor`, `Management`, `Administrator`.

### 4.3 Microservicio `tickets-service` (puerto 8082, base `panalsuite_tickets`)

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/tickets` | Buscar tickets. Parámetros opcionales: `userId`, `assignedTo`, `status`, `priority`, `q`, `from`, `to` |
| GET | `/api/tickets/stats` | Estadísticas para el dashboard |
| GET | `/api/tickets/{id}` | Obtener un ticket |
| POST | `/api/tickets` | Crear ticket |
| PUT | `/api/tickets/{id}` | Actualizar ticket |
| DELETE | `/api/tickets/{id}` | Eliminar ticket |
| PATCH | `/api/tickets/{id}/status` | Cambiar estado (queda en el historial) |
| PATCH | `/api/tickets/{id}/assign` | Asignar a un operador |
| PATCH | `/api/tickets/release` | Liberar los tickets de una persona |
| PATCH | `/api/tickets/{id}/pin` | Fijar o desfijar |
| POST | `/api/tickets/{id}/comments` | Agregar comentario |
| GET · POST · PUT · DELETE | `/api/categories` (`/{id}`) | CRUD de categorías |
| GET · POST · PUT · DELETE | `/api/locations` (`/{id}`) | CRUD de ubicaciones |

**Entidades:** `Ticket` (idTicket, idUser, title, description, category, type, priority, impact, status, createdAt, lastUpdate, branch, team, peopleInCharge, pinned, commentary, developmentHistory, evidences), `Category` y `Location`.
Estados: `New`, `Queued`, `InProgress`, `OnHold`, `Closed`. Prioridades: `Low`, `Medium`, `High`, `Critical`.

## 5. Pasos para ejecutar

### Requisitos
- Android Studio (con JDK 17 o superior) y un emulador o celular Android (minSdk 25).
- Docker o una instancia local de MongoDB en `localhost:27017`.

### Microservicios
```bash
cd backend
docker compose up -d                      # levanta MongoDB 7 en el puerto 27017

# En dos terminales distintas:
./gradlew :users-service:bootRun          # http://localhost:8081
./gradlew :tickets-service:bootRun        # http://localhost:8082
```
Verificación en el navegador:

Users Service: http://localhost:8081/api/users

Tickets Service: http://localhost:8082/api/categories

Al primer arranque, cada servicio crea los datos de prueba (`DataSeeder`). Se puede cambiar la base con la variable de entorno `MONGODB_URI`.

### App móvil
1. Abrir la carpeta `mobile/` en Android Studio y esperar el *sync* de Gradle.
2. Con los microservicios corriendo, ejecutar la app en un emulador. La app llama a `10.0.2.2`, que apunta al PC desde el emulador.
3. En un celular físico: cambiar `HOST` en `remote/ApiConfig.kt` por la IP del PC en la red local (mismo Wi-Fi).
4. Iniciar sesión con un usuario de prueba, por ejemplo `commonuser@gmail.com`, `operator@gmail.com`, `supervisor@gmail.com`, `management@gmail.com` o `admin@gmail.com`; la contraseña de todos es `1`.

### Pruebas unitarias
```bash
cd mobile
./gradlew testDebugUnitTest       # ejecuta las pruebas (JUnit + MockK + coroutines-test)
./gradlew jacocoLogicReport       # reporte HTML: app/build/reports/jacoco/jacocoLogicReport/html/index.html
./gradlew jacocoLogicVerify       # falla si la cobertura de la lógica es menor a 80%
```
La cobertura mide la lógica (ViewModel, repositorios, red y permisos) y excluye pantallas Compose, navegación, tema, `MainActivity` y clases que solo son datos.

### Generar el APK firmado
```bash
cd mobile
./gradlew assembleRelease
# Resultado: app/build/outputs/apk/release/app-release.apk
# Copia entregada: release/panalsuite-release.apk
```
La firma se configura en `mobile/app/build.gradle.kts` (bloque `signingConfigs`) con el keystore `mobile/keystore/panalsuite-academico.jks` (alias `panalsuite`).

## 6. Captura del APK firmado y del .jks


![APK firmado](docs/apk-firmado.png)
![Keystore .jks](docs/keystore.png)

Para obtenerlas:
```bash
keytool -list -v -keystore mobile/keystore/panalsuite-academico.jks      # contenido del .jks
keytool -printcert -jarfile mobile/release/panalsuite-release.apk        # firma del APK
```

> La clave es: panalsuite2026

## 7. Diagramas y tecnologías

### Diagrama de arquitectura
![Diagrama de arquitectura](docs/architecture.png)

### Diagrama de flujo
![Diagrama de flujo](docs/flow.png)

### Tecnologías y su función

| Tecnología | Función en la solución |
|---|---|
| Kotlin | Lenguaje de la app móvil |
| Jetpack Compose + Material 3 | Interfaz declarativa y diseño visual |
| Navigation Compose | Navegación entre pantallas |
| ViewModel + StateFlow | Estado de la UI (login y clima) |
| Coil | Carga de imágenes y GIF |
| Retrofit + Gson + OkHttp | Consumo de microservicios y de la API externa (JSON sobre HTTP) |
| Almacenamiento local (`Persistence`, archivos JSON) | Cache de datos y sesión en el teléfono |
| MediaPlayer | Recurso nativo: reproducción de sonido |
| MongoDB | Base de datos de los microservicios (bases panalsuite_users y panalsuite_tickets) |
| Spring Boot 3.3 (Java 17) | Microservicios `users-service` y `tickets-service` |
| Spring Data MongoDB | Persistencia de las entidades |
| Spring Validation | Validación de los datos que llegan a los endpoints |
| Open-Meteo | API externa de clima |
| JUnit 4, MockK, kotlinx-coroutines-test | Pruebas unitarias de ViewModel, repositorios y red |
| JaCoCo | Medición de cobertura (mínimo 80% de la lógica) |
| Gradle (Kotlin DSL) | Compilación, pruebas, firma y APK |
| Git y GitHub | Control de versiones y trabajo en equipo (ramas y commits por integrante) |


## Estructura del repositorio

```
.
├── backend/
│   ├── users-service/      # auth, usuarios y equipos (8081)
│   ├── tickets-service/    # tickets, categorías y ubicaciones (8082)
│   └── docker-compose.yml  
├── mobile/
│   ├── app/                # código de la app (Kotlin + Compose)
│   ├── keystore/           # .jks académico
│   └── release/            # APK firmado
└── docs/                   # diagramas y capturas
```
