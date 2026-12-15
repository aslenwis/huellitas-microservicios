import { Routes } from '@angular/router';
import { MascotaPage } from './pages/mascota/mascota-page';
import { AdoptantePage } from './pages/adoptante/adoptante-page';
import { AdopcionPage } from './pages/adopcion/adopcion-page';
import { VeterinariaPage } from './pages/veterinaria/veterinaria-page';
import { SeguimientoPage } from './pages/seguimiento/seguimiento-page';

// Una página por microservicio
export const routes: Routes = [
  { path: 'mascotas', component: MascotaPage },
  { path: 'adoptantes', component: AdoptantePage },
  { path: 'solicitudes', component: AdopcionPage },
  { path: 'veterinaria', component: VeterinariaPage },
  { path: 'seguimiento', component: SeguimientoPage },
  { path: '', redirectTo: 'mascotas', pathMatch: 'full' },
  { path: '**', redirectTo: 'mascotas' }
];
