const fs = require('node:fs');
const path = require('node:path');
const { initialData } = require('./seed');

// Almacenamiento para una instancia local. Cada cambio se guarda antes de responder.
function createStore(dataFile) {
  const inMemory = dataFile === ':memory:';
  let data;

  function save(next) {
    if (inMemory) return;
    fs.mkdirSync(path.dirname(dataFile), { recursive: true });
    const temporaryFile = `${dataFile}.${process.pid}.tmp`;
    try {
      fs.writeFileSync(temporaryFile, JSON.stringify(next, null, 2), { mode: 0o600 });
      fs.renameSync(temporaryFile, dataFile);
    } finally {
      if (fs.existsSync(temporaryFile) && fs.statSync(temporaryFile).isFile()) fs.unlinkSync(temporaryFile);
    }
  }

  if (!inMemory && fs.existsSync(dataFile)) {
    try {
      data = JSON.parse(fs.readFileSync(dataFile, 'utf8'));
      if (data.version !== 1 || !Array.isArray(data.users) || !Array.isArray(data.pets) ||
          !Array.isArray(data.appointments) || data.users.some(user =>
            typeof user.passwordHash !== 'string' || !/^[a-f0-9]{32}:[a-f0-9]{128}$/.test(user.passwordHash)) ||
          data.pets.some(pet => !data.users.some(user => user.id === pet.ownerId)) ||
          data.appointments.some(appointment => !data.pets.some(pet =>
            pet.id === appointment.petId && pet.ownerId === appointment.ownerId))) {
        throw new Error('Estructura o referencias inválidas.');
      }
    } catch (error) {
      throw new Error(`No se pudo leer ${dataFile}. No se sobrescribieron los datos. ${error.message}`);
    }
  } else {
    data = initialData();
    save(data);
  }

  return {
    read: () => data,
    update(change) {
      const next = structuredClone(data);
      const result = change(next);
      save(next);
      data = next;
      return result;
    }
  };
}

module.exports = { createStore };
