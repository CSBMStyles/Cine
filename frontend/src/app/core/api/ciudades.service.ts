import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Ciudad {
  codigo: number;
  nombre: string;
}

@Injectable({ providedIn: 'root' })
export class CiudadesService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Ciudad[]> {
    return this.http.get<Ciudad[]>('/api/ciudades');
  }
}
