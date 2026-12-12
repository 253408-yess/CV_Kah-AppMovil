const { hashPassword } = require('./auth');

// Cuentas de demostración. Se crean solamente cuando no existe el archivo de datos.
function initialData() {
  return {
    version: 1,
    users: [
      { id: 'u1', name: 'Alexandros Jose', email: 'alexjo24@gmail.com',
        passwordHash: hashPassword('yAK0124Jo'), role: 'DUEÑO' },
      { id: 'u2', name: 'Dra. Valeria Ríos', email: 'vet@kahu.gmail.com',
        passwordHash: hashPassword('CVKahu1234'), role: 'VETERINARIO' }
    ],
    pets: [
      { id: 'p1', ownerId: 'u1', name: 'Juancho', species: 'Perro', breed: 'Mestizo', age: 1, weight: 24.6 },
      { id: 'p2', ownerId: 'u1', name: 'Kira', species: 'Gato', breed: 'Calico', age: 2, weight: 6.5 }
    ],
    appointments: [
      { id: 'c1', ownerId: 'u1', petId: 'p1', dateTime: '2026-11-12 10:00',
        reason: 'Vacunación anual y desparasitación', status: 'Esperando', isUrgent: false, costEstimate: 450 },
      { id: 'c2', ownerId: 'u1', petId: 'p2', dateTime: '2026-11-15 16:30',
        reason: 'Revisión de oídos', status: 'En Atención', isUrgent: false, costEstimate: 300 }
    ]
  };
}

module.exports = { initialData };
