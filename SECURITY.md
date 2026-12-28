# Seguridad

- Las contraseñas de aplicación de Nextcloud se almacenan cifradas con **AES-256-GCM** en `secure.dat`, cuya clave vive en el **llavero del sistema** (Keychain en macOS, Credential Manager en Windows, Secret Service en Linux).
- Si el sistema no dispone de llavero, la clave se almacena en `secure.key` con permisos `rw-------` (solo el propietario).
- Todas las conexiones requieren **HTTPS** y solo se aceptan certificados confiables por Java o por el almacén de certificados del sistema operativo.
- Nunca se envían credenciales a otros orígenes ante redirecciones o `href` externos.
- El parser XML rechaza cualquier declaración `DOCTYPE` (protección contra XXE y *billion laughs*).
- La app no contiene anuncios, telemetría ni rastreadores.

Para informar de una vulnerabilidad, abre un issue privado o contacta a través del repositorio de GitHub: https://github.com/MisApps-labs/mis_tareas_desktop
