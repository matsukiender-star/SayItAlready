# Desarrollo

## Requisitos

| Herramienta | Versión | Para qué |
| --- | --- | --- |
| JDK | 17 | Compilar la app de Kotlin |
| Android SDK | API 35 | Compilar el APK (o déjaselo a GitHub Actions) |
| Android Studio | Opcional | Depurar en un teléfono o emulador |
| Node.js | 22 o superior | Generar y validar los mazos y la wiki |

## Preparar el proyecto

```bash
git clone https://github.com/matsukiender-star/SayItAlready.git
cd SayItAlready/kotlin-app
./gradlew testDebugUnitTest
```

Si `gradlew` no corre, copia el de `android/` como hacen los workflows.

## Comandos

| Comando | Qué hace |
| --- | --- |
| `./gradlew testDebugUnitTest` | Pruebas de JVM: giroscopio, cola de palabras, mazos y actualizador |
| `./gradlew assembleDebug` | APK de depuración con el paquete `.debug`, que se instala aparte |
| `./gradlew installDebug` | Lo instala en un teléfono conectado con la depuración USB activada |
| `./gradlew recordRoborazziDebug` | Capturas de las pantallas en `app/build/screens/` |
| `npm run build:packs` | Genera `packs/*.json` desde `scripts/decks-src/` |
| `npm test` | Valida los mazos y el límite de 800 líneas por archivo |
| `npm run icons` | Regenera los íconos PNG desde los SVG de `icons/` |

La app lee los mazos directamente de `packs/`. En un teléfono sin giroscopio puedes jugar con **Botones**, o con el teclado: **Espacio** acierto, **Enter** pasar, **Esc** pausa.

## Agregar o cambiar mazos

1. Edita `scripts/decks-src/decks-a.mjs` (clásicos), `decks-b.mjs` (entretenimiento) o `decks-c.mjs` (cultura pop y mímica).
2. Cada mazo tiene `e` (fáciles), `n` (normales) y `h` (difíciles), con las palabras separadas por `|`:

   ```js
   {
     id: 'postres', name: 'Postres', icon: '🍰', category: 'clasicos',
     description: 'Lo más dulce del menú.',
     background: 'linear-gradient(135deg, #ff7eb3, #ff758c)',
     e: 'Pastel|Helado|Galleta',
     n: 'Flan|Churros|Gelatina',
     h: 'Tiramisú|Merengue|Crème brûlée',
   },
   ```

3. Ejecuta `npm run build:packs && npm run validate`.
4. Actualiza la página de la wiki: `node scripts/wiki/build-decks-page.mjs`.

## Pruebas

| Archivo | Qué prueba |
| --- | --- |
| `kotlin-app/app/src/test/.../DeckTest.kt` | Los 27 mazos, la cola de palabras, la inclinación y el fin de ronda |
| `kotlin-app/app/src/test/.../CategoriesTest.kt` | Orden y filtros de mazos |
| `kotlin-app/app/src/test/.../ReleasesTest.kt` | Lectura de releases, orden de versiones y canal de prueba del actualizador |
| `kotlin-app/app/src/test/.../screens/` | Capturas de cada pantalla con Roborazzi |

La lógica nueva sin interfaz va en `game/`, `data/` o `update/` y lleva pruebas.

## Reglas del código

Ver [Contribuir](Contribuir) y [Arquitectura](Arquitectura).
