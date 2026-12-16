# Changelog — Artemis TV

> **Última release:** [v1.0.9-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.9-TV)
> (2026-12-16, versionCode 10).
> **Release anterior:** v1.0.8-TV (2026-12-08).
> La validación de vídeo HEVC previa corresponde a 1.0.2-TV y queda cerrar la
> checklist de entrada (confirmación de HEVC, touchpad, mando PS5/DualSense,
> 4K real y audio). Ver `MEMORIA_ARTEMIS_TV.md`.

## 1.0.9-TV (versionCode 10) — 2026-12-16

- Recarga las carátulas al regresar de una sesión y al reconectar el host.
- Conserva las tarjetas en caché mientras el host está desconectado.
- Cancela las tareas descartadas y protege la caché ante descargas incompletas.
- Agrupa las actualizaciones de la cuadrícula por ID.
- 79 pruebas aprobadas, incluidas tres pruebas nuevas de caché.

## 1.0.8-TV (versionCode 9) — 2026-12-08

- **Anuncio del mando al conectar el stream:** el cliente envía la llegada de
  todos los mandos conectados en `connectionStarted()` y al reconectar, en
  lugar de esperar al primer botón/joystick. RetroBat / EmulationStation y
  otros frontends detectan el mando virtual desde el arranque.
- Los mandos del driver USB se anuncian en `deviceAdded()`.
- APKs regeneradas y firmadas con la misma clave.

## 1.0.7-TV (versionCode 8) — 2026-12-06

> Release de rediseño de la interfaz de PC. No cambia el motor de streaming ni
> el menú en juego. Ver `MEMORIA_ARTEMIS_TV.md`, sección 3.11.

### Cambiado

- **Fila de acciones única** en `PcView`: Añadir PC (principal), Ajustes,
  Perfiles y Salir. El menú de la barra superior queda solo con Buscar; se
  eliminan Añadir PC, Ajustes, Perfiles y Ayuda duplicados.
- **Ayuda** se mueve a la pantalla vacía («Ver guía de configuración») y a
  **Ajustes → Ayuda**.
- **Panel del PC por secciones**: Encender, Emparejar, Sesión, Equipo, Energía
  y Gestión, con iconos, subtítulos y estado `En línea · Sin emparejar` /
  `En línea · En sesión`.
- **Energía** pasa a un submenú con **todos los comandos `ServerCommand` de
  Apollo**, no solo tres palabras clave. Solo aparece en PCs en línea,
  emparejados y con dirección activa.
- `TvActionDialog` admite iconos, subtítulos, estilos normal/primario/peligro y
  cabeceras de sección no seleccionables.
- `AppView` mantiene Perfiles y Ajustes en la fila; el menú de barra queda solo
  con Buscar y Atrás.
- Cadenas nuevas en los **10 idiomas TV** (27 claves) y en inglés/español.

### Corregido

- **Cancelar apagado** ya no se confunde con **Apagar**: `HostCommand`
  clasifica cada comando y conserva el índice original de Apollo.
- **Apagar pantalla** y comandos similares se tratan como comandos
  personalizados, no como apagado del PC.
- Se añade **Desemparejar** al panel del PC (antes no se ofrecía).
- Confirmaciones TV con botones de 48 dp, foco visible y **foco inicial en
  Cancelar**.
- Los diálogos TV limitan su altura al 84 % de la pantalla para respetar el
  área segura; la cabecera de la primera sección queda visible.
- El arranque muestra un indicador mientras consulta OpenGL y entra a la UI a
  los 2,5 s si el dispositivo no entrega `onSurfaceCreated`, evitando una
  pantalla negra.

### Gates

- `testNonRoot_gameDebugUnitTest`: **76 tests, 0 fallos** (7 nuevos de
  `HostCommandTest`).
- `lintNonRoot_gameDebug`: **0 errores**, 396 warnings.
- `assembleNonRoot_gameDebug` y `assembleNonRoot_gameRelease`: **BUILD
  SUCCESSFUL**, R8 y `lintVital` correctos.
- Las cuatro variantes se regeneraron con `versionCode 8`; firmas v1/v2
  verificadas con el certificado de Artemis 2026.

### APK

| Archivo | Uso | Tamaño | SHA-256 |
|---|---|---:|---|
| `artemis-tv.apk` | ARM64, Leanback obligatorio | 40.514.530 B | `33A7523735D1F00BDCEE784A3EC1368CF5179F123686FDC93B29B3B71D3D2ED8` |
| `artemis-tv-universal.apk` | Todas las ABIs, Leanback opcional | 104.327.695 B | `4F9E574AD91D3EB35A4C4E26844BB009D7486F0B4A03790F82F2E71F4E7680C8` |
| `artemis-tv-armeabi-v7a.apk` | ARMv7, Leanback opcional | 37.716.861 B | `70E7C40263E3AA2178703077E952C90CDA84506357C38FE8A283B2BE4E050774` |
| `artemis-tv-debug.apk` | Debug ARM64, solo pruebas | 53.586.873 B | `81EE80709E88626F398899CD4C37EEFF4F87E6686DA15C37B3440DFE1AD97E25` |

### Validación

- Emulador **Google TV API 36 x86_64 (`tv_1080p`)**: fila única, panel del PC
  con secciones, menú de energía con iconos y desplazamiento, confirmación con
  foco en Cancelar y APK universal de release arrancado sin errores.
- Pendiente: validar en la TV física con mando real y un host Apollo
  emparejado, además del resto de la checklist 5.2.

## 1.0.6-TV (versionCode 7) — 2026-12-04

### Añadido

- **Recepción de `0x5503`:** el JNI de `moonlight-core` ahora registra
  `setAdaptiveTriggers` y lo entrega a Java. Antes `FakeCallbacks.c` lo
  sustituía por una función vacía, por lo que el paquete del host se perdía sin
  traza.
- **Salida Bluetooth experimental:** `DualSenseBluetoothTriggerSender` envía el
  reporte `0x31` de 78 bytes (secuencia, tag `0x10`, bloques de gatillo y CRC-32
  con semilla `0xA2`) mediante `BluetoothHidHost.sendData` y `HiddenApiBypass`.
  Solo se usan los modos documentados del firmware; los modos desconocidos o de
  depuración se convierten en "off" para no dejar un gatillo bloqueado.
- **Permiso Nearby devices:** se solicita `BLUETOOTH_CONNECT` en Android 12+ la
  primera vez que llega un efecto adaptativo. Sin permiso o sin HID disponible,
  se vuelve a la ruta normal y se avisa una sola vez.
- **Aviso único:** al recibir un efecto adaptativo sin una ruta de salida
  disponible, la app explica que hay que emparejar por Bluetooth, conceder el
  permiso o usar USB/Artemis PC.

### Corregido

- **Rumble residual:** al recibir amplitud cero, los canales de
  `VibratorManager` se cancelan explícitamente. Antes se omitían del nuevo
  `ParallelCombination`, pero el `oneShot` de 60 s anterior seguía activo.
  Esto complementa la corrección del host que ya reenvía los reportes de parada
  de rumble.

### Limitación conocida

- **Gatillos resistivos en Android TV:** la ruta Bluetooth usa una API oculta de
  Android. Es experimental, requiere Android 12+, el permiso Nearby devices y
  puede cambiar con una actualización del sistema o del firmware. La ruta
  estable sigue siendo USB directo (driver HID propio, pendiente) o Artemis PC.
  La identidad del mando virtual y el perfil PS5 del host no cambian.

### Gates

- `testNonRoot_gameDebugUnitTest`: **69 tests, 0 fallos**, incluidos 6 tests del
  reporte BT DualSense (layout, CRC, secuencia y flags).
- `lintNonRoot_gameDebug`: **0 errores**, 388 warnings.
- `assembleNonRoot_gameDebug` y `assembleNonRoot_gameRelease`: **BUILD
  SUCCESSFUL**, R8 y `lintVital` correctos.
- Las cuatro variantes se regeneraron y verificaron con `versionCode 7`;
  `artemis-tv.apk` (arm64): SHA-256
  `1BCE465780EB0DF9605FD238382BAEB2C719B81A417EAAA8DEC8C2BD464D195F`.

## 1.0.5-TV (versionCode 6) — 2026-12-04

> Release de UI/foco, área segura del stream y traducciones. Ver
> [`REVISION_2026-12-04.md`](REVISION_2026-12-04.md) y
> [`TRANSLATIONS.md`](TRANSLATIONS.md).

### Corregido

- **Doble selección:** el `listSelector` de las parrillas era una forma
  estática y seguía pintándose al enfocar Ajustes/Perfiles. Ahora usa
  `state_focused` y desaparece cuando la parrilla pierde el foco.
- **Overscan 4K:** el margen fijo de 24 dp era el 1,25 % de un panel 4K a
  320 dpi. Se usa un área segura del **5 % del panel físico** (mínimo 24 dp),
  combinada con los insets de sistema/cutout.
- **Dimensiones TV:** los tamaños de 10 pies estaban en `values-sw600dp`, que
  no aplica en TVs 16:9 (540 dp de smallest width). Se añadió
  `values-television/dimens.xml`.
- **Navegación D-pad:** ARRIBA desde una fila intermedia ya no salta a la fila
  de acciones; la parrilla de apps usa `TvGridView`.
- **Perfiles:** el estado activo se consulta al hacer clic, evitando
  activar/desactivar el perfil equivocado con filas recicladas.
- **Pantallas auxiliares:** `HelpActivity` y `DebugInfoActivity` reciben el
  área segura TV; `applyStatusBarPadding` ya no duplica insets ni borra el
  padding de la parrilla.
- **Pantalla de streaming:** nueva opción **Área segura de TV (0–5 %)** en
  Ajustes → Vídeo y en el menú del juego. Reduce el vídeo con un borde negro
  centrado para compensar el overscan HDMI sin deformar la relación de
  aspecto. En TV vale 2 % por defecto; se puede calibrar en vivo con el mando
  y se guarda para la siguiente sesión.

### Textos e idiomas

- **Codificación reparada:** 27 archivos `values-*/strings.xml` tenían doble
  codificación UTF-8 (`gelÃ¶scht`, `ÐŸ...`, `æ–‡...`). Se corrigieron y se
  verificaron alemán, francés, ruso y chino en el emulador.
- **Bloque TV traducido** al español, francés, alemán, italiano, portugués de
  Brasil, ruso, chino simplificado, japonés, coreano y chino tradicional:
  navegación, perfiles, energía remota, acciones de apps, área segura y menú
  del juego.
- Añadidos **búlgaro, polaco y turco** a `locales_config.xml` y al selector de
  idioma.
- **Textos ingleses corregidos:** `PIN`, concordancia de `resolution`,
  `client-side`, `Select New Profile`, `Back: return` y una `s` suelta dentro
  de `<resources>`.
- Cobertura detallada y pendientes en [`TRANSLATIONS.md`](TRANSLATIONS.md).

### Validación

- 63 tests, 0 fallos (7 nuevos de área segura y margen de stream).
- Lint: 0 errores, 387 warnings.
- Debug y release (R8 + `lintVital`) correctos.
- Verificado en emulador Google TV API 36 `tv_1080p` (1920×1080, 320 dpi).

## 1.0.4-TV (versionCode 5) — 2026-12-02

> Release de soporte sobre 1.0.3-TV. No cambia el motor de streaming ni el
> workaround Amlogic HEVC. Añade el acceso a Buy Me a Coffee y regenera todas
> las variantes con la misma versión.

### Añadido

- Acción **Apoyar** en el menú de `PcView` y preferencia **Apoyar el proyecto**
  en Ajustes → MISC → Advanced; ambas abren
  <https://buymeacoffee.com/leonidas10009>.
- Botón de financiación en GitHub (`.github/FUNDING.yml`) y badge en README.
- Traducciones de las nuevas cadenas en español, ruso, chino simplificado y
  chino tradicional. El resto de idiomas usa el texto en inglés.

### Validación

- 56 pruebas unitarias, 0 fallos.
- Lint con 0 errores; R8 y `lintVital` correctos.
- APKs firmados regenerados: arm64, universal, armeabi-v7a y debug.
- Probado en emulador **Google TV API 36 x86_64**: arranque de 1.0.4-TV,
  acción **Support** en el menú y carga de la página de Buy Me a Coffee en el
  WebView; la preferencia aparece en Ajustes → MISC → Advanced.
- Pendiente: instalar 1.0.4-TV en la TV física y cerrar la checklist 5.2.

## 1.0.3-TV (versionCode 4) — 2026-11-29

> Release de hardening estructural sobre 1.0.2-TV. Incluye los APKs firmados
> arm64, universal y 32 bits, además del debug. 1.0.3-TV se instaló y funcionó
> con normalidad en el Xiaomi TV Box S 2.ª gen en una primera comprobación; la
> validación de vídeo HEVC previa corresponde a 1.0.2-TV y queda cerrar la
> checklist de entrada.

### Corregido

- **Tests:** el suite vuelve a compilar y ejecutarse (56 pruebas). Se
  actualizaron las referencias al rediseño TV (`addProfileButton`,
  `tvProfilesButton`) y se añadieron pruebas de preferencias corruptas,
  `forceTightThresholds`, compatibilidad de la clave JoyCon y validación de
  `PosterContentProvider`.
- **Lint:** 0 errores (antes 2). Se añadieron `CAPTURE_KEYBOARD` y
  `POST_NOTIFICATIONS`; la captura de teclado y la notificación de pantalla
  secundaria están protegidas con comprobaciones de permiso.
- **Cancelación de conexión:** `connecting` ahora se activa antes de
  `NvConnection.start()`; `stopConnection()` funciona durante el spinner y
  `onDestroy()` actúa como red de seguridad. `NvConnection` ya no libera un
  semáforo que no adquirió.
- **Frame pacing:** se respeta la selección del usuario; se eliminó el
  override que forzaba `BALANCED`.
- **Ajustes muertos:** `forceTightThresholds` y `joyconfix` leen las claves
  correctas; la opción de umbral estricto se aplica de verdad en el decoder.
- **Ciclo de vida:** `PcView`/`AppView` desbinden con un flag independiente,
  `waitForReady()` tiene timeout, `PcView.completeOnCreate()` es idempotente y
  `AppView` no lanza pollers duplicados.
- **Vídeo:** el mapa de latencias del decoder usa `ConcurrentHashMap` y está
  acotado; el watchdog C2 solo se aplica a decoders C2; el pacing usa el
  display de la Activity (pantalla secundaria incluida).
- **3D:** el fallback GPU→NNAPI→CPU ya no lanza NPE si falla la creación del
  delegate.
- **Datos:** guardado atómico de perfiles, floats de perfil tolerantes a
  `Double` de Gson, `PosterContentProvider` valida UUID/appId y rutas.
- **TV:** botones enfocables de Guardar/Renombrar/Cancelar en perfiles y fila
  de acciones en la lista de apps; preferencia PiP oculta en TV.
- **Diálogos y menú:** `Dialog.closeDialogs(Activity)` cierra solo los diálogos
  de la Activity que los abrió; el menú de juego deja de esperar el foco
  indefinidamente (timeout de 1,5 s).
- **Pantalla secundaria:** `ExternalDisplayControlActivity` no reintenta tras
  `finish()`, cancela el handler y la notificación en `onDestroy()`, y oculta
  el menú de juego.
- **Servicios y red:** `ShortcutTrampoline` y `AddComputerManually` desbinden
  solo si el `bindService()` tuvo éxito; el sondeo de equipos offline usa
  backoff exponencial (1,5 s → 30 s).
- **Internacionalización y UI:** comparaciones y formatos con `Locale.ROOT`,
  layouts con `start/end`, tamaños de texto mínimos de 11sp y typos corregidos.
- **Build:** debug sin R8, dependencias no usadas retiradas, release falla si
  no hay keystore (override `-PallowUnsignedRelease` solo para pruebas),
  workflow de CI para test/lint/assemble.
- **Legal:** índice de componentes de terceros en `THIRD_PARTY_NOTICES.md`.

### Validación

- **2026-11-29 — Xiaomi TV Box S 2.ª gen:** 1.0.3-TV instalada y funcionando
  con normalidad en la primera comprobación. Pendiente confirmar HEVC de forma
  específica y cerrar touchpad, PS5/DualSense, 4K real y audio.

### Notas

- `allowBackup` pasa a `false` para no incluir `client.key`, `uniqueid` ni la
  base de PCs en copias de seguridad.
- Los APKs de `Release/` se regeneraron y firmaron para 1.0.3-TV, con
  `versionCode` 4 y SHA-256 nuevos.
- Ver `AUDITORIA_ESTRUCTURAL_2026-11-29.md` para el detalle y la priorización.

---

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
