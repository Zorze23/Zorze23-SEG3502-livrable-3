import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { HikerProfile, Waiver, errorMessage } from '../core/models';
import { ProfileFields, isMinor } from './profile-fields';

/** Cas Enregistrer un randonneur : code d'invitation, renseignements, décharge (tuteur si mineur). */
@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink, ProfileFields],
  template: `
    <h2 class="page-title">Devenir randonneur</h2>
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @if (done()) {
      <div class="alert alert-success">
        Votre compte est créé avec une adhésion active. <a routerLink="/connexion">Connectez-vous</a> pour vous inscrire aux randonnées.
      </div>
    } @else {
      <form #f="ngForm" (ngSubmit)="submit()" class="card card-body shadow-sm">
        <div class="row g-3 mb-3">
          <div class="col-md-4">
            <label class="form-label" for="code">Code d'invitation</label>
            <input class="form-control" id="code" name="code" required [(ngModel)]="invitationCode" placeholder="CAIRN-2026-01">
          </div>
          <div class="col-md-4">
            <label class="form-label" for="email">Courriel</label>
            <input class="form-control" id="email" name="email" type="email" required email [(ngModel)]="email">
          </div>
          <div class="col-md-4">
            <label class="form-label" for="password">Mot de passe (8 caractères min.)</label>
            <input class="form-control" id="password" name="password" type="password" required minlength="8" autocomplete="new-password" [(ngModel)]="password">
          </div>
        </div>
        <app-profile-fields [profile]="profile" />
        <fieldset class="mt-4">
          <legend class="h6">Décharge de responsabilité</legend>
          @if (minor()) {
            <div class="alert alert-warning small">Le randonneur a moins de 18 ans : la décharge doit être acceptée par un tuteur légal.</div>
            <div class="mb-2">
              <label class="form-label" for="guardian">Nom du tuteur légal</label>
              <input class="form-control" id="guardian" name="guardian" required [(ngModel)]="waiver.guardianName">
            </div>
            <div class="form-check">
              <input class="form-check-input" type="checkbox" id="guardianAccepted" name="guardianAccepted" [(ngModel)]="waiver.guardianAccepted">
              <label class="form-check-label" for="guardianAccepted">Le tuteur accepte la décharge de responsabilité.</label>
            </div>
          } @else {
            <div class="form-check">
              <input class="form-check-input" type="checkbox" id="accepted" name="accepted" [(ngModel)]="waiver.accepted">
              <label class="form-check-label" for="accepted">J'accepte la décharge de responsabilité du club.</label>
            </div>
          }
        </fieldset>
        <div class="mt-4">
          <button class="btn btn-success" type="submit" [disabled]="f.invalid || busy()">Créer mon compte</button>
        </div>
      </form>
    }
  `,
})
export class Register {
  private readonly api = inject(ApiService);
  invitationCode = '';
  email = '';
  password = '';
  profile: HikerProfile = {
    name: '', phone: '', address: '', birthDate: '', emergencyContactName: '', emergencyContactPhone: '', skillLevel: 'BEGINNER',
  };
  waiver: Waiver = { accepted: false, guardianAccepted: false, guardianName: null };
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  protected readonly done = signal(false);

  minor(): boolean {
    return isMinor(this.profile.birthDate);
  }

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    const waiver: Waiver = this.minor()
      ? { accepted: false, guardianAccepted: this.waiver.guardianAccepted, guardianName: this.waiver.guardianName }
      : { accepted: this.waiver.accepted, guardianAccepted: false, guardianName: null };
    this.api
      .register({ invitationCode: this.invitationCode.trim(), email: this.email.trim(), password: this.password, profile: this.profile, waiver })
      .subscribe({
        next: () => this.done.set(true),
        error: (e) => {
          this.error.set(errorMessage(e));
          this.busy.set(false);
        },
      });
  }
}
