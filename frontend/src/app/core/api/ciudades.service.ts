import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface Ciudad {
  codigo: number;
  nombre: string;
}

@Injectable({ providedIn: 'root' })
export class CiudadesService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Ciudad[]> {
    return this.http.get<Ciudad[]>(`${environment.apiBaseUrl}/ciudades`);
  }
}
