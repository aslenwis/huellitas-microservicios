import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Adoptante } from '../../models/adoptante';
import { AdoptanteService } from '../../services/adoptante.service';
import { NotificacionService } from '../../services/notificacion.service';

@Component({
  selector: 'app-adoptante-page',
  imports: [ReactiveFormsModule],
  templateUrl: './adoptante-page.html'
})
export class AdoptantePage implements OnInit {
  private readonly service = inject(AdoptanteService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly adoptantes = signal<Adoptante[]>([]);
  readonly editandoId = signal<number | null>(null);

  readonly form = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    nombres: ['', Validators.required],
    apellidos: ['', Validators.required],
    telefono: [''],
    correo: ['', Validators.email],
    direccion: ['']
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

  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
