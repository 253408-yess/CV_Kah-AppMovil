const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { once } = require('node:events');
const { randomBytes } = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');
const jwt = require('jsonwebtoken');
const { createApp } = require('../app');

const secretKey = randomBytes(48).toString('hex');
let server;
let baseUrl;
let owner;
let vet;
let other;

async function request(method, route, token, body) {
  const response = await fetch(`${baseUrl}${route}`, { method,
    headers: { ...(token && { Authorization: `Bearer ${token}` }),
      ...(body !== undefined && { 'Content-Type': 'application/json' }) },
    body: body === undefined ? undefined : JSON.stringify(body) });
  const value = response.status === 204 ? null : await response.json();
  return { status: response.status, value };
}

before(async () => {
  server = createApp({ dataFile: ':memory:', secretKey }).listen(0, '127.0.0.1');
  await once(server, 'listening');
  baseUrl = `http://127.0.0.1:${server.address().port}`;
  owner = (await request('POST', '/login', null, { email: 'alexjo24@gmail.com', password: 'yAK0124Jo' })).value;
  vet = (await request('POST', '/login', null, { email: 'vet@kahu.gmail.com', password: 'CVKahu1234' })).value;
  other = (await request('POST', '/register', null,
    { name: 'Otra persona', email: 'other@example.test', password: 'Prueba1234' })).value;
});
after(() => new Promise(resolve => server.close(resolve)));

test('health permite comprobar el arranque sin autenticación', async () => {
  assert.deepEqual(await request('GET', '/health'), { status: 200, value: { status: 'ok', service: 'kahu' } });
});

test('ambas cuentas iniciales funcionan y nunca se devuelven contraseñas', () => {
  assert.equal(owner.user.role, 'DUEÑO');
  assert.equal(vet.user.role, 'VETERINARIO');
  for (const session of [owner, vet, other]) {
    assert.deepEqual(Object.keys(session.user).sort(), ['email', 'id', 'name', 'role']);
    assert.equal(jwt.verify(session.token, secretKey).id, session.user.id);
  }
});

test('login normaliza el correo y rechaza credenciales incorrectas', async () => {
  assert.equal((await request('POST', '/login', null,
    { email: ' ALEXJO24@GMAIL.COM ', password: 'yAK0124Jo' })).status, 200);
  assert.equal((await request('POST', '/login', null,
    { email: 'alexjo24@gmail.com', password: 'incorrecta' })).status, 401);
  assert.equal((await request('POST', '/login', null, { email: 3, password: {} })).status, 400);
});

test('registro valida campos, duplicados normalizados y prohíbe elevar el rol', async () => {
  const body = { name: 'Persona', email: 'another@example.test', password: 'Prueba1234' };
  assert.equal((await request('POST', '/register', null, { ...body, role: 'VETERINARIO' })).status, 400);
  assert.equal((await request('POST', '/register', null, { ...body, password: '123' })).status, 400);
  assert.equal((await request('POST', '/register', null, { ...body, email: 'invalido' })).status, 400);
  const results = await Promise.all([
    request('POST', '/register', null, body),
    request('POST', '/register', null, { ...body, email: ' ANOTHER@EXAMPLE.TEST ' })
  ]);
  assert.deepEqual(results.map(result => result.status).sort(), [201, 409]);
});

test('rutas protegidas rechazan ausencia, expiración, firma, algoritmo y usuario inexistente', async () => {
  for (const token of [null, 'invalido',
    jwt.sign({ id: 'u1' }, secretKey, { expiresIn: -1 }),
    jwt.sign({ id: 'u1' }, 'otra-clave'),
    jwt.sign({ id: 'u1' }, secretKey, { algorithm: 'HS384' }),
    jwt.sign({ id: 'no-existe' }, secretKey)]) {
    assert.equal((await request('GET', '/pets', token)).status, 401);
  }
});

test('mascotas y citas iniciales coinciden con el contrato estricto de Android', async () => {
  const pets = await request('GET', '/pets', owner.token);
  assert.equal(pets.status, 200);
  assert.equal(pets.value[0].age, 1);
  assert.equal(pets.value[0].weight, 24.6);
  assert.deepEqual(Object.keys(pets.value[0]).sort(), ['age', 'breed', 'id', 'name', 'ownerId', 'species', 'weight']);
  const appointments = await request('GET', '/appointments', vet.token);
  const capture = JSON.parse(fs.readFileSync(path.resolve(__dirname,
    '../../app/src/test/resources/appointments-real.json'), 'utf8'));
  assert.deepEqual(appointments.value, capture);
});

test('dueños ven solo sus datos y no pueden operar sobre recursos ajenos', async () => {
  assert.deepEqual((await request('GET', '/pets', other.token)).value, []);
  assert.deepEqual((await request('GET', '/appointments', other.token)).value, []);
  const pet = { name: 'Ajena', species: 'Gato', breed: 'Mestizo', age: 1, weight: 4 };
  assert.equal((await request('PUT', '/pets/p1', other.token, pet)).status, 404);
  assert.equal((await request('DELETE', '/pets/p1', other.token)).status, 404);
  assert.equal((await request('GET', '/appointments/c1', other.token)).status, 404);
  assert.equal((await request('PUT', '/appointments/c1', other.token, {})).status, 404);
  assert.equal((await request('DELETE', '/appointments/c1', other.token)).status, 404);
  assert.equal((await request('POST', '/appointments', other.token,
    { petId: 'p1', dateTime: '2030-01-02 10:00', reason: 'Consulta' })).status, 400);
});

test('veterinario consulta agenda pero no administra mascotas ni crea o cancela citas', async () => {
  assert.equal((await request('GET', '/pets', vet.token)).status, 403);
  assert.equal((await request('POST', '/pets', vet.token, {})).status, 403);
  assert.equal((await request('PUT', '/pets/p1', vet.token, {})).status, 403);
  assert.equal((await request('DELETE', '/pets/p1', vet.token)).status, 403);
  assert.equal((await request('POST', '/appointments', vet.token, {})).status, 403);
  assert.equal((await request('DELETE', '/appointments/c1', vet.token)).status, 403);
});

test('CRUD completo conserva identidades, nombres y relación mascota-cita', async () => {
  const body = { name: 'Nueva mascota', species: 'Gato', breed: 'Mestizo', age: 2, weight: 4.5 };
  const created = await request('POST', '/pets', other.token, body);
  assert.equal(created.status, 201);
  const pet = created.value;
  assert.equal(pet.ownerId, other.user.id);
  const appointmentBody = { petId: pet.id, dateTime: '2030-01-02 16:30', reason: 'Consulta' };
  const createdAppointment = await request('POST', '/appointments', other.token, appointmentBody);
  assert.equal(createdAppointment.status, 201);
  const appointment = createdAppointment.value;
  assert.equal(appointment.ownerName, 'Otra persona');
  assert.equal(appointment.status, 'Esperando');
  assert.equal((await request('PUT', `/pets/${pet.id}`, other.token, { ...body, name: 'Renombrada' })).status, 200);
  assert.equal((await request('GET', `/appointments/${appointment.id}`, other.token)).value.petName, 'Renombrada');
  assert.equal((await request('DELETE', `/pets/${pet.id}`, other.token)).status, 409);
  assert.equal((await request('PUT', `/appointments/${appointment.id}`, other.token,
    { ...appointmentBody, dateTime: '2030-01-03 17:00' })).value.dateTime, '2030-01-03 17:00');
  const attended = await request('PUT', `/appointments/${appointment.id}`, vet.token,
    { status: 'En Atención', isUrgent: true, costEstimate: 500 });
  assert.equal(attended.status, 200);
  assert.equal(attended.value.isUrgent, true);
  assert.equal(attended.value.costEstimate, 500);
  assert.equal((await request('PUT', `/appointments/${appointment.id}`, other.token, appointmentBody)).status, 409);
  assert.equal((await request('DELETE', `/appointments/${appointment.id}`, other.token)).status, 204);
  assert.equal((await request('DELETE', `/pets/${pet.id}`, other.token)).status, 204);
  assert.equal((await request('GET', `/appointments/${appointment.id}`, other.token)).status, 404);
});

test('valida números y no permite al cliente modificar identidades o propietarios', async () => {
  const body = { name: 'Mascota', species: 'Gato', breed: 'Mestizo', age: 2, weight: 4.5 };
  for (const change of [{ age: -1 }, { age: 1.5 }, { age: 101 }, { weight: 0 },
    { weight: 1001 }, { weight: '4' }, { breed: '' }, { ownerId: 'u1' }, { id: 'p1' }]) {
    assert.equal((await request('POST', '/pets', other.token, { ...body, ...change })).status, 400);
  }
  assert.equal((await request('PUT', '/pets/p1', owner.token, { ...body, ownerId: other.user.id })).status, 400);
  const appointment = { petId: 'p1', dateTime: '2030-01-02 10:00', reason: 'Consulta' };
  for (const change of [{ dateTime: '2030-02-30 10:00' }, { dateTime: '2030-01-02 25:00' },
    { reason: '' }, { reason: 'a'.repeat(501) }, { ownerId: other.user.id }, { status: 'En Atención' }]) {
    assert.equal((await request('POST', '/appointments', owner.token, { ...appointment, ...change })).status, 400);
  }
});

test('el cambio veterinario acepta solo estado, urgencia y costo válidos', async () => {
  for (const body of [{}, { status: 'COMPLETADA' }, { costEstimate: -1 }, { isUrgent: 'true' },
    { ownerId: other.user.id }, { petId: 'p2' }, { reason: 'Alterado' }]) {
    assert.equal((await request('PUT', '/appointments/c1', vet.token, body)).status, 400);
  }
  assert.equal((await request('PUT', '/appointments/c1', owner.token, { status: 'En Atención' })).status, 400);
});

test('JSON malformado, cuerpos ausentes y rutas desconocidas generan errores JSON', async () => {
  const malformed = await fetch(`${baseUrl}/login`, { method: 'POST',
    headers: { 'Content-Type': 'application/json' }, body: '{invalido' });
  assert.equal(malformed.status, 400);
  assert.equal(typeof (await malformed.json()).message, 'string');
  assert.equal((await request('POST', '/register')).status, 400);
  assert.equal((await request('GET', '/no-existe', owner.token)).status, 404);
});
