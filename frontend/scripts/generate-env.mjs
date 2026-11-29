import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const envPath = resolve(root, '.env.local');
const target = resolve(root, 'src/environments/environment.local.ts');

let license = process.env.PRIMEUI_LICENSE ?? '';

if (!license && existsSync(envPath)) {
  for (const line of readFileSync(envPath, 'utf8').split(/\r?\n/)) {
    const match = line.match(/^\s*PRIMEUI_LICENSE\s*=\s*(.*)\s*$/);
    if (!match) continue;
    license = match[1].trim().replace(/^["']|["']$/g, '');
    break;
  }
}

mkdirSync(dirname(target), { recursive: true });
writeFileSync(
  target,
  `export const environment = { primeUiLicense: ${JSON.stringify(license)} };\n`,
);

console.log(`PrimeUI license ${license ? 'configured' : 'empty'} -> ${target}`);
