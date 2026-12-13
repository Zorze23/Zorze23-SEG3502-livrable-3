import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/models';

/** Cas Se connecter : courriel et mot de passe; redirige vers la page demandée ou l'accueil. */
@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="row justify-content-center">
      <div class="col-md-5">
        <h2 class="page-title">Se connecter</h2>
        @if (deconnecte()) { <div class="alert alert-info">Vous êtes déconnecté.</div> }
        @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
        <form #f="ngForm" (ngSubmit)="submit()" class="card card-body shadow-sm">
          <div class="mb-3">
            <label class="form-label" for="email">Courriel</label>
            <input class="form-control" id="email" name="email" type="email" required autocomplete="username" [(ngModel)]="email">
          </div>
          <div class="mb-3">
            <label class="form-label" for="password">Mot de passe</label>
            <input class="form-control" id="password" name="password" type="password" required autocomplete="current-password" [(ngModel)]="password">
          </div>
          <button class="btn btn-success" type="submit" [disabled]="f.invalid || busy()">Se connecter</button>
        </form>
        <p class="mt-3 small">Membre du club avec un code d'invitation ? <a routerLink="/inscription">Créez votre compte</a>.</p>
      </div>
    </div>
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly retour = input<string>();
  readonly deconnecte = input<string>();
  email = '';
  password = '';
  protected readonly error = signal('');
  protected readonly busy = signal(false);

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl(this.retour() || '/'),
      error: (e) => {
        this.error.set(errorMessage(e));
        this.busy.set(false);
      },
    });
  }
}
