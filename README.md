# Deportes Event

Aplicación Android para consultar y publicar encuentros deportivos de running, fútbol y básquet.

Versión 1.1.

## Funciones

- Crear una cuenta e iniciar sesión.
- Consultar y editar el perfil.
- Buscar eventos y ver sus detalles.
- Publicar eventos con fecha, hora, lugar y descripción.
- Elegir una foto desde la galería o tomarla con la cámara.
- Consultar y seleccionar el lugar del evento en Google Maps.
- Conservar la sesión al cerrar y volver a abrir la aplicación.
- Probar el interés, las conexiones y el chat de demostración.

Las cuentas, los perfiles y los eventos se guardan en Xano y necesitan Internet. Las conexiones, el match y el chat se guardan solo en el teléfono; no comunican usuarios entre dispositivos. El chat utiliza una respuesta automática.

## Cómo ejecutar el proyecto

1. Abrir el proyecto en Android Studio y sincronizar Gradle.
2. Tener instalados Android SDK 36 y JVM 25, utilizados por el proyecto.
3. Configurar `MAPS_API_KEY` en `local.properties` con una clave habilitada para Maps SDK for Android.
4. Conectar un teléfono o iniciar un emulador con Android 7.0 o posterior.
5. Seleccionar la configuración `app` y pulsar Ejecutar.

La dirección de Xano está definida en `remote/RetrofitInstance.kt`. Google Maps también necesita conexión a Internet.

Para generar un APK de desarrollo desde la carpeta del proyecto:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Tecnologías utilizadas

- Kotlin, Jetpack Compose y Material 3 para la aplicación y sus pantallas.
- MVVM para separar la interfaz, la lógica y los datos.
- Retrofit y Gson para comunicarse con Xano.
- StateFlow y corrutinas para actualizar la pantalla y realizar las consultas.
- DataStore para guardar los datos locales de demostración.
- Coil para mostrar imágenes y Google Maps para los mapas.

## Endpoints de Xano

| Método y ruta | Uso |
|---|---|
| `POST auth/signup` | Crear una cuenta. |
| `POST auth/login` | Iniciar sesión. |
| `GET auth/me` | Consultar la cuenta y validar la sesión. |
| `PATCH perfil` | Guardar los cambios del perfil. |
| `GET eventos` | Consultar el catálogo. |
| `GET eventos/{evento_id}` | Consultar el detalle de un evento. |
| `POST eventos` | Publicar un evento con una portada opcional. |

## Pruebas

Las pruebas locales están en `app/src/test` y revisan validaciones, repositorios y ViewModels. Se ejecutan con:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Por ejemplo, `EventosRemotosTest` comprueba la consulta de eventos y los errores del servidor simulado. `RecuperacionSesionViewModelTest` comprueba la recuperación de la sesión.

Las pruebas de interfaz están en `app/src/androidTest` y necesitan un teléfono o emulador. Las integraciones con Xano se habilitan por separado y pueden crear datos de prueba.
