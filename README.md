# Artemis TV

[![Release](https://img.shields.io/github/v/release/leonidas10009/artemis_android_tv?label=release)](https://github.com/leonidas10009/artemis_android_tv/releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-blue.svg)](LICENSE.txt)
[![Platform](https://img.shields.io/badge/platform-Android%20TV-green)](https://github.com/leonidas10009/artemis_android_tv/releases)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-support-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/leonidas10009)

Edición **dedicada a Android TV** de **Artemis 2026**, el cliente de streaming
para **Apollo/Sunshine** basado en **Moonlight**.

> **Versión:** `1.0.9-TV` (versionCode `10`; release publicada)
> **Paquete release:** `com.leonidas10009.artemis2026.tv`
> **Paquete debug:** `com.leonidas10009.artemis2026.tv.debug`
> **Base:** Artemis `1.0.3` + Moonlight `v12.2` (`b48494c`)
> **Repositorio:** <https://github.com/leonidas10009/artemis_android_tv>
> **Releases:** <https://github.com/leonidas10009/artemis_android_tv/releases>
> **Investigación técnica:** [`INVESTIGACION_ANDROID_TV.md`](INVESTIGACION_ANDROID_TV.md)
> **Memoria de la edición TV:** [`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md)

**Fork no oficial.** No está afiliado a ClassicOldSong, Moonlight Stream,
LizardByte ni Google. Artemis TV conserva la licencia GPLv3 del proyecto base.

**English:** Artemis TV is the Android TV edition of Artemis 2026, an independent
Moonlight-based client for Apollo 2026 and Sunshine. It adds a D-pad-first
interface, a Leanback launcher, TV-first dialogs and a tested workaround for the
Amlogic HEVC black screen. It is not affiliated with ClassicOldSong, Moonlight
Stream, LizardByte or Google. GPL-3.0.

**Documentation:** [Apollo 2026 docs](https://leonidas10009.github.io/apollo-2026-docs/android-tv/) ·
[Amlogic HEVC black-screen fix](https://leonidas10009.github.io/apollo-2026-docs/moonlight-amlogic-hevc-black-screen/)

## Apoyar el proyecto

Si Artemis TV te resulta útil, puedes [invitarme a un café](https://buymeacoffee.com/leonidas10009). Tu apoyo ayuda a mantener el desarrollo y las releases.

---

## Estado actual

- **1.0.9-TV (2026-12-16).** Corrige la recarga de carátulas al volver
  de una sesión y al reconectar el host. Conserva las tarjetas en caché sin
  conexión, cancela tareas descartadas y protege las descargas incompletas.
  La cuadrícula agrupa las actualizaciones por ID. 79 pruebas aprobadas.
- **1.0.8-TV publicada (2026-12-08).** Corrige el **anuncio automático de
  mandos al host**: el cliente envía la llegada de todos los mandos conectados
  en `connectionStarted()` y al reconectar, y anuncia los mandos del driver USB
  en `deviceAdded()`, sin esperar al primer botón/joystick. Así RetroBat /
  EmulationStation y otros frontends detectan el mando virtual desde el
  arranque. APKs completas regeneradas y firmadas con `versionCode 9`.
- **1.0.7-TV publicada (2026-12-06).** Rediseño de la interfaz de PC: **una
  sola fila de acciones**, panel del PC por secciones y **submenú de energía**
  con todos los comandos configurados en Apollo. Elimina los botones duplicados
  de la barra superior, corrige la clasificación de «cancelar apagado» y añade
  confirmaciones TV con foco en **Cancelar**. Gates: **76 tests, 0 fallos; lint
  0 errores; debug y release correctos**. Las cuatro variantes se regeneraron
  con `versionCode 8`. Pendiente la validación en la TV física.
- **1.0.6-TV publicada (2026-12-04).** Añade la ruta experimental de **gatillos
  adaptativos DualSense por Bluetooth** (`BluetoothHidHost.sendData` +
  HiddenApiBypass), la recepción JNI de `0x5503`, la cancelación de rumble
  residual y el permiso `BLUETOOTH_CONNECT` (con Bluetooth no obligatorio).
  Gates: **69 tests, 0 fallos; lint 0 errores; debug y release correctos**.
- **1.0.5-TV publicada (2026-12-04).** Correcciones de foco/selección, área
  segura 4K, margen de overscan para el stream, reparación de codificación de
  idiomas y traducción de la UI TV a **10 idiomas**. Gates: **63 tests, 0
  fallos; lint 0 errores; debug y release correctos**. Detalle en
  [`REVISION_2026-12-04.md`](REVISION_2026-12-04.md) y
  [`TRANSLATIONS.md`](TRANSLATIONS.md).
- **Última release publicada:** [v1.0.9-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.9-TV)
  (**latest**), tag `v1.0.9-TV`.
- **Release anterior:** [v1.0.8-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.8-TV)
  (2026-12-08), anuncio de mandos al conectar.
- **Release 1.0.5-TV:** [v1.0.5-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.5-TV)
  (2026-12-04), con foco/selección, área segura TV y traducciones.
- **Release 1.0.4-TV:** [v1.0.4-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.4-TV)
  (2026-12-02), con el acceso a **Buy Me a Coffee**.
- **Release 1.0.3-TV:** [v1.0.3-TV](https://github.com/leonidas10009/artemis_android_tv/releases/tag/v1.0.3-TV),
  instalada y funcionando con normalidad en el Xiaomi TV Box S 2.ª gen
  (primera comprobación, 2026-11-29).
- **Validación de vídeo:** HEVC fluido en **1.0.2-TV** con
  `artemis-tv-universal.apk`; 1.0.3-TV a 1.0.8-TV conservan el pipeline
  Amlogic.
- **Pendiente:** validar 1.0.9-TV en la TV física (foco del mando, panel del PC
  y submenú de energía con un host Apollo emparejado) y cerrar la checklist
  5.2: confirmación de HEVC, touchpad, mando PS5/DualSense, 4K real y audio.
- **Si otro box Amlogic sigue en negro:** en Ajustes → **Change codec
  settings**, selecciona **Prefer H.264**.

---

## Qué es Artemis TV

Artemis TV es la misma base de streaming de Artemis 2026, pero con una capa de
interacción diseñada para un televisor y un mando a distancia:

- Manifiesto **TV-only**: exige `android.software.leanback`, no exige táctil.
- Banner de TV propio (`ARTEMIS TV`, 320×180).
- Navegación completa por **D-pad**, con foco visible en tarjetas, toolbar y
  botones.
- **Acciones de PC y app en diálogos nativos** enfocables (no bottom sheets
  táctiles).
- **Mantener OK** (o Menú/Y) abre las opciones del elemento enfocado.
- Fila de acciones única: **Añadir PC, Ajustes, Perfiles, Salir**. La barra
  superior solo conserva Buscar; no hay botones duplicados.
- **Panel del PC por secciones** (Encender, Emparejar, Sesión, Equipo, Energía
  y Gestión) con iconos, subtítulos y estado `En línea · Sin emparejar`.
- **Submenú de energía** con todos los comandos configurados en Apollo,
  iconos, confirmación y foco TV; solo se muestra en PCs en línea y emparejados.
- Confirmaciones TV con botones grandes y **foco inicial en Cancelar**.
- Pantalla de perfiles TV-first con botón **Nuevo perfil**.
- Menú en juego sin opciones táctiles inútiles.
- Corrección del botón **OK/Select por HDMI-CEC** en la actividad de juego.
- Resolución por defecto **1080p60** en instalaciones nuevas.
- Acción **Añadir al inicio de Android TV** para apps compatibles.
- Área segura de TV del 5 % del panel (mínimo 24 dp) y textos/tarjetas a
  10 pies; los tamaños TV se aplican con `values-television`.
- Ajuste **Área segura de TV (0–5 %, 2 % por defecto en TV)** para la pantalla
  de streaming, también accesible desde el menú del juego, para compensar el
  overscan HDMI.
- **UI TV traducida** a español, francés, alemán, italiano, portugués de Brasil,
  ruso, chino simplificado, japonés, coreano y chino tradicional.

### Rediseño de la interfaz de PC (1.0.7-TV)

La pantalla de PCs y su menú contextual se reorganizaron para un uso cómodo con
mando:

- **Una sola fila de acciones**: Añadir PC (principal), Ajustes, Perfiles y
  Salir. Se eliminaron las entradas duplicadas del menú de la barra superior.
- **Panel del PC** con secciones e iconos. La sección de Energía solo aparece
  cuando el equipo está en línea y emparejado.
- **Energía** abre un submenú con los comandos reales de Apollo (apagar,
  reiniciar, suspender, cerrar sesión, bloquear, cancelar apagado y comandos
  personalizados). Cada uno conserva su índice, muestra una explicación y pide
  confirmación.
- **Correcciones**: «Cancelar apagado» ya no puede confundirse con «Apagar»;
  «Apagar pantalla» se trata como comando personalizado; se añadió
  **Desemparejar** al panel.
- **Diálogos TV**: altura limitada al área segura, cabeceras de sección
  visibles, botones de confirmación grandes y foco inicial en Cancelar.
- La **Ayuda** pasa a la pantalla vacía y a **Ajustes → Ayuda** para no
  duplicar botones.

**Lo que no cambia:** el pipeline de vídeo, audio, red, mandos, portapapeles,
Virtual Display, SBS 3D y el protocolo Apollo son los mismos que en Artemis
2026. La edición TV es un proyecto independiente para no arriesgar la app
móvil.

> Los datos de la app TV (PCs emparejados, perfiles y ajustes) son independientes
> de la app móvil porque el paquete es distinto. Es el comportamiento esperado.

---

## Requisitos

- Android TV / Google TV / Fire TV con **Android 5.0 (API 21)** o superior.
- Un PC con **Apollo 2026** (o Sunshine) en la misma red local.
- Mando de TV, gamepad Bluetooth/USB o teclado.
- Para instalar por USB/ADB: depuración activada en la TV.

No requiere pantalla táctil. No requiere Google Play.

---

## Instalación

### APK firmado

Descarga el APK desde
[Releases](https://github.com/leonidas10009/artemis_android_tv/releases) y
sideloadéalo con `adb` o con un instalador de APK de la TV:

```powershell
adb install -r artemis-tv.apk
```

Si la TV muestra **“Esta aplicación no es compatible con tu TV”**, usa la
variante universal o la de 32 bits:

| APK | ABI | Leanback | Uso |
|---|---|---|---|
| `artemis-tv.apk` | arm64-v8a | Obligatorio | TV ARM64 moderna |
| `artemis-tv-universal.apk` | todas | No obligatorio | **Recomendado si hay incompatibilidad** |
| `artemis-tv-armeabi-v7a.apk` | armeabi-v7a | No obligatorio | TV/box de 32 bits |

```powershell
adb install -r artemis-tv-universal.apk
# o, si es de 32 bits:
adb install -r artemis-tv-armeabi-v7a.apk
```

Para conocer la ABI de la TV:

```powershell
adb shell getprop ro.product.cpu.abi
```

### Pantalla negra o vídeo congelado en Amlogic

Si el stream se queda en negro en un **Xiaomi TV Box S 2.ª gen**, Xiaomi TV
Stick, Onn 4K o Chromecast 4K con Google TV, usa **1.0.2-TV o superior**. Esa
versión desactiva el modo low-latency de MediaCodec para HEVC en decoders
Amlogic (`c2.amlogic.hevc.decoder`), que es la causa conocida de la pantalla
negra y del efecto diapositiva.

> **Validado (2026-11-29):** Xiaomi TV Box S 2.ª gen con 1.0.2-TV y
> `artemis-tv-universal.apk`: vídeo **HEVC fluido**.

Si aún falla, en **Ajustes → Change codec settings** selecciona
**Prefer H.264**. H.264 no usa esa ruta y funciona en todos los boxes Amlogic.

### Compilar desde fuente

Requisitos: JDK 17+ (se usa el JBR de Android Studio), SDK Android 37,
NDK 29.0.14206865 y Gradle Wrapper 9.7.1.

```powershell
cd artemis_android_tv
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"

.\gradlew.bat :app:assembleNonRoot_gameDebug --no-daemon
.\gradlew.bat :app:assembleNonRoot_gameRelease --no-daemon
```

Salida:

| Archivo | Origen | Firma |
|---|---|---|
| `Release\artemis-tv.apk` | release arm64-v8a, Leanback obligatorio | keystore de Artemis 2026 |
| `Release\artemis-tv-universal.apk` | release universal, Leanback no obligatorio | keystore de Artemis 2026 |
| `Release\artemis-tv-armeabi-v7a.apk` | release 32 bits, Leanback no obligatorio | keystore de Artemis 2026 |
| `Release\artemis-tv-debug.apk` | debug arm64-v8a | clave debug de Android |

Compilar variantes de compatibilidad:

```powershell
# Universal (todas las ABIs, Leanback no obligatorio)
.\gradlew.bat :app:assembleNonRoot_gameRelease -PuniversalApk -PcompatSideload --no-daemon

# Splits por ABI, Leanback no obligatorio
.\gradlew.bat :app:assembleNonRoot_gameRelease -PcompatSideload --no-daemon
```

`local.properties` debe apuntar al SDK local. `keystore.properties` no se
versiona: contiene la ruta y las contraseñas de firma. **El build release falla
si `keystore.properties` no existe**; para una compilación local sin firmar usa
`-PallowUnsignedRelease` (ese APK no debe publicarse).

Validación de calidad:

```powershell
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --no-daemon
.\gradlew.bat :app:lintNonRoot_gameDebug --no-daemon
```

El repositorio incluye `.github/workflows/android.yml` para ejecutar tests,
lint y el APK debug en cada push/PR.

La auditoría estructural y el plan de mantenimiento están en
[`AUDITORIA_ESTRUCTURAL_2026-11-29.md`](AUDITORIA_ESTRUCTURAL_2026-11-29.md).

---

## Estructura

```
artemis_android_tv/
├─ app/
│  ├─ src/main/java/com/limelight/       # cliente Artemis (motor intacto)
│  ├─ src/main/res/                      # recursos TV-first
│  ├─ src/main/jni/                      # núcleo nativo vendorizado
│  └─ src/nonRoot_game/AndroidManifest.xml
├─ INVESTIGACION_ANDROID_TV.md           # auditoría y decisiones
├─ MEMORIA_ARTEMIS_TV.md                 # estado, build y mantenimiento
├─ AUDITORIA_ESTRUCTURAL_2026-11-29.md   # revisión estructural y plan de calidad
├─ .github/workflows/android.yml         # CI: tests, lint y APK debug
├─ README_ARTEMIS_BASE.md                # snapshot histórico 1.0.0-TV (no vigente)
├─ CHANGELOG_ARTEMIS_BASE.md             # changelog de la base móvil
├─ Release/                              # APKs exportados (versionados y assets de release)
└─ gradle/                               # wrapper
```

---

## Documentación

- [`INVESTIGACION_ANDROID_TV.md`](INVESTIGACION_ANDROID_TV.md): análisis
  previo, brechas, requisitos de Android TV, decisiones de arquitectura,
  matriz de cambios, riesgos y plan de pruebas.
- [`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md): estado actual, comandos,
  artefactos, checklist de regresión y mantenimiento.
- [`CHANGELOG.md`](CHANGELOG.md): historial de cambios de la edición TV.
- [`TRANSLATIONS.md`](TRANSLATIONS.md): cobertura de idiomas del bloque TV.
- [`DIAGNOSTICO_DUALSENSE_2026-12-04.md`](DIAGNOSTICO_DUALSENSE_2026-12-04.md):
  diagnóstico histórico de gatillos adaptativos y Bluetooth con 1.0.6-TV.
- **Plan de integración ApolloInput (servidor):**
  [`PLAN_APOLLO_INPUT_SERVIDOR.md`](https://github.com/leonidas10009/Apollo_2026/blob/main/docs/PLAN_APOLLO_INPUT_SERVIDOR.md).
  Es documentación del host, no del cliente TV.
- [`MEMORIA_ARTEMIS.md`](MEMORIA_ARTEMIS.md): memoria técnica de la base
  Artemis 2026 (motor, mandos, actualización, incidencias).
- [`AUDITORIA_ESTRUCTURAL_2026-11-29.md`](AUDITORIA_ESTRUCTURAL_2026-11-29.md):
  auditoría estructural, hallazgos P0–P3, plan de remediación y estado de las
  correcciones aplicadas.
- [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md): índice de componentes de
  terceros y licencias para revisión antes de distribuir.

---

## Limitaciones conocidas

- **Vídeo validado en el Mi Box S 2.ª gen; falta el resto de la checklist.**
  La compilación release/debug, la validación en `tv_1080p` y el vídeo HEVC en
  el box físico están completos. Queda la prueba de touchpad, mando PS5, 4K
  real y audio (ver `MEMORIA_ARTEMIS_TV.md`, sección 5.2).
- **HEVC en Amlogic.** 1.0.2-TV omite las extensiones low-latency de MediaCodec
  en `c2.amlogic.hevc.decoder`; validado con HEVC fluido en el Mi Box S 2.ª gen.
  Si otro box se queda en negro, usa **Prefer H.264**; H.264 no pasa por ese
  decoder.
- **Touchpad y mando PS5.** El mapeo de input, los ejes y los gatillos
  analógicos funcionan. La ruta de **gatillos adaptativos por Bluetooth** está
  implementada en 1.0.6-TV de forma experimental (`BluetoothHidHost.sendData` +
  HiddenApiBypass); requiere Android 9+, permiso Nearby devices en Android 12+
  y un firmware que exponga la API oculta. Queda pendiente validarla en la TV
  física y repetir la prueba de touchpad. Si falla, el log indica `UNSUPPORTED`
  o `NO_PAD` y se mantiene la ruta normal de input/rumble.
- **Lista de apps dependiente de Apollo.** El endpoint `/applist` del host
  ejecuta `proc::refresh()` de forma síncrona y puede tardar más que un
  timeout normal. Artemis TV espera hasta 20 s y, si no llega, muestra
  **Reintentar / Atrás** a los 30 s. Si el problema persiste, hay que revisar
  el host (apps, unidades, driver de display virtual o reiniciar Apollo).
- **Ratón/cursor en TV.** El cursor local está activo por defecto para no
  capturar el puntero del host. Si se desactiva para captura FPS, cerrar la
  sesión con **Back → Disconnect** antes de matar la app o el emulador.
- **4K.** El APK soporta 4K, pero la validación hecha con el AVD `tv_1080p`
  no es representativa: usa decodificación por software. Para 4K real se
  necesita una TV 4K con decodificador hardware y red suficiente
  (40–60 Mbps; Ethernet recomendado).
- **Compatibilidad de instalación.** Si una TV rechaza el APK estándar, usar
  `artemis-tv-universal.apk` o `artemis-tv-armeabi-v7a.apk`. El APK estándar es
  arm64 y exige Leanback; las variantes de sideload no lo exigen.
- Los **canales de Android TV** dependen del lanzador. En lanzadores que no los
  soportan, la acción "Añadir al inicio de Android TV" muestra un aviso y no
  rompe nada. Además, las preview programs están deprecadas en algunas
  versiones de Android TV.
- El **long-press de OK** puede variar entre mandos. Por eso existen las
  alternativas **Menú** y **Y** del gamepad.
- El teclado en pantalla depende del **IME de Leanback** de la TV. Si no
  aparece, se puede usar un teclado USB/Bluetooth o `adb shell input text`.
- El PiP está desactivado: la mayoría de Android TV no lo soporta.
- La app TV y la app móvil tienen paquetes distintos y no comparten datos.

---

## Atribución y licencia

- **Moonlight Android:** <https://github.com/moonlight-stream/moonlight-android>
- **Artemis / Moonlight Noir:** <https://github.com/ClassicOldSong/moonlight-android>
- **Apollo 2026:** <https://github.com/leonidas10009/Apollo_2026>
- **Apollo original:** <https://github.com/ClassicOldSong/Apollo>
- **Artemis 2026 (base móvil):** <https://github.com/leonidas10009/Artemis-2026>
- **Esta edición TV:** <https://github.com/leonidas10009/artemis_android_tv>

El proyecto conserva la licencia **GPLv3** del árbol de Moonlight/Artemis.
Consulta [`LICENSE.txt`](LICENSE.txt).
