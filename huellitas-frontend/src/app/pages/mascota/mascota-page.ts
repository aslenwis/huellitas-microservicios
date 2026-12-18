import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { EstadoMascota, Mascota } from '../../models/mascota';
import { MascotaService } from '../../services/mascota.service';
import { NotificacionService } from '../../services/notificacion.service';
import { coincide, valor } from '../../utils/filtro';

@Component({
  selector: 'app-mascota-page',
  imports: [ReactiveFormsModule],
  templateUrl: './mascota-page.html'
})
export class MascotaPage implements OnInit {
  private readonly service = inject(MascotaService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly mascotas = signal<Mascota[]>([]);
  readonly editandoId = signal<number | null>(null);

  // Filtros de la tabla (en el navegador): texto libre o ID, y estado
  readonly valor = valor;
  readonly busqueda = signal('');
  readonly filtroEstado = signal<'' | EstadoMascota>('');
  readonly filtradas = computed(() => this.mascotas().filter(m =>
    (!this.filtroEstado() || m.estado === this.filtroEstado()) &&
    coincide(this.busqueda(), m.id, m.nombre, m.especie, m.raza, m.sexo)));

  // El estado no está en el formulario: lo maneja el backend (nueva = DISPONIBLE, aprobar = ADOPTADA).
  // Mismas reglas que las anotaciones de la entidad Mascota en el backend.
  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    especie: ['Perro', Validators.required],
    raza: ['', Validators.maxLength(60)],
    edad: [0, [Validators.required, Validators.min(0), Validators.max(30)]],
    sexo: ['Macho', Validators.required],
    fotoUrl: ['', [Validators.maxLength(255), Validators.pattern(/^https?:\/\/.+/)]]
  });

  ngOnInit(): void {
    this.listar();
  }

  listar(): void {
    this.service.listar().subscribe({
      next: data => this.mascotas.set(data),
      error: () => this.mascotas.set([]) // el aviso lo muestra errorInterceptor
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const mascota: Mascota = this.form.getRawValue();
    const id = this.editandoId();
    const peticion = id ? this.service.actualizar(id, mascota) : this.service.guardar(mascota);

    peticion.subscribe({
      next: () => {
        this.notificacion.exito(id ? 'Mascota actualizada' : 'Mascota registrada');
        this.cancelar();
        this.listar();
      },
      error: () => {}
    });
  }

  editar(m: Mascota): void {
    this.editandoId.set(m.id ?? null);
    window.scrollTo({ top: 0, behavior: 'smooth' }); // el formulario está arriba de la tabla
    this.form.setValue({
      nombre: m.nombre, especie: m.especie, raza: m.raza ?? '',
      edad: m.edad ?? 0, sexo: m.sexo, fotoUrl: m.fotoUrl ?? ''
    });
  }

  eliminar(m: Mascota): void {
    if (!m.id || !confirm(`¿Eliminar a "${m.nombre}"?`)) {
      return;
    }
    this.service.eliminar(m.id).subscribe({
      next: () => {
        this.notificacion.exito('Mascota eliminada');
        this.listar();
      },
      error: () => {}
    });
  }

  limpiarFiltros(): void {
    this.busqueda.set('');
    this.filtroEstado.set('');
  }

  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
