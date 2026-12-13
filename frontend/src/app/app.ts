import { Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

/** Composant racine : barre de navigation selon le rôle et zone de contenu routée. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    this.auth.refresh().subscribe();
  }

  /** Cas Se déconnecter : la session est invalidée côté serveur, puis retour à l'accueil public. */
  logout(): void {
    this.auth.logout().subscribe(() => this.router.navigate(['/connexion'], { queryParams: { deconnecte: 1 } }));
  }
}
