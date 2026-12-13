import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';

/** Autorise la route selon le rôle demandé dans data.role ('HIKER', 'ORGANIZER' ou 'ADMINISTRATOR'). */
export const roleGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const role = route.data['role'] as string | undefined;
  return auth.refresh().pipe(
    map((user) => {
      if (!user.authenticated) return router.createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
      const allowed =
        !role ||
        (role === 'ORGANIZER' && (user.organizer || user.roles.includes('ADMINISTRATOR'))) ||
        user.roles.includes(role);
      return allowed ? true : router.createUrlTree(['/']);
    }),
  );
};
