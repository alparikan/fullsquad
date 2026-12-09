import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/guards';
import { AdminBookingsPage } from './pages/admin-bookings/admin-bookings';
import { AdminPitchesPage } from './pages/admin-pitches/admin-pitches';
import { LoginPage } from './pages/login/login';
import { MatchesPage } from './pages/matches/matches';
import { MyGamesPage } from './pages/my-games/my-games';
import { PitchesPage } from './pages/pitches/pitches';
import { RegisterPage } from './pages/register/register';

export const routes: Routes = [
  { path: '', redirectTo: 'pitches', pathMatch: 'full' },
  { path: 'login', component: LoginPage },
  { path: 'register', component: RegisterPage },
  { path: 'pitches', component: PitchesPage },
  { path: 'matches', component: MatchesPage, canActivate: [authGuard] },
  { path: 'my-games', component: MyGamesPage, canActivate: [authGuard] },
  { path: 'admin/pitches', component: AdminPitchesPage, canActivate: [authGuard, adminGuard] },
  { path: 'admin/bookings', component: AdminBookingsPage, canActivate: [authGuard, adminGuard] },
  { path: '**', redirectTo: 'pitches' },
];
