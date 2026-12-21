# Instalación

## Requisitos

| Plataforma | Requisito |
| --- | --- |
| Android | Android 7.0 (Nougat) o superior. El giroscopio es opcional: sin él se juega con botones. |

## Android

1. En tu teléfono, abre la [última versión](https://github.com/matsukiender-star/SayItAlready/releases/latest).
2. En **Assets**, descarga `DiloYa-vX.Y.Z.apk`.
3. Ábrelo desde las notificaciones o desde **Descargas**.
4. Android pide permiso para instalar apps desde tu navegador o tu administrador de archivos. Pulsa **Configuración**, activa **Permitir de esta fuente** y vuelve.
5. Pulsa **Instalar** y luego **Abrir**.

### Si aparece Play Protect

La app no viene de Google Play, así que Play Protect puede decir que es desconocida. Pulsa **Más detalles** y luego **Instalar de todas formas**.

### Comprobar la descarga (opcional)

Cada versión trae un archivo `.sha256`. En una computadora:

```bash
sha256sum -c DiloYa-v2.0.0.apk.sha256
```

Debe decir `OK`.

## Actualizar

Desde la 3.0.0, ¡Dilo Ya! se actualiza desde la app:

1. Cuando hay versión nueva aparece un aviso en el inicio y el botón **Actualizable ⚠️** en **⚙️ Ajustes**.
2. Toca **Actualizar**. La app descarga el APK y revisa su huella sha256 antes de instalar. Si no coincide, lo borra y no instala nada.
3. La primera vez, Android pide permitir **Instalar apps desconocidas** para ¡Dilo Ya!. Actívalo, regresa y toca **Actualizar** otra vez.
4. Se abre el instalador de Android: toca **Actualizar**. Tus mazos propios, favoritos y ajustes se conservan.

Nunca busca durante una partida ni sin internet. Puedes apagarlo en [Ajustes](Ajustes#actualizaciones).

### Pasar de la 2.0.0 a la 3.0.0 (solo una vez)

La 3.0.0 se firma con una llave nueva, así que Android no deja instalarla encima de la 2.0.0 y responde «La app no se instaló» o «conflicto con un paquete existente».

1. Si hiciste mazos propios, ábrelos en el editor de la 2.0.0, ve a la pestaña **JSON** y copia el texto a una nota.
2. Desinstala la 2.0.0 y cualquier versión de prueba.
3. Instala la 3.0.0 y pega cada mazo en la pestaña **JSON** de su editor.

Los favoritos y ajustes de la 2.0.0 no pasan a la 3.0.0.

## Desinstalar

Mantén presionado el ícono de ¡Dilo Ya! y elige **Desinstalar**. Se borran los ajustes, los favoritos y los mazos propios.
