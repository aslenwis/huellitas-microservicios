import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Control } from '../models/control';

// Controles veterinarios: ruta /veterinaria del Gateway
@Injectable({ providedIn: 'root' })
export class ControlService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/veterinaria`;

  listar(): Observable<Control[]> {
    return this.http.get<Control[]>(this.url);
  }

  guardar(control: Control): Observable<Control> {
    return this.http.post<Control>(this.url, control);
  }

  actualizar(id: number, control: Control): Observable<Control> {
    return this.http.put<Control>(`${this.url}/${id}`, control);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
