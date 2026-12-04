# Alternativa: despliegue de COP-Backend en Render (PaaS)

> El despliegue principal es por SSH a un servidor Linux: ver `DESPLIEGUE.md`.

Por indicación del profesor el backend se aloja en **Render** (Railway daba problemas con las cuentas).
Render es una Plataforma como Servicio (PaaS): se conecta el repositorio de GitHub y Render
compila el `Dockerfile`, da HTTPS y un dominio público `https://<nombre>.onrender.com`.

## 1. Qué necesita el servidor (y cómo ya lo cumple el backend)

| Necesidad | Dónde se resuelve |
|---|---|
| Escuchar en el puerto que asigna Render | `Configuracion.kt` lee la variable `PORT` (en la PC usa 8080) |
| Guardar los datos aunque el servidor se reinicie | `BaseDatos.kt` usa PostgreSQL si existe `DATABASE_URL`; si no, H2 en archivo |
| Clave secreta del token JWT | Variable `JWT_SECRETO` (Render la genera sola con `render.yaml`) |
| Contraseñas del administrador, personal y especialistas fuera de GitHub | Variables `CONTRASENA_ADMINISTRADOR`, `CONTRASENA_PERSONAL` y `CONTRASENA_PROFESIONALES` (`Configuracion.kt`) |
| Compilar y correr la JVM (Java 21) | `Dockerfile` en dos etapas (compila con Gradle, ejecuta con JRE) |
| Aguantar que el plan gratis "despierte" (≈ 1 min) | En la app, `ApiClient.kt` espera hasta 60 s |

## 2. Archivos que usa Render

- `render.yaml` (en la **raíz del repositorio**, junto a `COP-Backend/` y `COP-Frontend/`): es el
  *Blueprint*. Crea el servicio web `cop-backend` (Docker, plan free) y la base `cop-db` (PostgreSQL, plan free)
  y conecta las dos con `DATABASE_URL`.
- `COP-Backend/Dockerfile` y `COP-Backend/.dockerignore`.
- Solo se compila la carpeta `COP-Backend` (`dockerContext: ./COP-Backend`), el frontend no se toca.

## 3. Pasos

1. Subir el repositorio a GitHub con las ramas `main`, `backend` y `frontend` (ver `README.md` de la raíz).
2. Entrar a <https://dashboard.render.com> con la cuenta de GitHub.
3. **New → Blueprint →** elegir el repositorio, rama `main`. Render lee `render.yaml` y muestra
   `cop-backend` y `cop-db`. Dar **Apply**.
4. Esperar el build (5–10 min la primera vez). En **Logs** debe aparecer `Responding at http://0.0.0.0:...`.
5. Copiar la dirección del servicio (arriba a la izquierda), por ejemplo `https://cop-backend.onrender.com`.
6. Probar en el navegador:
   - `https://cop-backend.onrender.com/` → `Servidor COP funcionando`
   - `https://cop-backend.onrender.com/poligonos` → lista de polígonos en JSON
7. Probar el login en Postman:

```
POST https://cop-backend.onrender.com/login
Content-Type: application/json

{"username": "admin", "password": "<la de CONTRASENA_ADMINISTRADOR>"}
```

**Sin Blueprint (manual):** New → Web Service → repositorio → Language **Docker**,
Root Directory `COP-Backend`, Instance type **Free**; en Environment agregar `JWT_SECRETO` (cualquier texto largo),
`CONTRASENA_ADMINISTRADOR`, `CONTRASENA_PERSONAL`, `CONTRASENA_PROFESIONALES`
y, si se creó una base PostgreSQL, `DATABASE_URL` = su *Internal Database URL*.

## 3.1 Versión final (1.3): contraseñas y datos

1. En el servicio `cop-backend` → **Environment** → **Add Environment Variable**, agregar:

   | Key | Value (ejemplo: elige las tuyas) |
   |---|---|
   | `CONTRASENA_ADMINISTRADOR` | una contraseña segura para `admin` |
   | `CONTRASENA_PERSONAL` | una para `personal` |
   | `CONTRASENA_PROFESIONALES` | la inicial de los 7 especialistas |

   Dar **Save, rebuild, and deploy**. No escribas estos valores en el repositorio.
2. Al arrancar, el backend (`Esquema.cargarDatosIniciales`):
   - agrega a los especialistas nuevos (`fisio2`, `nutri2`, `psico2`, `lenguaje`) con horario L–V 9:00–14:00;
   - borra **una sola vez** los pacientes de prueba (`ana`, `luis`, `sofia`, `pedro`) con sus citas y avisos;
   - activa Terapia de lenguaje;
   - aplica las contraseñas de las variables (una vez por valor).
3. **¿Se olvidó la contraseña del administrador?** Cambia `CONTRASENA_ADMINISTRADOR` en Environment y guarda:
   al reiniciar se aplica la nueva. Las de los especialistas las cambia el administrador desde la app.
4. Si una variable no existe, esa cuenta conserva la contraseña que ya tenía en la base.

## 3.2 Correo para recuperar contraseñas (Brevo)

Render **bloquea el correo normal (SMTP, puertos 25/465/587) en el plan gratis**, por eso el backend
envía los códigos con la API de **Brevo** por HTTPS (`services/Correo.kt`). Plan gratis: 300 correos al día.

1. Crear una cuenta en <https://www.brevo.com> (con el correo del Centro o uno del equipo).
2. **Senders, Domains & Dedicated IPs → Senders → Add a sender**: poner el correo que enviará los códigos
   y confirmarlo con el enlace que llega a ese correo.
3. **SMTP & API → API Keys → Generate a new API key**. Copiarla (solo se muestra una vez).
4. Si Brevo tiene activado **Security → Authorised IPs**, desactivarlo (Render cambia de IP).
5. En Render, servicio `cop-backend` → **Environment**, agregar:

   | Key | Value |
   |---|---|
   | `BREVO_API_KEY` | la clave del paso 3 |
   | `CORREO_REMITENTE` | el correo verificado en el paso 2 |

6. Cada persona registra su correo en la app: **Mi cuenta y contraseña → Correo para recuperar tu contraseña**.

Cómo funciona la recuperación:
- Cuenta con correo registrado → el código de 6 dígitos llega a su correo (vence en 15 minutos;
  5 códigos equivocados lo anulan).
- Especialista, personal o administrador sin correo → no se muestra ningún código; el administrador
  le pone una contraseña nueva (o, para `admin`, se cambia `CONTRASENA_ADMINISTRADOR`).
- Paciente sin correo → mientras `MODO_DEMO` no sea `false`, el código se muestra en pantalla.
- Cualquier persona con sesión puede cambiar su contraseña en **Mi cuenta y contraseña**.

## 3.3 Integración con BTP: entrevistas de trabajo

Cuando una empresa agenda una entrevista en **BTP (Bolsa de Trabajo Polígono)** y el candidato dio
permiso, BTP la envía a COP y el candidato la ve en la app (**Entrevistas de trabajo**, solo lectura).
La entrevista se agenda, cambia, confirma y cancela **solo en BTP**. El administrador, el personal y
los especialistas de COP **no la ven**: es un asunto entre la empresa y el candidato.

| Ruta | Quién | Qué hace |
|---|---|---|
| `PUT /integracion/btp/entrevistas/{id}` | BTP (encabezado `X-Clave-Integracion`) | Crea o actualiza la entrevista |
| `DELETE /integracion/btp/entrevistas/{id}` | BTP | La borra (cancelada o sin permiso). Siempre 204 |
| `GET /entrevistas` | Paciente con sesión | Sus entrevistas, por el **mismo correo** de su cuenta de BTP |

Configuración:
1. Inventa una clave larga (40 letras y números al azar).
2. Render → `cop-backend` → **Environment** → `CLAVE_INTEGRACION_BTP` = esa clave.
3. En BTP (Render) la misma clave en `Cop__ClaveIntegracion`.

Respuestas: sin la variable → 503; clave incorrecta → 401; fecha, hora, modalidad o estado inválidos → 400.
Los enlaces que no son `http(s)` se guardan vacíos. La bitácora solo registra el id y el estado (sin datos personales).

Prueba rápida con curl (cambia LA-CLAVE):

```bash
curl -X PUT https://cop-backend-30vg.onrender.com/integracion/btp/entrevistas/1 \
  -H "X-Clave-Integracion: LA-CLAVE" -H "Content-Type: application/json" \
  -d '{"correoCandidato":"correo@del.paciente","empresa":"Barbería El Patrón","puesto":"Barbero(a)","fecha":"2026-12-11","hora":"10:30","duracionMinutos":30,"modalidad":"Presencial","lugar":"Calle Ejemplo 123, Tulancingo","estado":"Programada","urlBtp":""}'
```

## 4. Conectar la app

En `COP-Frontend/shared/src/androidMain/kotlin/com/poligono/cop/data/remote/UrlServidor.android.kt`:

```kotlin
const val USAR_SERVIDOR_REMOTO = true
const val URL_RENDER = "https://cop-backend.onrender.com"   // la dirección del paso 5
```

Con `USAR_SERVIDOR_REMOTO = true` ya no hace falta `adb reverse` ni tener el backend en la PC,
y la app funciona en un celular físico con datos móviles.

## 5. A tener en cuenta

- **El plan gratis se duerme a los 15 min sin uso.** La primera petición tarda cerca de un minuto
  (la app espera 60 s). **Antes de la revisión abre la URL en el navegador** para despertarlo.
- **La base PostgreSQL gratis de Render vence a los 30 días** de creada. Créala cerca de la
  presentación (2–7 de diciembre) o vuelve a crearla; al arrancar, el backend crea las tablas y
  carga las cuentas del Centro solo (`Esquema.kt`), con las contraseñas de las variables de entorno.
- Cada `git push` a `main` vuelve a compilar y desplegar automáticamente.
- Las contraseñas se guardan cifradas (PBKDF2, `Contrasenas.kt`), y en Render se reemplazan por las de las
  variables de entorno, así las de `usuarios.json` (públicas en GitHub) no sirven en el servidor.

## 6. Entrar al servidor de Render por SSH

Render deja entrar por **SSH** al contenedor donde corre el backend. Así se comprueba en vivo
que el servidor remoto está funcionando: el proceso de Java, las variables y las respuestas de la API.
Los pasos para crear la llave están en `SSH.md` (raíz), en la raíz del repositorio.

**Importante:** Render **no da SSH en el plan Free** de servicios web, solo en los de pago.
Para la revisión se puede cambiar `cop-backend` a la instancia de pago más barata
(**Starter, 7 USD al mes, se cobra proporcional al segundo**) y regresarlo a Free al terminar:
*Settings → Instance Type → Starter → Save*. La base `cop-db` se puede quedar en Free.

1. **Agregar la llave pública a Render:** *Account Settings → SSH Public Keys → + Add SSH Public Key*,
   y pegar el contenido de `~/.ssh/id_ed25519.pub`. Es la misma llave que se usa en GitHub.
2. **Copiar el comando:** en el servicio `cop-backend`, pestaña **Connect → SSH**. Se ve así:

   ```bash
   ssh srv-xxxxxxxxxxxx@ssh.oregon.render.com
   ```

   `srv-...` es el ID del servicio y `oregon` la región donde se creó (`ohio`, `virginia`, `frankfurt` o `singapore`).
3. **Conectarse** desde la terminal de la PC. La primera vez se escribe `yes` para aceptar la huella del servidor.
4. **Ya dentro, revisar el backend** con el script que trae la imagen de Docker:

   ```bash
   sh /app/scripts/revisar-servidor.sh
   ```

   Muestra el sistema y la versión de Java, el proceso `COP-Backend`, si hay `DATABASE_URL` y `JWT_SECRETO`
   (sin enseñar sus valores) y prueba `GET /`, `GET /poligonos` y `POST /login` dentro del servidor.
5. Otros comandos útiles dentro del servidor:

   ```bash
   ls /app            # bin/ (script de arranque), lib/ (los .jar) y scripts/
   ls /app/lib        # librerías: ktor, netty, postgresql, h2, openpdf...
   echo $PORT         # puerto que Render asignó
   curl http://localhost:$PORT/poligonos
   exit               # salir
   ```

Para que el SSH funcione, el `Dockerfile` crea `/root/.ssh` con permisos `0700` (Render lo pide)
e instala `curl`. La imagen no trae su propio servidor SSH: lo pone Render.
Si sale `Permission denied (publickey)`, revisa con `ssh -v srv-...@ssh.oregon.render.com` qué llave se está mandando
y que sea la misma que se agregó en Render.
Cada redeploy cierra las sesiones de SSH abiertas.
