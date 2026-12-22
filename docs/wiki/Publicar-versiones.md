# Publicar versiones

## Workflows

| Workflow | Cuándo corre | Qué hace |
| --- | --- | --- |
| **CI** (`ci.yml`) | En cada push y pull request | Pruebas de Kotlin y APK de depuración privado (artefacto de 3 días). No publica nada. |
| **Kotlin test build** (`dilo-ya-kotlin-test-build.yml`) | En la rama de trabajo, o a mano | Pruebas y APK de depuración. A mano publica una versión de prueba firmada. |
| **Kotlin release** (`dilo-ya-kotlin-release.yml`) | En la rama de trabajo, o a mano | Compila el APK firmado y revisa la firma. A mano con **publish** marcado, publica la versión. |
| **Kotlin screenshots** (`dilo-ya-kotlin-screens.yml`) | En la rama de trabajo | Capturas de cada pantalla para compararlas con la 2.0.0. |
| **Wiki** (`wiki.yml`) | Al cambiar `docs/wiki/` en `main`, o a mano | Publica estas páginas en la wiki de GitHub |

## Sacar una versión nueva

1. Sube `versionName` en `kotlin-app/app/build.gradle.kts`, y `versionCode` si es una versión final (por ejemplo `300` → `301`).
2. Sube `VERSION` en el workflow que vas a usar y revisa sus notas en español.
3. Publica desde *Actions*:
   - **Versión de prueba** (por ejemplo `v3.1.0-rc1`): *Kotlin test build → Run workflow*. Sale como prerelease firmada con la misma llave, así que se instala encima de la versión final. Solo la reciben quienes encienden **Recibir versiones de prueba**.
   - **Versión final** (por ejemplo `v3.0.1`): *Kotlin release → Run workflow* con **publish** marcado. Queda como la versión principal y le llega a todos por el actualizador.
4. En unos 5 minutos aparecen `DiloYa-vX.Y.Z.apk` y su `.sha256` en *Releases*.

Nada se publica sin el sí de Matsuki y sin revisar las notas antes.

## Firma del APK

El actualizador solo puede instalar una versión encima de otra si las dos se firmaron con la misma llave. Desde la 3.0.0 todo se firma con una llave privada que vive en los secrets del repo, con respaldo fuera de él:

| Secret | Valor |
| --- | --- |
| `DILOYA_KEYSTORE_BASE64` | El keystore en Base64 |
| `DILOYA_KEYSTORE_PASSWORD` | Contraseña del keystore |
| `DILOYA_KEY_ALIAS` | Alias de la llave |
| `DILOYA_KEY_PASSWORD` | Contraseña de la llave |

> [!WARNING]
> Esta llave no se cambia nunca. Si se pierde, ninguna versión futura se podrá instalar encima y todos tendrían que desinstalar. La llave de desarrollo de la 2.0.0 era pública y ya no se usa.

## Wiki

La wiki se escribe en `docs/wiki/` y el workflow **Wiki** la publica. La primera vez:

1. *Settings → General → Features:* marca **Wikis**.
2. Abre la pestaña **Wiki** y pulsa **Create the first page** → **Save page** (el contenido da igual, se reemplaza).
3. *Actions → Wiki → Run workflow*.

Desde entonces, cada cambio en `docs/wiki/` que llegue a `main` se publica solo.
