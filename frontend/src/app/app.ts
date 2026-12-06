import { Component, inject, signal } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { CiudadesService, Ciudad } from './core/api/ciudades.service';
import { PageHeader } from './shared/ui/page-header/page-header';

@Component({
  imports: [ButtonModule, PageHeader],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly ciudadesService = inject(CiudadesService);

  protected readonly ciudades = signal<Ciudad[]>([]);
  protected readonly cargando = signal(false);
  protected readonly error = signal<string | null>(null);

  protected cargarCiudades(): void {
    this.cargando.set(true);
    this.error.set(null);

    this.ciudadesService.listar().subscribe({
      next: (ciudades) => {
        this.ciudades.set(ciudades);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudo consultar /api/ciudades');
        this.cargando.set(false);
      },
    });
  }
}
