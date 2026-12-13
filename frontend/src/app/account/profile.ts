import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { HikerDetails, HikerProfile, LABELS, Waiver, errorMessage } from '../core/models';
import { ProfileFields, isMinor } from './profile-fields';

/** Cas Mettre à jour un randonneur (par lui-même) : formulaire prérempli avec les informations actuelles. */
@Component({
  selector: 'app-profile',
  imports: [FormsModule, ProfileFields],
  template: `
    <h2 class="page-title">Mon profil</h2>
    @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @if (details(); as d) {
      <p class="small text-muted">
        {{ d.email }} · adhésion <strong>{{ labels[d.membershipStatus] }}</strong>
        @if (d.organizer) { · organisateur (certificat {{ d.certificateNumber }}, niveau {{ labels[d.organizerLevel ?? ''] }}, expire le {{ d.certificationExpiresOn }}) }
      </p>
      <form #f="ngForm" (ngSubmit)="save()" class="card card-body shadow-sm">
        <app-profile-fields [profile]="profile" />
        @if (minor()) {
          <fieldset class="mt-3">
            <legend class="h6">Décharge du tuteur légal (mineur)</legend>
            <input class="form-control mb-2" name="guardian" placeholder="Nom du tuteur" [(ngModel)]="guardian.guardianName">
            <div class="form-check">
              <input class="form-check-input" type="checkbox" id="g" name="g" [(ngModel)]="guardian.guardianAccepted">
              <label class="form-check-label" for="g">Le tuteur accepte la décharge.</label>
            </div>
          </fieldset>
        }
        <div class="mt-3"><button class="btn btn-success" type="submit" [disabled]="f.invalid">Enregistrer</button></div>
      </form>
    }
  `,
})
export class Profile implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly labels = LABELS;
  protected readonly details = signal<HikerDetails | null>(null);
  protected readonly message = signal('');
  protected readonly error = signal('');
  profile: HikerProfile | undefined;
  guardian: Waiver = { accepted: false, guardianAccepted: false, guardianName: null };

  ngOnInit(): void {
    this.api.myProfile().subscribe({ next: (d) => this.show(d), error: (e) => this.error.set(errorMessage(e)) });
  }

  minor(): boolean {
    return !!this.profile && isMinor(this.profile.birthDate);
  }

  save(): void {
    if (!this.profile) return;
    this.message.set('');
    this.error.set('');
    this.api.updateProfile(this.profile, this.minor() ? this.guardian : null).subscribe({
      next: (d) => {
        this.show(d);
        this.message.set('Profil mis à jour.');
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  private show(d: HikerDetails): void {
    this.profile = { ...d.profile };
    this.details.set(d);
  }
}
