import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { LABELS, Trail, errorMessage } from '../core/models';

/** Cas Créer une randonnée : l'organisateur choisit un sentier de la CCN et saisit les détails. */
@Component({
  selector: 'app-create-hike',
  imports: [FormsModule],
  template: `
    <h2 class="page-title">Créer une randonnée</h2>
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    <form #f="ngForm" (ngSubmit)="submit()" class="card card-body shadow-sm">
      <div class="row g-3">
        <div class="col-md-6">
          <label class="form-label" for="title">Titre</label>
          <input class="form-control" id="title" name="title" required [(ngModel)]="title">
        </div>
        <div class="col-md-6">
          <label class="form-label" for="trail">Sentier de la CCN</label>
          <select class="form-select" id="trail" name="trail" required [ngModel]="trailId()" (ngModelChange)="trailId.set($event)">
            <option value="" disabled>Choisir un sentier…</option>
            @for (t of trails(); track t.id) {
              <option [value]="t.id">{{ t.name }} · {{ labels[t.difficulty] }} · {{ labels[t.season] }}</option>
            }
          </select>
          @if (selectedTrail(); as t) {
            <div class="form-text">Secteur : {{ t.sector }} · point de rassemblement : {{ t.departurePoint }} · saison : {{ labels[t.season] }}</div>
          }
        </div>
        <div class="col-12">
          <label class="form-label" for="description">Description</label>
          <textarea class="form-control" id="description" name="description" rows="3" required [(ngModel)]="description"></textarea>
        </div>
        <div class="col-md-4">
          <label class="form-label" for="startsAt">Début</label>
          <input class="form-control" id="startsAt" name="startsAt" type="datetime-local" required [(ngModel)]="startsAt">
        </div>
        <div class="col-md-4">
          <label class="form-label" for="deadline">Date limite d'inscription</label>
          <input class="form-control" id="deadline" name="deadline" type="datetime-local" required [(ngModel)]="deadline">
          <div class="form-text">Au plus deux semaines avant le début.</div>
        </div>
        <div class="col-md-2">
          <label class="form-label" for="duration">Durée (min)</label>
          <input class="form-control" id="duration" name="duration" type="number" min="1" required [(ngModel)]="durationMinutes">
        </div>
        <div class="col-md-2">
          <label class="form-label" for="capacity">Capacité</label>
          <input class="form-control" id="capacity" name="capacity" type="number" min="1" required [(ngModel)]="capacity">
        </div>
      </div>
      <div class="mt-4"><button class="btn btn-success" type="submit" [disabled]="f.invalid || busy()">Créer la randonnée</button></div>
    </form>
  `,
})
export class CreateHike implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  protected readonly labels = LABELS;
  protected readonly trails = signal<Trail[]>([]);
  protected readonly trailId = signal('');
  protected readonly selectedTrail = computed(() => this.trails().find((t) => t.id === this.trailId()));
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  title = '';
  description = '';
  startsAt = '';
  deadline = '';
  durationMinutes = 180;
  capacity = 10;

  ngOnInit(): void {
    this.api.trails().subscribe({ next: (t) => this.trails.set(t), error: (e) => this.error.set(errorMessage(e)) });
  }

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.api
      .createHike({
        title: this.title,
        description: this.description,
        trailId: this.trailId(),
        startsAt: new Date(this.startsAt).toISOString(),
        durationMinutes: this.durationMinutes,
        registrationDeadline: new Date(this.deadline).toISOString(),
        capacity: this.capacity,
      })
      .subscribe({
        next: () => this.router.navigate(['/randonnees/gestion'], { queryParams: { creee: 1 } }),
        error: (e) => {
          this.error.set(errorMessage(e));
          this.busy.set(false);
        },
      });
  }
}
