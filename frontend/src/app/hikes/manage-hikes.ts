import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { LABELS, ManagedHike, errorMessage } from '../core/models';

/**
 * Randonnées de l'organisateur (ou toutes, pour un administrateur) avec leur cycle de vie et ses auteurs.
 * Actions : Annuler une randonnée; pour l'administrateur, Fermer et Envoyer un rappel manuellement.
 */
@Component({
  selector: 'app-manage-hikes',
  imports: [DatePipe],
  template: `
    <h2 class="page-title">{{ auth.isAdmin() ? 'Toutes les randonnées' : 'Mes randonnées organisées' }}</h2>
    @if (creee()) { <div class="alert alert-success">Randonnée créée : elle est ouverte aux inscriptions.</div> }
    @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @for (h of hikes(); track h.id) {
      <div class="card mb-3 shadow-sm">
        <div class="card-body">
          <div class="d-flex justify-content-between">
            <div>
              <h5 class="mb-1">{{ h.title }} <span class="badge bg-info text-dark">{{ labels[h.status] }}</span></h5>
              <div class="small text-muted">
                {{ h.trailName }} · {{ h.startsAt | date: 'd MMM y, HH:mm' }} · date limite {{ h.registrationDeadline | date: 'd MMM y, HH:mm' }}
                · organisateur {{ h.organizerName }}
              </div>
              <div class="small">Confirmés : {{ h.confirmedCount }}/{{ h.capacity }} · en attente : {{ h.waitlistCount }}</div>
              @if (h.cancellationReason) { <div class="small text-danger">Motif d'annulation : {{ h.cancellationReason }}</div> }
            </div>
            <div class="d-flex flex-column gap-1">
              @if (h.status !== 'CANCELLED') {
                <button class="btn btn-outline-danger btn-sm" type="button" (click)="cancel(h)">Annuler la randonnée</button>
              }
              @if (auth.isAdmin() && (h.status === 'OPEN' || h.status === 'FULL')) {
                <button class="btn btn-outline-secondary btn-sm" type="button" (click)="close(h)">Fermer maintenant</button>
              }
              @if (auth.isAdmin() && h.status !== 'CANCELLED') {
                <button class="btn btn-outline-primary btn-sm" type="button" (click)="remind(h)">Envoyer le rappel</button>
              }
            </div>
          </div>
          <details class="mt-2 small">
            <summary>Cycle de vie</summary>
            <ul class="mb-0">
              @for (s of h.statusHistory; track $index) {
                <li>{{ labels[s.status] }} — par {{ s.by }}, le {{ s.at | date: 'd MMM y, HH:mm:ss' }}</li>
              }
            </ul>
          </details>
        </div>
      </div>
    } @empty {
      <p class="text-muted">Aucune randonnée.</p>
    }
  `,
})
export class ManageHikes implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  readonly creee = input<string>();
  protected readonly labels = LABELS;
  protected readonly hikes = signal<ManagedHike[]>([]);
  protected readonly message = signal('');
  protected readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.managedHikes().subscribe({ next: (h) => this.hikes.set(h), error: (e) => this.error.set(errorMessage(e)) });
  }

  /** Cas Annuler une randonnée : motif obligatoire, inscrits avisés par courriel. */
  cancel(h: ManagedHike): void {
    const reason = prompt(`Motif de l'annulation de « ${h.title} » :`);
    if (!reason?.trim()) return;
    this.run(this.api.cancelHike(h.id, reason.trim()), `Randonnée « ${h.title} » annulée; les inscrits ont été avisés.`);
  }

  close(h: ManagedHike): void {
    this.run(this.api.closeHike(h.id), `Randonnée « ${h.title} » fermée.`);
  }

  remind(h: ManagedHike): void {
    this.run(this.api.sendReminder(h.id), `Rappel envoyé aux participants confirmés de « ${h.title} ».`);
  }

  private run(action: ReturnType<ApiService['closeHike']>, success: string): void {
    this.message.set('');
    this.error.set('');
    action.subscribe({
      next: () => {
        this.message.set(success);
        this.load();
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
