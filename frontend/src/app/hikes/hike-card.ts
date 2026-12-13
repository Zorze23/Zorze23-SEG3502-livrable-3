import { Component, EventEmitter, Input, Output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HikeSummary, LABELS } from '../core/models';

/** Une randonnée ouverte : informations, organisateur, places restantes et bouton S'inscrire. */
@Component({
  selector: 'app-hike-card',
  imports: [DatePipe],
  template: `
    @if (hike) {
      <div class="card h-100 shadow-sm" [class.border-success]="hike.matchesSkillLevel === true">
        <div class="card-body">
          <div class="d-flex justify-content-between align-items-start">
            <h5 class="card-title mb-1">{{ hike.title }}</h5>
            <span class="badge bg-secondary">{{ labels[hike.difficulty] }}</span>
          </div>
          <p class="text-muted small mb-2">{{ hike.trailName }} · départ : {{ hike.departurePoint }}</p>
          <p class="card-text small">{{ hike.description }}</p>
          <ul class="list-unstyled small mb-0">
            <li>📅 {{ hike.startsAt | date: 'EEEE d MMMM y, HH:mm' }} ({{ hike.durationMinutes / 60 }} h)</li>
            <li>⏳ Inscriptions jusqu'au {{ hike.registrationDeadline | date: 'd MMM y, HH:mm' }}</li>
            <li>👤 Organisateur : {{ hike.organizerName }}</li>
            <li>🎟 Places restantes : <strong>{{ hike.remainingPlaces > 0 ? hike.remainingPlaces : 'complet (liste d’attente)' }}</strong></li>
          </ul>
          @if (hike.matchesSkillLevel === true) {
            <span class="badge bg-success mt-2">Correspond à votre niveau</span>
          } @else if (hike.matchesSkillLevel === false) {
            <span class="badge bg-warning text-dark mt-2">Au-delà de votre niveau</span>
          }
        </div>
        @if (canSignUp) {
          <div class="card-footer bg-white">
            <button class="btn btn-success btn-sm" type="button" [disabled]="hike.matchesSkillLevel === false" (click)="signUp.emit(hike)">
              {{ hike.remainingPlaces > 0 ? "S'inscrire" : "Rejoindre la liste d'attente" }}
            </button>
          </div>
        }
      </div>
    }
  `,
})
export class HikeCard {
  @Input() hike: HikeSummary | undefined;
  @Input() canSignUp = false;
  @Output() signUp = new EventEmitter<HikeSummary>();
  protected readonly labels = LABELS;
}
