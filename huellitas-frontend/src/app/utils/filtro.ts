import { AbstractControl, ValidationErrors } from '@angular/forms';

// Filtros de las listas: se aplican EN EL NAVEGADOR sobre la lista que ya se cargó del Gateway,
// así que no hacen otra llamada al backend. Con pocos registros es instantáneo; con miles,
// lo correcto sería filtrar y paginar en el backend (?estado=APROBADA&page=0).

// "Siamés" -> "siames": sin tildes ni mayúsculas, para que la búsqueda no dependa de cómo se escribió
export function normalizar(texto: unknown): string {
  return String(texto ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();
}

// true si la búsqueda está vacía, si es un número igual al ID, o si algún texto la contiene
export function coincide(busqueda: string, id: number | string | undefined, ...textos: unknown[]): boolean {
  const q = normalizar(busqueda);
  if (!q) {
    return true;
  }
  if (/^\d+$/.test(q) && String(id) === q) {
    return true;
  }
  return textos.some(t => normalizar(t).includes(q));
}

// Valor de un <input> o <select> dentro de un evento (input) o (change)
export function valor(evento: Event): string {
  return (evento.target as HTMLInputElement).value;
}

// Fecha de hoy en formato yyyy-MM-dd (el que usan <input type="date"> y el backend)
export function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

// Validador: la fecha no puede ser futura (igual que @PastOrPresent en el backend)
export function fechaNoFutura(control: AbstractControl): ValidationErrors | null {
  return control.value && control.value > hoy() ? { futura: true } : null;
}
