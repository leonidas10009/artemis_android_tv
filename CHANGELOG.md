# Changelog — Artemis TV

> **Última release:** [v1.0.2-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.2-TV)
> (2026-11-29).
> **Estado:** publicada y **validada en vídeo** en el Xiaomi TV Box S 2.ª gen
> (2026-11-29). Pendientes: touchpad, mando PS5/DualSense y resto de la
> checklist de `MEMORIA_ARTEMIS_TV.md`.

## 1.0.2-TV (versionCode 3) — 2026-11-29

### Corregido

- **Pantalla negra al iniciar el stream en decoders Amlogic HEVC.** El decoder
  `c2.amlogic.hevc.decoder` se quedaba sin emitir frames cuando MediaCodec
  activaba el modo low-latency. Ahora Artemis TV mantiene la prioridad en
  tiempo real pero **omite las extensiones low-latency** de HEVC en Amlogic.
  Afecta a Xiaomi TV Box S 2.ª gen (S905X4), Xiaomi TV Stick, Onn 4K y
  Chromecast 4K. El arreglo mantiene RFI activo y no toca H.264.
- El log del cliente muestra `Skipping HEVC low-latency options on Amlogic
  decoder` cuando se aplica el modo seguro.

### Notas

- Si tu TV/box sigue en negro, selecciona **Prefer H.264** en Change codec
  settings; H.264 no usa esta ruta.
- Las variantes de APK no cambian: universal, armeabi-v7a y arm64.

### Validación

- **2026-11-29 — Xiaomi TV Box S 2.ª gen (MDZ-28-AA, S905X4)**, 1.0.2-TV
  `artemis-tv-universal.apk`: vídeo **HEVC fluido**. El workaround Amlogic
  queda confirmado para vídeo.
- **Pendiente:** touchpad y mando PS5/DualSense (problemas de uso), 4K real,
  audio y checklist 5.2.

---

## 1.0.1-TV (versionCode 2) — 2026-11-29

### Corregido

- **Long-press OK:** el menú de acciones se abre al **soltar** OK, no mientras
  se mantiene. Ya no se activa sola la primera opción; se puede bajar con el
  D-pad y elegir otra.
- **Cerrar la app:** nuevo botón **Salir** en la fila de acciones de PCs.
  Cierra la actividad raíz con `finishAffinity()` y vuelve al launcher.
- **Navegación ARRIBA:** `TvGridView` enfoca Add PC desde la primera fila y
  evita que `updateInitialFocus()` devuelva el foco a la parrilla.

### Añadido

- Variantes de instalación:
  - `artemis-tv.apk` (arm64, Leanback obligatorio)
  - `artemis-tv-universal.apk` (todas las ABIs, Leanback no obligatorio)
  - `artemis-tv-armeabi-v7a.apk` (32 bits, Leanback no obligatorio)

### Notas

- Xiaomi TV Box S 2.ª gen: usar la variante de 32 bits o la universal.
- En 1.0.1 el workaround recomendado era **Prefer H.264**; la causa se corrige
  en **1.0.2-TV** con el workaround de HEVC Amlogic.

---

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
