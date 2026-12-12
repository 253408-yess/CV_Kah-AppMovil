function fail(status, message) {
  const error = new Error(message);
  error.status = status;
  throw error;
}

function fields(body, allowed) {
  if (!body || typeof body !== 'object' || Array.isArray(body) ||
      Object.keys(body).some(key => !allowed.includes(key))) {
    fail(400, 'Envía únicamente los campos editables de la operación.');
  }
}

function text(value, max) {
  return typeof value === 'string' && value.trim().length >= 1 && value.trim().length <= max;
}

function email(value) {
  return typeof value === 'string' && value.length <= 254 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim());
}

function petInput(body) {
  fields(body, ['name', 'species', 'breed', 'age', 'weight']);
  if (!text(body.name, 100) || !text(body.species, 60) || !text(body.breed, 100) ||
      !Number.isInteger(body.age) || body.age < 0 || body.age > 100 ||
      !Number.isFinite(body.weight) || body.weight <= 0 || body.weight > 1000) {
    fail(400, 'Escribe valores válidos: nombre, especie, raza, edad de 0 a 100 y peso mayor que 0 y máximo 1000 kg.');
  }
  return { name: body.name.trim(), species: body.species.trim(), breed: body.breed.trim(), age: body.age, weight: body.weight };
}

function validDateTime(value) {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/.test(value)) return false;
  const parsed = new Date(`${value.replace(' ', 'T')}:00Z`);
  return Number.isFinite(parsed.getTime()) && parsed.toISOString().slice(0, 16).replace('T', ' ') === value;
}

function appointmentInput(body, user, data) {
  fields(body, ['petId', 'dateTime', 'reason']);
  if (!text(body.petId, 100) || !validDateTime(body.dateTime) || !text(body.reason, 500)) {
    fail(400, 'Selecciona una mascota, fecha y hora válidas (AAAA-MM-DD HH:mm) y motivo de hasta 500 caracteres.');
  }
  if (!data.pets.some(pet => pet.id === body.petId && pet.ownerId === user.id)) {
    fail(400, 'La mascota debe pertenecer al dueño autenticado.');
  }
  return { petId: body.petId, dateTime: body.dateTime, reason: body.reason.trim() };
}

function vetInput(body) {
  fields(body, ['status', 'isUrgent', 'costEstimate']);
  if (Object.keys(body).length === 0 ||
      ('status' in body && !['Esperando', 'En Atención'].includes(body.status)) ||
      ('isUrgent' in body && typeof body.isUrgent !== 'boolean') ||
      ('costEstimate' in body && (!Number.isFinite(body.costEstimate) || body.costEstimate < 0))) {
    fail(400, 'Estado, urgencia o costo inválidos. Estados: Esperando y En Atención.');
  }
  return body;
}

module.exports = { fail, fields, text, email, petInput, appointmentInput, vetInput };
