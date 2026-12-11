# KAHÚ: Android y backend

Se conservan Kotlin, Jetpack Compose Material 3, MVVM, Retrofit y Express. Los colores siguen siendo terracota #D16D34 y beige crema #F3E1CB. El backend está en `C:\Users\yegui\OneDrive\Documentos\Kahu_Backend`.

## Iniciar el backend

En PowerShell:

```powershell
Set-Location 'C:\Users\yegui\OneDrive\Documentos\Kahu_Backend'
npm start
```

Las dependencias ya están instaladas y se creó un `.env` local con una clave aleatoria de 48 bytes, sin publicarla ni versionarla. No regenerar esa clave en cada inicio. En otra instalación, ejecutar `npm ci`, copiar `.env.example` a `.env` y definir `SECRET_KEY` con al menos 32 caracteres y `PORT=3000`. El README del backend explica cómo generar una clave.

El servidor usa bcrypt para las contraseñas, JWT HS256 con ocho horas de duración y propietario obtenido del usuario autenticado. El registro público crea únicamente cuentas DUEÑO; las cuentas veterinarias existentes inician sesión mediante /login.

## Iniciar Android

Abrir este proyecto en Android Studio, sincronizar Gradle y ejecutar la variante debug. La configuración local actual de `local.properties` incluye:

```properties
kahu.api.baseUrl=http://192.168.43.7:3000/
```

Esta era la IP Wi-Fi del equipo durante la revisión; el teléfono debe estar en la misma red y tener acceso al puerto 3000. Si cambia la red, actualizar ese valor y recompilar. Para el emulador estándar:

```powershell
.\gradlew.bat :app:assembleDebug -PkahuApiBaseUrl=http://10.0.2.2:3000/
```

Orden de configuración: propiedad Gradle `kahuApiBaseUrl`, propiedad local `kahu.api.baseUrl`, y finalmente `http://10.0.2.2:3000/`. La barra final es obligatoria. Se permite HTTP únicamente en debug; release exige un servidor HTTPS real configurado por esa propiedad.

## Endpoints definitivos

| Método | Ruta | Alcance |
| --- | --- | --- |
| POST | /register | Público, DUEÑO |
| POST | /login | Público, DUEÑO o VETERINARIO existentes |
| GET, POST | /pets | DUEÑO, mascotas propias |
| PUT, DELETE | /pets/:id | DUEÑO propietario |
| GET | /appointments | DUEÑO: propias; VETERINARIO: agenda compartida de esta clínica |
| GET | /appointments/:id | Mismos permisos que la lista |
| POST | /appointments | DUEÑO, mascota propia |
| PUT | /appointments/:id | DUEÑO: propia mientras Esperando; VETERINARIO: estado, urgencia y costo |
| DELETE | /appointments/:id | DUEÑO propietario |

Las rutas protegidas requieren `Authorization: Bearer TOKEN`. No se agregaron rutas de negocio nuevas.

Mascotas: crear/editar envía únicamente `name, species, breed, age, weight`; el servidor asigna `id, ownerId`. Raza obligatoria, edad entera 0–100 y peso mayor que 0 y máximo 1000 kg.

Citas: crear/editar como dueño envía `petId, dateTime, reason`. Express obtiene el dueño del JWT, la mascota de sus registros y devuelve `id, petId, petName, ownerId, ownerName, dateTime, reason, status, date, time, isUrgent, costEstimate`. Android exige esos campos; no usa IDs inventados ni campos nullable para ocultar datos incompletos. La normalización del backend resuelve las citas antiguas contra usuarios y mascotas existentes. AM/PM se convierte a 24 horas. Fecha y hora canónica: `YYYY-MM-DD HH:mm`.

Estados exactos del servidor: `Esperando` y `En Atención`. Se cancela mediante DELETE. `COMPLETADA` no era un estado admitido por Express y no se ofrece como una operación funcional.

## Verificaciones reproducibles

Para incluir el login real de veterinario, proporcionar su contraseña localmente, sin escribirla en comandos o archivos versionados:

```powershell
$env:KAHU_TEST_VET_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña veterinario' -AsSecureString)).Password
.\tools\verify-kahu.ps1 -BackendPath 'C:\Users\yegui\OneDrive\Documentos\Kahu_Backend'
Remove-Item Env:KAHU_TEST_VET_PASSWORD
```

El script ejecuta Node/Express por HTTP, integración Retrofit contra un proceso real del backend, pruebas de contrato y ViewModels, compilación, lint y compilación del APK de pruebas. Los procesos de integración usan memoria aislada y puertos temporales: no reemplazan los registros de un servidor que esté ejecutándose. Sin la variable de contraseña, los casos de veterinario se marcan omitidos expresamente.

La captura `app/src/test/resources/appointments-real.json` procede de una respuesta HTTP real de las citas iniciales. `ContractTest` verifica su deserialización; `BackendIntegrationTest` también consulta el servidor real durante cada ejecución.

Con un teléfono autorizado por ADB o un AVD arrancado, iniciar el backend en otra terminal y añadir `-DeviceTests`. La prueba `KahuOwnerFlowTest` registra un dueño por la interfaz, inicia sesión, agrega dos mascotas, edita y elimina mascotas, selecciona la segunda mascota y crea/edita/cancela su cita. Limpia la sesión local de Android al comenzar y terminar. No se ha ejecutado sin un dispositivo; compilar el APK de pruebas no equivale a ejecutar la prueba.

## Persistencia y límites

El backend sigue usando arrays en memoria. Una prueba HTTP de reinicio confirma que desaparecen los usuarios y mascotas nuevos, y su JWT deja de tener un usuario válido. Los usuarios nuevos reciben IDs UUID para impedir que un JWT anterior adquiera acceso a otra cuenta después de reiniciar. La regresión comprueba también este caso. Las citas nuevas también se almacenan únicamente en el array del proceso. No hay una base de datos configurada ni se ha aplicado una migración.

Propuesta para la siguiente etapa: SQLite con tablas users (email único, passwordHash), pets (ownerId FK) y appointments (ownerId y petId FK), consultas parametrizadas y transacciones. Mantener endpoints/DTO, importar explícitamente los registros y usar ON DELETE RESTRICT para mascotas con citas. El README del backend detalla esta propuesta.

Una mascota con citas responde 409 al borrarse; cancelar primero sus citas. Las referencias se comprueban por ID incluso después de renombrarla. Los veterinarios comparten la agenda de esta clínica: el modelo actual no tiene asignación por veterinario. Logout borra el JWT local; el servidor no implementa revocación anticipada, y el JWT vence a las ocho horas.

La verificación visual, la persistencia real de SharedPreferences tras cerrar el proceso y el flujo completo de navegación en dispositivo requieren ejecutar la aplicación en un teléfono o emulador. HTTPS de producción y SQLite siguen pendientes.
