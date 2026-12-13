import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { ClockInfo, ScheduledTasksReport, errorMessage } from '../core/models';

/**
 * Déclenchement du planificateur sans attendre les échéances réelles (démonstration et tests) :
 * exécuter Fermer une randonnée / Envoyer un rappel maintenant, ou avancer l'horloge du système.
 */
@Component({
  selector: 'app-admin-tools',
  imports: [DatePipe, FormsModule],
  template: `
    <h2 class="page-title">Planificateur</h2>
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @if (report(); as r) {
      <div class="alert alert-info">
        {{ r.closedHikes.length }} randonnée(s) fermée(s), rappels envoyés pour {{ r.remindedHikes.length }} randonnée(s).
      </div>
    }
    <div class="card card-body shadow-sm mb-3">
      <p class="mb-2">Le planificateur s'exécute chaque minute : il ferme les randonnées dont la date limite est atteinte et envoie les rappels
        des randonnées qui commencent dans les prochaines 24 heures.</p>
      <button class="btn btn-success" type="button" (click)="runNow()">Exécuter le planificateur maintenant</button>
    </div>
    @if (clock(); as c) {
      <div class="card card-body shadow-sm">
        <h5>Horloge du système (mode démonstration {{ c.enabled ? 'activé' : 'désactivé' }})</h5>
        <p class="mb-2">Heure du système : <strong>{{ c.now | date: 'EEEE d MMMM y, HH:mm' }}</strong> (décalage : {{ c.offsetHours }} h)</p>
        @if (c.enabled) {
          <div class="d-flex gap-2 align-items-center">
            <input class="form-control" style="max-width: 8rem" type="number" min="1" name="hours" [(ngModel)]="hours">
            <button class="btn btn-outline-primary" type="button" (click)="advance()">Avancer de {{ hours }} h et exécuter</button>
            <button class="btn btn-outline-secondary" type="button" (click)="reset()">Revenir à l'heure réelle</button>
          </div>
        }
      </div>
    }
  `,
})
export class AdminTools implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly clock = signal<ClockInfo | null>(null);
  protected readonly report = signal<ScheduledTasksReport | null>(null);
  protected readonly error = signal('');
  hours = 24;

  ngOnInit(): void {
    this.loadClock();
  }

  loadClock(): void {
    this.api.clock().subscribe({ next: (c) => this.clock.set(c), error: (e) => this.error.set(errorMessage(e)) });
  }

  runNow(): void {
    this.api.runScheduler().subscribe({ next: (r) => this.report.set(r), error: (e) => this.error.set(errorMessage(e)) });
  }

  advance(): void {
    this.api.advanceClock(this.hours).subscribe({
      next: (r) => {
        this.report.set(r);
        this.loadClock();
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  reset(): void {
    this.api.resetClock().subscribe({ next: (c) => this.clock.set(c), error: (e) => this.error.set(errorMessage(e)) });
  }
}
