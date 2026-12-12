# Entrega técnica de KAHÚ

> Documento histórico de la revisión de noviembre de 2026. La guía vigente de inicio, cuentas y funcionamiento está en [INICIO_KAHU.txt](INICIO_KAHU.txt). El backend actual está integrado y guarda los datos en JSON; las rutas externas y los resultados de pruebas indicados abajo pertenecen a aquella revisión.

Fecha: 2026-11-09. Se modificaron los proyectos existentes, conservando MVVM, Retrofit, Compose Material 3, Express, los datos iniciales y los colores actuales. No se añadieron endpoints de negocio ni una base de datos.

## Resultado probado

- Backend: **21 pruebas aprobadas, 0 fallidas, 0 omitidas**. Suite HTTP real de Express, validación del secreto y reinicio del proceso.
- Android/JVM: **23 pruebas aprobadas, 0 fallidas, 0 omitidas**: 4 de Retrofit contra Express real, 7 de contrato/validación/roles/JWT, 11 de ViewModels y la prueba de ejemplo existente.
- `assembleDebug`, `testDebugUnitTest`, `lintDebug` y `assembleDebugAndroidTest`: **BUILD SUCCESSFUL** en la última ejecución completa.
- Lint: **0 errores y 24 advertencias**. No se actualizaron dependencias o recursos sin relación con el CRUD para eliminar advertencias.
- La clase BuildConfig generada contiene `http://192.168.43.7:3000/`, que corresponde a la IP Wi-Fi observada en este equipo.
- `.env` local con secreto aleatorio, ignorado por Git. Se probó la carga del archivo y una solicitud HTTP a la IP LAN del backend: `/pets` devuelve 401 sin token.
- Pruebas instrumentadas **compiladas, no ejecutadas**: ADB no detectó dispositivos y no hay un AVD instalado. La navegación visual y SharedPreferences después de cerrar/reabrir el proceso siguen sin verificación en dispositivo.

Comando ejecutado para la última comprobación completa: `tools/verify-kahu.ps1 -BackendPath 'C:\Users\yegui\OneDrive\Documentos\Kahu_Backend'`, con la contraseña de la cuenta veterinaria existente proporcionada únicamente por variable de entorno. El script verifica códigos de salida y fuerza una ejecución nueva de las tareas.

## Errores encontrados y correcciones

| Prioridad | Error | Corrección |
| --- | --- | --- |
| P1 | Tras reiniciar, se reutilizaban IDs de usuarios nuevos; un JWT antiguo podía acceder a otra cuenta recién registrada. | UUID para usuarios nuevos; IDs de las cuentas iniciales conservados. Regresión reprodujo 200 indebido antes y comprueba 401 después de reiniciar y registrar otro dueño. |
| P1 | Android enviaba id/ownerId en PUT de mascotas; Express los rechaza. | PetWriteDto solo contiene campos editables; respuestas siguen incluyendo sus identidades reales. |
| P1 | DTO de citas aceptaba ausencias y fabricaba cadenas vacías, "Dueño", "Mascota" y "Por definir". | DTO obligatorio del contrato real y mapper sin valores inventados. Se conserva y verifica la normalización de referencias existente en Express. |
| P1 | Roles OWNER/VET frente a DUEÑO/VETERINARIO. | Roles exactos, rechazo de desconocidos, navegación por rol y registro público de dueño, como exige el servidor. |
| P1 | Accesos rápidos entraban sin JWT; agenda veterinaria no iniciaba carga; citas del dueño sin acceso. | Retirados accesos sin autenticación; pantalla veterinaria carga después de la autorización; botón Mis citas, regreso y reintentos reales. |
| P1 | Mascota renombrada podía borrarse pese a tener citas; el GET posterior quedaba con referencias rotas. | Comprobación por petId, con compatibilidad para referencias antiguas por nombre cuando realmente no existe ID. Respuesta 409 con citas asociadas. |
| P1 | URL de Android apuntaba a otra red. | URL configurable por Gradle/local.properties; configuración local ajustada a la IP observada. |
| P2 | Errores de citas se presentaban como lista vacía o se descartaban al cambiar estado. | Error de citas independiente, mascotas visibles en cuanto llegan y errores de mutación comunicados sin cerrar el formulario. |
| P2 | Solo se podía usar la primera mascota; faltaba editar citas como dueño. | Selector de mascotas y formulario para PUT de la cita propia mientras Esperando. |
| P2 | Android enviaba ESPERANDO/EN_ATENCION/COMPLETADA; Express acepta Esperando/En Atención. | Estados exactos; no se ofrecen estados no admitidos. Cancelación por DELETE. |
| P2 | Datos inválidos se convertían silenciosamente en cero; solicitudes repetidas podían duplicar operaciones. | Validación de campos/números/fecha/motivo; controles de carga y escritura; comprobación de correo tras el hash asíncrono en Express. |
| P2 | Se declaraba éxito de autenticación con token vacío; sesión almacenada por partes. | JWT/usuario validados, guardado atómico y restauración solo si el JWT no está vencido. |
| P2 | ViewModels compartían la vida de la actividad entre sesiones. | ViewModels asociados al grafo autenticado; se descartan al cerrar sesión y sus respuestas tardías no se publican para otra sesión. |
| P2 | Tráfico HTTP habilitado en release y credenciales de sesión no excluidas del respaldo. | HTTP solo en debug, logs sin JWT/contraseñas, exclusión del archivo de autenticación del backup y transferencia de dispositivo. |

El backend ya utilizaba bcrypt y SECRET_KEY del entorno al comenzar esta misión; se conservaron y probaron. No se sustituyeron sus datos iniciales por simulaciones. Los usuarios de prueba se registran por HTTP en procesos aislados. Los dobles de repositorios se limitan a las pruebas unitarias de ViewModels.

## Funcionalidades, archivos y evidencia

Rutas Android relativas a `app/src/main/java/com/yess/cvkahu/`. Backend relativo a `C:\Users\yegui\OneDrive\Documentos\Kahu_Backend`.

| Funcionalidad | Estado | Archivos modificados o añadidos | Prueba realizada |
| --- | --- | --- | --- |
| Registro y login de dueño | CORREGIDA | data/repository/AuthRepositoryImpl.kt, ui/auth/AuthViewModel.kt, LoginScreen.kt, RegisterScreen.kt; backend server.js | Registro y login HTTP reales desde Node y Retrofit; validaciones y duplicados concurrentes. |
| Login de veterinario | FUNCIONA | Se conservaron /login y sus hashes; ajustes de cliente en AuthRepositoryImpl.kt | Login de la cuenta veterinaria existente desde Node y Retrofit, sin omitir los casos. |
| Navegación por roles | CORREGIDA | ui/navigation/KahuNavHost.kt y Routes.kt | Prueba de roles exactos y destino; ejecución visual pendiente. |
| JWT Bearer y solicitudes sin sesión | CORREGIDA | data/api/AuthInterceptor.kt, data/local/JwtSession.kt | Express rechaza JWT inválido/vencido/algoritmo incorrecto; interceptor no emite solicitudes protegidas sin token ni tras logout. |
| Guardado y restauración de sesión Android | NO VERIFICADA | data/local/AuthPreferences.kt, AuthRepositoryImpl.kt, reglas de backup | Código corregido y APK compilado; falta comprobar SharedPreferences tras cerrar/reabrir la aplicación en dispositivo. |
| Consultar, crear, editar y eliminar mascotas | CORREGIDA | PetDto.kt, PetMapper.kt, PetRepositoryImpl.kt, PetRepository.kt, Pet.kt, InputValidation.kt, KahuApiService.kt, CitasDuenioViewModel.kt, MisMascotasScreen.kt; server.js | GET/POST/PUT/DELETE reales desde Node y Retrofit; propietario del JWT, validación, lista actualizada y 409 con citas. |
| Consultar citas y convertir la respuesta real | CORREGIDA | AppointmentDto.kt, AppointmentMapper.kt, Appointment.kt, AppointmentRepositoryImpl.kt; server.js | GET real de c1/c2; petId/ownerName/dateTime obligatorios; deserialización de captura HTTP y consulta directa Retrofit. |
| Crear, editar y cancelar cita propia | CORREGIDA | AppointmentWriteDto en AppointmentDto.kt, KahuApiService.kt, AppointmentRepository.kt, AppointmentRepositoryImpl.kt, CitasDuenioViewModel.kt, CitasDuenioScreen.kt | POST/PUT/DELETE reales; modificación de fecha/motivo y cancelación; validación de mascota propia y estado. |
| Consulta y cambio de estado veterinario | CORREGIDA | ui/vet/CitasVetViewModel.kt, CitasAgendadasVetScreen.kt, StatusBadge.kt | GET/PUT reales; estado En Atención; rechazo de estados inválidos y operaciones sin permiso. |
| Separación de datos entre dueños | FUNCIONA | server.js y DTO de escritura sin propietario editable | Otro dueño no obtiene ni modifica mascotas/citas ajenas; propietario enviado por cliente no cambia el dueño efectivo. |
| Seguridad después del reinicio | CORREGIDA | server.js, test/restart.test.cjs | JWT anterior sigue devolviendo 401 incluso tras crear otra cuenta nueva. |
| Carga parcial, errores y reintentos | CORREGIDA | CitasDuenioViewModel.kt, CitasVetViewModel.kt y pantallas correspondientes; ApiResult.kt | Unitarias: mascotas visibles antes de terminar citas; error independiente; reintento recupera; errores de mutación no descartan la lista ni cierran el formulario. |
| Compilación y análisis Android | FUNCIONA | app/build.gradle.kts, gradle/libs.versions.toml, AndroidManifest.xml, AppContainer.kt | APK debug, JVM, Lint y APK instrumentado compilados correctamente. |
| Botones y flujo visual de extremo a extremo | NO VERIFICADA | androidTest/KahuOwnerFlowTest.kt; pantallas existentes corregidas | Prueba escrita y compilada para registro/login, dos mascotas, selección de la segunda, edición y eliminación de mascotas, creación/edición/cancelación de cita y logout. No se ejecutó sin dispositivo. |
| Persistencia SQLite | PENDIENTE | Propuesta en README.md de ambos proyectos | Reinicio HTTP confirma pérdida de registros nuevos. No se aplicó migración. |
| HTTPS de producción | PENDIENTE | Configuración por entorno y bloqueo de HTTP en release | El CRUD se probó en desarrollo HTTP local; no se configuró ni probó un servidor HTTPS de producción. |

## Contrato de citas verificado

GET `/appointments` devuelve `id, petId, petName, ownerId, ownerName, dateTime, reason, status, date, time, isUrgent, costEstimate`.

La cita inicial c1 devuelve petId `p1`, ownerName `Alexandros Jose` y dateTime `2026-11-12 10:00`. Son referencias obtenidas de registros existentes, no valores inventados para cubrir ausencias. Los nombres de Express ya coinciden con Kotlin; no fue necesario introducir @SerialName ni alias especulativos. Si falta un campo obligatorio, la prueba exige que falle la deserialización.

La captura real está en `app/src/test/resources/appointments-real.json`. El GET real se vuelve a probar durante BackendIntegrationTest, además de verificar esa captura.

## Endpoints e inicio

Consultar [README.md](README.md) para todos los endpoints y comandos de Android, backend y pruebas. No se creó una ruta de alta pública de veterinarios ni se modificó el alcance de la agenda: todos los veterinarios de esta clínica pueden consultar y actualizar su agenda compartida; el modelo no contiene asignación por veterinario.

Para iniciar el backend con su configuración local ya creada: `npm start` desde su carpeta. Para Android: ejecutar la variante debug en Android Studio; el teléfono debe estar en la misma red. Para emulador, compilar con `-PkahuApiBaseUrl=http://10.0.2.2:3000/`.

## Límites para considerar KAHÚ terminada

1. Ejecutar la prueba de interfaz en un dispositivo o emulador y comprobar también el flujo visual de veterinario y la restauración de sesión tras cerrar el proceso.
2. Si se necesita conservar registros, aplicar una migración SQLite explícita: users con email único/passwordHash, pets con ownerId y appointments con petId/ownerId, claves foráneas, transacciones y restricción de borrado para mascotas con citas. El proceso actual sigue usando arrays y pierde datos al reiniciar.
3. Configurar un servidor HTTPS real para producción; la dirección LAN actual es únicamente de desarrollo y puede cambiar.

No se declara verificada la interfaz por haber compilado el APK. No se probó SQLite ni un despliegue de producción. Logout elimina el JWT del cliente; el servidor no tiene revocación anticipada y los tokens vencen a las ocho horas.

Los cambios locales que existían antes de la misión se conservaron. No se creó un commit. Se respaldaron server.js y package.json previos en el directorio temporal `kahu-backup-e1ec67865f7442d9917b0a51fc525359`.
