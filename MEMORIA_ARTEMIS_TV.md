# MEMORIA ARTEMIS TV 2026

> Documento de trabajo de la **edición Android TV** de Artemis 2026.
> Última actualización: **2026-12-16**.
> Proyecto: `E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv`
> Repositorio: <https://github.com/leonidas10009/artemis_android_tv>
> Versión en árbol: **Artemis TV 1.0.9-TV (versionCode 10)**
> Base: **Artemis 1.0.3** + **Moonlight v12.2** (`b48494c`).

---

## Actualización 1.0.9-TV

### APK firmados

- `artemis-tv.apk` — 40515308 B — SHA-256 `5DF994156C93C722DE4E65DF84E9981C6B65A401D46A407ED6B456DC5EB5C614`
- `artemis-tv-armeabi-v7a.apk` — 37717637 B — SHA-256 `994B2A964C5AACC7FB8AB80BD0E51AE63A5662C0E1764AA0DB6E09ECA41E7BD5`
- `artemis-tv-universal.apk` — 104328486 B — SHA-256 `C7E0C7DD23CBF894C1102EF82D76C25B39A5A973DB5D407CBC21F4EE307B77A9`

### Cambios

Se portan las correcciones de carátulas de la edición móvil. Al reanudar la
actividad se vuelven a enlazar las tarjetas visibles. Si el host queda fuera
de línea se mantiene la lista en caché y se actualiza al reconectar.
Las tareas descartadas se cancelan y las descargas se escriben en archivos
temporales antes de sustituir la caché. Las actualizaciones de la lista se
agrupan por ID. Se conservan el foco D-pad y el cierre de ejecutores de TV.

La suite nonRoot pasó con 79 pruebas, incluidas tres de caché. Lint completó con 0 errores y 395 advertencias. Queda pendiente
validar la reconexión en una TV física.

## 0. Resumen ejecutivo

- **Estado (2026-12-08):** **1.0.8-TV publicada** (tag `v1.0.8-TV`,
  versionCode 9), sobre la release **1.0.7-TV**. Anuncia todos los mandos al
  conectar el stream y al reconectar, y anuncia los mandos USB en
  `deviceAdded()`, para que RetroBat/EmulationStation detecten el pad virtual
  desde el arranque. La UI y el pipeline de vídeo no cambian respecto a
  1.0.7-TV.
- **Release publicada:** `v1.0.8-TV` (versionCode 9), tag `v1.0.8-TV`.
- **Release anterior:** `v1.0.7-TV` (release ID `471201259`, versionCode 8),
  con el rediseño de la interfaz de PC.
- **APK release:** `artemis-tv.apk` 1.0.8-TV (versionCode 9), 40.514.671 bytes,
  SHA-256
  `A283344B35CCDF081C5D6E6A44902642EBC161BFA877F4A90BAECAC3FE4A9492`.
  Los hashes de las variantes están en `Release\SHA256SUMS-1.0.8-TV.txt` y en
  la sección 4.8.
- **Release:** `Release\artemis-tv.apk` (arm64-v8a, firmado con la keystore
  de Artemis 2026).
- **Debug:** `Release\artemis-tv-debug.apk` (arm64-v8a, clave debug).
- **APK recomendado para el Mi Box:** `artemis-tv-universal.apk`; alternativa
  de 32 bits: `artemis-tv-armeabi-v7a.apk`. Las variantes están regeneradas con
  `versionCode 9`.
- **Paquete:** `com.leonidas10009.artemis2026.tv` (`...tv.debug` en debug).
- **Manifiesto:** TV-only (`android.software.leanback required=true`),
  landscape, banner propio, `CAPTURE_KEYBOARD` y `POST_NOTIFICATIONS`
  declarados y protegidos por comprobaciones de permiso.
- **UI:** foco D-pad, fila de acciones única (Añadir PC, Ajustes, Perfiles,
  Salir), panel del PC por secciones, submenú de energía, diálogos TV con
  iconos y confirmaciones, long-press OK, perfiles TV-first y menú en juego sin
  opciones táctiles. La Ayuda está en la pantalla vacía y en Ajustes.
- **Entrada:** OK/Select por HDMI-CEC remapeado a Enter; PiP desactivado en TV.
- **Defaults:** 1080p60 en instalaciones nuevas.
- **Vídeo:** workaround Amlogic HEVC low-latency introducido en 1.0.2-TV y
  validado con HEVC fluido en el Mi Box S 2.ª gen; 1.0.3-TV a 1.0.8-TV
  conservan el pipeline. Para otros boxes Amlogic que sigan en negro:
  **Ajustes → Change codec settings → Prefer H.264**.
- **Validación:** build release/debug correctos, R8/lintVital correctos,
  firma v1/v2 verificada y prueba funcional en **Google TV API 36 x86_64**
  (`tv_1080p`): pantalla principal de 1.0.7-TV, fila única, panel del PC con
  secciones, menú de energía y confirmación con foco en Cancelar; el APK
  universal de release arrancó sin errores. **Prueba física:** vídeo HEVC
  fluido en el Mi Box S 2.ª gen con 1.0.2-TV y primera comprobación correcta de
  1.0.3-TV. **Pendiente:** validar 1.0.7-TV en la TV física (foco del mando,
  panel y energía), touchpad, mando PS5/DualSense, 4K y audio (checklist 5.2).

### 0.1 Historial de releases

| Release | Fecha | Contenido |
|---|---|---|
| `v1.0.0-TV` | 2026-11-28 | Edición TV inicial: UI D-pad, diálogos, perfiles, CEC, 4K, touchpad PS5. |
| `v1.0.1-TV` | 2026-11-29 | Long-press OK al soltar, botón **Salir**, navegación ARRIBA. |
| `v1.0.2-TV` | 2026-11-29 | Workaround **Amlogic HEVC low-latency** (pantalla negra/diapositiva). |
| `v1.0.3-TV` | 2026-11-29 | Hardening estructural: gates, ciclo de vida, concurrencia, perfiles, TV, CI y release. |
| `v1.0.4-TV` | 2026-12-02 | Acceso **Apoyar** (Buy Me a Coffee) en menú y Ajustes; variantes regeneradas. |
| `v1.0.5-TV` | 2026-12-04 | Foco/selección, área segura 4K, margen de overscan del stream, codificación UTF-8 y traducciones TV a 10 idiomas. |
| `v1.0.6-TV` | 2026-12-04 | Gatillos adaptativos DualSense por Bluetooth (experimental) y hardening. |
| `v1.0.7-TV` | 2026-12-06 | Rediseño de la UI de PC: fila única, panel por secciones y menú de energía. |
| `v1.0.9-TV` | 2026-12-16 | Recarga de carátulas y optimización de la cuadrícula. |
| `v1.0.8-TV` | 2026-12-08 | Anuncio de todos los mandos al conectar/reconectar y de los mandos USB; detección por RetroBat/ES desde el arranque. |

**Última release:** <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.9-TV>
**Release anterior:** <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.8-TV>

> **Validación física (2026-11-29):** Xiaomi TV Box S 2.ª gen (MDZ-28-AA,
> S905X4) con **1.0.2-TV** y `artemis-tv-universal.apk`: vídeo **HEVC fluido**.
> **1.0.3-TV** se instaló y funcionó con normalidad en la misma TV (primera
> comprobación). El touchpad y el mando PS5/DualSense presentaron problemas de
> uso; quedan pendientes de diagnóstico y corrección.

---

## 1. Identidad y versiones

| Elemento | Valor |
|---|---|
| Producto | Artemis TV |
| Versión | **1.0.9-TV** |
| versionCode | **10** |
| Estado | **Publicada (2026-12-16)** |
| Paquete release | `com.leonidas10009.artemis2026.tv` |
| Paquete debug | `com.leonidas10009.artemis2026.tv.debug` |
| Label | **Artemis TV** |
| minSdk / targetSdk / compileSdk | 21 / 36 / 37 |
| NDK | 29.0.14206865 |
| Java | 17 |
| Gradle / AGP | 9.7.1 / 9.4.0 |
| Firma release | `artemis_V2026\keystore\artemis-release.jks` |
| Repositorio | <https://github.com/leonidas10009/artemis_android_tv> |

### 1.1 Firma verificada

- Certificado release: `CN=Artemis 2026, OU=Artemis, O=Leonidas10009,
  L=Madrid, ST=Madrid, C=ES`.
- SHA-256 del certificado:
  `b7b07afec618eabc7ca1985ac19026ebcfe7a7b380f3bc963d2d066931a9819c`.
- Esquemas: v1 y v2 verificados.
- Debug: `CN=Android Debug` (SHA-256
  `c4db76d6bf9440f12ddee1a98c5e2e088a8ceb437e381280b5b9529195cce937`).

> La app TV usa la misma clave que la app móvil, pero un `applicationId`
> distinto. Por eso se instala en paralelo y no comparte datos.

---

## 2. Diferencias con Artemis 2026 móvil

| Área | App móvil | Artemis TV |
|---|---|---|
| Manifiesto | Leanback opcional | Leanback **obligatorio** |
| Paquete | `...artemis2026` | `...artemis2026.tv` |
| Banner | Genérico | **ARTEMIS TV** |
| Navegación | Táctil + toolbars | **D-pad primero** |
| Acciones de PC/app | Bottom sheet táctil | **AlertDialog enfocable** |
| Long-press | Táctil | **Mantener OK / Menú / Y** |
| Perfiles | FAB | **Botón "Nuevo perfil"** |
| Menú en juego | Incluye OSC/táctil | **Sin opciones táctiles** |
| CEC OK | No llega al host | **Re-mapeado a Enter** |
| Resolución por defecto | 720p60 | **1080p60** |
| PiP | Opcional | **Desactivado** |
| Añadir al inicio TV | Atajo fijado | **Canal de Android TV** |

El motor de streaming es el mismo: no se tocaron
`MediaCodecDecoderRenderer`, `StreamContainer`, `MoonlightBridge`, JNI ni
`moonlight-common-c`.

---

## 3. Cambios realizados

### 3.1 Proyecto y manifiesto

- Nuevo proyecto Gradle autónomo en `artemis_android_tv`.
- `applicationId` `.tv`, label **Artemis TV**, versión `1.0.8-TV`.
- Un solo flavor `nonRoot_game`; se eliminó el flavor `root`.
- Exportación automática a `Release\artemis-tv.apk` y
  `Release\artemis-tv-debug.apk`.
- `AndroidManifest.xml`:
  - `android.software.leanback required="true"`.
  - `android.hardware.touchscreen required="false"`.
  - `screenOrientation="landscape"` en actividades de navegación.
  - `CAPTURE_KEYBOARD` y `POST_NOTIFICATIONS` declarados y protegidos por
    comprobaciones de permiso.
  - `supportsPictureInPicture="false"` en `Game`.
  - Banner TV propio.
- Banner 320×180 (xhdpi) y 640×360 (xxhdpi) con icono circular, texto
  **ARTEMIS TV** y subtítulo **ANDROID TV EDITION**.

### 3.2 Capa TV

| Archivo | Función |
|---|---|
| `utils/TvUiHelper.java` | Detección TV, long-press OK, Menú/Y |
| `utils/TvActionDialog.java` | Diálogo de acciones con lista enfocable |
| `drawable/tv_grid_selector.xml` | Borde ámbar de foco en tarjetas |
| `drawable/tv_toolbar_item_bg.xml` | Foco de iconos de toolbar |
| `drawable/tv_dialog_selector.xml` | Selección de fila en diálogos |
| `drawable/tv_card_focus_foreground.xml` | Foco de filas de perfiles |
| `layout/tv_dialog_item.xml` | Fila TV de 64 dp / 20 sp |
| `color/tv_button_*.xml` | Estados de los botones TV |

### 3.3 Pantallas

- `PcView`:
  - Fila de acciones única: Añadir PC, Ajustes, Perfiles, Salir. La Ayuda está
    en la pantalla vacía y en Ajustes.
  - Hint inferior: "OK abrir · Mantén OK menú del PC · Atrás salir".
  - Foco inicial en la primera tarjeta; si no hay PCs, en Añadir PC.
  - Panel del PC por secciones (despertar, emparejar, sesión, equipo, energía
    y gestión); la energía es un submenú con los comandos del host.
  - Perfiles accesibles desde la fila de acciones.
- `AppView`:
  - Hint inferior.
  - Foco en la parrilla.
  - Acciones de app en diálogo TV.
  - Acción **Añadir al inicio de Android TV**.
  - Perfil activo mostrado en el subtítulo de la toolbar.
- `ProfilesActivity`:
  - Cabecera con **Nuevo perfil**.
  - Filas de 76 dp, textos 20/14 sp, foco en radio/editar/borrar.
  - Sin FAB.
- `AddComputerManually`:
  - Layout TV-first, campo de 64 dp y texto 20 sp.
  - Pista de red local y ejemplo de IP.
- `GameMenu`:
  - En TV oculta OSC, botón flotante, teclado virtual, sensibilidad táctil,
    rotar y modo ratón.
  - Filas de diálogo TV.
- `Game`:
  - `DPAD_CENTER` de HDMI-CEC o remoto TV no-gamepad → `ENTER`.
  - PiP desactivado en TV.
- `ProfilesActivity`, `PcView`, `AppView`, `AddComputerManually`, `StreamSettings`:
  - `notifyNewRootView` / área segura del 5 % del panel (mínimo 24 dp),
    combinada con insets reales de sistema/cutout.
  - Tamaños TV en `values-television` (las TVs 16:9 de 1080p reportan 540 dp de
    smallest width, por lo que `values-sw600dp` no se aplica).
  - **Stream:** ajuste **Área segura de TV (0–5 %, 2 % por defecto en TV)** en
    Ajustes y en el menú del juego; aplica márgenes a `StreamContainer` para
    compensar el overscan HDMI sin deformar la relación de aspecto.
- `PreferenceConfiguration`:
  - `DEFAULT_RESOLUTION = "1920x1080"`.

### 3.4 Canales de TV

- `TvChannelHelper.createTvChannel()` y `addGameToChannel()` ahora devuelven
  `boolean` para saber si el lanzador aceptó la operación.
- `ShortcutHelper.addGameToTvChannel()` añade explícitamente una app al canal
  de inicio de Android TV.
- La acción muestra toast de éxito o aviso si el lanzador no lo soporta.

### 3.5 Lista de apps: causa del bloqueo y corrección

El síntoma "Refreshing apps…" indefinido no era un fallo de navegación TV:
era un **timeout de red del cliente**.

Evidencia recogida en el emulador Google TV:

```
https://192.168.18.3:47984/applist?... -> timeout
java.net.SocketTimeoutException: timeout
    at com.limelight.nvstream.http.NvHTTP.getAppListRaw(NvHTTP.java:785)
```

Comprobaciones en el host:

- `47984` está en `LISTENING` y acepta TCP/TLS.
- `47989` (poll HTTP) responde correctamente.
- `curl` contra `https://192.168.18.3:47984/` establece TLS, envía la
  petición y recibe `Connection was aborted` sin respuesta HTTP.
- El handler `/applist` de Apollo ejecuta `proc::refresh(...)` de forma
  **síncrona** antes de escribir la respuesta. Ese refresh puede esperar al
  driver de display virtual e intentar terminar apps; en este host supera
  los **7 s** de `NvHTTP.READ_TIMEOUT`.

Corrección aplicada en Artemis TV:

| Cambio | Detalle |
|---|---|
| `NvHTTP.APP_LIST_READ_TIMEOUT` | **20 s** solo para `/applist` |
| `httpClientAppList` | Cliente OkHttp dedicado |
| `AppView` | Aviso a los **30 s** con **Reintentar / Atrás** |
| `AppView` | El spinner se cierra y no deja la UI en bucle |

Resultado en Google TV API 36: la lista de apps **carga correctamente** con
el timeout de 20 s. Si el host tarda más, el usuario ve el aviso y puede
reintentar o volver, en lugar de quedarse bloqueado.

> Causa raíz del lado host: Apollo debería sacar `proc::refresh()` del hilo
> de respuesta de `/applist` o cachear la lista. Mientras tanto, el cliente
> tolera la latencia y ofrece recuperación.

### 3.6 Captura del ratón y seguridad TV

Durante las pruebas se produjo un bloqueo del puntero del host al iniciar una
sesión de **Desktop** desde el emulador Google TV:

- `Game` llama a `setInputGrabState(true)` al conectar, que a su vez llama a
  `inputCaptureProvider.enableCapture()`.
- En Android O+ se usa `AndroidNativePointerCaptureProvider`, que captura el
  puntero si hay un dispositivo compatible (ratón/touchpad).
- `enableMouseLocalCursor` estaba a `false` por defecto, así que el emulador
  (y un ratón físico conectado a la TV) podía quedar capturado.
- Al matar el emulador a mitad de sesión, la captura del host podía persistir
  hasta cerrar el proceso del emulador; Apollo también retuvo el modo de
  display hasta el timeout.

**Mitigación aplicada:** en la edición TV, `checkbox_mouse_local_cursor` vale
**true por defecto**. Esto mantiene el cursor local visible y evita
`requestPointerCapture()` al conectar. Para captura tipo FPS/escritorio, el
usuario puede desactivar “Use local mouse cursor” en Ajustes.

**Recomendación operativa:** cerrar siempre con **Back → Disconnect** o
**Quit Session** antes de cerrar/kill del emulador. No matar el proceso del
emulador mientras hay una sesión activa.

### 3.7 4K

El soporte de 4K es válido en una **TV 4K real** con decodificador hardware
HEVC/AV1 y red suficiente. El AVD usado para validar es `tv_1080p` y decodifica
por software: con 3840×2160, 80 Mbps y HEVC el emulador se desconecta por
“slow connection”, no por un fallo del cliente.

Ajustes recomendados en 4K:

| Ajuste | Valor inicial |
|---|---|
| Resolución | 3840×2160 (o la nativa del panel) |
| FPS | 60 (30 si hay stutter) |
| Bitrate | 40–60 Mbps (hasta 80 con Ethernet/gigabit) |
| Vídeo | HEVC o AV1 según decodificador de la TV |
| HDR | Desactivado para la primera prueba; activar después |
| Red | Ethernet o Wi-Fi 5 GHz estable |
| Frame pacing | Balanced/Latency |

El host Apollo mostró `Capture size: 1920x1080` en la prueba con el perfil
por defecto y `hevc_nvenc`; para 4K debe seleccionarse 4K en el cliente y el
host necesita un modo 4K60 estable. La resolución de la pantalla del host
puede cambiar al conectar si el cliente tiene “Optimize game settings”
activado y `dd_resolution_option`/`dd_refresh_rate_option` están en
`automatic`; es comportamiento esperado de Apollo.

### 3.8 Touchpad del DualSense como ratón

En la app Android normal el touchpad del PS5 podía no mover el cursor. La
edición TV no reimplementa el driver, pero se ha corregido el hueco detectado
en el camino de eventos compartido:

- Si Android expone el touchpad como `SOURCE_TOUCHPAD` y el cursor local está
  visible (sin captura de puntero), los eventos `ACTION_MOVE` podían acabar
  descartados por el filtro genérico de ratón.
- Ahora `Game.handleMotionEvent()` detecta `SOURCE_TOUCHPAD` con
  `gamepadTouchpadAsMouse` activo y envía posiciones absolutas directamente
  con `conn.sendMousePosition(...)`, sin depender de `requestPointerCapture()`.
- Los clics del touchpad siguen usando el flag `TOUCHPAD_FLAG` del mando y el
  camino de clic existente.

Requisito: activar **Ajustes → Gamepad → Always control mouse with touchpad**.
El stick como ratón sigue funcionando con “Mouse emulation via gamepad” y
manteniendo pulsado Options/Start.

> **Estado en el Mi Box (2026-11-29).** El vídeo HEVC ya funciona fluido con
> 1.0.2-TV. Sin embargo, el touchpad y el mando PS5/DualSense siguen dando
> problemas de uso. El mapeo `SOURCE_TOUCHPAD` está compilado, pero queda
> **pendiente de diagnóstico** con logcat/evdev y una prueba física dirigida
> (botones, ejes, gatillos, touchpad y conexión Bluetooth/USB).

### 3.9 Pantalla negra en HEVC con decoders Amlogic

Síntoma: al iniciar el stream, el host sigue emitiendo (`CLIENT CONNECTED`,
encoder activo, sin desconexión) pero el cliente se queda en negro o muestra
una diapositiva. Afecta a boxes Amlogic con Google TV, especialmente
**Xiaomi TV Box S 2.ª gen (S905X4, `jaws`)**, Xiaomi TV Stick, Onn 4K y
Chromecast 4K.

Causa: el decoder `c2.amlogic.hevc.decoder` deja de producir frames cuando
MediaCodec activa el modo low-latency (`vendor.low-latency.enable`). El
encoder del host puede seguir enviando HEVC sin errores, por eso el log de
Apollo no muestra el fallo.

Evidencia de la sesión del **2026-11-29 00:20** con el Mi Box:

- Apollo: `CLIENT CONNECTED` a las 00:20:38, encoder `hevc_nvenc` 8-bit,
  captura 1280x720@60, 10 Mbps, `rfi` activo.
- `CLIENT DISCONNECTED` a las 00:23:13: el host siguió emitiendo **2 min 35 s**
  mientras el cliente estaba en negro. No fue un corte de red ni del host.
- El `yuv444` 10-bit que aparece antes en el log era la **prueba de encoders**
  de Apollo, no la sesión real.
- El decoder Amlogic se quedaba sin entregar frames; el workaround elimina
  las opciones low-latency y mantiene la prioridad en tiempo real.

Corrección en `MediaCodecHelper.setDecoderLowLatencyOptions()`:

- Se detecta `video/hevc` + prefijo `omx.amlogic`/`c2.amlogic`.
- En el primer intento se mantiene `KEY_PRIORITY=0` (tiempo real) y se
  devuelve `true` sin añadir ninguna extensión low-latency.
- En intentos posteriores se devuelve `false`, de modo que el decoder se
  configura sin opciones de baja latencia.
- Se conserva RFI y no se modifica H.264.

Log esperado en el cliente:

```text
Skipping HEVC low-latency options on Amlogic decoder: c2.amlogic.hevc.decoder
```

Si el box sigue en negro, **Prefer H.264** sigue siendo el modo de
emergencia: H.264 no pasa por esta ruta y funciona en todos los Amlogic.

> **Validado en el Mi Box S 2.ª gen (2026-11-29):** con **1.0.2-TV** el vídeo
> HEVC se reprodujo **fluido**. El workaround queda confirmado para vídeo; el
> touchpad y el mando PS5 se documentan como pendientes en 3.10.

### 3.10 Mando PS5 y touchpad: pendiente

En la prueba física del **2026-11-29** el vídeo fue fluido, pero se detectaron
problemas de uso con el **touchpad** y con el **mando PS5/DualSense**. No se
han diagnosticado ni corregido todavía; quedan **pendientes**.

Observaciones:

- El touchpad del DualSense no se comportó como se esperaba.
- El mando PS5 presentó problemas de uso; falta concretar si afectan a
  botones, ejes, gatillos, touchpad o conexión Bluetooth/USB.
- El vídeo no está afectado por este punto.

Próximos pasos para cuando se retome:

1. `adb logcat` filtrando `InputReader`, `InputDispatcher`,
   `ControllerHandler`, `Game` y `LimeLog`.
2. `adb shell getevent -lt` para identificar los códigos/ejes que envía el
   DualSense y si Android lo expone como `SOURCE_TOUCHPAD`.
3. Probar el mando por **USB** y por **Bluetooth** para separar problemas de
   conexión de problemas de mapeo.
4. Revisar `gamepadTouchpadAsMouse`, el flag `TOUCHPAD_FLAG` y el mapeo de
   botones/ejes de `ControllerHandler`.
5. Repetir con un mando de TV para confirmar que la app sigue respondiendo y
   aislar el problema al mando PS5.

**Estado:** pendiente de diagnóstico y corrección; no bloquea el vídeo.
Diagnóstico detallado de la sesión del 2026-12-04:
[`DIAGNOSTICO_DUALSENSE_2026-12-04.md`](DIAGNOSTICO_DUALSENSE_2026-12-04.md).

### 3.11 Rediseño de la interfaz de PC (1.0.7-TV, 2026-12-06)

Objetivo: quitar botones duplicados y convertir el menú del PC en un panel
legible con D-pad, sin tocar el motor de streaming ni el menú en juego (que
se mantienen como estaban y funcionan correctamente).

**Fila de acciones única**
- `PcView`: **Añadir PC** (primario), Ajustes, Perfiles y Salir. Se elimina
  el botón Ayuda de la fila y las entradas duplicadas del menú de la barra
  superior (`pc_view_menu.xml` deja solo Buscar).
- La ayuda contextual sigue disponible en la pantalla vacía
  (`tvEmptyHelpButton`) y en Ajustes -> Ayuda.
- `AppView`: Perfiles y Ajustes en la fila; el menú de barra queda solo con
  Buscar y la flecha Atrás.
- `tvAddPcButton` usa el nuevo estilo relleno `Widget.Artemis.TvButton.Primary`
  para marcar la acción principal.

**Panel del PC por secciones**
- `TvActionDialog` admite filas con icono, subtítulo, estilo normal/primario/
  peligro y cabeceras de sección no seleccionables.
- `showPcActions()` ordena las acciones:
  - Sin conexión: **Encender** (Wake-on-LAN) + Gestión.
  - Sin emparejar: **Emparejar (OTP/legacy)** + configuración del servidor +
    Gestión; nunca muestra energía.
  - Emparejado: Sesión (Reanudar/Cerrar), Equipo (todos los juegos/config),
    Energía (solo si el host ofrece comandos) y Gestión.
  - Gestión incluye Probar red, Detalles, **Desemparejar** (antes no se
    ofrecía) y Eliminar PC en rojo.
- El subtítulo muestra `En línea · Sin emparejar` / `En línea · En sesión`
  para explicar por qué falta el bloque de energía.

**Energía y comandos del host**
- `utils/HostCommand.java` clasifica los comandos `ServerCommand` de Apollo
  sin búsquedas por palabra clave que pudieran reutilizar índices:
  - Cancelar apagado se detecta antes que apagar/reiniciar.
  - Se conserva el índice original de cada comando.
  - Se reconoce apagar, reiniciar, suspender, cerrar sesión, bloquear y
    "apagar pantalla" como comando personalizado (no como apagado del PC).
- `showPowerActions()` abre un submenú **Energía · [PC]** con todos los
  comandos configurados en el host, icono por tipo, explicación y etiqueta
  original del host.
- Cada comando pide confirmación; apagar y reiniciar usan estilo de peligro.
- Solo se muestra en PCs en línea, emparejados, con dirección activa y lista
  de comandos. Si el host deniega `server_cmd`, se muestra el error existente.

**Diálogos y foco TV**
- Lista con altura máxima del 84 % de la pantalla para respetar el área
  segura; la cabecera y las secciones permanecen visibles y la lista desplaza.
- La selección inicial deja visible la cabecera de la sección.
- Confirmaciones con botones de 48 dp, texto 16 sp, fondo con borde de foco
  ámbar y foco inicial en **Cancelar** para evitar apagados accidentales.
- Se añaden iconos vectoriales: power, restart, sleep, logout, wake, apps,
  info, network, terminal y chevron.

**Arranque**
- La consulta de OpenGL ya no deja un `GLSurfaceView` negro: se muestra un
  spinner sobre el fondo de la app y se entra a la UI a los 2,5 s si el
  dispositivo no entrega `onSurfaceCreated`.

**Traducciones**
- Cadenas nuevas en inglés y español, y bloque completo en los 10 idiomas TV:
  de, fr, it, pt-BR, ru, ja, ko, zh-CN, zh-TW (además de es).

---

## 4. Compilación

### 4.1 Entorno

| Elemento | Valor |
|---|---|
| Android Studio | 2026.2.2.9 |
| JBR | OpenJDK 25.0.4 |
| SDK | `C:\Users\Leonidas\AppData\Local\Android\Sdk` |
| Platform | `android-37.0` |
| Build-tools | 37.0.0 |
| NDK | 29.0.14206865 |
| Gradle | 9.7.1 (wrapper) |
| AGP | 9.4.0 |

`local.properties`:

```properties
sdk.dir=C\:\\Users\\Leonidas\\AppData\\Local\\Android\\Sdk
```

### 4.2 Comandos

```powershell
cd E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"

.\gradlew.bat :app:assembleNonRoot_gameDebug --no-daemon
.\gradlew.bat :app:assembleNonRoot_gameRelease --no-daemon
```

### 4.3 Resultados 1.0.3-TV

- `assembleNonRoot_gameDebug`: **BUILD SUCCESSFUL** (~1m 5s).
- `assembleNonRoot_gameRelease`: **BUILD SUCCESSFUL** (~1m 58s).
- `lintVital`: correcto.
- R8: correcto.
- Firma release: verificada v1/v2.
- APKs finales:
  - `Release\artemis-tv.apk` (arm64-v8a, Leanback obligatorio):
    **40.539.185 bytes** (38,66 MiB),
    SHA-256 `F2D95FB64461A7329BC3131CC1EFC2284B1D3BE85658450D2866AF2204781C8D`.
  - `Release\artemis-tv-universal.apk` (todas las ABIs, Leanback no
    obligatorio): **104.351.367 bytes** (99,52 MiB),
    SHA-256 `5D806B916773EC94560C48C562F92A4739083CE3A0C0DD8F4D43B386684183C4`.
  - `Release\artemis-tv-armeabi-v7a.apk` (32 bits, Leanback no obligatorio):
    **37.741.371 bytes** (35,99 MiB),
    SHA-256 `498D0B12356085FF934960FCEEBF20FCBE79818536E417DEB74E3B0C58C84FC9`.
  - `Release\artemis-tv-debug.apk` (arm64-v8a):
    **43.607.260 bytes** (41,59 MiB),
    SHA-256 `536C2EE1D9AF6200FC5E05D60679D930FCF705EFAC435FECB67F45DF9F60F648`.

> Los APKs se publican como **assets de GitHub Releases** y también se
> conservan versionados en `Release/` para mantener la copia exacta de cada
> build. El universal supera los 50 MB, así que GitHub muestra un aviso de
> tamaño, pero acepta el push.

### 4.4 Verificación del manifiesto

`aapt dump badging` confirma:

- `package: com.leonidas10009.artemis2026.tv.debug`
- `versionName='1.0.4-TV'`, `versionCode='5'`
- `application-label:'Artemis TV'`
- `banner='res/drawable-xhdpi-v4/atv_banner.png'`
- `leanback-launchable-activity: com.limelight.PcView`
- `uses-feature: android.software.leanback` (required)
- `uses-feature-not-required: android.hardware.touchscreen`
- `uses-feature: android.hardware.screen.landscape` (por la orientación fija)
- `native-code: 'arm64-v8a'` en el APK estándar.

Variantes de compatibilidad:

| APK | native-code | Leanback |
|---|---|---|
| `artemis-tv.apk` | arm64-v8a | required |
| `artemis-tv-universal.apk` | arm64-v8a, armeabi-v7a, x86, x86_64 | not required |
| `artemis-tv-armeabi-v7a.apk` | armeabi-v7a | not required |

Las variantes de sideload se generan con `-PcompatSideload`; el APK universal
además con `-PuniversalApk`. El manifiesto usa el placeholder
`${leanbackRequired}` para no relajar la build TV-only.

### 4.5 Resultados 1.0.4-TV (2026-12-02)

> Los resultados de esta sección corresponden a la release publicada. Los
> cambios posteriores del árbol de trabajo se verifican en 4.6.

- `testNonRoot_gameDebugUnitTest`: **56 pruebas, 0 fallos**.
- `lintNonRoot_gameDebug`: **0 errores**.
- `assembleNonRoot_gameRelease` y `assembleNonRoot_gameDebug`: **BUILD
  SUCCESSFUL**; R8 y `lintVital` correctos.
- Variante universal (`-PuniversalApk -PcompatSideload`) y 32 bits
  (`-PcompatSideload`): **BUILD SUCCESSFUL**.
- APKs finales:
  - `Release\artemis-tv.apk` (arm64-v8a, Leanback obligatorio):
    **40.415.816 bytes**,
    SHA-256 `A16253CD71FB8A484B502297203F1997A0CF086B6262F28D23AFD8522E4E2F50`.
  - `Release\artemis-tv-universal.apk` (todas las ABIs, Leanback no
    obligatorio): **104.227.991 bytes**,
    SHA-256 `5576E9E3F5A829F1A226B2580D0B50F1762A0F4BC2FF90864766082DCF7B823D`.
  - `Release\artemis-tv-armeabi-v7a.apk` (32 bits, Leanback no obligatorio):
    **37.617.998 bytes**,
    SHA-256 `48E8F0538E726EDBE6574A06AD4C42B9A11714DFB5DEB9F6E0839743589BC22D`.
  - `Release\artemis-tv-debug.apk` (arm64-v8a):
    **51.254.430 bytes**,
    SHA-256 `81056262C81B48D1E2CE4C7A7EDF57FC1A73A5CC4181F152603160BBE8ED1C5D`.
- `aapt dump badging`: `versionCode='5'`, `versionName='1.0.4-TV'`;
  Leanback obligatorio en `artemis-tv.apk` y debug, no obligatorio en
  universal y 32 bits; ABIs correctas en cada variante.
- `action_support` y la URL de Buy Me a Coffee están presentes en los cuatro
  APKs.
- Prueba en emulador **Google TV API 36 x86_64** con
  `artemis-tv-universal.apk`: la app arranca como **1.0.4-TV**, la acción
  **Support** del menú abre `HelpActivity` y carga
  <https://buymeacoffee.com/leonidas10009> en el WebView; la preferencia
  **Support the project** aparece en Ajustes → MISC → Advanced. Sin errores en
  `AndroidRuntime`.

### 4.6 Resultados 1.0.5-TV (2026-12-04)

Cambios publicados en 1.0.5-TV sobre 1.0.4-TV:

- **UI/foco:** selector de parrilla ligado a `state_focused`, `TvGridView` en
  la lista de apps y corrección de ARRIBA en filas desplazadas.
- **Dimensiones:** área segura TV del 5 % del panel (mínimo 24 dp) y
  `values-television` para que los tamaños de 10 pies se apliquen en TVs 16:9.
- **Stream:** **Área segura de TV (0–5 %, 2 % por defecto)** en Ajustes y en el
  menú del juego; márgenes en `StreamContainer` para compensar overscan HDMI.
- **Textos:** codificación UTF-8 reparada en 27 locales; bloque TV traducido a
  10 idiomas; búlgaro, polaco y turco añadidos al selector.
- **Gates:** `testNonRoot_gameDebugUnitTest` = **63 tests, 0 fallos**;
  `lintNonRoot_gameDebug` = **0 errores, 387 warnings**;
  `assembleNonRoot_gameDebug` y `assembleNonRoot_gameRelease` = **BUILD
  SUCCESSFUL**, R8 y `lintVital` correctos.
- **Emulador Google TV API 36 (`tv_1080p`):** verificados foco, ida/vuelta a
  Ajustes, perfiles y textos en español, alemán, francés, ruso, chino
  simplificado, japonés, coreano y chino tradicional.
- **APKs 1.0.5-TV:**
  - `artemis-tv.apk` (arm64-v8a): **40.463.719 bytes**,
    SHA-256 `DDCBE278C6EF282E8C73B7149079800EEFBE5BC84FDCECBFA4387DDE74F26CB5`.
  - `artemis-tv-universal.apk`: **104.275.884 bytes**,
    SHA-256 `7351C06C42045C45A389514947EB4B48CB7DAA50901931FEB381B6F5E7F65587`.
  - `artemis-tv-armeabi-v7a.apk`: **37.665.895 bytes**,
    SHA-256 `F61EC89BCA1AB3BDCEA2698242A6B98DB3F7E5B8D8668914D58EAA4F24BE53ED`.
  - `artemis-tv-debug.apk` (arm64-v8a): **51.303.383 bytes**,
    SHA-256 `274B0A880FE7669CA1E86F46DB294654E2A1CD43FDACD361DD6893279953B017`.
- **Pendiente:** validar 1.0.5-TV en la TV física y cerrar la checklist 5.2.

### 4.7 Resultados 1.0.6-TV (2026-12-04)

Publicada como `v1.0.6-TV` (latest en su momento):

- **Gatillos adaptativos DualSense por Bluetooth (experimental):** el JNI
  recibe `0x5503`; `DualSenseBluetoothTriggerSender` construye el reporte
  `0x31` de 78 bytes y lo envía con `BluetoothHidHost.sendData` +
  HiddenApiBypass. Solo modos documentados; los desconocidos se convierten en
  `0x05`.
- **Permiso Nearby devices:** `BLUETOOTH_CONNECT` en Android 12+.
- **Rumble:** cancelación explícita de canales a amplitud cero; el host ya
  reenvía los reportes de parada.
- **Perfil PS5:** sin cambios en descriptor, VID/PID, input ni presentación del
  mando virtual. La ruta Bluetooth es solo salida del cliente Android.
- **Gates:** `testNonRoot_gameDebugUnitTest` = **69 tests, 0 fallos**;
  `lintNonRoot_gameDebug` = **0 errores, 388 warnings**;
  `assembleNonRoot_gameDebug` y `assembleNonRoot_gameRelease` = **BUILD
  SUCCESSFUL**.
- **Bluetooth:** `android.hardware.bluetooth` es `required=false`; las cuatro
  variantes se regeneraron con `versionCode 7`.
- **APKs 1.0.6-TV:**
  - `artemis-tv.apk` (arm64): **40.474.678 bytes**,
    SHA-256 `1BCE465780EB0DF9605FD238382BAEB2C719B81A417EAAA8DEC8C2BD464D195F`.
  - `artemis-tv-universal.apk` (todas las ABIs): **104.287.853 bytes**,
    SHA-256 `148274E4EED522658DC325A960708C07176D43B048073E2F6D07BD83F028E8FC`.
  - `artemis-tv-armeabi-v7a.apk` (32 bits): **37.677.007 bytes**,
    SHA-256 `9E45863F9D3FA93EE3D07FAC10EFEBE9B7A6426ED3BB9B29D0391EF74679A5AB`.
  - `artemis-tv-debug.apk` (arm64): **53.511.753 bytes**,
    SHA-256 `4DD0AA9A8ED36D01537B19C38678B5E313CC7C3FF76DC48E56BD7218793C80FA`.
- **Pendiente:** probar en la TV física con el juego real, verificar el log
  `DualSense: Bluetooth trigger path uses ...` y repetir touchpad/IMU/audio.

### 4.8 Resultados 1.0.7-TV (2026-12-06, release publicada)

- **Gates:** `testNonRoot_gameDebugUnitTest` = **76 tests, 0 fallos**
  (7 nuevos de `HostCommandTest`); `lintNonRoot_gameDebug` = **0 errores,
  396 warnings**; `assembleNonRoot_gameDebug` y
  `assembleNonRoot_gameRelease` = **BUILD SUCCESSFUL**; `lintVital` y R8
  correctos.
- **Firma:** `apksigner verify` correcto con esquemas v1 y v2; certificado
  `CN=Artemis 2026` (SHA-256
  `b7b07afec618eabc7ca1985ac19026ebcfe7a7b380f3bc963d2d066931a9819c`).
- **Emulador Google TV API 36 x86_64 (`tv_1080p`):**
  - Pantalla principal con fila única (Añadir PC/Ajustes/Perfiles/Salir) y
    barra superior solo con Buscar.
  - Panel del PC con cabeceras (`Emparejar`, `Gestión`), iconos, subtítulos y
    estado `En línea · Sin emparejar`.
  - Confirmación de apagado con botones grandes y foco inicial en Cancelar.
  - Menú de energía con filas de icono + explicación, desplazamiento con
    D-pad y altura limitada al área segura.
  - APK universal de release instalado y arrancado correctamente; sin
    `FATAL EXCEPTION` en logcat.
- **APKs 1.0.7-TV:**
  - `artemis-tv.apk` (arm64, Leanback obligatorio): **40.514.530 bytes**,
    SHA-256 `33A7523735D1F00BDCEE784A3EC1368CF5179F123686FDC93B29B3B71D3D2ED8`.
  - `artemis-tv-universal.apk` (todas las ABIs, Leanback opcional):
    **104.327.695 bytes**,
    SHA-256 `4F9E574AD91D3EB35A4C4E26844BB009D7486F0B4A03790F82F2E71F4E7680C8`.
  - `artemis-tv-armeabi-v7a.apk` (32 bits, Leanback opcional):
    **37.716.861 bytes**,
    SHA-256 `70E7C40263E3AA2178703077E952C90CDA84506357C38FE8A283B2BE4E050774`.
  - `artemis-tv-debug.apk` (arm64): **53.586.873 bytes**,
    SHA-256 `81EE80709E88626F398899CD4C37EEFF4F87E6686DA15C37B3440DFE1AD97E25`.
- **Pendiente:** validar en la TV física el foco real del mando, el panel y el
  submenú de energía con un host Apollo emparejado.

---

## 5. Checklist de pruebas

### 5.1 Completado en este entorno

- [x] Copia del proyecto base sin `.git`, `.gradle` ni `build`.
- [x] Manifiesto TV-only y banner nuevo.
- [x] Compilación debug.
- [x] Compilación release con R8 y lintVital.
- [x] Firma release verificada.
- [x] Exportación automática de APKs.
- [x] Validación de recursos, IDs y cadenas usadas.
- [x] Documentación de investigación y memoria TV.
- [x] AVD **Google TV API 36 x86_64** (`Artemis_TV_API_36_GoogleTV`,
  dispositivo `tv_1080p`), con `android.software.leanback`,
  `android.hardware.type.television` y launcher Google TV.
- [x] Instalación y arranque de `PcView` en Google TV.
- [x] Foco inicial en la primera tarjeta y foco visible ámbar.
- [x] Fila de acciones única (Añadir PC, Ajustes, Perfiles, Salir) y hint bar.
- [x] Navegación D-pad por tarjetas y action row. ARRIBA desde la primera fila
  enfoca Add PC; ABAJO vuelve a la parrilla (validado en AVD Google TV).
- [x] OK corto, long-press OK y acciones de PC en diálogo TV.
- [x] Long-press OK en apps y acciones de app en diálogo TV.
- [x] Gamepad: A activa, B vuelve; probado en PcView, diálogos y Details.
- [x] Long-press OK abre el menú al **soltar**; no activa la primera opción y
  permite bajar con D-pad.
- [x] Botón **Salir** cierra la app y vuelve al launcher de Google TV.
- [x] Workaround **Amlogic HEVC**: se omiten las extensiones low-latency de
  MediaCodec en `c2.amlogic.hevc.decoder`; compilado en 1.0.2-TV y validado en
  el Mi Box S 2.ª gen físico. 1.0.3-TV conserva el pipeline y se instaló
  correctamente; queda confirmar HEVC de forma específica.
- [x] Emparejamiento con Apollo (`GAMING-RTX`, 192.168.18.3).
- [x] Apertura de `AppView` tras emparejar.
- [x] Lista de apps cargada correctamente tras subir el timeout de `/applist`
  a 20 s y añadir el aviso de 30 s con Reintentar/Atrás.
- [x] Acción TV "Add to Android TV home" visible en el diálogo de app.
- [x] `StreamSettings` abierto desde la action row y foco D-pad en la primera
  preferencia.
- [x] Diálogo de **Video resolution** abierto con OK y cerrado con gamepad B.
- [x] Perfiles: pantalla abierta, **New Profile** enfocado y B para volver.
- [x] Alta manual: campo IP enfocado y B para volver.
- [x] Descubrimiento mDNS del host.
- [x] Variantes de compatibilidad compiladas y verificadas con `aapt`:
  universal (todas las ABIs) y armeabi-v7a, ambas con Leanback no obligatorio.
- [x] Salida y reentrada sin perder el foco de la parrilla.
- [x] Prueba física **Xiaomi TV Box S 2.ª gen** (2026-11-29): **1.0.2-TV**
  con `artemis-tv-universal.apk`, vídeo **HEVC fluido**.
- [x] Primera prueba funcional **1.0.3-TV** (2026-11-29): instalación y
  funcionamiento general correcto en el Mi Box S 2.ª gen.
- [x] Prueba funcional **1.0.4-TV** en emulador Google TV API 36 (2026-12-02):
  arranque, menú **Support**, carga de Buy Me a Coffee y preferencia visible en
  Ajustes. Sin errores en `AndroidRuntime`.

### 5.2 Pendiente en TV física, launcher y mandos

- [ ] Instalar **1.0.8-TV** en el Mi Box S 2.ª gen y validar foco, fila única,
  panel del PC, submenú de energía, área segura del stream, idiomas y acceso
  **Support** en la TV física.
- [ ] Validar con un host Apollo emparejado el submenú **Energía** (apagar,
  reiniciar, suspender, cerrar sesión, bloquear, cancelar apagado y comandos
  personalizados) y el foco inicial en **Cancelar**.
- [ ] Tile/banner en el launcher de un Google TV ya configurado (el AVD estaba
  en el asistente inicial de Google TV; la app se lanzó por ADB).
- [ ] Perfiles: crear, activar, editar y borrar en TV.
- [ ] Validar la navegación ARRIBA/ABAJO y el foco con un mando de TV físico.
- [ ] Diálogos `SeekBarPreference` (deadzone/bitrate) con remoto y gamepad.
- [ ] Vídeo H.264 y audio estéreo/5.1.
- [ ] Mando Bluetooth/USB genérico.
- [ ] **Mi Box S 2.ª gen:** touchpad y mando PS5/DualSense; confirmar botones,
  ejes, gatillos, touchpad y conexión Bluetooth/USB.
- [ ] Back abre el menú en juego; OK del remoto llega como Enter (CEC).
- [ ] Cambio de resolución/refresco/HDR.
- [ ] Canales de Android TV en Google TV/Shield/Fire TV.

### 5.3 Dispositivos recomendados

| Dispositivo | Android | Prioridad |
|---|---|---|
| Google TV / Chromecast | 12–14 | Alta |
| Nvidia Shield TV | 11–14 | Alta |
| Fire TV Stick 4K | Fire OS 7/8 | Alta |
| TV box Amlogic genérico | 9–13 | Media |
| Emulador Android TV | 33/36 | Media |

---

## 6. Limitaciones y riesgos

1. **Validación física parcial.** Se validó en el emulador **Google TV API 36**
   (`tv_1080p`) y el **vídeo HEVC** en el **Xiaomi TV Box S 2.ª gen** físico.
   Quedan pendientes el touchpad, el mando PS5/DualSense, 4K real, audio y el
   resto de la checklist 5.2; las releases 1.0.x siguen siendo versiones de
   prueba hasta cerrarla.
2. **Lista de apps dependiente del host.** Apollo ejecuta `proc::refresh()` de
   forma síncrona dentro de `/applist`; si tarda más de 20 s, el cliente
   mostrará el aviso de reintento. La solución de fondo es del host: cachear o
   mover ese refresh fuera del hilo de respuesta.
3. **Long-press variable.** Algunos remotos no repiten `DPAD_CENTER` como se
   espera. Menú/Y siguen funcionando; la fila de acciones cubre lo esencial.
4. **IME de Leanback.** Si no aparece, usar teclado USB/Bluetooth o ADB.
5. **Canales TV.** Dependen del lanzador y de la versión de Android TV; las
   preview programs están deprecadas en algunas versiones.
6. **Ratón capturado.** En TV el cursor local está activo por defecto para no
   secuestrar el puntero. Si se desactiva “Use local mouse cursor” para captura
   FPS, hay que cerrar la sesión con Back → Disconnect antes de matar el
   emulador o la app.
7. **4K en emulador.** El AVD `tv_1080p` no es una prueba válida de 4K; usa
   decodificación software y 4K80 lo tumba. Validar 4K en TV física.
8. **Paquete distinto.** No actualiza la app móvil ni comparte datos.
9. **PiP desactivado.** Es intencional en TV.
10. **Keystore.** No está en el repositorio; `keystore.properties` está ignorado.
11. **HEVC en Amlogic.** El workaround de 1.0.2-TV omite las extensiones
    low-latency de MediaCodec en `c2.amlogic.hevc.decoder`; **validado con HEVC
    fluido en el Xiaomi TV Box S 2.ª gen**. Para otros boxes que sigan en
    negro, usar **Prefer H.264**.
12. **Touchpad y mando PS5.** El input, los ejes y los gatillos analógicos
    funcionan. En 1.0.6-TV se añadió la ruta Bluetooth experimental de gatillos
    adaptativos (requiere Android 9+, permiso Nearby devices en Android 12+ y
    `BluetoothHidHost.sendData`); falta validarla en la TV física. El touchpad
    sigue pendiente de repetir la prueba de uso.

### 6.1 Integración en el servidor

`ApolloInput Nova` (`apollo_input`) es una librería **del host**, no del
cliente. Está vendorizada en `Apollo-git\libs\apollo-input` **0.3.1** y el host
usa `gamepad_driver = apollohid` con `ApolloHidBackend`; el backend conserva
los bloques crudos de gatillo y las paradas de rumble. El parche histórico
`apollo-streaming-precision-0.2.0.patch` ya no es la ruta principal; queda la
validación funcional en juegos/Steam y el despliegue del binario actualizado.

Plan detallado, archivos, configuración, build, riesgos y criterios de
aceptación: `Apollo-git\docs\PLAN_APOLLO_INPUT_SERVIDOR.md`
([GitHub](https://github.com/leonidas10009/Apollo_2026/blob/main/docs/PLAN_APOLLO_INPUT_SERVIDOR.md)).

No se ha modificado Apollo en esta fase. El cliente TV no requiere cambios
obligatorios; el filtrado anti-drift y los perfiles se aplican en el servidor.

---

## 7. Repositorio y publicación

- Repositorio: <https://github.com/leonidas10009/artemis_android_tv>
- Rama principal: `main`.
- APKs: se publican como **assets** de la release y también se conservan en
  `Release/` dentro del repositorio para mantener la copia exacta de cada
  build. GitHub avisa del tamaño del universal (>50 MB), pero acepta el push.
- No subir:
  - `keystore.properties`
  - `local.properties`
  - `keystore/`
  - `build/`, `.gradle/`

### 7.1 Publicación de una nueva release

```powershell
cd E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv
git add -A
git commit -m "Artemis TV X.Y.Z-TV: resumen del cambio"
git tag -a vX.Y.Z-TV -m "Artemis TV X.Y.Z-TV"
git push origin main
git push origin refs/tags/vX.Y.Z-TV
```

Después se crea la release en GitHub con los seis assets:

- `artemis-tv.apk`
- `artemis-tv-universal.apk`
- `artemis-tv-armeabi-v7a.apk`
- `artemis-tv-debug.apk`
- `LEEME_APK_TV.txt`
- `SHA256SUMS.txt`

### 7.2 Releases publicadas

| Release | ID | URL |
|---|---:|---|
| `v1.0.0-TV` | `461905313` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.0-TV> |
| `v1.0.1-TV` | `461928692` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.1-TV> |
| `v1.0.2-TV` | `461936798` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.2-TV> |
| `v1.0.3-TV` | `462296203` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.3-TV> |
| `v1.0.4-TV` | `466503072` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.4-TV> |
| `v1.0.5-TV` | `469211611` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.5-TV> |
| `v1.0.6-TV` | `469478019` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.6-TV> |
| `v1.0.7-TV` | `471201259` | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.7-TV> |
| `v1.0.8-TV` | — | <https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.8-TV> |

`v1.0.8-TV` es la release marcada como **latest**. `v1.0.7-TV` queda como
release anterior y `v1.0.5-TV` se conserva para la validación física.

---

## 8. Mantenimiento

1. Actualizar la base móvil Artemis 2026.
2. Copiar solo los archivos de motor/protocolo que hayan cambiado.
3. Reaplicar la capa TV:
   - `AndroidManifest.xml`
   - `values/dimens.xml` y `values-sw600dp/dimens.xml`
   - `values/styles.xml`, `values/colors.xml`
   - `utils/TvUiHelper.java`, `utils/TvActionDialog.java`
   - `PcView.java`, `AppView.java`, `GameMenu.java`, `Game.java`
   - layouts TV
4. Compilar debug + release.
5. Ejecutar la checklist 5.2 en una TV física.
6. Publicar APK y notas en GitHub Releases.

---

## 9. Archivos clave

| Archivo | Para qué |
|---|---|
| `app/build.gradle` | Identidad, versión, flavors, firma, exportación |
| `app/src/main/AndroidManifest.xml` | TV-only, actividades, banner |
| `utils/TvUiHelper.java` | Detección TV, long-press, Menú/Y |
| `utils/TvActionDialog.java` | Diálogo TV con iconos, subtítulos, secciones y altura segura |
| `utils/HostCommand.java` | Clasificación de los comandos `ServerCommand` de Apollo |
| `ui/TvGridView.java` | ARRIBA desde la primera fila enfoca Add PC |
| `PcView.java` | Inicio, foco, fila única, panel del PC y submenú de energía |
| `AppView.java` | Apps, foco, acciones, canal TV |
| `GameMenu.java` | Menú en juego TV-first |
| `Game.java` | CEC OK→Enter, PiP, stream |
| `ProfilesActivity.java` | Perfiles TV-first |
| `PreferenceConfiguration.java` | Default 1080p60 |
| `values/dimens.xml` | Tamaños TV base |
| `values-sw600dp/dimens.xml` | Tamaños TV 1080p/4K |
| `INVESTIGACION_ANDROID_TV.md` | Auditoría y decisiones |
| `README.md` | Presentación del repositorio |
| `Apollo-git\docs\PLAN_APOLLO_INPUT_SERVIDOR.md` | Integración futura de ApolloInput Nova en el host (servidor) |

---

## 10. Estado final (2026-12-08)

La edición TV está **compilada, firmada y publicada** como **1.0.8-TV**
(`versionCode 9`). El motor de streaming, la UI y el menú en juego se conservan
sin cambios respecto a 1.0.7-TV; 1.0.8-TV anuncia todos los mandos al conectar
o reconectar el stream y anuncia los mandos USB en `deviceAdded()`, para que
RetroBat/EmulationStation los detecten desde el arranque.

- **Release publicada:** [v1.0.8-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.8-TV)
  (tag `v1.0.8-TV`, versionCode 9).
- **APK recomendado:** `artemis-tv.apk` (arm64); si la TV no lo acepta,
  `artemis-tv-universal.apk`; para boxes de 32 bits,
  `artemis-tv-armeabi-v7a.apk`.
- **Validado (2026-12-06):** emulador Google TV API 36 x86_64 (`tv_1080p`):
  pantalla principal, fila única, panel del PC con secciones, confirmación con
  foco en Cancelar y APK universal de release arrancado sin errores. 76 tests,
  0 fallos; lint 0 errores.
- **Release anterior:** [v1.0.6-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.6-TV)
  (release ID `469478019`, versionCode 7); antes,
  [v1.0.5-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.5-TV)
  (release ID `469211611`), conservada como referencia de validación física.
- **APK recomendado histórico:** `artemis-tv-universal.apk`.
- **Validado (2026-11-29):** 1.0.3-TV funcionó con normalidad en el
  **Xiaomi TV Box S 2.ª gen**; el vídeo **HEVC fluido** se validó con 1.0.2-TV.
- **Validado (2026-12-04):** **1.0.5-TV en emulador Google TV API 36 x86_64**:
  foco, ida/vuelta a Ajustes, perfiles y textos en 10 idiomas. 63 tests y lint
  0 errores. Pendiente la validación en la TV física.
- **Pendiente:** validar 1.0.7-TV en la TV física (foco del mando, panel del PC
  y submenú de energía), touchpad, mando PS5/DualSense (problemas de uso), 4K
  real, audio y checklist 5.2 completa. Ver sección 3.10.
- La release se considera **de prueba** hasta completar la validación de
  entrada; no se etiquetará como estable antes.
