<p align="center">
  <img src="docs/logo.png" alt="Mis Tareas" width="140">
</p>

<h1 align="center">Mis Tareas para escritorio</h1>

<p align="center">
  Listas y tareas sencillas para Windows, macOS y Linux, sincronizadas con Nextcloud Tasks (CalDAV) o archivos Markdown en tu propio servidor WebDAV.
</p>

<p align="center">
  <a href="LICENSE"><img alt="Licencia: GPL v3" src="https://img.shields.io/badge/licencia-GPLv3-blue.svg"></a>
  <a href="https://github.com/MisApps-labs/mis_tareas_desktop/actions/workflows/desktop.yml"><img alt="CI" src="https://github.com/MisApps-labs/mis_tareas_desktop/actions/workflows/desktop.yml/badge.svg"></a>
  <img alt="Windows · macOS · Linux" src="https://img.shields.io/badge/Windows%20%C2%B7%20macOS%20%C2%B7%20Linux-escritorio-B8501A.svg">
</p>

---

Es la versión de escritorio de [Mis Tareas para Android](https://github.com/MisApps-labs/mis_tareas). Comparten el mismo modelo de datos y los mismos motores de sincronización (CalDAV `VTODO` y WebDAV Markdown compatible con Obsidian Tasks), para que tus listas, subtareas, etiquetas, repeticiones y recordatorios estén siempre al día entre móvil y ordenador.

## Capturas de pantalla

| Vista «Hoy» con inspector de tarea | Lista de la compra por secciones |
|:---:|:---:|
| ![Vista Hoy con detalle de tarea](docs/screenshots/01-hoy-detalle.png) | ![Lista Compra agrupada por secciones](docs/screenshots/02-compra-secciones.png) |
| **Modo oscuro (subtareas, etiquetas y repetición)** | **Ajustes y sincronización con Nextcloud** |
| ![Modo oscuro con subtareas y etiquetas](docs/screenshots/03-modo-oscuro.png) | ![Ajustes de sincronización CalDAV y WebDAV](docs/screenshots/04-ajustes-nextcloud.png) |

## Características

- **Local primero**: funciona sin conexión y sin cuenta. La sincronización es opcional.
- **Interfaz de escritorio adaptativa**: barra lateral con búsqueda global, vistas «Hoy» e «Importantes» y listas; panel central con tareas y barra de entrada rápida; inspector lateral derecho para editar todos los detalles de una tarea sin ventanas emergentes. En ventanas estrechas cambia automáticamente a modo de una columna.
- **Entrada rápida e inteligente**: escribe y pulsa `Intro` (`Mayús+Intro` para salto de línea, pegar varias líneas crea una tarea por línea). Entiende fechas, horas, repeticiones, etiquetas y prioridad (`!`) en los 5 idiomas.
- **Subtareas**, **etiquetas**, **repeticiones** (`RRULE` / `🔁`) y **fecha límite con hora**.
- **Compra por secciones del súper**: agrupa productos automáticamente en los 5 idiomas y aprende si cambias un producto de sección.
- **Recordatorios y resumen diario**: notificaciones nativas del sistema (Notification Center en macOS, `notify-send` en Linux, bandeja del sistema en Windows).
- **Listas compartidas (Nextcloud Tasks)**: busca usuarios o grupos, elige permisos de edición o solo lectura, y sincroniza cada minuto mientras la app está abierta.
- **Menús y atajos de teclado** (Ctrl en Windows/Linux, Cmd en macOS):

  | Atajo | Acción |
  |-------|--------|
  | Ctrl/Cmd + N | Nueva tarea |
  | Ctrl/Cmd + Mayús + N | Nueva lista |
  | Ctrl/Cmd + Mayús + V | Pegar tareas desde el portapapeles |
  | Ctrl/Cmd + R | Sincronizar ahora |
  | Ctrl/Cmd + F | Buscar tareas |
  | Ctrl/Cmd + 1 / 2 | Hoy / Importantes |
  | Ctrl/Cmd + , | Ajustes |
  | Ctrl/Cmd + Q | Salir |
  | Esc | Volver / cerrar detalle |

- **Tema claro, oscuro o del sistema** con opción de **negro puro (AMOLED)**.
- **5 idiomas**: español, inglés, francés, alemán e italiano.
- **Aviso de actualizaciones** (opcional) consultando solo la API pública de GitHub Releases.

## Instalación

Descarga el instalador de tu sistema desde la página de [Releases](https://github.com/MisApps-labs/mis_tareas_desktop/releases):

| Sistema | Fichero | Notas |
|---------|---------|-------|
| **Windows 10/11** | `.msi` o `.exe` | Instalación por usuario, sin permisos de administrador. |
| **macOS** | `.dmg` (`-arm64` Apple Silicon, `-x64` Intel) | Arrastra *Mis Tareas* a Aplicaciones. Mientras no esté firmada por Apple, la primera vez ábrela con **clic derecho → Abrir**. |
| **Linux** (Debian, Ubuntu…) | `.deb` | `sudo apt install ./mis-tareas_*.deb` |
| **Linux** (Fedora, openSUSE…) | `.rpm` | `sudo dnf install ./mis-tareas-*.rpm` |
| **Linux** (universal) | `.AppImage` | `chmod +x Mis-Tareas-*.AppImage && ./Mis-Tareas-*.AppImage` |

Los instaladores incluyen su propio entorno Java: no necesitas instalar nada adicional.

### Dónde se guardan los datos

| Sistema | Carpeta |
|---------|---------|
| Windows | `%APPDATA%\Mis Tareas` |
| macOS | `~/Library/Application Support/Mis Tareas` |
| Linux | `~/.local/share/mis-tareas` (o `$XDG_DATA_HOME/mis-tareas`) |

Se puede indicar otra carpeta con `MISTAREAS_DATA_DIR` o `-Dmistareas.dataDir=...`.

## Sincronización con Nextcloud

En **Ajustes → Sincronización** elige:

1. **Nextcloud Tasks (CalDAV)**: cada lista es un calendario de tareas (`VTODO`), compatible con Nextcloud Tasks, Thunderbird, Recordatorios de Apple y Tasks.org. Usa CTag, `sync-collection` (RFC 6578), ETags e `If-Match`, preservando intactas todas las propiedades creadas por otras apps.
2. **Archivos Markdown (WebDAV)**: cada lista es un fichero `.md` en la carpeta que elijas (por defecto `MisTareas`), compatible con Obsidian Tasks y con fusión tarea a tarea mediante `If-Match`.

En ambos casos crea una **contraseña de aplicación** en Nextcloud (*Ajustes personales → Seguridad → Dispositivos y sesiones*). Se guarda cifrada con AES-256-GCM usando el llavero del sistema.

## Compilar desde el código

Requisitos: JDK 21.

```bash
git clone https://github.com/MisApps-labs/mis_tareas_desktop.git
cd mis_tareas_desktop
./gradlew run                                # ejecuta la app
./gradlew :app:test                          # tests unitarios y de sincronización
./gradlew packageDistributionForCurrentOS    # instaladores para tu sistema
```

## Licencia

[GPL-3.0-or-later](LICENSE). © 2026 ferlagod.
