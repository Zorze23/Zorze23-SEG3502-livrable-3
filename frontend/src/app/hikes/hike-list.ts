import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { BrowseFilter, HikeSummary, errorMessage } from '../core/models';
import { HikeCard } from './hike-card';
import { HikeFilter } from './hike-filter';

/** Cas Parcourir les randonnées (public) et point d'entrée de S'inscrire à une randonnée. */
@Component({
  selector: 'app-hike-list',
  imports: [HikeCard, HikeFilter, RouterLink],
  template: `
    <h2 class="page-title">Randonnées ouvertes</h2>
    <app-hike-filter (filterChanged)="load($event)" />
    @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    @if (!auth.isLoggedIn()) {
      <p class="text-muted small">
        <a routerLink="/connexion">Connectez-vous</a> pour vous inscrire et voir les randonnées adaptées à votre niveau.
      </p>
    }
    @if (loading()) {
      <p>Chargement…</p>
    } @else if (hikes().length === 0) {
      <p class="text-muted">Aucune randonnée ouverte ne correspond à ces critères.</p>
    }
    <div class="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-3">
      @for (hike of hikes(); track hike.id) {
        <div class="col">
          <app-hike-card [hike]="hike" [canSignUp]="auth.isHiker()" (signUp)="signUp($event)" />
        </div>
      }
    </div>
  `,
})
export class HikeList implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly message = signal('');
  protected readonly error = signal('');
  private filter: BrowseFilter = { trailName: '', date: '', difficulty: '' };

  ngOnInit(): void {
    this.auth.refresh().subscribe(() => this.load(this.filter));
  }

  load(filter: BrowseFilter): void {
    this.filter = filter;
    this.loading.set(true);
    this.api.browseHikes(filter).subscribe({
      next: (hikes) => {
        this.hikes.set(hikes);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.loading.set(false);
      },
    });
  }

  /** Cas S'inscrire à une randonnée : place confirmée ou liste d'attente, avec courriel de confirmation. */
  signUp(hike: HikeSummary): void {
    if (!confirm(`Confirmer l'inscription à « ${hike.title} » ?`)) return;
    this.message.set('');
    this.error.set('');
    this.api.signUp(hike.id).subscribe({
      next: () => {
        this.message.set(
          hike.remainingPlaces > 0
            ? `Inscription confirmée à « ${hike.title} ». Un courriel de confirmation vous a été envoyé.`
            : `Vous êtes en liste d'attente pour « ${hike.title} ». Votre position vous a été envoyée par courriel.`,
        );
        this.load(this.filter);
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
