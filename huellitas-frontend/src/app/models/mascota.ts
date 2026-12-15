export type EstadoMascota = 'DISPONIBLE' | 'ADOPTADA';

export interface Mascota {
  id?: number;
  nombre: string;
  especie: string;
  raza: string;
  edad: number;
  sexo: string;
  fotoUrl: string;
  estado?: EstadoMascota;   // lo asigna el backend (nueva = DISPONIBLE)
}
