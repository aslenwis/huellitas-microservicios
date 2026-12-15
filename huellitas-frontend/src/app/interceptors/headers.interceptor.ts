import { HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { tap } from 'rxjs';

// Agrega headers a cada petición (deben estar en allowedHeaders del Gateway)
// y lee X-Gateway de la respuesta (debe estar en exposedHeaders).
export const headersInterceptor: HttpInterceptorFn = (req, next) => {
  const requestId = crypto.randomUUID();

  const peticion = req.clone({
    setHeaders: {
      'Content-Type': 'application/json',
      'X-Request-Id': requestId,
      'X-Client': 'huellitas-frontend'
    }
  });

  return next(peticion).pipe(
    tap(evento => {
      if (evento instanceof HttpResponse) {
        console.log(
          `[${requestId}] ${req.method} ${req.urlWithParams} -> ${evento.status}`,
          `X-Gateway: ${evento.headers.get('X-Gateway')}`
        );
      }
    })
  );
};
