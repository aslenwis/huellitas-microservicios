import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Control, TipoControl } from '../../models/control';
import { Mascota } from '../../models/mascota';
import { ControlService } from '../../services/control.service';
import { MascotaService } from '../../services/mascota.service';
import { NotificacionService } from '../../services/notificacion.service';
import { coincide, fechaNoFutura, hoy, valor } from '../../utils/filtro';

@Component({
  selector: 'app-veterinaria-page',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './veterinaria-page.html'
})
export class VeterinariaPage implements OnInit {
  private readonly service = inject(ControlService);
  private readonly mascotaService = inject(MascotaService);
  private readonly notificacion = inject(NotificacionService);
  private readonly fb = inject(FormBuilder);

  readonly tipos: TipoControl[] = ['VACUNA', 'DESPARASITACION', 'CONSULTA', 'ESTERILIZACION'];
  readonly controles = signal<Control[]>([]);
  readonly mascotas = signal<Mascota[]>([]);
  readonly editandoId = signal<number | null>(null);
  readonly hoy = hoy();

  // Filtros de la tabla (en el navegador): texto libre o ID, y tipo de control
  readonly valor = valor;
  readonly busqueda = signal('');
  readonly filtroTipo = signal<'' | TipoControl>('');
  readonly filtrados = computed(() => this.controles().filter(c =>
    (!this.filtroTipo() || c.tipo === this.filtroTipo()) &&
    coincide(this.busqueda(), c.id, c.mascota?.nombre, c.descripcion, c.veterinario)));

  readonly form = this.fb.nonNullable.group({
    mascotaId: [0, Validators.min(1)],
    // Mismas reglas que las anotaciones de la entidad Control en el backend
    fecha: [hoy(), [Validators.required, fechaNoFutura]],
    tipo: ['VACUNA' as TipoControl, Validators.required],
    descripcion: ['', [Validators.required, Validators.maxLength(255)]],
    veterinario: ['', [Validators.required, Validators.maxLength(80)]]
  });

  ngOnInit(): void {
    this.listar();
    this.mascotaService.listar().subscribe({
      next: data => this.mascotas.set(data),
      error: () => this.mascotas.set([])
    });
  }

  listar(): void {
    this.service.listar().subscribe({
      next: data => this.controles.set(data),
      error: () => this.controles.set([])
    });
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const control: Control = this.form.getRawValue();
    const id = this.editandoId();
    const peticion = id ? this.service.actualizar(id, control) : this.service.guardar(control);

    peticion.subscribe({
      next: () => {
        this.notificacion.exito(id ? 'Control actualizado' : 'Control registrado');
        this.cancelar();
        this.listar();
      },
      error: () => {}
    });
  }

  editar(c: Control): void {
    this.editandoId.set(c.id ?? null);
    window.scrollTo({ top: 0, behavior: 'smooth' }); // el formulario está arriba de la tabla
    this.form.setValue({
      mascotaId: c.mascotaId, fecha: c.fecha, tipo: c.tipo,
      descripcion: c.descripcion ?? '', veterinario: c.veterinario ?? ''
    });
  }

  eliminar(c: Control): void {
    if (!c.id || !confirm(`¿Eliminar el control ${c.id}?`)) {
      return;
    }
    this.service.eliminar(c.id).subscribe({
      next: () => {
        this.notificacion.exito('Control eliminado');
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

// Fecha de hoy en formato yyyy-MM-dd (el que usan <input type="date"> y LocalDate)