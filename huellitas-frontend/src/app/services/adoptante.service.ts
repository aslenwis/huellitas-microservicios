import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Adoptante } from '../models/adoptante';

@Injectable({ providedIn: 'root' })
export class AdoptanteService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/adoptante`;

  listar(): Observable<Adoptante[]> {
    return this.http.get<Adoptante[]>(this.url);
  }

  guardar(adoptante: Adoptante): Observable<Adoptante> {
    return this.http.post<Adoptante>(this.url, adoptante);
  }

  actualizar(id: number, adoptante: Adoptante): Observable<Adoptante> {
    return this.http.put<Adoptante>(`${this.url}/${id}`, adoptante);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
