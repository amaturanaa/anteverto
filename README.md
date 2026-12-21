# Anteverto

**Anticípate a la amenaza.** Revisa cualquier link antes de abrirlo.

[![Pruebas](https://github.com/amaturanaa/anteverto/actions/workflows/pruebas.yml/badge.svg)](https://github.com/amaturanaa/anteverto/actions/workflows/pruebas.yml)
[![CodeQL](https://github.com/amaturanaa/anteverto/actions/workflows/codeql.yml/badge.svg)](https://github.com/amaturanaa/anteverto/actions/workflows/codeql.yml)
[![Dependencias](https://github.com/amaturanaa/anteverto/actions/workflows/dependencias.yml/badge.svg)](https://github.com/amaturanaa/anteverto/actions/workflows/dependencias.yml)

🌐 **Sitio web:** [amaturanaa.github.io/anteverto](https://amaturanaa.github.io/anteverto/) · 🔒 [Política de privacidad](PRIVACIDAD.md)

Anteverto es una app Android que revisa los mensajes y links que llegan por SMS, WhatsApp o correo, y avisa si son una estafa **antes** de que la persona los abra.

Está pensada para personas mayores en Chile (letra grande, explicaciones simples, nada de tecnicismos), pero sirve para cualquiera: basta con compartir el mensaje a la app.

> 🚧 Proyecto personal en desarrollo. Todavía no está publicado en Google Play.

https://github.com/user-attachments/assets/67a40f08-2510-4c51-8de8-9dd97ad4ca36

---

## Qué hace

- **Revisa el mensaje al instante, en el celular.** Detecta sitios que imitan a instituciones chilenas (TGR, BancoEstado, Correos de Chile, TAG...), links con trucos (`@`, IP, letras de otros alfabetos) y mensajes que asustan con multas o cobros.
- **Descubre a dónde lleva un link acortado.** Si el mensaje trae un `bit.ly` o similar, el servidor averigua el destino real sin visitarlo.
- **Lo confirma con Google Safe Browsing.** Si Google ya conoce el sitio como peligroso, la app lo dice.
- **Explica el porqué en palabras simples.** Nada de "riesgo 87/100": dice qué tiene de raro el mensaje.
- **No deja abrir lo peligroso.** Los links peligrosos se bloquean; los sospechosos piden doble confirmación.
- **Permite reportar el sitio** a Anteverto y a Google con un toque.
- **Recibe mensajes desde "Compartir"** de WhatsApp, SMS, correo o el navegador.
- **Puede ser el navegador predeterminado:** cada link que se toca pasa primero por Anteverto. Los sitios oficiales se abren al tiro en Chrome; el resto muestra el resultado antes.
- **Guarda un historial** de lo revisado, solo en el celular.

## Cómo funciona

```
Mensaje (SMS, WhatsApp, correo)
        │
        ▼
App Android ──► 1. Revisión en el celular (sin internet, inmediata)
        │
        │  solo las URLs limpias, nunca el mensaje
        ▼
Backend Spring Boot ──► 2. Expande links acortados (bit.ly, TinyURL...)
        │             └─► 3. Consulta Google Safe Browsing
        ▼
Resultado combinado: lo que se encuentre en línea solo puede SUBIR el riesgo, nunca bajarlo.
```

## Seguridad y privacidad

La app trabaja con datos delicados (los mensajes de las personas), así que la seguridad va desde el diseño:

**Privacidad (Ley 19.628 y Ley 21.719)**
- El mensaje **nunca sale del celular**. Al servidor solo llegan las URLs, sin `?parámetros` ni `#fragmento` (ahí suelen ir RUT o tokens).
- Los sitios oficiales no se envían: ya se sabe que son seguros.
- Los reportes guardan **solo el dominio** (ej. `tgrcl.cc`). Nunca la IP, el teléfono ni el mensaje.
- No hay cuentas de usuario: no se guarda nada que identifique a una persona.

**Backend (OWASP Top 10 / API Security)**
- Validación estricta de toda URL (solo `http`/`https`, sin usuario ni contraseña, largo máximo).
- **Protección contra SSRF**: al expandir links acortados, el servidor solo se conecta a acortadores conocidos y nunca visita el destino.
- Límite de consultas por IP y global (`429 Too Many Requests`), cuerpo máximo de 4 KB. Detrás del proxy de Render se usa la IP que agrega Cloudflare al final de `X-Forwarded-For`, así que inventar el encabezado no sirve para saltarse el límite (probado en producción).
- Cabeceras de seguridad: `Content-Security-Policy`, `X-Frame-Options`, `Referrer-Policy`, `X-Content-Type-Options`, `Strict-Transport-Security`, `Cache-Control: no-store`.
- Errores sin detalles internos. Consultas SQL con parámetros.
- Claves solo en variables de entorno o `.env` (nunca en el código).

**App**
- Solo HTTPS en la versión final (`network_security_config`).
- Sin permiso de red local: en desarrollo se usa `adb reverse` (ver más abajo).
- Lo pegado o compartido se trata como texto no confiable (límite de 5.000 caracteres contra ReDoS).
- Los links nunca se abren solos.

**Repositorio (DevSecOps)**
- Cada PR pasa por pruebas de la app y del backend, **CodeQL** y **revisión de dependencias vulnerables**. Ninguno puede entrar a `main` sin pasar todo.
- **Dependabot** propone actualizaciones cada semana; las correcciones pequeñas se aprueban solas si pasan todas las pruebas.
- Secret scanning y push protection activados.

## Tecnologías

| Parte | Tecnologías |
|---|---|
| App | Kotlin · Jetpack Compose · Material 3 · Room · Retrofit · MVVM |
| Backend | Java 21 · Spring Boot 4 · Spring Data JPA · Flyway |
| Base de datos | PostgreSQL (Docker en desarrollo, Neon en producción) |
| Servidor | Render (Docker, detrás de Cloudflare) |
| Servicios | Google Safe Browsing API v5 |
| Pruebas | JUnit · Mockito · Testcontainers |
| CI/CD | GitHub Actions · CodeQL · Dependabot · Dependency Review |

## Estructura

```
anteverto/
├── app/                 App Android
│   └── src/main/java/cl/anteverto/app/
│       ├── analisis/    Motor de análisis local (reglas, lista blanca, imitaciones)
│       ├── seguridad/   Qué se puede abrir y qué se puede reportar
│       ├── remoto/      Conexión con el backend
│       ├── datos/       Historial (Room)
│       └── ui/          Pantallas (Compose)
├── backend/             API Spring Boot
│   ├── docker-compose.yml
│   └── src/main/java/cl/anteverto/backend/
│       ├── analisis/    POST /api/v1/analizar
│       ├── reportes/    POST /api/v1/reportes
│       ├── fuentes/     Google Safe Browsing
│       ├── red/         Expansión segura de links acortados
│       ├── limite/      Límite de consultas y cabeceras
│       └── seguridad/   Validación de URLs y errores
├── docs/                Sitio web (GitHub Pages)
├── PRIVACIDAD.md        Política de privacidad
└── .github/             Pruebas, CodeQL, revisión de dependencias y Dependabot
```

## Cómo correrlo en tu PC

### Requisitos

- Android Studio **2026.2.3** o superior (para AGP 9.5)
- JDK **21**
- Docker Desktop
- Una clave de Google Safe Browsing (gratis para uso no comercial)

### 1. Base de datos

En la carpeta `backend`, crea un archivo `.env` con una contraseña larga y al azar:

```
DB_PASSWORD=una-clave-larga-y-al-azar
```

> `.env` está en el `.gitignore`: nunca se sube a GitHub.

Levanta PostgreSQL:

```bash
cd backend
docker compose up -d
```

El puerto queda solo en `127.0.0.1`: nadie de tu red puede conectarse.

### 2. Backend

Define la variable de entorno `SAFE_BROWSING_API_KEY` con tu clave (en IntelliJ: *Run → Edit Configurations → Environment variables*) y ejecuta `BackendApplication`. Al iniciar, Flyway crea las tablas.

Prueba rápida:

```bash
curl -X POST http://localhost:8080/api/v1/analizar \
  -H "Content-Type: application/json" \
  -d '{"url":"https://www.sii.cl"}'
```

### 3. App

Abre el proyecto en Android Studio y ejecuta la app en un emulador. Luego conecta el emulador con el backend:

```bash
adb reverse tcp:8080 tcp:8080
```

> **¿Por qué `adb reverse` y no `10.0.2.2`?** Desde Android 17, las apps necesitan el permiso de red local para hablar con otros equipos de la red. Anteverto no lo pide (principio de mínimo privilegio), así que en desarrollo la app usa `127.0.0.1:8080` y `adb reverse` redirige ese puerto al de tu PC. Hay que repetir el comando cada vez que se reinicia el emulador.

### Pruebas

```bash
./gradlew testDebugUnitTest          # app
cd backend && ./mvnw test            # backend (necesita Docker abierto)
```

## Estado

- ✅ Análisis local, Google Safe Browsing, expansión de links acortados
- ✅ Reportes, historial, recibir desde "Compartir"
- ✅ Pipeline de seguridad (CodeQL, Dependabot, revisión de dependencias)
- ✅ Versión release firmada y optimizada con R8 (la llave nunca está en el repo)
- ✅ [Política de privacidad](PRIVACIDAD.md)
- ✅ [Sitio web de prevención de estafas](https://amaturanaa.github.io/anteverto/)
- ✅ Servidor publicado en Internet (Render + Neon), con el límite de consultas probado contra IPs falsificadas
- 🔜 Pruebas con personas mayores

## Autor

**Alejandro Maturana** · Estudiante de Ingeniería en Informática, DuocUC
GitHub: [@amaturanaa](https://github.com/amaturanaa)

---

© 2026 Alejandro Maturana. Todos los derechos reservados.