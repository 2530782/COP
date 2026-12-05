# COP – Citas Oficiales Polígono

App móvil para agendar citas de fisioterapia, nutrición y psicología en el **Centro de Desarrollo Comunitario Polígono Guadalupe** (Tulancingo, Hgo.). Atiende el **ODS 3: Salud y bienestar**.

El proyecto está dividido en **dos partes independientes**:

| Carpeta | Qué es | Tecnología | Se abre con |
|---|---|---|---|
| `COP-Frontend/` | La app (pantallas por rol, huella, sensor GPS) | Kotlin Multiplatform + Compose Multiplatform + **Ktor Client** | Android Studio |
| `COP-Backend/` | El servidor (citas, usuarios, avisos, polígonos) | **Ktor Server** (Netty) + kotlinx.serialization + base de datos (H2 / PostgreSQL) | IntelliJ IDEA o Android Studio |

El backend se **despliega por SSH** (`scp` + `ssh` + systemd) en un servidor Linux remoto
(`COP-Backend/DESPLIEGUE.md`, scripts en `COP-Backend/despliegue-ssh/`). El código se sube a GitHub
también por SSH (`SSH.md`). Render queda como alternativa (`COP-Backend/DESPLIEGUE-RENDER.md`).

## Cómo se conectan

```
┌──────────────────────────────┐        HTTP + JSON         ┌──────────────────────────────┐
│ COP-Frontend (teléfono)      │  POST /login               │ COP-Backend (PC o servidor) │
│                              │ ─────────────────────────▶ │                              │
│ Ktor Client (OkHttp)         │  {"username","password"}   │ Ktor Server (Netty)          │
│ + kotlinx.serialization      │                            │ + kotlinx.serialization      │
│                              │ ◀───────────────────────── │                              │
│ data/dto/*.kt                │  {"exito","mensaje",       │ models/*.kt                  │
│ data/local (sesión, caché)   │   "usuario", "token"}      │ base de datos (H2/PostgreSQL)│
│                              │                            │ datos iniciales: resources/  │
│                              │  Authorization: Bearer ... │   data/*.json                │
└──────────────────────────────┘ ─────────────────────────▶ └──────────────────────────────┘
```

Las dos partes se conectan por **tres** cosas que deben coincidir:
1. **La versión de Ktor**: `ktor = "3.3.1"` en el `gradle/libs.versions.toml` de cada proyecto.
2. **La dirección**: `UrlServidor.android.kt` del frontend apunta al backend: la IP del servidor remoto (`USAR_SERVIDOR_REMOTO = true`, `URL_SERVIDOR_REMOTO`) o la PC con `adb reverse` (`false`).
3. **La forma del JSON**: los DTOs del frontend (`data/dto`) tienen **exactamente** los mismos campos que los modelos del backend (`models`).

## Orden para correrlo

1. **Backend en el servidor**: desde `COP-Backend`, `powershell -ExecutionPolicy Bypass -File despliegue-ssh\desplegar.ps1 azureuser@IP`. Comprueba `http://IP:8080/` en el navegador; debe decir `Servidor COP funcionando`. La primera vez, prepara el servidor (`COP-Backend/DESPLIEGUE.md`).
   - *En la PC (sin servidor)*: abre `COP-Backend` y corre `Application.kt` (o `./gradlew run`), y en la app pon `USAR_SERVIDOR_REMOTO = false` y corre `adb reverse tcp:8080 tcp:8080`.
2. **Frontend**: abre `COP-Frontend` en Android Studio y ejecuta `androidApp` en el emulador o en el celular.
3. Inicia sesión (o crea una cuenta nueva desde la app):

La versión final (1.3) ya **no trae pacientes ni citas de prueba**: los pacientes crean su cuenta desde la app (*Crear cuenta*).
Cuentas del Centro:

| Usuario | Nombre | Rol |
|---|---|---|
| `admin` | Administración del Centro | Administrador |
| `personal` | Martha Ramírez | Personal encargado |
| `fisio` / `fisio2` | Lic. Carlos Ortiz / Lic. Mariana Cruz | Profesional · Fisioterapia |
| `nutri` / `nutri2` | Lic. Diana Flores / Lic. Ricardo Pérez | Profesional · Nutrición |
| `psico` / `psico2` | Psic. Jorge Medina / Psic. Alejandra Ruiz | Profesional · Psicología |
| `lenguaje` | Lic. Patricia Gómez | Profesional · Terapia de lenguaje |

Contraseñas:
- **En tu PC** (base local): `Admin2026!` (admin), `Personal2026!` (personal) y `Especialista2026!` (especialistas), las de `COP-Backend/src/main/resources/data/usuarios.json`.
- **En Render**: las que pongas en las variables `CONTRASENA_ADMINISTRADOR`, `CONTRASENA_PERSONAL` y `CONTRASENA_PROFESIONALES` (servicio → *Environment*). No se escriben en GitHub. Ver `COP-Backend/DESPLIEGUE-RENDER.md`.
- El administrador puede cambiar la contraseña de cada especialista desde la app (*Profesionales* → editar). Los nombres de los especialistas también se cambian ahí.

Para entrar con **huella**: inicia sesión una vez con "Recordar para entrar con huella" marcado.

## Rúbrica del examen práctico

| Aspecto (ponderación) | Cómo lo cumple el proyecto |
|---|---|
| Estructura, separación Backend/Frontend y alojamiento en servidor remoto (30 %) | Dos proyectos independientes `COP-Backend/` y `COP-Frontend/`; el frontend por capas (`composeApp` → `ui` → `domain` → `data`), el backend por `rutas` → `services` → `data`. Backend **desplegado por SSH** en un servidor Linux (Ubuntu en Azure): `scp` sube el programa, `ssh` lo instala y systemd lo mantiene corriendo (`DESPLIEGUE.md`, `despliegue-ssh/`). |
| Requerimiento no funcional: tecnologías y sensores (10 %) | Kotlin Multiplatform, Compose Multiplatform, Ktor Client/Server, kotlinx.serialization, JWT, H2/PostgreSQL, SSH, systemd, Linux. Sensores: **huella** (`AccesoBiometricoAndroid.kt`, BiometricPrompt) y **GPS** (`SensorUbicacion.android.kt`, LocationManager + mapa OpenStreetMap). |
| Requerimiento funcional: el sensor funciona (20 %) | Login con huella (`LoginScreen.kt`) y pantalla *Polígonos cercanos (GPS)* con el Polígono Guadalupe, la ubicación de la persona, el más cercano, la distancia y *Cómo llegar*. |
| Control de versiones: repositorio y cambios por ramas (10 %) | Git con ramas `main`, `backend` y `frontend`, unidas con merge; se sube a GitHub por SSH (`SSH.md`, sección 2). |
| Pregunta individual sobre tres archivos (30 %) | Guía de estudio en PDF (archivos principales explicados). |

## Sensor GPS

Pantalla **Polígonos cercanos (GPS)** (desde el login o desde cualquier panel): mapa de OpenStreetMap con los polígonos de Tulancingo (Guadalupe, La Cañada, Jaltepec y Metilatla), el **Polígono Guadalupe resaltado** como lugar de las citas, la ubicación de la persona y cuál le queda más cerca, con distancia y botón "Cómo llegar". Detalle por etapas (habilitación, calibración, obtención, procesamiento) en `COP-Frontend/README.md`. **Verificar las coordenadas en sitio** (la de Metilatla es aproximada).

## Requisitos del documento que cubre esta versión

| Requisito | Dónde |
|---|---|
| COP-RN-01 Registro, COP-RC-05 aviso de privacidad | `RegistroScreen`, `POST /registro` |
| COP-RN-02 Sesión, recuperar contraseña; COP-RNN-02 bloqueo tras 3 intentos | `LoginScreen` (con huella), `RecuperarScreen`, `AuthService.kt` |
| COP-RN-03 / 04 Servicios, profesionales y horarios | `AgendarScreen`, `/servicios`, `/profesionales`, `/disponibilidad` |
| COP-RN-05 Solicitar cita en 5 pasos (COP-RC-06) | `AgendarScreen`, `POST /citas` |
| COP-RN-06 / 07 Detalle, historial y próximas | `PanelUsuarioScreen` |
| COP-RN-08 / 09 Cancelar y reprogramar; COP-RNN-04 plazo | `PanelUsuarioScreen`, `ReprogramarScreen`, `ReglasCitas.kt` |
| COP-RN-10 Recordatorio 24 h; COP-RNN-07 aviso dentro de la app | `Avisos.kt`, `RecordatorioWorker` |
| COP-RN-11 Avisos de confirmación, cambio y cancelación | `NotificacionesScreen`, `RevisarAvisosWorker` |
| COP-RN-12 / 13 / 16 / 18 Agenda del personal y estados | `PanelPersonalScreen`, `PanelProfesionalScreen`, `PUT /citas/{id}/estado` |
| COP-RN-14 / 17 Horarios, servicios y profesionales; COP-RNN-05 | `AdminScreens.kt`, `ReglasCitas.profesionalNoDisponible` |
| COP-RN-15 Cita presencial o telefónica | `AgendarScreen` (modo manual), `POST /citas/manual` |
| COP-RNN-01 / 03 Sin duplicados ni fechas pasadas | `ReglasCitas.kt` |
| COP-RNN-06 Consulta sin conexión | `AlmacenLocal.kt`, `PanelViewModel` |
| COP-RNN-08 Cierre por inactividad | `NavegacionViewModel` |
| COP-RNN-09 Validación de formularios | `Validar` (frontend), `Validaciones.kt` (backend) |
| COP-RI-02 / 03 Notificaciones y sincronización (COP-RC-02, 30 s) | `NavegacionViewModel`, `Workers.kt` |
| COP-RI-04 Agregar al calendario | `PanelUsuarioScreen` |
| COP-RI-05 / 06 Pantallas adaptables y por rol | `Pantalla.segunRol()` + 4 paneles |
| COP-RI-07 Exportar agenda PDF y Excel | `ExportarScreen`, `/exportar/agenda.pdf|csv` |
| COP-RC-03 / 04 Contraseñas cifradas y confidencialidad | `Contrasenas.kt`, token JWT (`Seguridad.kt`) |
| COP-RC-07 / 10 Accesibilidad y coherencia | `Tema.kt`, `Componentes.kt` |
| COP-RE-01 Agregar servicios sin cambiar código | `CatalogoScreen` |
| COP-RS-06 Bitácora, COP-RS-07 reporte de fallas | tabla `bitacora` + `CallLogging`, `AyudaScreen` |

## Modo oscuro

En **Mi cuenta → Apariencia** cada usuario elige *Como el teléfono*, *Claro* u *Oscuro*; se aplica al momento y
se recuerda en el teléfono (`PreferenciaTema.kt`). La paleta oscura está en `Tema.kt` (`ColoresCopOscuro`):
mismos guinda y dorado sobre fondos oscuros cálidos. Las franjas de encabezado siguen siendo guinda
(`BarraGuinda`) y `DoradoOscuro` / `DoradoClaro` cambian solos según el modo.

## Notificaciones con la app cerrada (Android)

- Canal **"Avisos de citas"** con importancia alta: **suenan, vibran, aparecen arriba de la pantalla** y en la
  pantalla de bloqueo (si el usuario ocultó el contenido sensible, ahí solo dice "Tienes un aviso nuevo").
- **Recordatorios** de citas y entrevistas: `AlarmManager.setAndAllowWhileIdle` (despierta al teléfono aunque esté en
  reposo y la app cerrada). Se guardan y se vuelven a programar si el teléfono se reinicia (`ReceptorAvisos.kt`).
- **Avisos del Centro y entrevistas nuevas o cambiadas**: `RevisarAvisosWorker` (WorkManager) revisa el servidor
  cada 15 minutos con la app cerrada (el mínimo que permite Android); con la app abierta, cada 30 segundos.
- **Mi cuenta → Avisos en este teléfono** (pacientes): muestra si las notificaciones están activadas, pide quitar la
  app del ahorro de batería y tiene **"Probar un aviso"** (llega en 10 segundos, para ver cómo suena con la app cerrada).
- Al cerrar sesión se cancelan los recordatorios de esa cuenta.

Límite: sin un servicio de *push* (Firebase Cloud Messaging) un aviso nuevo del Centro puede tardar hasta ~15
minutos en llegar con la app cerrada, y algunos teléfonos (Xiaomi, Huawei, Oppo) detienen las apps que se
"deslizan" de recientes si no se les quita el ahorro de batería.

## Integración con BTP (Bolsa de Trabajo Polígono)

BTP es la web de empleo del mismo Centro. Las dos plataformas se conectan así:

- **Enlace a BTP**: tarjeta *Bolsa de Trabajo (BTP)* en el inicio de sesión y en el menú del paciente
  (abre https://btp-bolsa-trabajo-poligono.onrender.com).
- **Entrevistas de trabajo** (solo pacientes): cuando una empresa agenda una entrevista en BTP y el
  candidato activó en BTP *"Mostrar mis entrevistas en la app COP del Centro"*, BTP la manda a COP y el
  candidato la ve en la app. Se enlazan por el **mismo correo** en las dos cuentas.
- Desde COP el candidato solo puede **Confirmar asistencia** (COP se lo pide a BTP). Otro horario se pide en
  BTP (*Ir a BTP*). BTP es la fuente de verdad.
- **El Centro no ve las entrevistas**: ni en agendas, ni en reportes, ni en exportaciones, ni en la bitácora.

| Ruta | Quién | Respuesta |
|---|---|---|
| `PUT /integracion/btp/entrevistas/{id}` | BTP, encabezado `X-Clave-Integracion` | 204 (crea o actualiza; se guarda aunque el candidato aún no tenga cuenta) |
| `DELETE /integracion/btp/entrevistas/{id}` | BTP, encabezado `X-Clave-Integracion` | 204 siempre |
| `GET /entrevistas` | Paciente con sesión (el Centro recibe 403) | `{proximas, anteriores}` de su correo |
| `POST /entrevistas/{id}/confirmar` | Paciente dueño (si no es suya, 404 sin llamar a BTP) | COP llama a `POST {BTP_URL_BASE}/integracion/cop/entrevistas/{id}/confirmar` con `X-Clave-Retorno` (espera hasta 70 s) |

Respuesta de BTP al confirmar: **200** se guarda su estado · **404** se borra la copia de COP · **409** se guarda
el estado actual que manda · 401, 503, sin red o tiempo agotado → no cambia nada y la app avisa (COP responde 502).

Variables de entorno (Render → Environment; **nunca en GitHub**):

| COP | BTP (la misma clave) | Para qué |
|---|---|---|
| `BTP_CLAVE_INTEGRACION` | `Cop__ClaveIntegracion` | BTP → COP (enviar y borrar entrevistas) |
| `BTP_CLAVE_RETORNO` | `Cop__ClaveRetorno` | COP → BTP (confirmar asistencia). Distinta de la anterior |
| `BTP_URL_BASE` | — | `https://btp-bolsa-trabajo-poligono.onrender.com` (ya viene en `render.yaml`) |

Las dos claves las genera el equipo de BTP y las comparte por un medio privado. Si falta una, solo esa parte
responde 503; el resto de COP sigue igual.

Código: `rutas/EntrevistasRutas.kt`, `services/ClienteBtp.kt`, `data/EntrevistaBtpRepositorio.kt`
(tabla `entrevistas_btp`), y en la app `EntrevistasScreen.kt` / `EntrevistasViewModel.kt`.
Pruebas automáticas en `ApplicationTest.kt` (BTP simulado con `MockEngine`); casos manuales en
`COP-Backend/PRUEBAS-INTEGRACION-BTP.md`.

### Publicar el APK para BTP

BTP descarga la app de `https://github.com/2530782/COP/releases/latest/download/COP.apk`, así que cada versión:

1. Android Studio → **Build → Generate Signed App Bundle / APK → APK** (release).
2. Renombra el archivo a **`COP.apk`** (exactamente así).
3. GitHub → repositorio COP → **Releases → Draft a new release** → etiqueta `v1.5` → arrastra `COP.apk` →
   **Publish release** (sin marcar *pre-release*, para que sea la *latest*).

## Pendiente o por decidir

- **Push con Firebase (FCM)**: para avisos instantáneos. Por ahora la app revisa cada 30 s abierta y cada 15 min cerrada; los recordatorios ya llegan a su hora.
- **Correo para recuperar contraseña**: mientras tanto `MODO_DEMO=true` muestra el código en la app.
- **iOS**: lo básico compila; huella, mapa, GPS, calendario y notificaciones quedan pendientes (COP-RE-02).
- Confirmar con el Centro el plazo de cancelación (24 h, COP-RP-05), los horarios reales y las coordenadas de los polígonos.
