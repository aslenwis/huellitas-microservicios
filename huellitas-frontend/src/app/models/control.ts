import { Mascota } from './mascota';

export type TipoControl = 'VACUNA' | 'DESPARASITACION' | 'CONSULTA' | 'ESTERILIZACION';

// Control veterinario (ms-veterinaria). mascota llega por Feign.
export interface Control {
  id?: number;
  mascotaId: number;
  fecha: string;
  tipo: TipoControl;
  descripcion: string;
  veterinario: string;
  mascota?: Mascota;
}
