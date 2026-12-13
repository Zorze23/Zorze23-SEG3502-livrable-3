import { Component, Input } from '@angular/core';
import { FormsModule, ControlContainer, NgForm } from '@angular/forms';
import { HikerProfile, LABELS, SKILL_LEVELS } from '../core/models';

/** Champs du profil d'un randonneur, partagés par Enregistrer un randonneur et Mettre à jour un randonneur. */
@Component({
  selector: 'app-profile-fields',
  imports: [FormsModule],
  viewProviders: [{ provide: ControlContainer, useExisting: NgForm }],
  template: `
    @if (profile) {
      <div class="row g-3">
        <div class="col-md-6">
          <label class="form-label" for="name">Nom(s)</label>
          <input class="form-control" id="name" name="name" required [(ngModel)]="profile.name">
        </div>
        <div class="col-md-6">
          <label class="form-label" for="phone">Téléphone</label>
          <input class="form-control" id="phone" name="phone" required [(ngModel)]="profile.phone">
        </div>
        <div class="col-12">
          <label class="form-label" for="address">Adresse domiciliaire</label>
          <input class="form-control" id="address" name="address" required [(ngModel)]="profile.address">
        </div>
        <div class="col-md-4">
          <label class="form-label" for="birthDate">Date de naissance</label>
          <input class="form-control" id="birthDate" name="birthDate" type="date" required [(ngModel)]="profile.birthDate">
        </div>
        <div class="col-md-4">
          <label class="form-label" for="emergencyName">Personne-ressource (urgence)</label>
          <input class="form-control" id="emergencyName" name="emergencyName" required [(ngModel)]="profile.emergencyContactName">
        </div>
        <div class="col-md-4">
          <label class="form-label" for="emergencyPhone">Téléphone d'urgence</label>
          <input class="form-control" id="emergencyPhone" name="emergencyPhone" required [(ngModel)]="profile.emergencyContactPhone">
        </div>
        <div class="col-md-4">
          <label class="form-label" for="skill">Niveau d'habileté</label>
          <select class="form-select" id="skill" name="skill" [(ngModel)]="profile.skillLevel">
            @for (s of skills; track s) { <option [value]="s">{{ labels[s] }}</option> }
          </select>
        </div>
      </div>
    }
  `,
})
export class ProfileFields {
  @Input() profile: HikerProfile | undefined;
  protected readonly skills = SKILL_LEVELS;
  protected readonly labels = LABELS;
}

/** Vrai si la personne a moins de 18 ans aujourd'hui. */
export function isMinor(birthDate: string): boolean {
  if (!birthDate) return false;
  const birth = new Date(birthDate + 'T00:00:00');
  const adult = new Date(birth.getFullYear() + 18, birth.getMonth(), birth.getDate());
  return adult > new Date();
}
