import type { Environment } from './environment.model';
import { primeUiLicense } from './environment.local';

// Desarrollo local: el proxy de Angular redirige /api a http://localhost:8080.
export const environment: Environment = {
  production: false,
  apiBaseUrl: '/api',
  primeUiLicense,
};
