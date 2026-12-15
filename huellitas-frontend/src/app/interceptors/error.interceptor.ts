import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificacionService } from '../services/notificacion.service';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notificacion = inject(NotificacionService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      notificacion.error(mensaje(error));
      console.error(`${req.method} ${req.urlWithParams} -> ${error.status}`, error);
      return throwError(() => error);
    })
  );
};

function mensaje(error: HttpErrorResponse): string {
  // Los servicios de Huellitas envían un "message" claro (ResponseStatusException),
  // p. ej. "La mascota Firulais no está disponible": si viene, se muestra ese.
  const delServidor = error.error?.message;
  if (typeof delServidor === 'string' && delServidor) {
    return delServidor;
  }
  switch (error.status) {
    case 0:
      return 'Sin conexión con el Gateway o bloqueado por CORS';
    case 400:
      return 'Datos inválidos';
    case 404:
      return 'Registro no encontrado';
    case 409:
      return 'El registro ya existe (dato duplicado, p. ej. el DNI)';
    case 503:
      return 'Servicio no disponible, intente en unos segundos';
    default:
      return error.status >= 500 ? 'Error en el servidor' : `Error ${error.status}`;
  }
}
