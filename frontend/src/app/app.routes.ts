import { Routes } from '@angular/router';
import { roleGuard } from './core/guards';
import { HikeList } from './hikes/hike-list';
import { Login } from './account/login';
import { Register } from './account/register';
import { Profile } from './account/profile';
import { MyRegistrations } from './account/my-registrations';
import { CreateHike } from './hikes/create-hike';
import { ManageHikes } from './hikes/manage-hikes';
import { AdminHikers } from './admin/admin-hikers';
import { TrailReport } from './admin/trail-report';
import { AdminTools } from './admin/admin-tools';

export const routes: Routes = [
  { path: '', component: HikeList, title: 'Randonnées ouvertes' },
  { path: 'connexion', component: Login, title: 'Connexion' },
  { path: 'inscription', component: Register, title: 'Devenir randonneur' },
  { path: 'profil', component: Profile, canActivate: [roleGuard], data: { role: 'HIKER' }, title: 'Mon profil' },
  { path: 'mes-inscriptions', component: MyRegistrations, canActivate: [roleGuard], data: { role: 'HIKER' }, title: 'Mes inscriptions' },
  { path: 'randonnees/nouvelle', component: CreateHike, canActivate: [roleGuard], data: { role: 'ORGANIZER' }, title: 'Créer une randonnée' },
  { path: 'randonnees/gestion', component: ManageHikes, canActivate: [roleGuard], data: { role: 'ORGANIZER' }, title: 'Gérer les randonnées' },
  { path: 'admin/randonneurs', component: AdminHikers, canActivate: [roleGuard], data: { role: 'ADMINISTRATOR' }, title: 'Randonneurs' },
  { path: 'admin/rapport', component: TrailReport, canActivate: [roleGuard], data: { role: 'ADMINISTRATOR' }, title: "Rapport d'utilisation" },
  { path: 'admin/outils', component: AdminTools, canActivate: [roleGuard], data: { role: 'ADMINISTRATOR' }, title: 'Planificateur' },
  { path: '**', redirectTo: '' },
];
