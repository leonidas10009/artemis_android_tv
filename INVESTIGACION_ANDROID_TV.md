# Investigación previa — Artemis TV (Android TV)

> Documento de ingeniería para la edición dedicada de **Artemis** para Android TV.
> Fecha de investigación: **2026-11-28**; actualizado: **2026-12-06**.
> Base analizada: `E:\ProyectoProgramacion\apolo_V2026\artemis_V2026\Artemis\moonlight-android-moonlight-noir`
> Destino: `E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv`
> Repositorio: <https://github.com/leonidas10009/artemis_android_tv>
> Autor: análisis técnico de la base Artemis 2026 / Moonlight v12.2.

> **Nota de estado (2026-12-06):** este documento recoge la **investigación
> inicial**. La release publicada es **1.0.7-TV** (versionCode 8, release ID
> `471201259`). Conserva el workaround de HEVC validado en 1.0.2-TV y el
> hardening de 1.0.3-TV, e incorpora el área segura TV, las traducciones a 10
> idiomas, los gatillos DualSense por Bluetooth experimentales y, en 1.0.7, el
> rediseño de la interfaz de PC: fila única, panel por secciones y submenú de
> energía. Quedan pendientes el touchpad, la validación física del mando PS5 y
> la checklist 5.2.
> El estado actual está en [`README.md`](README.md) y
> [`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md); las cifras de gates y los
> APK actuales, en [`CHANGELOG.md`](CHANGELOG.md).

---

## 0. Resumen ejecutivo

Artemis **ya arranca en Android TV** y conserva una parte del trabajo previo de
Moonlight para TV: intent `LEANBACK_LAUNCHER`, banner 320×180, padding de
overscan, canales de TV y un caso especial de refresco de pantalla. Sin embargo,
la interfaz sigue siendo **una UI táctil de teléfono/tablet ejecutada en un
televisor**. Los problemas reales no están en el motor de streaming, sino en la
capa de interacción:

1. **No hay foco inicial ni foco visible** garantizado en la parrilla de PCs.
2. Las acciones de PC y de app viven en **bottom sheets con filas `TextView` no
   enfocables**: con un mando/remoto no se pueden activar.
3. El **long-press** (pulsación larga) es la única vía a esas acciones y en TV
   no existe long-press táctil.
4. Los **FAB de perfiles** y los iconos de la toolbar son difíciles de alcanzar
   y no tienen un foco claro.
5. El **menú en juego** muestra opciones táctiles (OSC, botón flotante, rotar)
   que no aportan en TV, y el botón **OK/Select de HDMI-CEC no funciona** en la
   actividad de juego (bug conocido de Moonlight, issue #1603).
6. El **valor por defecto de resolución es 720p**, pensado para móviles; una TV
   nueva debería partir de 1080p60.
7. La identidad, el banner y el paquete no distinguen la edición TV de la
   edición móvil.

**Conclusión:** la edición TV debe ser un proyecto independiente, con paquete
propio, manifiesto TV-only, recursos TV-first y una capa de navegación por
D-pad. **No** hace falta reescribir el cliente ni migrar a Leanback/Compose:
el pipeline de vídeo, audio, mandos y red se conserva íntegro.

---

## 1. Metodología

Se realizó una auditoría de código y de configuración, no solo de aspecto:

1. Lectura del manifiesto, Gradle, recursos, temas, layouts y cadenas.
2. Trazado del flujo de entrada de UI (`PcView`, `AppView`, `Game`, `GameMenu`,
   `ProfilesActivity`, `StreamSettings`).
3. Revisión del comportamiento existente específico de TV
   (`UiHelper`, `TvChannelHelper`, `ShortcutHelper`, `PreferenceConfiguration`,
   `Game.getDesiredRefreshRate`).
4. Contraste con los requisitos oficiales de Android TV (Leanback launcher,
   banner, touchscreen no requerido, navegación D-pad, overscan, UI a 10 pies).
5. Revisión de incidencias conocidas de Moonlight en Android TV (CEC OK/Select,
   mandos múltiples, pantallas negras en TV).
6. Definición de una matriz de cambios, riesgos, criterios de aceptación y plan
   de pruebas.

No se modificó ningún archivo de la base durante la investigación.

---

## 2. Base analizada

### 2.1 Identidad y versiones

| Elemento | Valor |
|---|---|
| Producto | Artemis (cliente Android de Apollo/Sunshine) |
| Versión de la base | **1.0.3** (`versionCode 4`) |
| Base Artemis | 20.2.7 |
| Base Moonlight | v12.2 (`b48494c`) |
| Paquete release | `com.leonidas10009.artemis2026` |
| Paquete debug | `com.leonidas10009.artemis2026.debug` |
| Paquete root | `com.leonidas10009.artemis2026.root` |
| minSdk / targetSdk / compileSdk | 21 / 36 / 37 |
| NDK | 29.0.14206865 |
| Java | 17 (desugaring activo) |
| Gradle / AGP | 9.7.1 / 9.4.0 |
| Firma release | `artemis_V2026\keystore\artemis-release.jks` |
| Núcleo nativo | `moonlight-common-c` vendorizado |
| Salida automática | `artemis_V2026\Release\artemis.apk` y `artemis-debug.apk` |

### 2.2 Estructura relevante

```
app/src/main/
├─ AndroidManifest.xml
├─ java/com/limelight/
│  ├─ PcView.java                 # lista de PCs + acciones + perfiles
│  ├─ AppView.java                # lista de apps + acciones
│  ├─ Game.java                   # streaming, entrada, PiP, orientación
│  ├─ GameMenu.java               # menú en juego (AlertDialog)
│  ├─ ProfilesActivity.java       # gestión de perfiles
│  ├─ preferences/                # ajustes + añadir PC manual
│  ├─ utils/UiHelper.java         # insets, overscan, diálogos, tablet
│  ├─ utils/TvChannelHelper.java  # canales de Android TV
│  ├─ utils/ShortcutHelper.java   # atajos + canales
│  └─ grid/                       # adaptadores GridView
└─ res/
   ├─ layout/                     # activity_pc_view, app_grid_item, ...
   ├─ values/                     # tokens Apollo, estilos, dimens
   ├─ values-sw600dp/             # overrides tablet/TV
   └─ drawable-xhdpi/atv_banner.png
```

### 2.3 Lo que ya funciona en TV

| Capacidad | Implementación | Estado |
|---|---|---|
| Aparecer en el launcher de TV | `LEANBACK_LAUNCHER` en `PcView` | Correcto |
| Banner de TV | `android:banner="@drawable/atv_banner"` (320×180 xhdpi) | Correcto, pero genérico |
| No exigir táctil | `android.hardware.touchscreen required=false` | Correcto |
| No exigir gamepad | `android.hardware.gamepad required=false` | Correcto |
| Overscan básico | `UiHelper.notifyNewRootView()` aplica 15 dp | Insuficiente para 5 % |
| Iconos grandes por defecto | `getDefaultSmallMode()` devuelve `false` en TV | Correcto |
| Refresco de pantalla | `Game.getDesiredRefreshRate()` asume TV | Correcto |
| Canales de TV | `TvChannelHelper` + `ShortcutHelper` | Funcional, poco descubrible |
| Ayuda específica | `HelpLauncher` oculta la guía de setup en Leanback | Correcto |
| PiP por defecto | `DEFAULT_ENABLE_PIP=false` | Correcto en TV |

La base demuestra que el motor y la integración TV existen. El trabajo pendiente
es de **experiencia de uso**.

---

## 3. Hallazgos: brechas concretas

### 3.1 Manifiesto y distribución

- `android.software.leanback` está declarado con `required="false"`. La app se
  ofrece también a móviles/tablets, y nada impide instalarla en un teléfono.
- El paquete, el label y el banner son los mismos que la edición móvil.
- No hay una variante TV separada: actualizar la app TV implica reconstruir la
  app móvil y viceversa.
- `POST_NOTIFICATIONS` está declarado aunque no hay notificaciones de usuario.
- No hay `screenOrientation` fija en las actividades de navegación; un TV box
  que arranque en vertical (raro, pero posible) puede mostrar la UI torcida.

### 3.2 Foco y navegación D-pad

| Pantalla | Problema | Impacto |
|---|---|---|
| `PcView` | El `GridView` no recibe `requestFocus()` al arrancar | El foco puede quedar en la toolbar o perderse |
| `PcView` | La toolbar usa iconos sin fondo de foco TV | No se ve qué acción está seleccionada |
| `GridView` | Selector por defecto, poco visible | El usuario no sabe qué tarjeta está enfocada |
| `AppView` | `requestFocus()` sí existe, pero el selector es tenue | Foco funcional pero poco claro |
| Tarjetas | No hay `listSelector` propio ni animación de foco | Sensación de app móvil |
| `ProfilesActivity` | El FAB está abajo a la derecha y la fila no es enfocable | Difícil de descubrir/activar |
| `StreamSettings` | Preferencias con foco por defecto, sin tema TV | Legible pero sin identidad TV |

`GridView` sí responde a D-pad cuando tiene el foco; el problema es **llegar a
él y verlo**.

### 3.3 Acciones inaccesibles con remoto

`PcView.showPcActions()` y `AppView.showAppActions()` crean un
`BottomSheetDialog` con filas `TextView`. Esas filas:

- No tienen `android:focusable="true"`.
- Solo responden a `OnClickListener` táctil.
- No reciben foco con D-pad.

Resultado: en TV no se puede despertar un PC, emparejarlo, ver detalles,
eliminarlo, ocultar una app, etc. Es el defecto más grave de la edición actual.

Además, el acceso a esas acciones es un **long-press** (`setOnItemLongClickListener`),
gesto que no existe en un remoto. En la parrilla, `DPAD_CENTER` hace clic normal;
no hay un botón "Opciones".

### 3.4 Menú en juego

`GameMenu` usa `AlertDialog` con `ArrayAdapter`, lo cual **sí** es navegable con
D-pad, pero:

- Muestra opciones táctiles: controlador en pantalla, botón flotante, teclado
  virtual, sensibilidad táctil, rotar pantalla, modo ratón.
- No hay separación visual entre acciones de sesión y acciones táctiles.
- El botón OK/Select de un remoto por HDMI-CEC se recibe como
  `KEYCODE_DPAD_CENTER` con `SOURCE_HDMI`; `Game` no lo traduce a `ENTER`, así
  que no llega al host (issue #1603 de Moonlight; PR #1622 pendiente).
- El D-pad del remoto sí llega como flechas, pero el "OK" no.

### 3.5 Ajustes y alta manual de PC

- `AddComputerManually` usa un layout heredado con fondo `#1A1A1A`, título
  `textAppearanceLarge` y campos pequeños; funciona, pero parece de teléfono.
- Depende del IME de Leanback; en algunos TV boxes el teclado en pantalla no
  aparece si el campo no pide foco explícitamente. El layout ya tiene
  `requestFocus`, pero conviene reforzarlo y agrandar el campo.
- No hay pistas de uso ("introduce la IP del PC", "el PC debe estar en la misma
  red").
- `StreamSettings` no tiene barra de título propia; se sale con Back. En TV es
  aceptable, pero conviene una cabecera y texto mayor.

### 3.6 Perfiles

- `ProfilesActivity` usa un `FloatingActionButton` para crear perfiles.
- `row_profile.xml` tiene `RadioButton`, editar y borrar; esos controles sí son
  enfocables, pero la fila completa no.
- El texto es de 16/12 sp; a 3 m se queda corto.
- El estado vacío dice "Tap +", poco apropiado para TV.
- No hay botón "Nuevo perfil" visible arriba.

### 3.7 Defaults de streaming

- `DEFAULT_RESOLUTION = "1280x720"` y `DEFAULT_FPS = "60"`.
- El bitrate por defecto se calcula: 720p60 ≈ 10 Mbps; 1080p60 ≈ 20 Mbps.
- En una TV 1080p/4K, arrancar en 720p es una mala primera impresión.
- El resto de defaults son razonables para TV: OSC apagado, botón flotante
  apagado, PiP apagado, fullscreen activo, USB driver activo, frame pacing
  "latency".

### 3.8 Integración con el launcher de TV

- `TvChannelHelper` crea un canal por PC y programas por app, y
  `ShortcutHelper.reportGameLaunched()` lo alimenta al lanzar un juego.
- El usuario no puede pedir "añadir esta app a la pantalla de inicio" desde la
  UI; solo se crea al lanzarla.
- En TV, `CREATE_SHORTCUT_ID` (atajo fijado) puede no estar soportado y no es
  la vía natural; el canal de TV sí lo es.
- Los canales/preview programs están deprecados en algunas versiones de Android
  TV, pero siguen siendo el mecanismo disponible para lanzadores compatibles.

### 3.9 Red, almacenamiento y otras particularidades TV

- **Red:** la TV puede usar Ethernet; el descubrimiento mDNS funciona, pero
  algunos routers bloquean multicast. La alta manual por IP debe estar siempre
  a mano.
- **Almacenamiento:** no hay selector de archivos cómodo; exportar `.art` o
  perfiles con `ACTION_CREATE_DOCUMENT` no es prioritario en TV.
- **Notificaciones:** Android TV no tiene bandeja de notificaciones; el permiso
  `POST_NOTIFICATIONS` no aporta.
- **PiP:** muchos TV no lo soportan; debe quedar desactivado.
- **Teclado:** el IME de Leanback es una rejilla; hay que dar tiempo y foco.
- **Mando:** además del remoto, el usuario puede conectar un gamepad Bluetooth/
  USB; la app ya lo soporta, pero la UI debe poder navegarse con D-pad.
- **Rendimiento:** los TV boxes son más lentos que un móvil; conviene no
  añadir animaciones costosas ni bibliotecas nuevas.

### 3.10 Hallazgo posterior: `/applist` y timeout de 7 s

Durante la validación en Google TV se reprodujo el bloqueo de "Refreshing
apps…". El cliente registraba `SocketTimeoutException` en
`https://host:47984/applist`, mientras el poll HTTP a `47989` funcionaba. El
host aceptaba TCP/TLS en 47984, pero no devolvía la respuesta HTTP a tiempo:
Apollo ejecuta `proc::refresh()` de forma síncrona dentro del handler
`/applist`, y ese refresh puede esperar al driver de display virtual o a la
terminación de apps. Con `NvHTTP.READ_TIMEOUT = 7000`, el cliente cerraba
antes de recibir la lista y reintentaba indefinidamente.

Corrección de la edición TV: cliente OkHttp dedicado con **20 s** de read
timeout solo para `/applist`, aviso a los **30 s** con Reintentar/Atrás y
cierre del spinner. Con eso la lista cargó en el emulador Google TV. La
solución de fondo corresponde al host (cachear o desacoplar el refresh).

---

## 4. Requisitos de Android TV aplicables

Extraídos de la documentación oficial y de la guía de calidad para TV:

| Requisito | Decisión para Artemis TV |
|---|---|
| `CATEGORY_LEANBACK_LAUNCHER` | Mantener en `PcView` |
| Banner 320×180 con texto | Nuevo banner "ARTEMIS TV" en xhdpi |
| `android.software.leanback required=true` | Sí: build TV-only |
| `android.hardware.touchscreen required=false` | Sí |
| `android.hardware.gamepad required=false` | Sí |
| Navegación completa con D-pad | Sí, en todas las pantallas |
| Foco visible | Selector propio + `actionBarItemBackground` |
| UI a 10 pies | Textos ≥ 18 sp, tarjetas ≥ 200 dp, espaciado amplio |
| Overscan | 24–32 dp de margen seguro |
| Sin dependencia de hover/touch | Acciones por OK, long-press OK, Menú/Y |
| Orientación horizontal | `screenOrientation="landscape"` en actividades |
| Sin notificaciones | Retirar `POST_NOTIFICATIONS` |
| Sin PiP obligatorio | PiP desactivado en TV |
| Arranque claro | Foco inicial en la parrilla o en "Añadir PC" |

> Nota: Android TV no exige usar Leanback. La guía oficial permite adaptar una
> app existente. Se conserva la arquitectura Artemis para no tocar vídeo,
> audio, mandos ni protocolo.

---

## 5. Decisiones de arquitectura

### 5.1 Proyecto independiente, no un flavor de la app móvil

**Decisión:** crear `artemis_android_tv` como proyecto Gradle autónomo, copiando
el código fuente y el núcleo nativo de Artemis 2026.

**Motivos:**

- Permite instalar la edición TV junto a la móvil.
- Evita que un cambio de UI TV rompa la app móvil.
- Permite un manifiesto TV-only (`leanback required=true`) sin afectar a móvil.
- Mantiene el pipeline de streaming idéntico y actualizable desde la base.

**Consecuencia:** los datos (PCs emparejados, perfiles, ajustes) no se comparten
con la app móvil. Es esperado en dos paquetes distintos.

### 5.2 Identidad

| Elemento | Valor |
|---|---|
| Proyecto | `artemis_android_tv` |
| applicationId | `com.leonidas10009.artemis2026.tv` |
| Debug | `com.leonidas10009.artemis2026.tv.debug` |
| Label | **Artemis TV** |
| Versión actual | **1.0.7-TV** (`versionCode 8`, publicada) |
| Firma | misma keystore de Artemis 2026 (misma clave, paquete distinto) |
| Salida | `Release\artemis-tv.apk`, `Release\artemis-tv-debug.apk` |

La firma con la misma clave permite actualizar la edición TV sin desinstalar y
mantiene la confianza del desarrollador. El paquete distinto evita conflictos
con la app móvil.

### 5.3 Sin Leanback/Compose

**Decisión:** no introducir `androidx.leanback` ni reescribir en Compose.

**Motivos:**

- La UI actual ya tiene tarjetas, grids y un tema coherente con Apollo.
- Leanback obliga a repensar navegación, tarjetas y preferencias; el coste y el
  riesgo de regresión son altos.
- El objetivo es TV-first, no una app de catálogo de vídeo.
- Se puede conseguir una experiencia TV sólida con `GridView`, foco, selectores
  y diálogos nativos.

Se añade una **capa TV** pequeña y aislada (`TvUiHelper`, `TvActionDialog`)
para no contaminar la lógica de streaming.

### 5.4 Diálogos de acciones en lugar de bottom sheets

**Decisión:** en la edición TV, las acciones de PC y app se muestran en un
`AlertDialog` con lista enfocable, no en `BottomSheetDialog`.

**Motivos:**

- El bottom sheet actual usa filas no enfocables.
- Un diálogo centrado es el patrón nativo de TV para menús contextuales.
- `AlertDialog` ya se usa en `GameMenu` y funciona con D-pad.
- Permite un selector de fila visible y un título claro.

Se mantiene la misma lógica de acciones (`handlePcAction`, `handleAppAction`),
solo cambia la presentación.

### 5.5 Recursos TV-first

**Decisión:** la base `values/` y `values-sw600dp/` se ajustan a TV. No se usa
`values-television` como único mecanismo, porque el qualifier `sw600dp` tiene
precedencia sobre `television` y muchos TV reportan `sw600dp`; una carpeta
`values-television` sola quedaría silenciada por `values-sw600dp`.

Se mantienen ambos juegos de dimensiones alineados con TV:

- Base: TV boxes de 720p / densidad baja.
- `sw600dp`: TVs 1080p/4K (mayoría).

### 5.6 Navegación por D-pad

Patrón adoptado:

| Gesto | Acción |
|---|---|
| D-pad | Mover foco |
| OK / Enter / A | Acción principal (abrir PC, iniciar app) |
| Mantener OK 550 ms | Abrir acciones del elemento |
| Menú / Y | Abrir acciones del elemento (alternativa) |
| Atrás | Subir de pantalla / abrir menú en juego |
| Botones de acción | Añadir PC, Ajustes, Perfiles y Salir siempre visibles; la Ayuda está en Ajustes y en la pantalla vacía |

Se implementa long-press por software sobre `DPAD_CENTER`/`ENTER`/`BUTTON_A`,
porque `OnItemLongClickListener` solo recibe long-press táctil.

### 5.7 TV-only, pero tolerante

Aunque el manifiesto exige Leanback, el código usa `TvUiHelper.isTv()` para
decidir comportamiento. Esto permite:

- Probar la build en un emulador de teléfono/tablet sin que se rompa.
- Mantener un fallback si un TV box no declara `television` pero sí Leanback.
- Documentar y depurar con más facilidad.

---

## 6. Matriz de cambios

### 6.1 Proyecto y build

| Archivo | Cambio |
|---|---|
| `app/build.gradle` | applicationId `.tv`, versión 1.0.7-TV, label Artemis TV, salida `artemis-tv.apk`, un solo flavor `nonRoot_game` |
| `keystore.properties` | Ruta a la keystore de Artemis 2026 |
| `local.properties` | SDK local |
| `AndroidManifest.xml` | `leanback required=true`, landscape, `CAPTURE_KEYBOARD` y `POST_NOTIFICATIONS` protegidos, banner TV |
| `res/drawable-xhdpi/atv_banner.png` | Nuevo banner 320×180 "ARTEMIS TV" |

### 6.2 Recursos y tema

| Archivo | Cambio |
|---|---|
| `values/colors.xml` | Colores de foco/estado TV |
| `values/dimens.xml` | Tarjetas, textos, spacing y toolbar TV |
| `values-sw600dp/dimens.xml` | Ajuste TV 1080p/4K |
| `values/styles.xml` | `Widget.Artemis.TvButton`, tema TV, `actionBarItemBackground` |
| `drawable/tv_grid_selector.xml` | Borde ámbar de foco en tarjetas |
| `drawable/tv_toolbar_item_bg.xml` | Foco de iconos de toolbar |
| `color/tv_button_*.xml` | Estados de botones TV |
| `layout/tv_dialog_item.xml` | Fila de diálogo TV (20 sp, 64 dp) |
| `layout/activity_pc_view.xml` | Fila de acciones única, barra solo con Buscar, hint bar, sin FAB |
| `layout/activity_app_view.xml` | Hint bar, sin FAB |
| `layout/activity_profiles.xml` | Cabecera + "Nuevo perfil", sin FAB |
| `layout/activity_add_computer_manually.xml` | Alta manual TV-first |
| `layout/pc_grid_view.xml`, `app_grid_view*.xml` | Selector de foco TV |
| `layout/row_profile.xml` | Filas más grandes y legibles |
| `menu/pc_view_menu.xml`, `app_view_menu.xml` | Acción Perfiles |
| `values/strings.xml`, `values-es/strings.xml` | Cadenas TV |

### 6.3 Código

| Archivo | Cambio |
|---|---|
| `utils/TvUiHelper.java` (nuevo) | `isTv`, long-press, foco inicial |
| `utils/TvActionDialog.java` (nuevo) | Diálogo de acciones TV enfocable |
| `PcView.java` | Fila de acciones, foco, long-press, panel del PC por secciones y submenú de energía |
| `AppView.java` | Foco, long-press, acciones en diálogo, perfiles, canal TV |
| `Game.java` | CEC OK→Enter, PiP desactivado en TV |
| `GameMenu.java` | Ocultar opciones táctiles, filas TV |
| `ShortcutHelper.java` | `addGameToTvChannel()` |
| `PreferenceConfiguration.java` | Resolución por defecto 1080p60 |
| `ProfilesActivity.java` | Botón "Nuevo perfil" y foco inicial |
| `AddComputerManually.java` | Foco/IME y textos TV (si hace falta) |

### 6.4 Lo que NO se toca

- `MediaCodecDecoderRenderer`, `StreamContainer`, `StreamView`.
- `MoonBridge`, `simplejni.c`, `moonlight-common-c`.
- `ControllerHandler` y mapeo de mandos.
- `KeyboardTranslator`, salvo el remapeo CEC en `Game`.
- Protocolo Apollo, portapapeles, Virtual Display, SBS 3D.
- Firma y keystore (solo se reutiliza).

Esto reduce el riesgo de regresión a la capa de presentación y entrada de UI.

---

## 7. Diseño de la experiencia TV

### 7.1 Inicio (PCs)

```
┌──────────────────────────────────────────────────────────┐
│  Artemis TV                         Apollo 2026 · v1.0.7 │  toolbar 72 dp
│  [Buscar]                                                │
├──────────────────────────────────────────────────────────┤
│  [ + Añadir PC ] [ Ajustes ] [ Perfiles ] [ Salir ]      │  action row 56 dp
├──────────────────────────────────────────────────────────┤
│                                                          │
│   ┌────────┐   ┌────────┐   ┌────────┐                   │
│   │  PC 1  │   │  PC 2  │   │  PC 3  │                   │  grid
│   │ Online │   │ Offline│   │ Online │                   │
│   └────────┘   └────────┘   └────────┘                   │
│                                                          │
├──────────────────────────────────────────────────────────┤
│  OK: abrir · Mantén OK: menú del PC · Atrás: salir       │  hint 40 dp
└──────────────────────────────────────────────────────────┘
```

- Foco inicial: primera tarjeta si hay PCs; si no, "Añadir PC".
- Foco de tarjeta: borde ámbar de 3 dp + tinte suave.
- OK: abre apps / empareja / acciones si offline.
- Long-press OK o Menú/Y: abre el panel del PC.
- Sin FAB de perfiles: va a la fila de acciones (la barra superior no duplica
  acciones; solo conserva Buscar).
- El panel del PC agrupa Encender, Emparejar, Sesión, Equipo, Energía y
  Gestión. Energía es un submenú con los comandos del host.

### 7.2 Lista de apps

```
┌──────────────────────────────────────────────────────────┐
│  ←  Living Room PC                         [Buscar]      │
├──────────────────────────────────────────────────────────┤
│  [ Perfiles ] [ Ajustes ]                                │  action row
├──────────────────────────────────────────────────────────┤
│   ┌────────┐  ┌────────┐  ┌────────┐  ┌────────┐         │
│   │ Steam  │  │ Kodi   │  │ Game   │  │ Desktop│         │
│   └────────┘  └────────┘  └────────┘  └────────┘         │
├──────────────────────────────────────────────────────────┤
│  OK: iniciar · Mantén OK: opciones · Atrás: volver       │
└──────────────────────────────────────────────────────────┘
```

- La barra superior solo conserva Buscar y Atrás; Perfiles y Ajustes están en
  la fila de acciones, sin duplicados.
- Acciones: iniciar/reanudar, cerrar, ocultar, detalles, añadir al inicio de
  Android TV.
- Se ocultan en TV las acciones de atajo fijado y exportación `.art`.
- La Ayuda está en Ajustes.

### 7.3 Menú en juego

- Se mantienen: desconectar, salir, portapapeles, comandos de servidor, HUD,
  teclado, teclas especiales, potencia.
- Se ocultan en TV: controlador en pantalla, botón flotante, teclado virtual,
  sensibilidad táctil, rotar pantalla, modo ratón.
- OK del remoto funciona como Enter en el host (CEC fix).
- Back abre el menú (comportamiento actual, default `enableBackMenu=true`).

### 7.4 Perfiles y ajustes

- Perfiles: cabecera con "Nuevo perfil"; filas de 72 dp; radio/editar/borrar
  enfocables; texto 18/14 sp.
- Ajustes: tema TV con foco visible; texto legible; sin dependencia de touch.
- Alta manual: campo grande, botón "Añadir", pista de IP y red local.

---

## 8. Riesgos y mitigaciones

| Riesgo | Probabilidad | Impacto | Mitigación |
|---|---|---|---|
| Un TV box no reporta `television` | Media | Recursos TV no aplican | Base `values` y `sw600dp` ya TV-first; `TvUiHelper` detecta Leanback |
| El long-press D-pad varía por remoto | Media | No se abren acciones | Alternativa Menú/Y + fila de acciones visible |
| `AlertDialog` con lista no muestra foco en algún lanzador | Baja | Mala visibilidad | Selector propio en el `ListView` + `requestFocus()` |
| El IME de Leanback no aparece | Baja | No se puede añadir PC | Campo con `requestFocus`, `windowSoftInputMode=stateVisible`, entrada por IP + fallback ADB |
| Cambios de UI rompen el stream | Baja | Regresión grave | No se toca el pipeline; pruebas de humo de conexión/vídeo/audio/mando |
| Canales TV deprecados | Media | "Añadir al inicio" no aparece | Acción opcional con toast; no es camino crítico |
| Firma/paquete distinto | Baja | No actualiza la app móvil | Es intencional; documentado |
| 4K/HDR/refresco | Media | Configuración incorrecta | Defaults 1080p60; usuario puede subir; se conserva la lógica TV de refresco |
| Rendimiento del TV box | Media | UI lenta | Sin Leanback/Compose; animaciones mínimas; R8 activo |
| Keystore no encontrada | Baja | Release sin firmar | `keystore.properties` con ruta absoluta y verificación previa |

---

## 9. Plan de implementación

### Fase 1 — Proyecto y manifiesto TV

1. Copiar el proyecto base sin `.git`, `.gradle` ni `build`.
2. Cambiar identidad: paquete `.tv`, label, versión, banner.
3. Manifiesto TV-only, landscape, sin notificaciones.
4. Ajustar Gradle, keystore y salida de APKs.
5. Compilar una primera release para validar la base.

### Fase 2 — Capa de foco y navegación

1. `TvUiHelper` y `TvActionDialog`.
2. Selectores de foco en grids y toolbar.
3. Foco inicial en `PcView`/`AppView`/`ProfilesActivity`.
4. Long-press OK + Menú/Y.
5. Fila de acciones única de `PcView`.

### Fase 3 — Acciones y pantallas TV

1. Sustituir bottom sheets por diálogos TV en PCs y apps.
2. Acción "Añadir al inicio de Android TV".
3. Perfiles TV-first.
4. Alta manual TV-first.
5. Menú en juego TV-first.

### Fase 4 — Entrada y defaults

1. CEC OK→Enter.
2. PiP desactivado en TV.
3. Resolución por defecto 1080p60.
4. Revisión de opciones táctiles.

### Fase 5 — Validación y documentación

1. Build release + debug firmados.
2. Validación estática (XML, recursos, JNI, R8).
3. Checklist de pruebas en TV física/emulador.
4. `MEMORIA_ARTEMIS_TV.md` y `README_TV.md`.
5. APKs en `Release`.

---

## 10. Criterios de aceptación

- [ ] La app aparece en el launcher de Android TV con banner propio.
- [ ] Se instala en un dispositivo sin pantalla táctil.
- [ ] `PcView` recibe foco al arrancar; se ve claramente la tarjeta enfocada.
- [ ] Se puede navegar por todas las tarjetas, la fila de acciones y la búsqueda solo con D-pad.
- [ ] OK abre un PC/app; long-press OK (o Menú/Y) abre acciones.
- [ ] Todas las acciones de PC y app se pueden ejecutar con D-pad.
- [ ] Perfiles: crear, activar, editar y borrar con D-pad.
- [ ] Ajustes: navegables y legibles; los diálogos se manejan con D-pad.
- [ ] Alta manual: el campo recibe foco y el IME permite escribir la IP.
- [ ] En juego, Back abre el menú; OK del remoto llega como Enter.
- [ ] El menú en juego no muestra opciones táctiles inútiles.
- [ ] La resolución por defecto es 1080p60 (nuevas instalaciones).
- [ ] `assembleNonRoot_gameRelease` y `...Debug` compilan y firman.
- [ ] `Release\artemis-tv.apk` y `artemis-tv-debug.apk` existen.
- [ ] Documentación de TV actualizada.

---

## 11. Plan de pruebas

### 11.1 Estáticas

- Validar todos los XML con parser.
- Verificar que cada `R.id`, `R.layout`, `R.string` y `R.drawable` referenciado
  existe.
- Verificar que no quedan referencias a `profilesButton` (FAB eliminado).
- Verificar que los métodos JNI no se han tocado.
- Ejecutar `lintVital` y R8 en release.

### 11.2 Build

```powershell
cd E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleNonRoot_gameDebug --no-daemon
.\gradlew.bat :app:assembleNonRoot_gameRelease --no-daemon
```

### 11.3 En dispositivo/emulador TV

- Launcher: icono/banner, arranque.
- D-pad: recorrido completo de PCs, apps, perfiles, ajustes, alta manual.
- OK, long-press OK, Menú/Y, Back.
- Emparejamiento y conexión con Apollo.
- Vídeo H.264/HEVC, audio estéreo/5.1, mando Bluetooth/USB.
- Menú en juego y CEC OK.
- Descubrimiento mDNS + alta manual por IP.
- Cambio de resolución/refresco/HDR.
- Salida y reentrada sin perder foco.

### 11.4 Matriz mínima de dispositivos

| Dispositivo | Android | Prioridad |
|---|---|---|
| Google TV / Chromecast | 12–14 | Alta |
| Nvidia Shield TV | 11–14 | Alta |
| Fire TV Stick 4K | Fire OS 7/8 | Alta |
| TV box Amlogic genérico | 9–13 | Media |
| Emulador Android TV | 33/36 | Media |

---

## 12. Mantenimiento

- La edición TV parte de Artemis 2026 1.0.3. Para actualizar:
  1. Actualizar la base móvil.
  2. Copiar solo los archivos de motor/protocolo que hayan cambiado.
  3. Reaplicar la capa TV (manifest, recursos, `TvUiHelper`, `TvActionDialog`,
     `PcView`, `AppView`, `GameMenu`, `Game`).
  4. Compilar y repetir la checklist.
- Mantener el paquete `.tv` y la firma.
- No mezclar recursos TV en la app móvil.
- Documentar cada divergencia en `MEMORIA_ARTEMIS_TV.md`.

---

## 13. Fuentes consultadas

- Android Developers — *Get started with TV apps*:
  https://developer.android.com/training/tv/start/start
- Android Developers — *TV app quality*:
  https://developer.android.com/distribute/essentials/quality/tv
- Android Developers — *Design for TV*:
  https://developer.android.com/design/tv
- Android Developers — *TV app icon and banner guidelines*:
  https://developer.android.com/design/ui/tv/guides/system/tv-app-icon-guidelines
- Moonlight Android — issue #1603 (HDMI-CEC OK/Select):
  https://github.com/moonlight-stream/moonlight-android/issues/1603
- Moonlight Android — PR #1622 (fix CEC):
  https://github.com/moonlight-stream/moonlight-android/pull/1622
- Documentación interna: `MEMORIA_ARTEMIS.md` (Artemis 2026).

---

## 14. Conclusión

La edición TV no necesita un cliente nuevo. Necesita **una capa de interacción
TV** sobre el cliente existente: foco visible, acciones accesibles con D-pad,
diálogos nativos, defaults de TV y una identidad propia. Ese es exactamente el
alcance de `artemis_android_tv`: conservar el motor probado de Artemis y
convertir la experiencia de 10 pies en algo natural.
