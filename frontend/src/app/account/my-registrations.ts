import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { LABELS, RegistrationSummary, errorMessage } from '../core/models';

/** Cas Annuler une inscription : liste des inscriptions confirmées ou en attente du randonneur connecté. */
@Component({
  selector: 'app-my-registrations',
  imports: [DatePipe, RouterLink],
  template: `
    <h2 class="page-title">Mes inscriptions</h2>
    @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @if (registrations().length === 0) {
      <p class="text-muted">Aucune inscription active. <a routerLink="/">Parcourir les randonnées</a></p>
    } @else {
      <table class="table table-hover bg-white shadow-sm">
        <thead><tr><th>Randonnée</th><th>Sentier</th><th>Début</th><th>Statut</th><th></th></tr></thead>
        <tbody>
          @for (r of registrations(); track r.registrationId) {
            <tr>
              <td>{{ r.hikeTitle }}</td>
              <td>{{ r.trailName }}</td>
              <td>{{ r.startsAt | date: 'd MMM y, HH:mm' }}</td>
              <td>
                {{ labels[r.status] }}
                @if (r.waitlistPosition) { <span class="badge bg-warning text-dark">position {{ r.waitlistPosition }}</span> }
              </td>
              <td class="text-end">
                @if (r.cancellable) {
                  <button class="btn btn-outline-danger btn-sm" type="button" (click)="cancel(r)">Annuler</button>
                } @else {
                  <span class="small text-muted">Inscriptions fermées</span>
                }
              </td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class MyRegistrations implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly labels = LABELS;
  protected readonly registrations = signal<RegistrationSummary[]>([]);
  protected readonly message = signal('');
  protected readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.myRegistrations().subscribe({ next: (r) => this.registrations.set(r), error: (e) => this.error.set(errorMessage(e)) });
  }

  cancel(r: RegistrationSummary): void {
    if (!confirm(`Annuler votre inscription à « ${r.hikeTitle} » ?`)) return;
    this.message.set('');
    this.error.set('');
    this.api.cancelRegistration(r.registrationId).subscribe({
      next: () => {
        this.message.set(`Inscription à « ${r.hikeTitle} » annulée.`);
        this.load();
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
