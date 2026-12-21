# Cómo contribuir

¡Gracias por ayudar a mejorar ¡Dilo Ya!!

## Antes de empezar

- **Errores e ideas:** abre un [issue](https://github.com/matsukiender-star/SayItAlready/issues/new/choose) con la plantilla que corresponda.
- **Mazos nuevos o palabras:** usa la plantilla «Mazo nuevo o palabras». No hace falta saber programar.
- **Cambios grandes:** abre primero un issue para platicarlo y no trabajar de más.

## Preparar el proyecto

```bash
cd kotlin-app
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Los detalles están en la wiki: [Desarrollo](https://github.com/matsukiender-star/SayItAlready/wiki/Desarrollo).

## Reglas del código

- **Una responsabilidad por archivo**, en Kotlin con Jetpack Compose.
- **Máximo 800 líneas por archivo.** `npm test` falla si alguno se pasa.
- **Todo dentro del APK y sin internet**, salvo el actualizador. Nada se descarga después.
- **Interfaz en español latino**, con acentos y signos de apertura (¡ ¿).
- **Animaciones que respetan** el ajuste de Android para quitarlas.
- **La lógica pura va en `game/`, `data/` o `update/`** y lleva pruebas en `kotlin-app/app/src/test/`.

## Mazos

- No edites `packs/*.json` a mano: se generan desde `scripts/decks-src/decks-*.mjs`.
- Después de cambiarlos, ejecuta `npm run build:packs && npm run validate`.
- Cada palabra va en fácil (`e`), normal (`n`) o difícil (`h`), separadas por `|`.
- Evita palabras ofensivas o que solo se entiendan en una región muy pequeña.

## Pull requests

1. Crea una rama desde `main`.
2. Haz commits pequeños con mensajes claros en español.
3. Corre `./gradlew testDebugUnitTest` en `kotlin-app` y prueba la app en un Android.
4. Describe qué cambiaste y por qué. Si cambia la interfaz, agrega una captura.

## Código de conducta

Trata a todos con respeto. No se aceptan insultos, acoso ni contenido ofensivo en issues, pull requests o mazos.
