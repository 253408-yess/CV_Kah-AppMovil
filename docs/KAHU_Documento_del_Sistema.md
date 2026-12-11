# KAHÚ
## Documento de objetivos, requerimientos y diseño del sistema

Aplicación Android para la gestión de mascotas y citas de una clínica veterinaria.

**Versión del documento:** 1.0

**Fecha de elaboración:** 9 de noviembre de 2026

**Componentes:** KAHÚ Android y KAHÚ Backend.

**Base documental:** código existente de Android y Express, contratos de Retrofit y registro de verificación del proyecto.

Este documento describe el comportamiento implementado y señala expresamente las propuestas pendientes. Los mockups son representaciones esquemáticas basadas en las pantallas del proyecto; no son capturas de ejecución ni evidencia de pruebas en dispositivo.

<!-- pagebreak -->

## 1. Objetivo general

Desarrollar y consolidar un sistema de gestión veterinaria integrado por una aplicación Android y una API REST que permita a los dueños administrar sus mascotas y citas, y al personal veterinario consultar la agenda de la clínica y actualizar la atención, mediante autenticación JWT, permisos por rol y protección de los datos de cada propietario.

El sistema debe conservar un contrato coherente entre el cliente y el servidor, validar la información antes de procesarla y comunicar los resultados de las operaciones de manera comprensible.

## 2. Propósito y alcance

### 2.1 Propósito

KAHÚ busca organizar la información básica de las mascotas y las solicitudes de atención en una sola herramienta. Para los dueños, ofrece acceso a sus registros y a sus citas. Para los veterinarios, presenta una agenda compartida que permite identificar al paciente, al propietario, el motivo de consulta y el estado de atención.

La aplicación pretende facilitar estas tareas y disminuir errores de captura, confusiones de propietario y registros inconsistentes. No se han medido todavía mejoras de tiempo o productividad que permitan cuantificar esos beneficios.

### 2.2 Actores

| Actor | Responsabilidad | Alcance de acceso |
| --- | --- | --- |
| DUEÑO | Registrar y administrar sus mascotas; crear, consultar, editar y cancelar sus citas. | Exclusivamente sus propios datos. |
| VETERINARIO | Consultar la agenda de la clínica y actualizar información de atención autorizada. | Agenda compartida de esta clínica; no existe asignación individual por veterinario. |
| Servidor | Validar credenciales, verificar JWT y aplicar las reglas de negocio. | Obtiene el usuario y su rol de sus registros, después de verificar el token. |

El registro público permite crear únicamente cuentas DUEÑO. Los veterinarios utilizan cuentas previamente existentes; no hay una ruta pública de alta de veterinarios.

### 2.3 Alcance actual y límites

El alcance incluye autenticación, navegación por roles, CRUD de mascotas, CRUD de citas y actualización de estados de atención. La API también permite al veterinario modificar urgencia y costo estimado; la interfaz Android actual expone el cambio de estado, pero no formularios de urgencia o costo.

No se incluyen expedientes clínicos, recetas, pagos, inventario, notificaciones, recuperación de contraseñas, administración de varias clínicas ni asignación de pacientes a un veterinario particular. Estas funciones no deben presentarse como implementadas.

### 2.4 Organización técnica

Android utiliza Kotlin, Jetpack Compose Material 3 y MVVM. Las pantallas observan el estado de los ViewModels; los repositorios coordinan el acceso a datos; Retrofit consume la API; los DTO y mappers convierten las respuestas al modelo de dominio.

El backend utiliza Node.js y Express, con bcrypt para las contraseñas y JWT para la autenticación. La información de usuarios, mascotas y citas permanece actualmente en arrays en memoria.

```text
Pantallas Compose → ViewModels → Repositorios → Retrofit / DTO
                                                    ↓ HTTP / JSON
                                Express → JWT y permisos → Arrays en memoria

Propuesta futura: sustituir los arrays por SQLite sin cambiar las rutas ni el JSON público.
```

## 3. Requerimientos funcionales

Los siguientes requerimientos describen las capacidades implementadas. La verificación HTTP y JVM se diferencia de la validación visual en dispositivo en la sección 9.

| ID | Requerimiento | Regla y criterio de aceptación |
| --- | --- | --- |
| RF-01 | Registro de dueño | Capturar nombre, correo y contraseña válidos; crear una cuenta DUEÑO y devolver usuario público y JWT. Un correo duplicado se rechaza. |
| RF-02 | Inicio de sesión | Validar correo y contraseña para cuentas DUEÑO y VETERINARIO; devolver JWT y datos públicos del usuario. Credenciales incorrectas producen 401. |
| RF-03 | Sesión y cierre de sesión | Guardar JWT y usuario; adjuntar Bearer en solicitudes protegidas; impedir solicitudes sin sesión y borrar la sesión local al salir. |
| RF-04 | Navegación por roles | Enviar DUEÑO a Mis Mascotas y VETERINARIO al Panel Veterinario; rechazar roles desconocidos. |
| RF-05 | Consulta de mascotas | Mostrar exclusivamente las mascotas del dueño autenticado, incluyendo datos generales, edad y peso. |
| RF-06 | Alta de mascota | Solicitar nombre, especie, raza, edad y peso. El servidor asigna id y ownerId a partir del usuario autenticado. |
| RF-07 | Edición de mascota | Permitir modificar los campos generales de una mascota propia, sin modificar id ni ownerId. |
| RF-08 | Eliminación de mascota | Eliminar una mascota propia sin citas asociadas. Si tiene citas, responder 409 y comunicar el motivo. |
| RF-09 | Consulta de citas | Mostrar citas propias al dueño y la agenda de la clínica al veterinario. Un dueño no puede consultar una cita ajena por ID. |
| RF-10 | Creación de cita | Seleccionar una mascota propia y capturar fecha, hora y motivo válidos. Crear la cita en estado Esperando. |
| RF-11 | Edición de cita por dueño | Modificar mascota, fecha, hora o motivo de una cita propia mientras su estado sea Esperando. |
| RF-12 | Cancelación de cita | Eliminar mediante DELETE una cita del dueño autenticado. Cancelar no crea un estado adicional en el modelo. |
| RF-13 | Atención veterinaria | Permitir al veterinario consultar citas y cambiar el estado entre Esperando y En Atención. |
| RF-14 | Información complementaria de atención | La API permite al veterinario actualizar isUrgent y costEstimate. Esos campos aún no tienen controles de edición en Android. |
| RF-15 | Validación y duplicados | Rechazar datos inválidos, mascotas ajenas y citas duplicadas para una mascota en la misma fecha y hora. |
| RF-16 | Selección de mascota | Permitir elegir entre las mascotas disponibles al crear o editar una cita. |
| RF-17 | Actualización de listas | Consultar nuevamente la información después de una creación, edición, cancelación o eliminación exitosa. |
| RF-18 | Estados y recuperación | Mostrar carga, resultado y error; ofrecer reintento y evitar operaciones repetidas mientras existe una escritura en curso. |
| RF-19 | Errores independientes de citas | Si falla la consulta de citas, conservar visibles las mascotas y comunicar el error de citas por separado. |

### 3.1 Reglas de negocio

El propietario efectivo de una operación se obtiene del JWT y de los registros del servidor. No se confía en ownerId ni ownerName proporcionados por el cliente. Cada mascota debe pertenecer al dueño de la cita.

Los únicos estados actuales son **Esperando** y **En Atención**. No existe un estado Completada o Cancelada en el contrato actual. El dueño puede editar una cita únicamente mientras está Esperando; el endpoint de cancelación permite eliminar sus citas sin una restricción adicional de estado.

El veterinario no puede eliminar citas ni utilizar el CRUD de mascotas de un dueño. Puede modificar únicamente status, isUrgent y costEstimate de las citas visibles en la agenda de la clínica.

## 4. Requerimientos no funcionales

| ID | Requerimiento | Criterio y situación actual |
| --- | --- | --- |
| RNF-01 | Compatibilidad Android | Soportar Android API 26 o superior. La configuración actual utiliza compileSdk y targetSdk 37. La compatibilidad visual entre dispositivos está pendiente de comprobación. |
| RNF-02 | Arquitectura mantenible | Conservar separación de presentación, dominio y datos; mantener reglas de negocio en el servidor y evitar solicitudes HTTP directamente desde las pantallas. |
| RNF-03 | Autenticación | Firmar y verificar JWT con HS256; usar una SECRET_KEY de entorno con al menos 32 caracteres; emitir tokens con vigencia de ocho horas. |
| RNF-04 | Protección de contraseñas | Guardar hashes bcrypt con factor de trabajo 12. Las respuestas públicas no incluyen contraseña ni passwordHash. |
| RNF-05 | Autorización e integridad | Validar rol y propietario en cada operación. Utilizar identificadores de usuario nuevos no reutilizables para evitar que un JWT anterior acceda a otra cuenta tras reiniciar. |
| RNF-06 | Confidencialidad | No registrar JWT ni contraseñas en logs. Excluir las preferencias de sesión de las reglas de respaldo y transferencia del dispositivo. |
| RNF-07 | Transporte | Admitir HTTP para desarrollo debug; bloquearlo en release. La configuración de un servidor HTTPS de producción sigue pendiente. |
| RNF-08 | Consistencia del contrato | Mantener tipos y nombres de campos coincidentes entre Express y Kotlin. Rechazar respuestas incompletas, sin inventar IDs ni sustituir ausencias por textos ficticios. |
| RNF-09 | Concurrencia | Impedir escrituras repetidas en Android y verificar nuevamente la unicidad del correo después del hash asíncrono en el servidor. |
| RNF-10 | Recuperación de errores | Preservar el formulario cuando falle una escritura y permitir reintentar consultas. Los errores de citas no deben ocultar mascotas correctamente cargadas. |
| RNF-11 | Conectividad y tiempos de espera | Configurar tiempos de conexión, lectura y escritura de 30 segundos. Estos límites no representan una medición de tiempo promedio de respuesta. |
| RNF-12 | Identidad visual | Conservar Material 3, terracota #D16D34, beige crema #F3E1CB y café #613B26, con los componentes visuales existentes. |
| RNF-13 | Accesibilidad y usabilidad | Presentar etiquetas, descripciones de acciones y errores comprensibles; permitir desplazamiento en formularios. La validación con lector de pantalla, tamaños de fuente y distintos equipos está pendiente. |
| RNF-14 | Persistencia | Conservar información después de reiniciar el servidor. Este requerimiento no está cubierto por los arrays actuales; se propone SQLite. |
| RNF-15 | Verificabilidad | Mantener pruebas de contratos, permisos, CRUD y ViewModels. El registro de ejecución y sus límites se resume en la sección 9. |

La aplicación utiliza fechas y horas locales de la clínica, sin desplazamiento UTC en dateTime. El sistema actual no implementa conversión entre zonas horarias; debe mantenerse una interpretación local consistente en cliente y servidor.

## 5. Contratos de API

### 5.1 Convenciones

La API utiliza JSON y no tiene un prefijo de versión en las rutas. Las solicitudes con cuerpo deben enviar Content-Type: application/json. Las rutas protegidas requieren el encabezado Authorization con el esquema Bearer y un JWT válido.

La URL base se configura en Android. Para un servidor local puede utilizarse http://localhost:3000 desde el propio equipo; el emulador estándar utiliza http://10.0.2.2:3000. Un teléfono físico requiere la dirección LAN del equipo servidor. Estas direcciones son de desarrollo y no identifican un servicio público permanente.

```http
Content-Type: application/json
Authorization: Bearer <JWT_DE_LA_SESION>
```

Los ejemplos siguientes ilustran la estructura del contrato. Los identificadores entre signos < > son referencias que deben sustituirse por los IDs realmente devueltos por el servidor; no representan registros creados ni credenciales válidas.

### 5.2 Inventario de endpoints

| Método | Ruta | Autorización | Respuesta exitosa |
| --- | --- | --- | --- |
| POST | /register | Pública; registro DUEÑO | 201: token y usuario público |
| POST | /login | Pública; cuenta existente | 200: token y usuario público |
| GET | /pets | DUEÑO | 200: array de mascotas propias |
| POST | /pets | DUEÑO | 201: mascota creada |
| PUT | /pets/:id | DUEÑO propietario | 200: mascota actualizada |
| DELETE | /pets/:id | DUEÑO propietario | 200: mensaje de eliminación |
| GET | /appointments | DUEÑO o VETERINARIO | 200: array de citas autorizadas |
| GET | /appointments/:id | DUEÑO propietario o VETERINARIO | 200: cita autorizada |
| POST | /appointments | DUEÑO | 201: cita creada |
| PUT | /appointments/:id | DUEÑO propietario o VETERINARIO, según campos | 200: cita actualizada |
| DELETE | /appointments/:id | DUEÑO propietario | 200: mensaje de eliminación |

No existen endpoints /logout, /refresh ni de registro administrativo de veterinarios. El cierre de sesión es local en Android; los JWT emitidos no tienen revocación anticipada en el servidor.

### 5.3 Autenticación

POST /register recibe name, email y password. El campo role puede omitirse en el backend, que asume DUEÑO; Android lo envía explícitamente. name debe contener de 1 a 100 caracteres después de recortar espacios, email debe tener formato válido y ser único, y password debe tener de 8 a 128 caracteres. El correo se normaliza a minúsculas. Un role desconocido se rechaza con 400 y el intento de registrar VETERINARIO se rechaza con 403.

```json
{
  "name": "Nombre del dueño",
  "email": "dueno@ejemplo.test",
  "password": "<contrasena-de-8-a-128-caracteres>",
  "role": "DUEÑO"
}
```

POST /login recibe email y password. Ambos son obligatorios; una cuenta inexistente o una contraseña incorrecta produce 401. Las dos operaciones devuelven la siguiente estructura:

```json
{
  "token": "<JWT_DE_LA_SESION>",
  "user": {
    "id": "<id-usuario>",
    "name": "Nombre del usuario",
    "email": "dueno@ejemplo.test",
    "role": "DUEÑO"
  }
}
```

El usuario público contiene exclusivamente id, name, email y role. El JWT firmado contiene el identificador del usuario y las marcas temporales de emisión y vencimiento; el servidor consulta el usuario actual para determinar su rol. Android utiliza la sesión para navegar, mientras que Express aplica la autorización efectiva.

### 5.4 Mascotas

POST /pets exige los cinco campos editables. PUT /pets/:id admite uno o varios de esos campos, con un cuerpo no vacío; Android envía el formulario completo. PUT rechaza campos adicionales, incluidos id y ownerId. En POST, el servidor asigna la identidad e ignora cualquier propietario enviado por el cliente.

| Campo | Tipo JSON | Validación |
| --- | --- | --- |
| name | string | Obligatorio, de 1 a 100 caracteres después de recortar espacios. |
| species | string | Obligatorio, de 1 a 60 caracteres; no hay catálogo cerrado de especies. |
| breed | string | Obligatorio, de 1 a 100 caracteres. |
| age | number entero | Entre 0 y 100 años. |
| weight | number | Finito, mayor que 0 y menor o igual a 1000 kg. |

```json
{
  "name": "Luna",
  "species": "Gato",
  "breed": "Mestizo",
  "age": 2,
  "weight": 4.5
}
```

La respuesta de una mascota contiene los mismos cinco campos más id y ownerId, ambos string obligatorios. GET /pets devuelve un array directo, sin un objeto envolvente ni paginación. Si no hay registros autorizados, devuelve [].

DELETE /pets/:id devuelve 409 si existen citas asociadas; en caso exitoso responde con un objeto message. Una mascota ajena se presenta como no encontrada, con 404, evitando exponer su existencia.

```json
{
  "message": "Mascota eliminada correctamente."
}
```

### 5.5 Citas: creación y edición por dueño

El contrato utilizado por Android para POST /appointments y PUT /appointments/:id contiene petId, dateTime y reason. En POST son datos necesarios para crear la cita; en PUT Express permite actualizaciones parciales con al menos un campo autorizado.

```json
{
  "petId": "<id-mascota-propia>",
  "dateTime": "2030-01-02 16:30",
  "reason": "Consulta general"
}
```

petId debe identificar una mascota del dueño autenticado. dateTime utiliza YYYY-MM-DD HH:mm, con una fecha de calendario y una hora válidas. reason debe contener de 1 a 500 caracteres después de recortar espacios. La validación actual no establece una regla que prohíba fechas pasadas.

El servidor obtiene ownerId y ownerName del usuario autenticado, y petName de la mascota seleccionada. Una cita nueva se crea con status Esperando, isUrgent false y costEstimate 0. Si se proporciona status al crear, solo se admite Esperando. Estos valores son reglas de creación del servidor, no sustituciones para ocultar información ausente.

Por compatibilidad, Express también admite date y time, o petName cuando permite identificar una única mascota propia. Las horas AM/PM se normalizan a 24 horas. Android utiliza petId y dateTime; no depende de la búsqueda por nombre ni de esos formatos alternativos. En PUT, los campos de dueño autorizados son petId, petName, reason, date, time y dateTime.

Una cita duplicada para la misma mascota en la misma fecha y hora se rechaza con 400. La edición de una cita propia que ya no está Esperando se rechaza con 403. Una cita de otro dueño devuelve 404.

### 5.6 Citas: respuesta canónica

Todos los campos siguientes son obligatorios en AppointmentDto. GET /appointments devuelve un array de estos objetos; GET /appointments/:id, POST y PUT devuelven un objeto individual.

| Campo | Tipo JSON | Origen y significado |
| --- | --- | --- |
| id | string | Identificador de la cita. |
| petId | string | ID de la mascota existente. |
| petName | string | Nombre de la mascota referenciada. |
| ownerId | string | ID del propietario autorizado. |
| ownerName | string | Nombre del propietario existente. |
| dateTime | string | Fecha y hora locales, YYYY-MM-DD HH:mm. |
| reason | string | Motivo de consulta. |
| status | string | Esperando o En Atención. |
| date | string | Fecha YYYY-MM-DD. |
| time | string | Hora HH:mm en formato de 24 horas. |
| isUrgent | boolean | Indicador de urgencia. |
| costEstimate | number | Costo estimado finito y no negativo. El contrato actual no incorpora un código de moneda. |

```json
{
  "id": "<id-cita>",
  "petId": "<id-mascota-propia>",
  "petName": "Luna",
  "ownerId": "<id-usuario>",
  "ownerName": "Nombre del dueño",
  "dateTime": "2030-01-02 16:30",
  "reason": "Consulta general",
  "status": "Esperando",
  "date": "2030-01-02",
  "time": "16:30",
  "isUrgent": false,
  "costEstimate": 0
}
```

Los registros antiguos que solo contienen petName, date y time se normalizan utilizando las mascotas y usuarios realmente existentes. Una referencia inexistente o ambigua produce un error; no se inventan petId, ownerName ni dateTime. Los nombres de campos actuales coinciden entre Express y Kotlin y no requieren alias especulativos.

### 5.7 Citas: actualización por veterinario y cancelación

Un veterinario puede enviar a PUT /appointments/:id uno o varios de los campos status, isUrgent y costEstimate. Cualquier otro campo se rechaza con 400. Android envía únicamente status desde el control Cambiar Estado.

```json
{
  "status": "En Atención"
}
```

isUrgent debe ser boolean y costEstimate debe ser un número finito mayor o igual a cero. DELETE /appointments/:id está reservado al dueño de la cita y responde:

```json
{
  "message": "Cita eliminada correctamente."
}
```

### 5.8 Errores HTTP

| Código | Significado en KAHÚ |
| --- | --- |
| 400 | Cuerpo JSON inválido, datos incorrectos, correo duplicado, cita duplicada o campos no autorizados en la escritura. |
| 401 | Credenciales incorrectas, Bearer ausente, token inválido o vencido, o usuario que ya no existe en el servidor. |
| 403 | Rol sin permiso o intento de editar como dueño una cita que ya no está Esperando. |
| 404 | Ruta o recurso inexistente; también recursos ajenos que un dueño no puede consultar o modificar. |
| 409 | Intento de eliminar una mascota con citas asociadas. |
| 500 | Error interno o citas con referencias incompletas que no pueden normalizarse. |

Los errores habituales incluyen un campo message. En el error de listado de citas con referencias incompletas, el servidor puede añadir appointmentIds con los identificadores afectados. El texto no debe exponer contraseñas, hashes, JWT ni detalles internos de una excepción.

```json
{
  "message": "Se requiere un token Bearer válido."
}
```

## 6. Base de datos y persistencia

### 6.1 Situación actual

No existe una base de datos configurada. Express mantiene tres colecciones en memoria: users, pets y appointments. Al iniciar, carga sus datos iniciales; las altas, modificaciones y eliminaciones posteriores se pierden al detener o reiniciar el proceso. Los registros iniciales vuelven a su estado definido en el código.

SharedPreferences de Android conserva la sesión local, no una copia persistente de la información clínica. Su existencia no resuelve la pérdida de datos del backend. Los usuarios nuevos reciben IDs UUID para impedir la reutilización de identidades después de un reinicio.

### 6.2 Propuesta SQLite, todavía no implementada

Se propone incorporar SQLite en el backend para persistir usuarios, mascotas y citas, manteniendo endpoints y respuestas. Android continuaría consumiendo la misma API; no accedería directamente al archivo de base de datos del servidor.

![Modelo relacional propuesto para SQLite](mockups/modelo_relacional.png)

| Tabla | Campos propuestos | Relaciones y restricciones |
| --- | --- | --- |
| users | id TEXT, name TEXT, email TEXT, passwordHash TEXT, role TEXT | id como clave primaria; email único sin distinción de mayúsculas; role limitado a DUEÑO y VETERINARIO. |
| pets | id TEXT, ownerId TEXT, name TEXT, species TEXT, breed TEXT, age INTEGER, weight REAL | ownerId referencia users.id; validaciones equivalentes a la API; índice de consultas por propietario. |
| appointments | id TEXT, ownerId TEXT, petId TEXT, date TEXT, time TEXT, reason TEXT, status TEXT, isUrgent INTEGER, costEstimate REAL | Referencias a usuario y mascota; propietario de cita coherente con el de la mascota; combinación de mascota, fecha y hora única. |

ownerName y petName pueden obtenerse mediante JOIN para reflejar los nombres actuales. dateTime puede construirse combinando date y time. Así se conserva el contrato público sin mantener copias contradictorias de esos campos en varias columnas.

SQLite representa el booleano isUrgent con 0 y 1; la API debe convertirlo a false y true. La condición de propietario con rol DUEÑO se sigue verificando en el servicio, además de las claves foráneas de la base de datos.

### 6.3 Esquema SQL propuesto

Este SQL es una especificación de diseño. No se ha ejecutado sobre los datos del proyecto ni constituye una migración aplicada. Las validaciones de calendario y formato horario continúan en el servicio.

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE users (
    id TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 100),
    email TEXT COLLATE NOCASE NOT NULL UNIQUE,
    passwordHash TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('DUEÑO', 'VETERINARIO'))
);

CREATE TABLE pets (
    id TEXT PRIMARY KEY NOT NULL,
    ownerId TEXT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    name TEXT NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 100),
    species TEXT NOT NULL CHECK (length(trim(species)) BETWEEN 1 AND 60),
    breed TEXT NOT NULL CHECK (length(trim(breed)) BETWEEN 1 AND 100),
    age INTEGER NOT NULL CHECK (typeof(age) = 'integer' AND age BETWEEN 0 AND 100),
    weight REAL NOT NULL CHECK (weight > 0 AND weight <= 1000),
    UNIQUE (id, ownerId)
);

CREATE TABLE appointments (
    id TEXT PRIMARY KEY NOT NULL,
    ownerId TEXT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    petId TEXT NOT NULL,
    date TEXT NOT NULL,
    time TEXT NOT NULL,
    reason TEXT NOT NULL CHECK (length(trim(reason)) BETWEEN 1 AND 500),
    status TEXT NOT NULL CHECK (status IN ('Esperando', 'En Atención')),
    isUrgent INTEGER NOT NULL DEFAULT 0 CHECK (isUrgent IN (0, 1)),
    costEstimate REAL NOT NULL DEFAULT 0 CHECK (costEstimate >= 0),
    FOREIGN KEY (petId, ownerId) REFERENCES pets(id, ownerId) ON DELETE RESTRICT,
    UNIQUE (petId, date, time)
);

CREATE INDEX idx_pets_owner ON pets(ownerId);
CREATE INDEX idx_appointments_owner ON appointments(ownerId);
CREATE INDEX idx_appointments_date_time ON appointments(date, time);
```

La clave foránea compuesta evita asociar a una cita una mascota perteneciente a otro dueño. ON DELETE RESTRICT mantiene la regla de no borrar mascotas con citas. La unicidad propuesta utiliza el ID de la mascota, no su nombre, y requiere almacenar siempre la hora normalizada.

### 6.4 Plan de incorporación

Antes de migrar se debe respaldar cualquier información que deba conservarse, definir la ubicación del archivo SQLite y realizar una importación explícita. Después se sustituirán las operaciones sobre arrays por consultas parametrizadas y transacciones, manteniendo los mappers y las respuestas públicas.

La aceptación de esta etapa requiere comprobar persistencia tras reiniciar, integridad de referencias, autorización por propietario y una copia de respaldo recuperable. Ninguna de estas capacidades de SQLite se presenta como ya implementada.

## 7. Mockups

### 7.1 Criterios de representación

Los siguientes mockups ilustran la distribución y los controles principales del proyecto. Usan la paleta actual y datos de ejemplo únicamente para explicar las pantallas; no sustituyen datos de la aplicación. No son capturas ni garantizan que la distribución haya sido probada en un teléfono.

Las acciones de autenticación aparecen sin accesos directos que omitan el login. Los formularios mantienen la información ante un error y bloquean el envío mientras guardan. Las pantallas muestran estados de carga, éxito y error según corresponda.

### 7.2 Acceso y registro

M-01: inicio de sesión con correo, contraseña y acceso al registro. M-02: registro público de dueño con nombre completo, correo y contraseña; no permite elegir el rol veterinario.

![M-01 y M-02. Inicio de sesión y registro de dueño](mockups/plancha_01_acceso.png)

<!-- pagebreak -->

### 7.3 Administración de mascotas

M-03: listado de mascotas propias con acceso a Mis citas, edición, eliminación y alta. M-04: formulario compartido de alta y edición con nombre, especie, raza, edad y peso. Guardar requiere datos válidos.

![M-03 y M-04. Listado y formulario de mascotas](mockups/plancha_02_mascotas.png)

<!-- pagebreak -->

### 7.4 Citas del dueño

M-05: listado de citas propias, actualización, edición mientras Esperando y cancelación. M-06: creación o edición con selección de mascota, fecha y hora y motivo. El ejemplo de selector muestra varias mascotas disponibles.

![M-05 y M-06. Citas del dueño y formulario](mockups/plancha_03_citas.png)

<!-- pagebreak -->

### 7.5 Flujo veterinario

M-07: panel de bienvenida con acceso a citas agendadas y cierre de sesión. M-08: agenda de la clínica con paciente, propietario, motivo, fecha y estado. El menú ofrece exclusivamente Esperando y En Atención.

![M-07 y M-08. Panel y agenda veterinaria](mockups/plancha_04_veterinario.png)

<!-- pagebreak -->

### 7.6 Error parcial y recuperación

M-09: las mascotas permanecen visibles aunque falle la consulta de citas. El mensaje identifica el problema y ofrece Reintentar citas. Cuando la lista de mascotas también falla se presenta su propio error y un reintento general.

![M-09. Mascotas visibles y error independiente de citas](mockups/plancha_05_error.png)

## 8. Flujos principales y criterios de aceptación

| Flujo | Resultado esperado |
| --- | --- |
| Dueño nuevo | Registro válido → JWT y usuario → Mis Mascotas. |
| Dueño existente | Login válido → Mis Mascotas → operaciones solo sobre sus datos. |
| Mascota nueva | Formulario válido → POST exitoso → actualización de lista. |
| Cita propia | Selección de mascota → fecha/hora y motivo válidos → cita Esperando → edición o cancelación autorizada. |
| Veterinario | Login válido → Panel Veterinario → agenda → actualización de estado permitida. |
| Sesión inválida | No iniciar solicitudes protegidas sin sesión; el servidor rechaza tokens inválidos o vencidos. |
| Recurso ajeno | No mostrar ni permitir modificar el recurso; responder 404 o el error de autorización aplicable. |
| Citas no disponibles | Mostrar el error de citas sin ocultar las mascotas cargadas; permitir reintentar. |

## 9. Estado de verificación y pendientes

La última verificación registrada en KAHU_VERIFICACION.md reporta 21 pruebas del backend y 23 de Android/JVM aprobadas, sin omisiones. Incluye CRUD por HTTP, integración real de Retrofit, contratos, roles, validación de datos y ViewModels. La aplicación y el APK de pruebas instrumentadas compilaron; Lint reportó 0 errores y 24 advertencias. Estos resultados proceden de la comprobación técnica previa; no se ejecutaron nuevamente para redactar este documento.

La prueba de reinicio confirmó la pérdida de los registros almacenados en memoria. También se reprodujo y corrigió la reutilización de identidades para que un JWT anterior no acceda a una cuenta nueva después de reiniciar.

Siguen pendientes la ejecución completa de la interfaz en un dispositivo o emulador, la restauración de sesión tras cerrar el proceso de Android, la migración SQLite y la configuración de HTTPS de producción. Los mockups no sustituyen esas verificaciones.

## 10. Conclusión

KAHÚ dispone de una base funcional para administrar mascotas y citas mediante una aplicación Android conectada a una API REST. La separación por capas, los contratos explícitos, la autenticación JWT y la autorización por propietario permiten mantener coherencia entre la interfaz y las operaciones del servidor.

El sistema cubre los flujos principales del dueño y del veterinario en la capa de servicios y en las pruebas registradas. Sin embargo, el almacenamiento en memoria limita su uso continuo, porque los cambios desaparecen al reiniciar. La incorporación controlada de SQLite, la validación en dispositivos y la disponibilidad de HTTPS son los siguientes pasos para convertir esta base en una solución preparada para un entorno de producción.

## 11. Fuentes internas

Este documento se elaboró con el código real del proyecto: server.js y package.json de KAHÚ Backend; KahuApiService.kt, los DTO, modelos, mappers y repositorios; AuthPreferences.kt y AuthInterceptor.kt; ViewModels y pantallas de autenticación, mascotas y citas; KahuNavHost.kt; la configuración Gradle y el tema visual. Se consultaron también README.md y KAHU_VERIFICACION.md.

No se utilizaron endpoints, funcionalidades o resultados de prueba inventados. El modelo SQLite y los mockups se incluyen como artefactos de diseño con el alcance indicado en sus respectivas secciones.
