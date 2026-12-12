const express = require('express');
const { randomUUID } = require('node:crypto');
const { createStore } = require('./store');
const { hashPassword, passwordMatches, session, authenticate } = require('./auth');
const { fail, fields, text, email, petInput, appointmentInput, vetInput } = require('./validation');

function createApp({ dataFile, secretKey }) {
  const store = createStore(dataFile);
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '16kb' }));
  app.use((req, res, next) => { res.set('Cache-Control', 'no-store'); next(); });

  app.get('/health', (req, res) => res.json({ status: 'ok', service: 'kahu' }));

  app.post('/register', (req, res) => {
    const body = req.body;
    fields(body, ['name', 'email', 'password', 'role']);
    if (!text(body.name, 100) || !email(body.email) || typeof body.password !== 'string' ||
        body.password.length < 8 || body.password.length > 128 ||
        (body.role !== undefined && body.role !== 'DUEÑO')) {
      fail(400, 'Escribe nombre, correo válido y contraseña de 8 a 128 caracteres. Solo se registran dueños.');
    }
    const normalizedEmail = body.email.trim().toLowerCase();
    if (store.read().users.some(user => user.email === normalizedEmail)) fail(409, 'El correo ya está registrado.');
    const user = { id: randomUUID(), name: body.name.trim(), email: normalizedEmail,
      passwordHash: hashPassword(body.password), role: 'DUEÑO' };
    store.update(data => data.users.push(user));
    res.status(201).json(session(user, secretKey));
  });

  app.post('/login', (req, res) => {
    fields(req.body, ['email', 'password']);
    if (!email(req.body.email) || typeof req.body.password !== 'string' ||
        req.body.password.length < 1 || req.body.password.length > 128) fail(400, 'Escribe correo y contraseña válidos.');
    const user = store.read().users.find(item => item.email === req.body.email.trim().toLowerCase());
    if (!user || !passwordMatches(req.body.password, user.passwordHash)) fail(401, 'Credenciales inválidas.');
    res.json(session(user, secretKey));
  });

  // Todas las rutas siguientes requieren un JWT y una cuenta que siga existiendo.
  app.use(authenticate(store, secretKey));

  const ownerOnly = (req, res, next) => {
    if (req.user.role !== 'DUEÑO') return res.status(403).json({ message: 'Esta operación corresponde al dueño.' });
    next();
  };

  function ownPet(id, user) {
    const pet = store.read().pets.find(item => item.id === id && item.ownerId === user.id);
    if (!pet) fail(404, 'Mascota no encontrada.');
    return pet;
  }

  function accessibleAppointment(id, user) {
    const appointment = store.read().appointments.find(item => item.id === id &&
      (user.role === 'VETERINARIO' || item.ownerId === user.id));
    if (!appointment) fail(404, 'Cita no encontrada.');
    return appointment;
  }

  // Los nombres se consultan por ID; renombrar una mascota no rompe sus citas.
  function appointmentResponse(appointment) {
    const data = store.read();
    return { ...appointment,
      petName: data.pets.find(pet => pet.id === appointment.petId).name,
      ownerName: data.users.find(user => user.id === appointment.ownerId).name,
      date: appointment.dateTime.slice(0, 10), time: appointment.dateTime.slice(11) };
  }

  app.get('/pets', ownerOnly, (req, res) => {
    res.json(store.read().pets.filter(pet => pet.ownerId === req.user.id));
  });

  app.post('/pets', ownerOnly, (req, res) => {
    const pet = { id: randomUUID(), ownerId: req.user.id, ...petInput(req.body) };
    store.update(data => data.pets.push(pet));
    res.status(201).json(pet);
  });

  app.put('/pets/:id', ownerOnly, (req, res) => {
    const pet = { ...ownPet(req.params.id, req.user), ...petInput(req.body) };
    store.update(data => { data.pets[data.pets.findIndex(item => item.id === pet.id)] = pet; });
    res.json(pet);
  });

  app.delete('/pets/:id', ownerOnly, (req, res) => {
    const pet = ownPet(req.params.id, req.user);
    if (store.read().appointments.some(appointment => appointment.petId === pet.id)) {
      fail(409, 'La mascota tiene citas asociadas. Cancela primero sus citas.');
    }
    store.update(data => { data.pets = data.pets.filter(item => item.id !== pet.id); });
    res.status(204).end();
  });

  app.get('/appointments', (req, res) => {
    res.json(store.read().appointments.filter(appointment =>
      req.user.role === 'VETERINARIO' || appointment.ownerId === req.user.id).map(appointmentResponse));
  });

  app.get('/appointments/:id', (req, res) => {
    res.json(appointmentResponse(accessibleAppointment(req.params.id, req.user)));
  });

  app.post('/appointments', ownerOnly, (req, res) => {
    const appointment = { id: randomUUID(), ownerId: req.user.id,
      ...appointmentInput(req.body, req.user, store.read()), status: 'Esperando', isUrgent: false, costEstimate: 0 };
    store.update(data => data.appointments.push(appointment));
    res.status(201).json(appointmentResponse(appointment));
  });

  app.put('/appointments/:id', (req, res) => {
    const current = accessibleAppointment(req.params.id, req.user);
    let changes;
    if (req.user.role === 'VETERINARIO') {
      changes = vetInput(req.body);
    } else {
      if (current.status !== 'Esperando') fail(409, 'Solo puedes editar una cita que esté Esperando.');
      changes = appointmentInput(req.body, req.user, store.read());
    }
    const appointment = { ...current, ...changes };
    store.update(data => { data.appointments[data.appointments.findIndex(item => item.id === current.id)] = appointment; });
    res.json(appointmentResponse(appointment));
  });

  app.delete('/appointments/:id', ownerOnly, (req, res) => {
    const appointment = accessibleAppointment(req.params.id, req.user);
    store.update(data => { data.appointments = data.appointments.filter(item => item.id !== appointment.id); });
    res.status(204).end();
  });

  app.use((req, res) => res.status(404).json({ message: 'Ruta no encontrada.' }));
  app.use((error, req, res, next) => {
    const status = error.status || 500;
    if (status >= 500) console.error('Error del backend:', error.message);
    res.status(status).json({ message: status >= 500 ? 'No se pudo guardar o consultar la información.'
      : error.type === 'entity.parse.failed' ? 'El cuerpo debe ser JSON válido.'
      : error.type === 'entity.too.large' ? 'La solicitud es demasiado grande.' : error.message });
  });
  return app;
}

module.exports = { createApp };
