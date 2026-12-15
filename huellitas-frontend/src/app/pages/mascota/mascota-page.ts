import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Mascota } from '../../models/mascota';
import { MascotaService } from '../../services/mascota.service';
import { NotificacionService } from '../../services/notificacion.service';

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

  // El estado no está en el formulario: lo maneja el backend (nueva = DISPONIBLE, aprobar = ADOPTADA)
  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    especie: ['Perro', Validators.required],
    raza: [''],
    edad: [0, [Validators.required, Validators.min(0)]],
    sexo: ['Macho', Validators.required],
    fotoUrl: ['']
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

  cancelar(): void {
    this.editandoId.set(null);
    this.form.reset();
  }
}
