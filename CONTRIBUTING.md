# Contribuir

¡Gracias por tu interés en mejorar **Mis Tareas para escritorio**!

## Requisitos

- JDK 21
- Gradle wrapper incluido (`./gradlew`)

## Comprobaciones antes de abrir un Pull Request

```bash
./gradlew :app:test --console=plain
./gradlew :app:createDistributable --console=plain
```

- Mantén las cabeceras SPDX `GPL-3.0-or-later` en los ficheros nuevos.
- Añade o actualiza las traducciones en los 5 idiomas (`values`, `values-es`, `values-fr`, `values-de`, `values-it`).
- No subas credenciales, bases de datos locales ni ficheros de compilación.
