import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import { environment } from '../environments/environment';
import { UniCinePreset } from './core/theme/unicine-preset';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(),
    providePrimeNG({
      theme: {
        preset: UniCinePreset,
        options: { darkModeSelector: '.app-dark' },
      },
      // Se genera desde .env.local / PRIMEUI_LICENSE; no se versiona.
      license: environment.primeUiLicense,
    }),
  ],
};
