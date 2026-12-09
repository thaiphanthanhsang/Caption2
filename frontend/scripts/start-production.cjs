// The standalone server needs public/ and .next/static alongside its traced files.
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
// The standalone server changes cwd; load the user's config from frontend first.
process.env.NODE_ENV ||= 'production';
require('@next/env').loadEnvConfig(root, false);
const standalone = path.join(root, '.next/standalone');
const server = path.join(standalone, 'server.js');
if (!fs.existsSync(server)) {
  console.error('Production build not found. Run npm run build first.');
  process.exit(1);
}
fs.cpSync(path.join(root, 'public'), path.join(standalone, 'public'), { recursive: true });
fs.cpSync(path.join(root, '.next/static'), path.join(standalone, '.next/static'), { recursive: true });
process.env.HOSTNAME ||= '0.0.0.0';
require(server);
