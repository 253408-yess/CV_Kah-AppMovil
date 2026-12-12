// Punto de entrada: npm start. Las rutas están en backend/app.js.
const fs = require('node:fs');
const path = require('node:path');
const { randomBytes } = require('node:crypto');
const { createApp } = require('./backend/app');

const envFile = path.join(__dirname, '.env');
if (process.env.NODE_ENV !== 'test' && fs.existsSync(envFile)) process.loadEnvFile(envFile);

const dataFile = process.env.KAHU_DATA_FILE === ':memory:'
  ? ':memory:'
  : path.resolve(__dirname, process.env.KAHU_DATA_FILE || 'backend/data/kahu.json');

function secretKey() {
  if (process.env.SECRET_KEY !== undefined) {
    if (process.env.SECRET_KEY.trim().length < 32) {
      throw new Error('SECRET_KEY debe tener al menos 32 caracteres.');
    }
    return process.env.SECRET_KEY;
  }
  if (dataFile === ':memory:') return randomBytes(48).toString('hex');
  const secretFile = path.join(path.dirname(dataFile), '.jwt-secret');
  fs.mkdirSync(path.dirname(secretFile), { recursive: true });
  if (!fs.existsSync(secretFile)) {
    fs.writeFileSync(secretFile, randomBytes(48).toString('hex'), { mode: 0o600, flag: 'wx' });
  }
  const secret = fs.readFileSync(secretFile, 'utf8').trim();
  if (secret.length < 32) throw new Error('La clave JWT guardada no es válida. Revisa .jwt-secret.');
  return secret;
}

const app = createApp({ dataFile, secretKey: secretKey() });
module.exports = app;

if (require.main === module) {
  const port = Number(process.env.PORT || 3000);
  if (!Number.isInteger(port) || port < 1 || port > 65535) {
    throw new Error('PORT debe ser un número entre 1 y 65535.');
  }
  const server = app.listen(port, '0.0.0.0', () => {
    console.log(`KAHÚ: http://localhost:${port}`);
    console.log(`Comprobar conexión: http://localhost:${port}/health`);
    console.log(`Datos: ${dataFile}`);
    console.log('Cuentas e instrucciones: INICIO_KAHU.txt. Detener: Ctrl+C.');
  });
  server.on('error', error => {
    console.error(error.code === 'EADDRINUSE'
      ? `El puerto ${port} está ocupado. Cierra el otro servidor o configura PORT en .env.`
      : `No se pudo iniciar KAHÚ: ${error.message}`);
    process.exitCode = 1;
  });
}
