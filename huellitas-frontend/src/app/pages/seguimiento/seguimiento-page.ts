import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Adopcion, nombresMascotas } from '../../models/adopcion';
import { EstadoVisita, Seguimiento, Visita } from '../../models/seguimiento';
import { AdopcionService } from '../../services/adopcion.service';
import { NotificacionService } from '../../services/notificacion.service';
import { SeguimientoService } from '../../services/seguimiento.service';

@Component({
  selector: 'app-seguimiento-page',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './seguimiento-page.html'
})
export class SeguimientoPage implements OnInit {
  private readonly service = inject(SeguimientoService);
  private readonly adopcionService = inject(AdopcionService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly nombresMascotas = nombresMascotas;
  readonly estados: EstadoVisita[] = ['BUENO', 'REGULAR', 'PREOCUPANTE'];
  readonly seguimientos = signal<Seguimiento[]>([]);
  readonly adopciones = signal<Adopcion[]>([]);
  // Seguimiento al que se le está agregando una visita (su id es el ObjectId de MongoDB)
  readonly seleccionado = signal<Seguimiento | null>(null);

  // Adopciones APROBADAS que todavía no tienen seguimiento (el backend también lo valida)
  readonly sinSeguimiento = computed(() => {
    const usados = new Set(this.seguimientos().map(s => s.adopcionId));
    return this.adopciones().filter(a => a.estado === 'APROBADA' && !usados.has(a.id!));
  });

  readonly formNuevo = this.fb.nonNullable.group({
    adopcionId: [0, Validators.min(1)]
  });

  readonly formVisita = this.fb.nonNullable.group({
    fecha: [hoy(), Validators.required],
    estado: ['BUENO' as EstadoVisita, Validators.required],
    nota: ['', Validators.required]
  });

  ngOnInit(): void {
    this.listar();
  }

  listar(): void {
    this.service.listar().subscribe({
      next: data => this.seguimientos.set(data),
      error: () => this.seguimientos.set([])
    });
    this.adopcionService.listar().subscribe({
      next: data => this.adopciones.set(data),
      error: () => this.adopciones.set([])
    });
  }

  crear(): void {
    if (this.formNuevo.invalid) {
      this.formNuevo.markAllAsTouched();
      return;
    }
    this.service.crear(this.formNuevo.getRawValue().adopcionId).subscribe({
      next: () => {
        this.notificacion.exito('Seguimiento iniciado');
        this.formNuevo.reset();
        this.listar();
      },
      error: () => {}
    });
  }

  abrirVisita(s: Seguimiento): void {
    this.seleccionado.set(s);
    this.formVisita.reset();
  }

  agregarVisita(): void {
    const s = this.seleccionado();
    if (!s?.id || this.formVisita.invalid) {
      this.formVisita.markAllAsTouched();
      return;
    }
    const visita: Visita = this.formVisita.getRawValue();
    this.service.agregarVisita(s.id, visita).subscribe({
      next: () => {
        this.notificacion.exito('Visita registrada');
        this.seleccionado.set(null);
        this.listar();
      },
      error: () => {}
    });
  }

  eliminar(s: Seguimiento): void {
    if (!s.id || !confirm(`¿Eliminar el seguimiento de la adopción ${s.adopcionId} con sus ${s.visitas.length} visitas?`)) {
      return;
    }
    this.service.eliminar(s.id).subscribe({
      next: () => {
        this.notificacion.exito('Seguimiento eliminado');
        this.listar();
      },
      error: () => {}
    });
  }
}

function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}
