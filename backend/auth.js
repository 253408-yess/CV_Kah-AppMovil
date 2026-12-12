const { randomBytes, scryptSync, timingSafeEqual } = require('node:crypto');
const jwt = require('jsonwebtoken');

function hashPassword(password) {
  const salt = randomBytes(16).toString('hex');
  return `${salt}:${scryptSync(password, salt, 64).toString('hex')}`;
}

function passwordMatches(password, passwordHash) {
  const [salt, hash] = passwordHash.split(':');
  const expected = Buffer.from(hash, 'hex');
  const actual = scryptSync(password, salt, 64);
  return expected.length === actual.length && timingSafeEqual(expected, actual);
}

function publicUser(user) {
  const { id, name, email, role } = user;
  return { id, name, email, role };
}

function session(user, secretKey) {
  const token = jwt.sign({ id: user.id, email: user.email, role: user.role }, secretKey,
    { algorithm: 'HS256', expiresIn: '8h' });
  return { token, user: publicUser(user) };
}

function authenticate(store, secretKey) {
  return (req, res, next) => {
    const match = /^Bearer (\S+)$/i.exec(req.headers.authorization || '');
    if (!match) return res.status(401).json({ message: 'Inicia sesión para continuar.' });
    try {
      const claims = jwt.verify(match[1], secretKey, { algorithms: ['HS256'] });
      const user = store.read().users.find(item => item.id === claims.id);
      if (!user) return res.status(401).json({ message: 'La cuenta de esta sesión ya no existe.' });
      req.user = publicUser(user);
      next();
    } catch {
      res.status(401).json({ message: 'Sesión inválida o expirada. Inicia sesión nuevamente.' });
    }
  };
}

module.exports = { hashPassword, passwordMatches, session, authenticate };
