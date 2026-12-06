# Estado de traducciones — Artemis TV

**Fecha:** 2026-12-06  
**Base:** 760 cadenas en `app/src/main/res/values/strings.xml`.

## 1. Resumen

Se revisaron los textos de la interfaz y se corrigieron dos problemas de fondo:

1. **Textos en inglés incorrectos o con erratas** en la base (gramática,
   mayúsculas, una `s` suelta dentro de `<resources>`, “Pin” → “PIN”, etc.).
2. **Codificación doble UTF-8** en casi todos los archivos de idioma. Muchas
   cadenas se veían como `gelÃ¶scht`, `ÐŸ...` o `æ–‡...` porque los bytes UTF-8
   se habían vuelto a codificar. Se repararon **27 archivos** de locale; los
   caracteres alemanes, franceses, rusos y chinos ya se muestran bien.

Después se añadió un **bloque prioritario de 105 cadenas de la interfaz TV** a
diez idiomas: español, francés, alemán, italiano, portugués de Brasil, ruso,
chino simplificado, japonés, coreano y chino tradicional.

La versión **1.0.7-TV** añade **27 claves nuevas**: panel del PC, secciones,
estados `Sin emparejar`/`En sesión`, submenú de energía, ayuda del host,
confirmaciones de suspender/cerrar sesión/bloquear y textos del diálogo de
energía. Están traducidas en los diez idiomas TV.

## 2. Cobertura de la base (760 cadenas)

| Locale | Cadenas | Cobertura | Nota |
|---|---:|---:|---|
| `values-zh-rTW` | 730 | 96,1 % | UI TV + casi toda la app |
| `values-ru` | 723 | 95,1 % | UI TV + casi toda la app |
| `values-zh-rCN` | 724 | 95,3 % | UI TV + casi toda la app |
| `values-fr` | 631 | 83,0 % | UI TV + ajustes principales |
| `values-vi` | 533 | 70,1 % | Codificación reparada |
| `values-es` | 375 | 49,3 % | UI TV completa; ajustes avanzados parciales |
| `values-de` | 371 | 48,8 % | UI TV completa; ajustes avanzados parciales |
| `values-it` | 357 | 47,0 % | UI TV completa; ajustes avanzados parciales |
| `values-ko` | 357 | 47,0 % | UI TV completa; ajustes avanzados parciales |
| `values-pt-rBR` | 341 | 44,9 % | UI TV completa; ajustes avanzados parciales |
| `values-ja` | 259 | 34,1 % | UI TV completa; ajustes avanzados parciales |
| `values-ckb`, `values-fa` | 0 | 0 % | Archivos sin cadenas; se usa inglés |

> La cobertura total incluye cadenas antiguas de depuración, gráficas de
> rendimiento y ajustes avanzados que no forman parte de la navegación TV.

## 3. Bloque prioritario TV (105 cadenas)

Incluye:

- Botones de la fila de acciones: Añadir PC, Ajustes, Perfiles, Salir,
  Buscar, Apoyar.
- Pistas de mando de `PcView`, `AppView` y Perfiles.
- Tarjetas de PC: En línea, Desconectado, Actualizando, Sin emparejar,
  En sesión.
- Panel del PC: Encender, Emparejar, Sesión, Equipo, Energía, Gestión,
  Apagar/reiniciar y más.
- Perfiles: crear, elegir, activar, desactivar, borrar, confirmar y errores.
- Acciones de app: ocultar/mostrar, añadir al canal, exportar, iniciar en
  pantalla virtual/principal, cerrar y reiniciar.
- Energía remota: apagar, reiniciar, suspender, cerrar sesión, bloquear,
  cancelar apagado, comandos personalizados y confirmaciones.
- Menú del juego: desconectar, cerrar sesión, área segura TV, menú avanzado,
  comandos de servidor, teclas especiales, overlay de rendimiento.
- Errores de HDR/decodificadores y timeout de la lista de apps.

Estado tras esta revisión:

| Idioma | Bloque prioritario | Verificación visual |
|---|---|---|
| Español | 100 % | ✅ emulador |
| Francés | 100 % | ✅ emulador |
| Alemán | 100 % | ✅ emulador |
| Italiano | 100 % | — |
| Portugués (BR) | 100 % | — |
| Ruso | 100 % | ✅ emulador |
| Chino simplificado | 100 % | ✅ emulador |
| Japonés | 100 % | ✅ emulador |
| Coreano | 100 % | ✅ emulador |
| Chino tradicional | 100 % | ✅ emulador |

> En 1.0.7-TV se comprobó visualmente la nueva pantalla de PC y el menú de
> energía en el emulador en español y en chino tradicional. El resto de idiomas
> se validó por compilación de recursos y ausencia de claves sin traducir en el
> bloque TV; queda la revisión manual en la TV física.

## 4. Textos corregidos en inglés

- Eliminada una `s` suelta que estaba dentro de `<resources>`.
- `Pin must be 4 digits long` → `PIN must be 4 digits long`.
- `Server side ... Streaming resolution are not affected` →
  `The server-side ... The streaming resolution is not affected`.
- `client side` → `client-side` en la descripción de Virtual Display.
- `Select New profile...` → `Select New Profile...`.
- `Back: back` → `Back: return` en las pistas de AppView y Perfiles.
- Resumen de escala de resolución reescrito para evitar ambigüedad.
- Resumen de Virtual Display reescrito para indicar que requiere Apollo.

## 5. Cómo verificar un idioma

1. Instalar el APK debug.
2. Ajustes → General → Idioma, o cambiar `list_languages` en las preferencias.
3. Comprobar las pantallas `PcView`, `AppView`, Perfiles, Ajustes y menú del
   juego.
4. Verificar que no aparecen `Ã`, `Â`, `Ð`, `æ` ni el carácter de reemplazo
   Unicode `U+FFFD`.
5. `.\gradlew.bat :app:lintNonRoot_gameDebug` debe seguir en **0 errores**.

## 6. Pendiente

- Completar los ajustes avanzados en español, alemán, italiano, portugués y
  japonés; actualmente muestran inglés como fallback en las preferencias menos
  usadas.
- Revisar manualmente las traducciones nuevas en una TV física.
- `values-bg`, `values-pl` y `values-tr` ya están declarados en
  `locales_config.xml` y en el selector de idioma; el aviso de
  `UnusedTranslation` desapareció.
