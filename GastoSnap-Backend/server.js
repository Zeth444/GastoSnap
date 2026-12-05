import os from 'node:os';
import { config } from './src/config.js';
import { openDatabase } from './src/db.js';
import { createApp } from './src/app.js';

if (config.jwtSecret.includes('desarrollo')) {
  console.warn('Aviso: usando JWT_SECRET de desarrollo. Define la variable de entorno JWT_SECRET en producción.');
}

const db = openDatabase(config.dbFile);
const app = createApp(db);

app.listen(config.port, '0.0.0.0', () => {
  console.log(`GastoSnap API escuchando en el puerto ${config.port}`);
  console.log(`  Emulador Android : http://10.0.2.2:${config.port}/`);
  for (const lista of Object.values(os.networkInterfaces())) {
    for (const i of lista ?? []) {
      if (i.family === 'IPv4' && !i.internal) console.log(`  Dispositivo físico: http://${i.address}:${config.port}/`);
    }
  }
});
