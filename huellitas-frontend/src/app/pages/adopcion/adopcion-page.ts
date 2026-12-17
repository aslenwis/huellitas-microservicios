import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Adopcion, nombresMascotas } from '../../models/adopcion';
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

  readonly nombresMascotas = nombresMascotas;
  readonly adopciones = signal<Adopcion[]>([]);
  readonly mascotas = signal<Mascota[]>([]);
  readonly adoptantes = signal<Adoptante[]>([]);

  // El "carrito": mascotas elegidas para esta solicitud (aún no se envía nada al backend)
  readonly carrito = signal<Mascota[]>([]);

  // Se ofrecen solo las DISPONIBLES que todavía no están en el carrito (el backend igual lo valida)
  readonly disponibles = computed(() => {
    const elegidas = new Set(this.carrito().map(m => m.id));
    return this.mascotas().filter(m => m.estado === 'DISPONIBLE' && !elegidas.has(m.id));
  });

  // Select para elegir la mascota que se agrega al carrito
  readonly mascotaElegida = new FormControl(0, { nonNullable: true });

  readonly form = this.fb.nonNullable.group({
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

  // Recarga solicitudes y mascotas (al aprobar, las mascotas dejan de estar disponibles)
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

  agregarAlCarrito(): void {
    const mascota = this.mascotas().find(m => m.id === this.mascotaElegida.value);
    if (mascota) {
      this.carrito.update(c => [...c, mascota]);
      this.mascotaElegida.setValue(0);
    }
  }

  quitarDelCarrito(mascota: Mascota): void {
    this.carrito.update(c => c.filter(m => m.id !== mascota.id));
  }

  // Envía TODA la solicitud en un solo POST: el backend la guarda completa o no guarda nada
  crear(): void {
    if (this.form.invalid || this.carrito().length === 0) {
      this.form.markAllAsTouched();
      return;
    }
    const { adoptanteId, observacion } = this.form.getRawValue();
    const detalles = this.carrito().map(m => ({ mascotaId: m.id! }));
    this.service.crear({ adoptanteId, observacion, detalles }).subscribe({
      next: () => {
        this.notificacion.exito(`Solicitud registrada como PENDIENTE con ${detalles.length} mascota(s)`);
        this.form.reset();
        this.carrito.set([]);
        this.listar();
      },
      error: () => {}
    });
  }

  aprobar(a: Adopcion): void {
    if (!a.id || !confirm(`¿Aprobar la adopción de ${nombresMascotas(a)}? Todas quedarán ADOPTADAS.`)) {
      return;
    }
    this.service.aprobar(a.id).subscribe({
      next: () => {
        this.notificacion.exito(`Solicitud APROBADA: ${a.detalles.length} mascota(s) quedaron ADOPTADAS`);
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
