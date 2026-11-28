# Changelog — Artemis TV

## 1.0.0-TV (versionCode 1) — 2026-11-28

Primera edición dedicada a Android TV.

### Añadido

- Proyecto independiente `artemis_android_tv`.
- Manifiesto TV-only (`android.software.leanback required=true`).
- Banner **ARTEMIS TV** 320×180 y 640×360.
- Fila de acciones en `PcView`: Añadir PC, Ajustes, Perfiles, Ayuda.
- Foco visible en tarjetas, toolbar, botones y diálogos.
- Diálogos de acciones TV para PCs y apps.
- Long-press de OK / Menú / Y para abrir acciones.
- Pantalla de perfiles con **Nuevo perfil** y filas TV.
- Acción **Añadir al inicio de Android TV**.
- Hint bar con controles de mando.
- Corrección de OK/Select por HDMI-CEC.
- Overscan de 24 dp.
- Resolución por defecto 1080p60.
- **Lista de apps tolerante a latencia:** read timeout de `/applist` a 20 s,
  aviso a los 30 s con **Reintentar / Atrás**.
- **Gamepad en UI:** A activa, B vuelve; long-press OK sin clic fantasma.
- **Diálogos de preferencias:** A/B instalados también en ventanas de
  `ListPreference`/`SeekBarPreference`.
- **Navegación ARRIBA:** validada en el AVD Google TV: desde la primera fila
  enfoca **Add PC**; ABAJO vuelve a la parrilla. Pendiente TV física.
- **Seguridad de ratón en TV:** “Use local mouse cursor” activo por defecto
  para no capturar el puntero del host; recomendaciones de cierre de sesión y
  límites de 4K documentados.
- **Touchpad PS5:** mapeo directo `SOURCE_TOUCHPAD` → ratón cuando el touchpad
  no pasa por captura de puntero (pendiente de validar con DualSense físico).
- **Compatibilidad de instalación:** variantes `universal` (todas las ABIs) y
  `armeabi-v7a` (32 bits), ambas con Leanback no obligatorio. El APK estándar
  sigue siendo arm64 TV-only.

### Cambiado

- `applicationId` a `com.leonidas10009.artemis2026.tv`.
- Label a **Artemis TV**.
- Eliminado el flavor `root` de esta edición.
- Bottom sheets reemplazados por `AlertDialog` enfocables.
- Menú en juego sin opciones táctiles en TV.
- PiP desactivado en TV.
- Exportación de APKs a `Release\artemis-tv.apk` y
  `Release\artemis-tv-debug.apk`.

### Eliminado

- `POST_NOTIFICATIONS`.
- FAB de perfiles.
- Fuentes y manifests de los flavors `root`/`game`.
- Metadatos de tienda de la app móvil (`fastlane`, `store-assets`).

### Pendiente

- Prueba completa en TV física/emulador TV (ver
  `MEMORIA_ARTEMIS_TV.md`, checklist 5.2).

---

## Base

La base móvil Artemis 2026 1.0.3 se documenta en
`CHANGELOG_ARTEMIS_BASE.md` y `MEMORIA_ARTEMIS.md`.
