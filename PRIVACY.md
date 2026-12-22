# Privacidad

**¡Dilo Ya!** funciona completamente en tu dispositivo.

## Datos que guarda

Todo se queda en tu teléfono, en dos archivos de la app:

- **ajustes.json**: ajustes (controles, tiempo, sonido, sensibilidad, idioma, tu nombre para compartir), historial de mazos jugados, favoritos y si ya viste «Cómo jugar».
- **mazos.json**: los mazos que creas o recibes.

No se envía nada a ningún servidor.

## Conexiones

La app no tiene analíticas, rastreo ni telemetría.

- Todos los archivos van dentro del APK, así que el juego no necesita internet.
- La única conexión es el actualizador: consulta los releases públicos de este repositorio en GitHub y descarga el APK nuevo. No manda datos tuyos. Se puede apagar en Ajustes.

## Sensores

El giroscopio se lee solo durante la partida, para detectar la inclinación. Los datos no se guardan ni se envían.

La cámara se usa solo para escanear el código QR de un mazo. El permiso se pide al tocar **Escanear QR**, la imagen se lee en el teléfono y no se guarda, y la cámara se apaga al salir de esa pantalla.

## Terceros

No hay scripts de terceros, SDK, cookies ni publicidad.

## Compartir mazos

El mazo se comprime dentro del propio código (el QR, el archivo `.diloya` o el texto que copias). No se sube nada a ningún lado: el teléfono que lo recibe lo lee localmente. Si escribes tu nombre al compartir, va dentro del código para que vean quién lo mandó.
