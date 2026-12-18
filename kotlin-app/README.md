# Dilo Ya en Kotlin, arranque 3.0.0

Proyecto Android con Kotlin y Compose, según el plan de reescritura
de la bóveda. Este paso trae partida completa: inicio con los 27
mazos desde `packs/` del repo, detalle con dificultad, cuenta
3-2-1, partida en horizontal con inclinación por gravedad y
botones con texto, y resumen con estrellas.

Reglas que ya cumple:

1. Sin desenfoque en ninguna pantalla. Fondo de degradado fijo por
   mazo, confeti y estrellas en un solo Canvas con tope de 60
   piezas, ajuste de efectos y respeto a quitar animaciones de
   Android.
2. Inclinación por vector de gravedad: centro calibrado 65 a 115
   grados, zona neutral al 55 por ciento, umbrales 38, 30 y 23
   grados, espera de 600 ms. Funciona sin giroscopio y los botones
   siempre están a la vista.
3. Estado de partida único y explícito. Nada resucita después del
   resumen y el fin dice «¡Terminaste!» si se acaban las palabras.
4. Piso Android 7.0, minSdk 24, versionCode 300, sufijo `.debug`
   en el APK de prueba para convivir con la 2.0.0.
5. Sin internet, sin cuentas y sin rastreo. El actualizador llega
   en el paso 3 de la 3.0.0. Empezar limpio, sin migrar datos.
6. Prueba unitaria de JVM que valida los 27 mazos, la inclinación
   y el fin de ronda por palabras.

Compilar la prueba y el APK de depuración:

```sh
cd kotlin-app
gradle testDebugUnitTest assembleDebug
```

Falta en pasos siguientes de la 3.0.0: favoritos, ¡Sorpréndeme!,
ajustes completos y ayuda, actualizador interno con sha256 y
llave nueva privada en secrets.
