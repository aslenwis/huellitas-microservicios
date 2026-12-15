import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Adopcion } from '../../models/adopcion';
import { Adoptante } from '../../models/adoptante';
import { Mascota } from '../../models/mascota';
import { AdopcionService } from '../../services/adopcion.service';
import { AdoptanteService } from '../../services/adoptante.service';
import { MascotaService } from '../../services/mascota.service';
import { NotificacionService } from '../../services/notificacion.service';

@Component({
  selector: 'app-adopcion-page',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './adopcion-page.html'
})
export class AdopcionPage implements OnInit {
  private readonly service = inject(AdopcionService);
  private readonly mascotaService = inject(MascotaService);
  private readonly adoptanteService = inject(AdoptanteService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly adopciones = signal<Adopcion[]>([]);
  readonly mascotas = signal<Mascota[]>([]);
  readonly adoptantes = signal<Adoptante[]>([]);

  // En el select solo se ofrecen las mascotas DISPONIBLES (el backend igual lo valida)
  readonly disponibles = computed(() => this.mascotas().filter(m => m.estado === 'DISPONIBLE'));

  readonly form = this.fb.nonNullable.group({
    mascotaId: [0, Validators.min(1)],
    adoptanteId: [0, Validators.min(1)],
    observacion: ['']
  });

  ngOnInit(): void {
    this.listar();
    this.adoptanteService.listar().subscribe({
      next: data => this.adoptantes.set(data),
      error: () => this.adoptantes.set([])
    });
  }

  // Recarga solicitudes y mascotas (al aprobar, una mascota deja de estar disponible)
  listar(): void {
    this.service.listar().subscribe({
      next: data => this.adopciones.set(data),
      error: () => this.adopciones.set([])
    });
    this.mascotaService.listar().subscribe({
      next: data => this.mascotas.set(data),
      error: () => this.mascotas.set([])
    });
  }

  crear(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.service.crear(this.form.getRawValue()).subscribe({
      next: () => {
        this.notificacion.exito('Solicitud registrada como PENDIENTE');
        this.form.reset();
        this.listar();
      },
      error: () => {}
    });
  }

  aprobar(a: Adopcion): void {
    if (!a.id || !confirm(`¿Aprobar la adopción de "${a.mascota?.nombre}"? La mascota quedará ADOPTADA.`)) {
      return;
    }
    this.service.aprobar(a.id).subscribe({
      next: () => {
        this.notificacion.exito('Solicitud APROBADA: la mascota quedó ADOPTADA');
        this.listar();
      },
      error: () => {}
    });
  }

  rechazar(a: Adopcion): void {
    if (!a.id) {
      return;
    }
    const motivo = prompt('Motivo del rechazo (opcional):');
    if (motivo === null) {
      return; // canceló
    }
    this.service.rechazar(a.id, motivo).subscribe({
      next: () => {
        this.notificacion.exito('Solicitud RECHAZADA');
        this.listar();
      },
      error: () => {}
    });
  }

  eliminar(a: Adopcion): void {
    if (!a.id || !confirm(`¿Eliminar la solicitud ${a.id}?`)) {
      return;
    }
    this.service.eliminar(a.id).subscribe({
      next: () => {
        this.notificacion.exito('Solicitud eliminada');
        this.listar();
      },
      error: () => {}
    });
  }
}
