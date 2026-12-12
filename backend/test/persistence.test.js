const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { spawn } = require('node:child_process');
const { once } = require('node:events');
const { createStore } = require('../store');

const project = path.resolve(__dirname, '../..');

// Proceso real: mismo server.js que npm start, puerto libre y almacenamiento temporal.
async function start(dataFile, extraEnvironment = {}) {
  const environment = { ...process.env, NODE_ENV: 'test', KAHU_DATA_FILE: dataFile };
  delete environment.SECRET_KEY;
  Object.assign(environment, extraEnvironment);
  const child = spawn(process.execPath, ['-e',
    "const app=require('./server');const server=app.listen(0,'127.0.0.1',()=>console.log('TEST_PORT:'+server.address().port));"], {
    cwd: project, env: environment,
    stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true
  });
  // Omitir SECRET_KEY para comprobar también su generación y restauración automática.
  let output = '';
  let errors = '';
  child.stderr.on('data', data => { errors += data; });
  const url = await new Promise((resolve, reject) => {
    const timer = setTimeout(() => { child.kill(); reject(new Error(`Arranque agotado: ${errors}`)); }, 10000);
    child.on('error', error => { clearTimeout(timer); reject(error); });
    child.on('exit', code => { clearTimeout(timer); reject(new Error(`Servidor terminó (${code}): ${errors}`)); });
    child.stdout.on('data', data => {
      output += data;
      const match = /TEST_PORT:(\d+)/.exec(output);
      if (match) { clearTimeout(timer); resolve(`http://127.0.0.1:${match[1]}`); }
    });
  });
  return { url, async stop() {
    if (child.exitCode !== null || child.signalCode !== null) return;
    const finished = once(child, 'exit');
    child.kill();
    await finished;
  } };
}

async function request(server, method, route, body, token) {
  const response = await fetch(`${server.url}${route}`, { method,
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
    body: body === undefined ? undefined : JSON.stringify(body) });
  return { status: response.status, value: response.status === 204 ? null : await response.json() };
}

test('reiniciar conserva registros, cambios, cancelaciones y JWT sin reinsertar datos iniciales', async () => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'kahu-restart-'));
  const dataFile = path.join(directory, 'kahu.json');
  let server;
  try {
    server = await start(dataFile);
    const registered = await request(server, 'POST', '/register',
      { name: 'Persistente', email: 'persist@example.test', password: 'Prueba1234' });
    assert.equal(registered.status, 201);
    const token = registered.value.token;
    const pet = (await request(server, 'POST', '/pets',
      { name: 'Persistente', species: 'Gato', breed: 'Mestizo', age: 3, weight: 4 }, token)).value;
    await request(server, 'PUT', `/pets/${pet.id}`,
      { name: 'Renombrada', species: 'Gato', breed: 'Mestizo', age: 4, weight: 5 }, token);
    const appointment = (await request(server, 'POST', '/appointments',
      { petId: pet.id, dateTime: '2030-01-02 10:00', reason: 'Persiste' }, token)).value;
    const seedOwner = (await request(server, 'POST', '/login',
      { email: 'alexjo24@gmail.com', password: 'yAK0124Jo' })).value;
    assert.equal((await request(server, 'DELETE', '/appointments/c1', undefined, seedOwner.token)).status, 204);
    const secret = fs.readFileSync(path.join(directory, '.jwt-secret'), 'utf8');
    const saved = fs.readFileSync(dataFile, 'utf8');
    assert.ok(!saved.includes('Prueba1234') && !saved.includes('yAK0124Jo') && !saved.includes('CVKahu1234'));
    await server.stop();
    server = await start(dataFile);
    assert.equal(fs.readFileSync(path.join(directory, '.jwt-secret'), 'utf8'), secret);
    const restoredPets = await request(server, 'GET', '/pets', undefined, token);
    assert.equal(restoredPets.status, 200);
    assert.equal(restoredPets.value[0].name, 'Renombrada');
    assert.equal(restoredPets.value[0].age, 4);
    assert.equal((await request(server, 'GET', '/appointments', undefined, token)).value[0].id, appointment.id);
    assert.equal((await request(server, 'GET', '/appointments/c1', undefined, seedOwner.token)).status, 404);
    assert.equal((await request(server, 'POST', '/login',
      { email: 'persist@example.test', password: 'Prueba1234' })).status, 200);
    assert.equal((await request(server, 'DELETE', `/appointments/${appointment.id}`, undefined, token)).status, 204);
    assert.equal((await request(server, 'DELETE', `/pets/${pet.id}`, undefined, token)).status, 204);
    await server.stop();
    server = await start(dataFile);
    assert.deepEqual((await request(server, 'GET', '/pets', undefined, token)).value, []);
    assert.deepEqual((await request(server, 'GET', '/appointments', undefined, token)).value, []);
  } finally {
    if (server) await server.stop();
    fs.rmSync(directory, { recursive: true, force: true });
  }
});

test('un archivo corrupto se rechaza sin sobrescribirlo', () => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'kahu-corrupt-'));
  const dataFile = path.join(directory, 'kahu.json');
  try {
    fs.writeFileSync(dataFile, '{invalido');
    assert.throws(() => createStore(dataFile), /No se sobrescribieron los datos/);
    assert.equal(fs.readFileSync(dataFile, 'utf8'), '{invalido');
    fs.writeFileSync(dataFile, JSON.stringify({ version: 99 }));
    assert.throws(() => createStore(dataFile), /No se sobrescribieron los datos/);
  } finally { fs.rmSync(directory, { recursive: true, force: true }); }
});

test('un error de escritura no confirma cambios ni altera el estado en memoria', () => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'kahu-write-'));
  const dataFile = path.join(directory, 'kahu.json');
  try {
    const store = createStore(dataFile);
    const name = store.read().pets[0].name;
    // El destino temporal ocupado por un directorio provoca un error reproducible.
    fs.mkdirSync(`${dataFile}.${process.pid}.tmp`);
    assert.throws(() => store.update(data => { data.pets[0].name = 'No guardado'; }));
    assert.equal(store.read().pets[0].name, name);
    assert.equal(JSON.parse(fs.readFileSync(dataFile, 'utf8')).pets[0].name, name);
  } finally { fs.rmSync(directory, { recursive: true, force: true }); }
});

test('SECRET_KEY explícita demasiado corta impide iniciar', async () => {
  await assert.rejects(start(':memory:', { SECRET_KEY: 'corta' }), /al menos 32 caracteres/);
});
