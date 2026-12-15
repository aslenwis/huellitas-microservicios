import { Adopcion } from './adopcion';

export type EstadoVisita = 'BUENO' | 'REGULAR' | 'PREOCUPANTE';

export interface Visita {
  fecha: string;
  estado: EstadoVisita;
  nota: string;
}

// Documento de MongoDB: el id es un String (ObjectId) y las visitas van dentro.
export interface Seguimiento {
  id?: string;
  adopcionId: number;
  fechaInicio?: string;
  visitas: Visita[];
  adopcion?: Adopcion;
}
