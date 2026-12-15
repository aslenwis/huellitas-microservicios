# Guía práctica 4: CORS y headers en el Gateway y CRUD en Angular con interceptors

Mtro. Noe Wilber Tipo Mamani

Escuela Profesional de Ingeniería de Software y Sistemas, Universidad Nacional de Juliaca

11 de diciembre de 2026

## Paso 0. Arquitectura, versiones y creación del proyecto Angular

Requisito: Guías 1, 2 y 3 funcionando (Config Server, Eureka, Gateway, ms-catalogo-service y ms-producto-service).

**Figura 1**

Arquitectura del frontend Angular con el Gateway y los microservicios

Nota. El frontend solo conoce al Gateway (8080); el navegador bloquea la respuesta si el Gateway no devuelve los headers CORS.

**Tabla 1**

Componentes y puertos

| Componente | Puerto | Rol |
|---|---|---|
| ms-frontend (Angular) | 4200 | CRUD de Categoría y Producto |
| ms-gateway-server | 8080 | CORS, headers y enrutamiento |
| ms-catalogo-service | 8081 | API /categoria |
| ms-producto-service | 8083 | API /producto |

**Tabla 2**

Herramientas y versiones

| Herramienta | Versión |
|---|---|
| Node.js | 22.12 o superior (24 LTS recomendado) |
| Angular CLI / Angular | 22 |
| Editor | VS Code o WebStorm |

Nota. Angular 22 requiere Node.js 22.12.0 o posterior (Netlify, 2026).

1. Verificar Node.js:

```bash
node -v
npm -v
```

2. Instalar Angular CLI:

```bash
npm install -g @angular/cli@22
ng version
```

3. Crear el proyecto (si pregunta por herramientas de IA, elegir None):

```bash
ng new ms-frontend --style=css --routing --ssr=false
cd ms-frontend
ng generate environments
```

4. Estructura de archivos que se crearán en esta guía:

```text
src/
├── environments/
│   ├── environment.ts
│   └── environment.development.ts
└── app/
    ├── interceptors/
    │   ├── headers.interceptor.ts
    │   ├── loading.interceptor.ts
    │   └── error.interceptor.ts
    ├── models/
    │   ├── categoria.ts
    │   └── producto.ts
    ├── services/
    │   ├── categoria.service.ts
    │   ├── producto.service.ts
    │   ├── loading.service.ts
    │   └── notificacion.service.ts
    ├── pages/
    │   ├── categoria/categoria-page.ts
    │   ├── categoria/categoria-page.html
    │   ├── producto/producto-page.ts
    │   └── producto/producto-page.html
    ├── app.config.ts
    ├── app.routes.ts
    ├── app.ts
    └── app.html
```

Los archivos se crean a mano con el contenido de cada paso; los que ya existen (`app.*`) se reemplazan completos.

## Parte A. CORS y headers en ms-gateway-server

1. Ver el error antes de configurar. Levantar Config, Eureka, catálogo, producto y Gateway; luego, en `ms-frontend`:

```bash
ng serve
```

2. Abrir `http://localhost:4200`, presionar F12 → Console y ejecutar:

```bash
fetch('http://localhost:8080/categoria').then(r => r.json()).then(console.log)
```

3. Resultado esperado (error):

```
Access to fetch at 'http://localhost:8080/categoria' from origin 'http://localhost:4200'
has been blocked by CORS policy: No 'Access-Control-Allow-Origin' header is present
on the requested resource.
```

4. En GitHub, reemplazar completo `config-data/ms-gateway-server-development.yml`:

```yaml
server:
  port: 8080
 
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    hostname: localhost
 
spring:
  cloud:
    gateway:
      server:
        webflux:
          globalcors:
            add-to-simple-url-handler-mapping: true
            cors-configurations:
              '[/**]':
                allowedOrigins:
                  - http://localhost:4200
                allowedMethods:
                  - GET
                  - POST
                  - PUT
                  - DELETE
                  - OPTIONS
                allowedHeaders:
                  - Content-Type
                  - Authorization
                  - X-Request-Id
                  - X-Client
                exposedHeaders:
                  - X-Gateway
                allowCredentials: true
                maxAge: 3600
          default-filters:
            - DedupeResponseHeader=Access-Control-Allow-Origin Access-Control-Allow-Credentials, RETAIN_UNIQUE
            - AddResponseHeader=X-Gateway, ms-gateway-server
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true
          routes:
            - id: ms-catalogo-service
              uri: lb://ms-catalogo-service
              predicates:
                - Path=/categoria/**
            - id: ms-producto-service
              uri: lb://ms-producto-service
              predicates:
                - Path=/producto/**
```

5. Commit y push a `main`. Reiniciar ms-gateway-server (lee la configuración al arrancar).

**Tabla 3**

Propiedades CORS y headers del Gateway

| Propiedad | Header que produce | Qué controla |
|---|---|---|
| allowedOrigins | Access-Control-Allow-Origin | Orígenes que pueden llamar al Gateway (el frontend en 4200) |
| allowedMethods | Access-Control-Allow-Methods | Métodos HTTP permitidos |
| allowedHeaders | Access-Control-Allow-Headers | Headers que el frontend puede enviar; los de los interceptors deben estar aquí |
| exposedHeaders | Access-Control-Expose-Headers | Headers de la respuesta que Angular puede leer |
| allowCredentials | Access-Control-Allow-Credentials | Permite cookies o token; obliga a un origen explícito, no * |
| maxAge | Access-Control-Max-Age | Segundos que el navegador guarda el preflight (OPTIONS) |
| add-to-simple-url-handler-mapping | — | Responde el preflight aunque ninguna ruta coincida |
| DedupeResponseHeader | — | Evita headers CORS duplicados si un servicio también los envía |
| AddResponseHeader | X-Gateway | Header propio en todas las respuestas (lo lee el interceptor) |

Nota. Adaptado de Spring (s.f.-a, s.f.-b).

6. Verificar el preflight desde la terminal (una sola línea; en Windows usar `curl.exe`):

```bash
curl -i -X OPTIONS http://localhost:8080/categoria -H "Origin: http://localhost:4200" -H "Access-Control-Request-Method: POST" -H "Access-Control-Request-Headers: content-type,x-request-id,x-client"
```

7. La respuesta debe ser `200 OK` con estos headers:

```yaml
Access-Control-Allow-Origin: http://localhost:4200
Access-Control-Allow-Methods: GET,POST,PUT,DELETE,OPTIONS
Access-Control-Allow-Headers: content-type, x-request-id, x-client
Access-Control-Allow-Credentials: true
Access-Control-Max-Age: 3600
```

8. Repetir el `fetch` del paso 2: ahora la consola muestra el arreglo de categorías.

9. No agregar `@CrossOrigin` en ms-catalogo-service ni en ms-producto-service: CORS se configura solo en el Gateway.

## Parte B. Base del frontend: environment, modelos y servicios

1. `src/environments/environment.development.ts` (se usa con `ng serve`):

```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080'
};
```

2. `src/environments/environment.ts` (se usa con `ng build`):

```typescript
export const environment = {
  production: true,
  apiUrl: 'http://localhost:8080'
};
```

3. `src/app/models/categoria.ts`:

```typescript
export interface Categoria {
  id?: number;
  nombre: string;
}
```

4. `src/app/models/producto.ts` (`categoria` llega desde ms-catalogo-service por Feign):

```java
import { Categoria } from './categoria';
 
export interface Producto {
  id?: number;
  nombre: string;
  precio: number;
  categoriaId: number;
  categoria?: Categoria;
}
```

5. `src/app/services/categoria.service.ts`:

```java
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Categoria } from '../models/categoria';
 
@Injectable({ providedIn: 'root' })
export class CategoriaService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/categoria`;
 
  listar(): Observable<Categoria[]> {
    return this.http.get<Categoria[]>(this.url);
  }
 
  buscar(id: number): Observable<Categoria> {
    return this.http.get<Categoria>(`${this.url}/${id}`);
  }
 
  guardar(categoria: Categoria): Observable<Categoria> {
    return this.http.post<Categoria>(this.url, categoria);
  }
 
  actualizar(id: number, categoria: Categoria): Observable<Categoria> {
    return this.http.put<Categoria>(`${this.url}/${id}`, categoria);
  }
 
  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
```

6. `src/app/services/producto.service.ts`:

```java
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Producto } from '../models/producto';
 
@Injectable({ providedIn: 'root' })
export class ProductoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/producto`;
 
  listar(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.url);
  }
 
  buscar(id: number): Observable<Producto> {
    return this.http.get<Producto>(`${this.url}/${id}`);
  }
 
  guardar(producto: Producto): Observable<Producto> {
    return this.http.post<Producto>(this.url, producto);
  }
 
  actualizar(id: number, producto: Producto): Observable<Producto> {
    return this.http.put<Producto>(`${this.url}/${id}`, producto);
  }
 
  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
```

Los servicios no agregan headers ni manejan errores: de eso se encargan los interceptors de la Parte C.

## Parte C. Interceptors y servicios de apoyo

**Tabla 4**

Interceptors del frontend

| Interceptor | Qué hace | Cómo se ve |
|---|---|---|
| headersInterceptor | Agrega Content-Type, X-Request-Id y X-Client; lee X-Gateway de la respuesta | Consola del navegador |
| loadingInterceptor | Cuenta las peticiones en curso | Barra «Cargando…» |
| errorInterceptor | Traduce el código HTTP a un mensaje | Aviso rojo en pantalla |

1. `src/app/services/loading.service.ts`:

```java
import { Injectable, computed, signal } from '@angular/core';
 
@Injectable({ providedIn: 'root' })
export class LoadingService {
  private readonly pendientes = signal(0);
  readonly cargando = computed(() => this.pendientes() > 0);
 
  iniciar(): void {
    this.pendientes.update(n => n + 1);
  }
 
  terminar(): void {
    this.pendientes.update(n => Math.max(0, n - 1));
  }
}
```

2. `src/app/services/notificacion.service.ts`:

```java
import { Injectable, signal } from '@angular/core';
 
export interface Notificacion {
  tipo: 'exito' | 'error';
  mensaje: string;
}
 
@Injectable({ providedIn: 'root' })
export class NotificacionService {
  readonly actual = signal<Notificacion | null>(null);
  private timer?: ReturnType<typeof setTimeout>;
 
  exito(mensaje: string): void {
    this.mostrar({ tipo: 'exito', mensaje });
  }
 
  error(mensaje: string): void {
    this.mostrar({ tipo: 'error', mensaje });
  }
 
  cerrar(): void {
    this.actual.set(null);
  }
 
  private mostrar(notificacion: Notificacion): void {
    this.actual.set(notificacion);
    clearTimeout(this.timer);
    this.timer = setTimeout(() => this.actual.set(null), 4000);
  }
}
```

3. `src/app/interceptors/headers.interceptor.ts` (los headers enviados deben estar en `allowedHeaders` del Gateway):

```java
import { HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { tap } from 'rxjs';
 
export const headersInterceptor: HttpInterceptorFn = (req, next) => {
  const requestId = crypto.randomUUID();
 
  const peticion = req.clone({
    setHeaders: {
      'Content-Type': 'application/json',
      'X-Request-Id': requestId,
      'X-Client': 'ms-frontend'
    }
  });
 
  return next(peticion).pipe(
    tap(evento => {
      if (evento instanceof HttpResponse) {
        console.log(
          `[${requestId}] ${req.method} ${req.url} -> ${evento.status}`,
          `X-Gateway: ${evento.headers.get('X-Gateway')}`
        );
      }
    })
  );
};
```

4. `src/app/interceptors/loading.interceptor.ts`:

```java
import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { LoadingService } from '../services/loading.service';
 
export const loadingInterceptor: HttpInterceptorFn = (req, next) => {
  const loading = inject(LoadingService);
  loading.iniciar();
  return next(req).pipe(finalize(() => loading.terminar()));
};
```

5. `src/app/interceptors/error.interceptor.ts`:

```java
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificacionService } from '../services/notificacion.service';
 
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notificacion = inject(NotificacionService);
 
  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      notificacion.error(mensaje(error));
      console.error(`${req.method} ${req.url} -> ${error.status}`, error);
      return throwError(() => error);
    })
  );
};
 
function mensaje(error: HttpErrorResponse): string {
  switch (error.status) {
    case 0:
      return 'Sin conexión con el Gateway o bloqueado por CORS';
    case 400:
      return 'Datos inválidos';
    case 404:
      return 'Registro no encontrado';
    case 503:
      return 'Servicio no disponible, intente en unos segundos';
    default:
      return error.status >= 500 ? 'Error en el servidor' : `Error ${error.status}`;
  }
}
```

6. Reemplazar `src/app/app.config.ts` (registra `HttpClient` y los interceptors en orden):

```java
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { routes } from './app.routes';
import { headersInterceptor } from './interceptors/headers.interceptor';
import { loadingInterceptor } from './interceptors/loading.interceptor';
import { errorInterceptor } from './interceptors/error.interceptor';
 
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(
      withInterceptors([headersInterceptor, loadingInterceptor, errorInterceptor])
    )
  ]
};
```

La petición pasa por los interceptors en el orden del arreglo (headers → loading → error) y la respuesta vuelve en orden inverso.

## Parte D. CRUD de Categoría y Producto

1. `src/app/pages/categoria/categoria-page.ts`:

```java
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Categoria } from '../../models/categoria';
import { CategoriaService } from '../../services/categoria.service';
import { NotificacionService } from '../../services/notificacion.service';
 
@Component({
  selector: 'app-categoria-page',
  imports: [ReactiveFormsModule],
  templateUrl: './categoria-page.html'
})
export class CategoriaPage implements OnInit {
  private readonly service = inject(CategoriaService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);
 
  readonly categorias = signal<Categoria[]>([]);
  readonly editandoId = signal<number | null>(null);
 
  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(100)]]
  });
 
  ngOnInit(): void {
    this.listar();
  }
 
  listar(): void {
    this.service.listar().subscribe({
      next: data => this.categorias.set(data),
      error: () => this.categorias.set([]) // el aviso lo muestra errorInterceptor
    });
  }
 
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const categoria: Categoria = this.form.getRawValue();
    const id = this.editandoId();
    const peticion = id
      ? this.service.actualizar(id, categoria)
      : this.service.guardar(categoria);
 
    peticion.subscribe({
      next: () => {
        this.notificacion.exito(id ? 'Categoría actualizada' : 'Categoría registrada');
        this.cancelar();
        this.listar();
      },
      error: () => {}
    });
  }
 
  editar(categoria: Categoria): void {
    this.editandoId.set(categoria.id ?? null);
    this.form.setValue({ nombre: categoria.nombre });
  }
 
  eliminar(categoria: Categoria): void {
    if (!categoria.id || !confirm(`¿Eliminar la categoría "${categoria.nombre}"?`)) {
      return;
    }
    this.service.eliminar(categoria.id).subscribe({
      next: () => {
        this.notificacion.exito('Categoría eliminada');
        this.listar();
      },
      error: () => {}
    });
  }
 
  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
```

2. `src/app/pages/categoria/categoria-page.html`:

```html
<section class="card">
  <h2>{{ editandoId() ? 'Editar categoría' : 'Nueva categoría' }}</h2>
  <form [formGroup]="form" (ngSubmit)="guardar()" class="form">
    <label>
      Nombre
      <input formControlName="nombre" placeholder="Ej. Línea blanca">
    </label>
    @if (form.controls.nombre.touched && form.controls.nombre.invalid) {
      <small class="error">El nombre es obligatorio</small>
    }
    <div class="acciones">
      <button type="submit">{{ editandoId() ? 'Actualizar' : 'Guardar' }}</button>
      @if (editandoId()) {
        <button type="button" class="secundario" (click)="cancelar()">Cancelar</button>
      }
    </div>
  </form>
</section>
 
<section class="card">
  <h2>Categorías</h2>
  <table>
    <thead>
      <tr><th>ID</th><th>Nombre</th><th></th></tr>
    </thead>
    <tbody>
      @for (c of categorias(); track c.id) {
        <tr>
          <td>{{ c.id }}</td>
          <td>{{ c.nombre }}</td>
          <td class="acciones">
            <button class="secundario" (click)="editar(c)">Editar</button>
            <button class="peligro" (click)="eliminar(c)">Eliminar</button>
          </td>
        </tr>
      } @empty {
        <tr><td colspan="3">No hay categorías registradas</td></tr>
      }
    </tbody>
  </table>
</section>
```

3. `src/app/pages/producto/producto-page.ts`:

```java
import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Categoria } from '../../models/categoria';
import { Producto } from '../../models/producto';
import { CategoriaService } from '../../services/categoria.service';
import { ProductoService } from '../../services/producto.service';
import { NotificacionService } from '../../services/notificacion.service';
 
@Component({
  selector: 'app-producto-page',
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './producto-page.html'
})
export class ProductoPage implements OnInit {
  private readonly service = inject(ProductoService);
  private readonly categoriaService = inject(CategoriaService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);
 
  readonly productos = signal<Producto[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly editandoId = signal<number | null>(null);
 
  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(100)]],
    precio: [0, [Validators.required, Validators.min(0.1)]],
    categoriaId: [0, [Validators.required, Validators.min(1)]]
  });
 
  ngOnInit(): void {
    this.listar();
    this.categoriaService.listar().subscribe({
      next: data => this.categorias.set(data),
      error: () => this.categorias.set([])
    });
  }
 
  listar(): void {
    this.service.listar().subscribe({
      next: data => this.productos.set(data),
      error: () => this.productos.set([])
    });
  }
 
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const producto: Producto = this.form.getRawValue();
    const id = this.editandoId();
    const peticion = id
      ? this.service.actualizar(id, producto)
      : this.service.guardar(producto);
 
    peticion.subscribe({
      next: () => {
        this.notificacion.exito(id ? 'Producto actualizado' : 'Producto registrado');
        this.cancelar();
        this.listar();
      },
      error: () => {}
    });
  }
 
  editar(producto: Producto): void {
    this.editandoId.set(producto.id ?? null);
    this.form.setValue({
      nombre: producto.nombre,
      precio: producto.precio,
      categoriaId: producto.categoriaId
    });
  }
 
  eliminar(producto: Producto): void {
    if (!producto.id || !confirm(`¿Eliminar el producto "${producto.nombre}"?`)) {
      return;
    }
    this.service.eliminar(producto.id).subscribe({
      next: () => {
        this.notificacion.exito('Producto eliminado');
        this.listar();
      },
      error: () => {}
    });
  }
 
  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
```

4. `src/app/pages/producto/producto-page.html`:

```html
<section class="card">
  <h2>{{ editandoId() ? 'Editar producto' : 'Nuevo producto' }}</h2>
  <form [formGroup]="form" (ngSubmit)="guardar()" class="form">
    <label>
      Nombre
      <input formControlName="nombre" placeholder="Ej. Refrigeradora">
    </label>
    <label>
      Precio
      <input type="number" step="0.01" formControlName="precio">
    </label>
    <label>
      Categoría
      <select formControlName="categoriaId">
        <option [ngValue]="0" disabled>Seleccione</option>
        @for (c of categorias(); track c.id) {
          <option [ngValue]="c.id">{{ c.nombre }}</option>
        }
      </select>
    </label>
    @if (form.touched && form.invalid) {
      <small class="error">Complete nombre, precio mayor a 0 y categoría</small>
    }
    <div class="acciones">
      <button type="submit">{{ editandoId() ? 'Actualizar' : 'Guardar' }}</button>
      @if (editandoId()) {
        <button type="button" class="secundario" (click)="cancelar()">Cancelar</button>
      }
    </div>
  </form>
</section>
 
<section class="card">
  <h2>Productos</h2>
  <table>
    <thead>
      <tr><th>ID</th><th>Nombre</th><th>Precio</th><th>Categoría</th><th></th></tr>
    </thead>
    <tbody>
      @for (p of productos(); track p.id) {
        <tr>
          <td>{{ p.id }}</td>
          <td>{{ p.nombre }}</td>
          <td>{{ p.precio | number: '1.2-2' }}</td>
          <td>{{ p.categoria?.nombre }}</td>
          <td class="acciones">
            <button class="secundario" (click)="editar(p)">Editar</button>
            <button class="peligro" (click)="eliminar(p)">Eliminar</button>
          </td>
        </tr>
      } @empty {
        <tr><td colspan="5">No hay productos registrados</td></tr>
      }
    </tbody>
  </table>
</section>
```

5. Reemplazar `src/app/app.routes.ts`:

```java
import { Routes } from '@angular/router';
import { CategoriaPage } from './pages/categoria/categoria-page';
import { ProductoPage } from './pages/producto/producto-page';
 
export const routes: Routes = [
  { path: 'categorias', component: CategoriaPage },
  { path: 'productos', component: ProductoPage },
  { path: '', redirectTo: 'categorias', pathMatch: 'full' },
  { path: '**', redirectTo: 'categorias' }
];
```

6. Reemplazar `src/app/app.ts`:

```java
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LoadingService } from './services/loading.service';
import { NotificacionService } from './services/notificacion.service';
 
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly loading = inject(LoadingService);
  protected readonly notificacion = inject(NotificacionService);
}
```

7. Reemplazar todo el contenido de `src/app/app.html`:

```html
<header class="barra">
  <strong>Microservicios · Frontend</strong>
  <nav>
    <a routerLink="/categorias" routerLinkActive="activo">Categorías</a>
    <a routerLink="/productos" routerLinkActive="activo">Productos</a>
  </nav>
</header>
 
@if (loading.cargando()) {
  <div class="cargando">Cargando…</div>
}
 
@if (notificacion.actual(); as n) {
  <div class="aviso" [class.error]="n.tipo === 'error'" (click)="notificacion.cerrar()">
    {{ n.mensaje }}
  </div>
}
 
<main class="contenido">
  <router-outlet />
</main>
```

8. Reemplazar `src/styles.css`:

```
* { box-sizing: border-box; }
body { margin: 0; font-family: system-ui, sans-serif; background: #f4f5f7; color: #1f2328; }
.barra { display: flex; justify-content: space-between; align-items: center;
  padding: 12px 24px; background: #1f2937; color: #fff; }
.barra nav a { color: #cbd5e1; margin-left: 16px; text-decoration: none; }
.barra nav a.activo { color: #fff; font-weight: 600; }
.contenido { max-width: 900px; margin: 24px auto; padding: 0 16px; }
.card { background: #fff; border-radius: 8px; padding: 16px 20px; margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, .08); }
.form { display: grid; gap: 12px; }
.form label { display: grid; gap: 4px; font-size: 14px; }
input, select { padding: 8px; border: 1px solid #cbd5e1; border-radius: 6px; font-size: 14px; }
button { padding: 8px 14px; border: 0; border-radius: 6px; background: #2563eb;
  color: #fff; cursor: pointer; }
button.secundario { background: #e5e7eb; color: #1f2328; }
button.peligro { background: #dc2626; }
.acciones { display: flex; gap: 8px; }
table { width: 100%; border-collapse: collapse; font-size: 14px; }
th, td { text-align: left; padding: 8px; border-bottom: 1px solid #e5e7eb; }
.error { color: #dc2626; }
.cargando { background: #fef3c7; text-align: center; padding: 6px; font-size: 14px; }
.aviso { position: fixed; right: 16px; bottom: 16px; padding: 12px 16px; border-radius: 6px;
  background: #16a34a; color: #fff; cursor: pointer; }
.aviso.error { background: #dc2626; color: #fff; }
```

## Parte E. Ejecutar y probar

1. Levantar en este orden: PostgreSQL y MySQL → ms-config-server → ms-eureka-server → ms-catalogo-service → ms-producto-service → ms-gateway-server.

2. Levantar el frontend:

```bash
cd ms-frontend
ng serve -o
```

3. Se abre `http://localhost:4200` y redirige a Categorías.

### Prueba 1: CRUD

4. En Categorías: registrar «Línea blanca», editarla y eliminar una de prueba. Cada acción muestra un aviso verde.

5. En Productos: registrar «Refrigeradora», precio 1800, categoría «Línea blanca». La columna Categoría muestra el nombre obtenido por Feign.

### Prueba 2: headers e interceptors

6. F12 → Network, guardar una categoría y revisar:

**Tabla 5**

Verificación de headers en la pestaña Network

| Petición | Qué verificar |
|---|---|
| OPTIONS /categoria (preflight) | Status 200 y Access-Control-Allow-Headers con x-request-id, x-client |
| POST /categoria → Request Headers | X-Request-Id (UUID) y X-Client: ms-frontend |
| POST /categoria → Response Headers | Access-Control-Allow-Origin: http://localhost:4200 y X-Gateway: ms-gateway-server |

7. En Console aparece una línea por petición:

```
[3f1c...] POST http://localhost:8080/categoria -> 200 X-Gateway: ms-gateway-server
```

8. En Network, elegir Throttling → Slow 4G y recargar: aparece la barra «Cargando…» (loadingInterceptor). Volver a No throttling.

### Prueba 3: errores

9. Detener ms-catalogo-service y entrar a Categorías: aviso rojo «Servicio no disponible, intente en unos segundos» (503).

10. Entrar a Productos con el catálogo detenido: la lista carga y la categoría dice «Servicio no disponible» (fallback de la Guía 3).

11. Detener ms-gateway-server y recargar: aviso «Sin conexión con el Gateway o bloqueado por CORS» (status 0). Volver a levantar ambos.

### Prueba 4: CORS

12. En el yml de Git, quitar `X-Gateway` de `exposedHeaders`, push y reiniciar el Gateway: en Console aparece `X-Gateway: null` aunque Network sí muestra el header.

13. Quitar `X-Client` de `allowedHeaders`, push y reiniciar: todas las peticiones fallan por CORS y aparece el aviso de status 0.

14. Restaurar el yml completo de la Parte A, push y reiniciar el Gateway.

### Errores frecuentes

**Tabla 6**

Errores frecuentes y su solución

| Error | Solución |
|---|---|
| No 'Access-Control-Allow-Origin' header is present | Falta globalcors en el yml de Git, se usó el prefijo antiguo spring.cloud.gateway.globalcors, o no se reinició el Gateway |
| Request header field x-request-id is not allowed by Access-Control-Allow-Headers | El header del interceptor no está en allowedHeaders |
| The 'Access-Control-Allow-Origin' header contains multiple values | Un servicio tiene @CrossOrigin; quitarlo y mantener DedupeResponseHeader |
| allowedOrigins cannot contain the special value "*" | Con allowCredentials: true el origen debe ser explícito (http://localhost:4200) |
| X-Gateway: null en Console | Falta X-Gateway en exposedHeaders |
| No provider for HttpClient | Falta provideHttpClient(...) en app.config.ts |
| Can't bind to 'formGroup' o 'ngValue' | Falta ReactiveFormsModule en imports del componente |
| Port 4200 is already in use | ng serve --port 4300 y agregar http://localhost:4300 a allowedOrigins |
| El select de categorías aparece vacío | ms-catalogo-service detenido o sin categorías registradas |

## Referencias

Netlify. (2026, 3 de junio). Angular v22 is now supported [Changelog]. [https://www.netlify.com/changelog/2026-06-01-support-for-angular-v22/](https://www.netlify.com/changelog/2026-06-01-support-for-angular-v22/)

Spring. (s.f.-a). CORS configuration (Documentación de Spring Cloud Gateway). [https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway/cors-configuration.html](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway/cors-configuration.html)

Spring. (s.f.-b). Configuration properties (Documentación de Spring Cloud Gateway). [https://docs.spring.io/spring-cloud-gateway/reference/configprops.html](https://docs.spring.io/spring-cloud-gateway/reference/configprops.html)

> Nota: las figuras del documento original no se incluyen en esta versión en Markdown.
