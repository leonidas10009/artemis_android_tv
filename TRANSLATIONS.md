# Estado de traducciones — Artemis TV

**Fecha:** 2026-12-04  
**Base:** 732 cadenas en `app/src/main/res/values/strings.xml`.

## 1. Resumen

Se revisaron los textos de la interfaz y se corrigieron dos problemas de fondo:

1. **Textos en inglés incorrectos o con erratas** en la base (gramática,
   mayúsculas, una `s` suelta dentro de `<resources>`, “Pin” → “PIN”, etc.).
2. **Codificación doble UTF-8** en casi todos los archivos de idioma. Muchas
   cadenas se veían como `gelÃ¶scht`, `ÐŸ...` o `æ–‡...` porque los bytes UTF-8
   se habían vuelto a codificar. Se repararon **27 archivos** de locale; los
   caracteres alemanes, franceses, rusos y chinos ya se muestran bien.

Después se añadió un **bloque prioritario de 78 cadenas de la interfaz TV** a
diez idiomas: español, francés, alemán, italiano, portugués de Brasil, ruso,
chino simplificado, japonés, coreano y chino tradicional.

## 2. Cobertura de la base (732 cadenas)

| Locale | Cadenas | Cobertura | Nota |
|---|---:|---:|---|
| `values-zh-rTW` | 702 | 95,9 % | UI TV + casi toda la app |
| `values-ru` | 695 | 94,9 % | UI TV + casi toda la app |
| `values-zh-rCN` | 696 | 95,1 % | UI TV + casi toda la app |
| `values-fr` | 603 | 82,4 % | UI TV + ajustes principales |
| `values-vi` | 533 | 72,8 % | Codificación reparada |
| `values-es` | 347 | 47,4 % | UI TV completa; ajustes avanzados parciales |
| `values-de` | 343 | 46,9 % | UI TV completa; ajustes avanzados parciales |
| `values-it` | 329 | 44,9 % | UI TV completa; ajustes avanzados parciales |
| `values-ko` | 329 | 44,9 % | UI TV completa; ajustes avanzados parciales |
| `values-pt-rBR` | 313 | 42,8 % | UI TV completa; ajustes avanzados parciales |
| `values-ja` | 231 | 31,6 % | UI TV completa; ajustes avanzados parciales |
| `values-ckb`, `values-fa` | 0 | 0 % | Archivos sin cadenas; se usa inglés |

> La cobertura total incluye cadenas antiguas de depuración, gráficas de
> rendimiento y ajustes avanzados que no forman parte de la navegación TV.

## 3. Bloque prioritario TV (78 cadenas)

Incluye:

- Botones de la fila de acciones: Añadir PC, Ajustes, Perfiles, Ayuda, Salir,
  Buscar, Apoyar.
- Pistas de mando de `PcView`, `AppView` y Perfiles.
- Tarjetas de PC: En línea, Desconectado, Actualizando.
- Perfiles: crear, elegir, activar, desactivar, borrar, confirmar y errores.
- Acciones de app: ocultar/mostrar, añadir al canal, exportar, iniciar en
  pantalla virtual/principal, cerrar y reiniciar.
- Energía remota: apagar, reiniciar, cancelar apagado y confirmaciones.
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
