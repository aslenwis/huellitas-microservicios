import { Adoptante } from './adoptante';
import { Mascota } from './mascota';

export type EstadoAdopcion = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA';

// Una mascota de la solicitud (una línea del "carrito"). mascota llega llena por Feign.
export interface DetalleAdopcion {
  id?: number;
  mascotaId: number;
  mascota?: Mascota;
}

// Solicitud de adopción (cabecera) con una o varias mascotas en detalles.
// adoptante llega lleno desde ms-adopcion (Feign).
export interface Adopcion {
  id?: number;
  adoptanteId: number;
  fecha?: string;
  estado?: EstadoAdopcion;
  observacion?: string;
  detalles: DetalleAdopcion[];
  adoptante?: Adoptante;
}

// "Luna, Rocky y Michi": para mostrar las mascotas de una solicitud en una sola línea
export function nombresMascotas(a?: Adopcion): string {
  const nombres = (a?.detalles ?? []).map(d => d.mascota?.nombre ?? `#${d.mascotaId}`);
  return nombres.length > 1 ? `${nombres.slice(0, -1).join(', ')} y ${nombres.at(-1)}` : (nombres[0] ?? '');
}
