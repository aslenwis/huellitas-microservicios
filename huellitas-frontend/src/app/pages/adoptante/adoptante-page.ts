import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Adopcion, nombresMascotas } from '../../models/adopcion';
import { Adoptante } from '../../models/adoptante';
import { AdopcionService } from '../../services/adopcion.service';
import { AdoptanteService } from '../../services/adoptante.service';
import { NotificacionService } from '../../services/notificacion.service';
import { coincide, valor } from '../../utils/filtro';

@Component({
  selector: 'app-adoptante-page',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './adoptante-page.html'
})
export class AdoptantePage implements OnInit {
  private readonly service = inject(AdoptanteService);
  private readonly adopcionService = inject(AdopcionService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly adoptantes = signal<Adoptante[]>([]);
  readonly editandoId = signal<number | null>(null);

  // Filtro de la tabla (en el navegador): ID, DNI, nombre, teléfono o correo
  readonly valor = valor;
  readonly busqueda = signal('');
  readonly filtrados = computed(() => this.adoptantes().filter(a =>
    coincide(this.busqueda(), a.id, a.dni, a.nombres, a.apellidos, `${a.nombres} ${a.apellidos}`,
      a.telefono, a.correo, a.direccion)));

  // Solicitudes del adoptante elegido (endpoint GET /adopcion/adoptante/{id} de ms-adopcion)
  readonly nombresMascotas = nombresMascotas;
  readonly consultado = signal<Adoptante | null>(null);
  readonly solicitudes = signal<Adopcion[]>([]);
  // Sus mascotas = las de sus solicitudes APROBADA
  readonly adoptadas = computed(() => this.solicitudes()
    .filter(s => s.estado === 'APROBADA')
    .map(s => nombresMascotas(s))
    .join(', '));

  readonly form = this.fb.nonNullable.group({
    // Mismas reglas que las anotaciones de la entidad Adoptante en el backend
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    nombres: ['', [Validators.required, Validators.maxLength(80)]],
    apellidos: ['', [Validators.required, Validators.maxLength(80)]],
    telefono: ['', Validators.pattern(/^\d{9}$/)],
    correo: ['', [Validators.email, Validators.maxLength(100)]],
    direccion: ['', Validators.maxLength(150)]
  });

  ngOnInit(): void {
    this.listar();
  }

  listar(): void {
    this.service.listar().subscribe({
      next: data => this.adoptantes.set(data),
      error: () => this.adoptantes.set([])
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const adoptante: Adoptante = this.form.getRawValue();
    const id = this.editandoId();
    const peticion = id ? this.service.actualizar(id, adoptante) : this.service.guardar(adoptante);

    peticion.subscribe({
      next: () => {
        this.notificacion.exito(id ? 'Adoptante actualizado' : 'Adoptante registrado');
        this.cancelar();
        this.listar();
      },
      error: () => {} // DNI repetido → 409, el aviso lo muestra errorInterceptor
    });
  }

  editar(a: Adoptante): void {
    this.editandoId.set(a.id ?? null);
    window.scrollTo({ top: 0, behavior: 'smooth' }); // el formulario está arriba de la tabla
    this.form.setValue({
      dni: a.dni ?? '', nombres: a.nombres ?? '', apellidos: a.apellidos ?? '',
      telefono: a.telefono ?? '', correo: a.correo ?? '', direccion: a.direccion ?? ''
    });
  }

  eliminar(a: Adoptante): void {
    if (!a.id || !confirm(`¿Eliminar a "${a.nombres} ${a.apellidos}"?`)) {
      return;
    }
    this.service.eliminar(a.id).subscribe({
      next: () => {
        this.notificacion.exito('Adoptante eliminado');
        this.listar();
      },
      error: () => {}
    });
  }

  verSolicitudes(a: Adoptante): void {
    this.consultado.set(a);
    this.solicitudes.set([]);
    this.adopcionService.listarPorAdoptante(a.id!).subscribe({
      next: data => this.solicitudes.set(data),
      error: () => this.solicitudes.set([])
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
