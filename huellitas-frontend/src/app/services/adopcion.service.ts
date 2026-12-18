import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Adopcion } from '../models/adopcion';

@Injectable({ providedIn: 'root' })
export class AdopcionService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/adopcion`;

  listar(): Observable<Adopcion[]> {
    return this.http.get<Adopcion[]>(this.url);
  }

  // Solicitudes de un adoptante (GET /adopcion/adoptante/{id}): de aquí salen sus mascotas adoptadas
  listarPorAdoptante(adoptanteId: number): Observable<Adopcion[]> {
    return this.http.get<Adopcion[]>(`${this.url}/adoptante/${adoptanteId}`);
  }

  // Se envían adoptanteId, observacion y la lista de mascotas (detalles); el resto lo pone el backend
  crear(adopcion: Pick<Adopcion, 'adoptanteId' | 'observacion' | 'detalles'>): Observable<Adopcion> {
    return this.http.post<Adopcion>(this.url, adopcion);
  }

  aprobar(id: number): Observable<Adopcion> {
    return this.http.put<Adopcion>(`${this.url}/${id}/aprobar`, null);
  }

  rechazar(id: number, observacion: string): Observable<Adopcion> {
    const params = observacion ? new HttpParams().set('observacion', observacion) : undefined;
    return this.http.put<Adopcion>(`${this.url}/${id}/rechazar`, null, { params });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
