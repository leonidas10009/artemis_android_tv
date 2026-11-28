# MEMORIA ARTEMIS TV 2026

> Documento de trabajo de la **edición Android TV** de Artemis 2026.
> Última actualización: **2026-11-28**.
> Proyecto: `E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv`
> Repositorio: <https://github.com/leonidas10009/artemis_android_tv>
> Versión: **Artemis TV 1.0.0-TV (versionCode 1)**
> Base: **Artemis 1.0.3** + **Moonlight v12.2** (`b48494c`).

---

## 0. Resumen ejecutivo

- **Estado:** edición TV creada, adaptada, compilada y firmada.
- **Release:** `Release\artemis-tv.apk` (arm64-v8a, firmado con la keystore
  de Artemis 2026).
- **Debug:** `Release\artemis-tv-debug.apk` (arm64-v8a, clave debug).
- **Paquete:** `com.leonidas10009.artemis2026.tv` (`...tv.debug` en debug).
- **Manifiesto:** TV-only (`android.software.leanback required=true`),
  landscape, banner propio, sin `POST_NOTIFICATIONS`.
- **UI:** foco D-pad, fila de acciones, diálogos de acciones, long-press OK,
  perfiles TV-first, menú en juego sin opciones táctiles.
- **Entrada:** OK/Select por HDMI-CEC remapeado a Enter; PiP desactivado en TV.
- **Defaults:** 1080p60 en instalaciones nuevas.
- **Validación:** build release/debug correctos, R8/lintVital correctos,
  firma verificada. **Pendiente:** prueba en TV física/emulador TV.

---

## 1. Identidad y versiones

| Elemento | Valor |
|---|---|
| Producto | Artemis TV |
| Versión | **1.0.0-TV** |
| versionCode | **1** |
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
- `applicationId` `.tv`, label **Artemis TV**, versión `1.0.0-TV`.
- Un solo flavor `nonRoot_game`; se eliminó el flavor `root`.
- Exportación automática a `Release\artemis-tv.apk` y
  `Release\artemis-tv-debug.apk`.
- `AndroidManifest.xml`:
  - `android.software.leanback required="true"`.
  - `android.hardware.touchscreen required="false"`.
  - `screenOrientation="landscape"` en actividades de navegación.
  - `POST_NOTIFICATIONS` retirado.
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
  - Fila de acciones: Añadir PC, Ajustes, Perfiles, Ayuda.
  - Hint inferior: "OK abrir · Mantén OK opciones · Atrás salir".
  - Foco inicial en la primera tarjeta; si no hay PCs, en Añadir PC.
  - Acciones de PC en diálogo TV (despertar, emparejar, apps, energía,
    detalles, eliminar).
  - Perfiles accesibles desde toolbar y fila de acciones.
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
  - `notifyNewRootView` / overscan de 24 dp.
- `PreferenceConfiguration`:
  - `DEFAULT_RESOLUTION = "1920x1080"`.

### 3.4 Canales de TV

- `TvChannelHelper.createTvChannel()` y `addGameToChannel()` ahora devuelven
  `boolean` para saber si el lanzador aceptó la operación.
- `ShortcutHelper.addGameToTvChannel()` añade explícitamente una app al canal
  de inicio de Android TV.
- La acción muestra toast de éxito o aviso si el lanzador no lo soporta.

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

### 4.3 Resultados

- `assembleNonRoot_gameDebug`: **BUILD SUCCESSFUL** (~1m 5s).
- `assembleNonRoot_gameRelease`: **BUILD SUCCESSFUL** (~1m 58s).
- `lintVital`: correcto.
- R8: correcto.
- Firma release: verificada v1/v2.
- APKs:
  - `Release\artemis-tv.apk` (~38,7 MB).
  - `Release\artemis-tv-debug.apk` (~41,5 MB).

> Los APKs están en `.gitignore` (`*.apk`). Se publican como assets de GitHub
> Releases, no dentro del historial Git.

### 4.4 Verificación del manifiesto

`aapt dump badging` confirma:

- `package: com.leonidas10009.artemis2026.tv.debug`
- `versionName='1.0.0-TV'`, `versionCode='1'`
- `application-label:'Artemis TV'`
- `banner='res/drawable-xhdpi-v4/atv_banner.png'`
- `leanback-launchable-activity: com.limelight.PcView`
- `uses-feature: android.software.leanback` (required)
- `uses-feature-not-required: android.hardware.touchscreen`
- `uses-feature: android.hardware.screen.landscape` (por la orientación fija)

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

### 5.2 Pendiente en TV física/emulador TV

- [ ] Instalación y arranque desde el launcher.
- [ ] Foco inicial y recorrido completo con D-pad.
- [ ] OK corto vs. long-press OK vs. Menú/Y.
- [ ] Acciones de PC: despertar, emparejar, apps, energía, detalles, eliminar.
- [ ] Acciones de app: iniciar, cerrar, ocultar, detalles, añadir al inicio.
- [ ] Perfiles: crear, activar, editar, borrar.
- [ ] Ajustes: navegación y diálogos con D-pad.
- [ ] Alta manual: foco del campo e IME de Leanback.
- [ ] Emparejamiento y conexión con Apollo.
- [ ] Vídeo H.264/HEVC, audio estéreo/5.1, mando Bluetooth/USB.
- [ ] Back abre el menú en juego; OK del remoto llega como Enter.
- [ ] Cambio de resolución/refresco/HDR.
- [ ] Descubrimiento mDNS y alta manual por IP.
- [ ] Salida/reentrada sin perder foco.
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

1. **Sin prueba física todavía.** El entorno no tenía TV ni emulador TV
   instalado. La compilación y la validación estática están completas; la
   checklist 5.2 es obligatoria antes de publicar una release estable.
2. **Long-press variable.** Algunos remotos no repiten `DPAD_CENTER` como se
   espera. Menú/Y siguen funcionando; la fila de acciones cubre lo esencial.
3. **IME de Leanback.** Si no aparece, usar teclado USB/Bluetooth o ADB.
4. **Canales TV.** Dependen del lanzador y de la versión de Android TV; las
   preview programs están deprecadas en algunas versiones.
5. **Paquete distinto.** No actualiza la app móvil ni comparte datos.
6. **PiP desactivado.** Es intencional en TV.
7. **Keystore.** No está en el repositorio; `keystore.properties` está ignorado.

---

## 7. Repositorio y publicación

- Repositorio: <https://github.com/leonidas10009/artemis_android_tv>
- Rama principal: `main`.
- APKs: publicar en **Releases** como `artemis-tv.apk` y
  `artemis-tv-debug.apk`.
- No subir:
  - `keystore.properties`
  - `local.properties`
  - `keystore/`
  - `build/`, `.gradle/`
  - APKs (están en `.gitignore`; usar Releases).

### 7.1 Primer push

```powershell
cd E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv
git init -b main
git add -A
git commit -m "Artemis TV 1.0.0-TV: Android TV edition"
git remote add origin https://github.com/leonidas10009/artemis_android_tv.git
git push -u origin main
```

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
| `utils/TvActionDialog.java` | Diálogos de acciones TV |
| `PcView.java` | Inicio, foco, action row, acciones de PC |
| `AppView.java` | Apps, foco, acciones, canal TV |
| `GameMenu.java` | Menú en juego TV-first |
| `Game.java` | CEC OK→Enter, PiP, stream |
| `ProfilesActivity.java` | Perfiles TV-first |
| `PreferenceConfiguration.java` | Default 1080p60 |
| `values/dimens.xml` | Tamaños TV base |
| `values-sw600dp/dimens.xml` | Tamaños TV 1080p/4K |
| `INVESTIGACION_ANDROID_TV.md` | Auditoría y decisiones |
| `README.md` | Presentación del repositorio |

---

## 10. Estado final

La edición TV está **lista para validación en dispositivo**. El motor de
streaming se conserva sin cambios y la experiencia de 10 pies está cubierta:
foco, acciones, perfiles, ajustes, alta manual, menú en juego y CEC. El
siguiente paso es instalar `artemis-tv-debug.apk` en una TV/emulador TV y
recorrer la checklist 5.2 antes de publicar la release como estable.
