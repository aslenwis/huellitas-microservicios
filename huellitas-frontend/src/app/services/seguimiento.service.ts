import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Seguimiento, Visita } from '../models/seguimiento';

@Injectable({ providedIn: 'root' })
export class SeguimientoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguimiento`;

  listar(): Observable<Seguimiento[]> {
    return this.http.get<Seguimiento[]>(this.url);
  }

  crear(adopcionId: number): Observable<Seguimiento> {
    return this.http.post<Seguimiento>(this.url, { adopcionId });
  }

  // id = ObjectId del documento (String), no el número de la adopción
  agregarVisita(id: string, visita: Visita): Observable<Seguimiento> {
    return this.http.post<Seguimiento>(`${this.url}/${id}/visita`, visita);
  }

  eliminar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
