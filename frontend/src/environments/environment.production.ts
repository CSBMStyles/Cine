import type { Environment } from './environment.model';
import { primeUiLicense } from './environment.local';

// Producción: frontend y API se sirven bajo el mismo origen; /api lo enruta el reverse proxy.
export const environment: Environment = {
  production: true,
  apiBaseUrl: '/api',
  primeUiLicense,
};
