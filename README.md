# JJK Mod – Fase 1

## Requisitos
- IntelliJ IDEA actualizado.
- **JDK 25** para ejecutar Gradle (lo exige Loom 1.19). El mod se compila para Java 21.
- Conexión a Internet en la primera compilación (descarga Gradle, Minecraft y dependencias).

## Abrir y probar
1. Descomprime la carpeta `jjkmod` en una ruta sin tildes ni caracteres raros.
2. IntelliJ: *Open* y elige la carpeta `jjkmod`.
3. *Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JVM*: JDK 25.
4. Recarga el proyecto Gradle.
5. En la terminal, dentro de `jjkmod`:

       Windows:      .\gradlew.bat build
       Linux/macOS:  chmod +x gradlew && ./gradlew build

6. Prueba el cliente con `gradlew runClient` y el servidor con `gradlew runServer`.
   La primera vez el servidor se detiene: pon `eula=true` en `run/eula.txt` y repite.

## La fase 1 está bien si
- `build` termina con `BUILD SUCCESSFUL` y existe `build/libs/jjkmod-0.1.0.jar`.
- El log del cliente muestra `[JJK] Mod inicializado` y `[JJK] Cliente listo`.
- Al entrar a un mundo, y en `runServer`, aparece `[JJK] Servidor listo`.

Para instalar el .jar en tu juego necesitas Fabric Loader 0.20.1 o superior y Fabric API para 1.21.1.
No uses el archivo que termina en `-sources.jar`.

## Dónde va cada cosa
| Ruta | Contenido |
|---|---|
| `build.gradle`, `gradle.properties`, `settings.gradle` | Construcción y versiones |
| `src/main/java/com/jjkmod/` | Lógica común y del servidor |
| `src/client/java/com/jjkmod/client/` | Teclas, HUD, menús y renderizado |
| `src/main/resources/fabric.mod.json` | Metadatos y puntos de entrada |
| `src/main/resources/assets/jjkmod/` | Idiomas, texturas y sonidos |

`gui` está en `src/client` a propósito: un servidor dedicado no tiene clases gráficas.

## Mappings
Se usan los oficiales de Mojang (`ResourceLocation`, `ServerPlayer`), no Yarn
(`Identifier`, `ServerPlayerEntity`). No mezcles ejemplos de ambos.
