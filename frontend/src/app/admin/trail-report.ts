import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { Trail, TrailUsageReport, errorMessage } from '../core/models';

/** Cas Générer un rapport d'utilisation des sentiers (administrateur). */
@Component({
  selector: 'app-trail-report',
  imports: [FormsModule],
  template: `
    <h2 class="page-title">Rapport d'utilisation des sentiers</h2>
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    <form #f="ngForm" class="row g-2 align-items-end mb-3" (ngSubmit)="generate()">
      <div class="col-md-5">
        <label class="form-label" for="trail">Sentier</label>
        <select class="form-select" id="trail" name="trail" required [(ngModel)]="trailId">
          @for (t of trails(); track t.id) { <option [value]="t.id">{{ t.name }}</option> }
        </select>
      </div>
      <div class="col-md-3"><label class="form-label" for="from">Du</label>
        <input class="form-control" id="from" name="from" type="date" required [(ngModel)]="from"></div>
      <div class="col-md-3"><label class="form-label" for="to">Au</label>
        <input class="form-control" id="to" name="to" type="date" required [(ngModel)]="to"></div>
      <div class="col-md-1"><button class="btn btn-success w-100" type="submit" [disabled]="f.invalid">Générer</button></div>
    </form>
    @if (report(); as r) {
      <div class="card card-body shadow-sm">
        <h5>{{ r.trailName }} <small class="text-muted">du {{ r.from }} au {{ r.to }}</small></h5>
        <div class="row text-center mt-2">
          <div class="col"><div class="display-6">{{ r.hikeCount }}</div><div class="small">randonnées</div></div>
          <div class="col"><div class="display-6">{{ r.participantCount }}</div><div class="small">participants</div></div>
          <div class="col"><div class="display-6">{{ r.cancelledHikeCount }}</div><div class="small">randonnées annulées</div></div>
        </div>
      </div>
    }
  `,
})
export class TrailReport implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly trails = signal<Trail[]>([]);
  protected readonly report = signal<TrailUsageReport | null>(null);
  protected readonly error = signal('');
  trailId = '';
  from = new Date(new Date().getFullYear(), 0, 1).toISOString().slice(0, 10);
  to = new Date(new Date().getFullYear(), 11, 31).toISOString().slice(0, 10);

  ngOnInit(): void {
    this.api.trails().subscribe({ next: (t) => this.trails.set(t), error: (e) => this.error.set(errorMessage(e)) });
  }

  generate(): void {
    this.error.set('');
    this.api.trailUsage(this.trailId, this.from, this.to).subscribe({
      next: (r) => this.report.set(r),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
