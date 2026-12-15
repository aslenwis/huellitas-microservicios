import { Adoptante } from './adoptante';
import { Mascota } from './mascota';

export type EstadoAdopcion = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA';

// Solicitud de adopción. mascota y adoptante llegan llenos desde ms-adopcion (Feign).
export interface Adopcion {
  id?: number;
  mascotaId: number;
  adoptanteId: number;
  fecha?: string;
  estado?: EstadoAdopcion;
  observacion?: string;
  mascota?: Mascota;
  adoptante?: Adoptante;
}
