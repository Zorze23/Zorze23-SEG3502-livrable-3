import { Component, EventEmitter, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BrowseFilter, DIFFICULTIES, LABELS } from '../core/models';

/** Critères de recherche de Parcourir les randonnées (nom de sentier, date, difficulté). */
@Component({
  selector: 'app-hike-filter',
  imports: [FormsModule],
  template: `
    <form class="row g-2 align-items-end mb-3" (ngSubmit)="apply()">
      <div class="col-md-4">
        <label class="form-label" for="trailName">Nom du sentier</label>
        <input class="form-control" id="trailName" name="trailName" [(ngModel)]="filter.trailName" placeholder="ex. Mer-Bleue">
      </div>
      <div class="col-md-3">
        <label class="form-label" for="date">Date</label>
        <input class="form-control" id="date" name="date" type="date" [(ngModel)]="filter.date">
      </div>
      <div class="col-md-3">
        <label class="form-label" for="difficulty">Difficulté</label>
        <select class="form-select" id="difficulty" name="difficulty" [(ngModel)]="filter.difficulty">
          <option value="">Toutes</option>
          @for (d of difficulties; track d) { <option [value]="d">{{ labels[d] }}</option> }
        </select>
      </div>
      <div class="col-md-2 d-flex gap-2">
        <button class="btn btn-success w-100" type="submit">Rechercher</button>
        <button class="btn btn-outline-secondary" type="button" (click)="clear()" title="Effacer">✕</button>
      </div>
    </form>
  `,
})
export class HikeFilter {
  @Output() filterChanged = new EventEmitter<BrowseFilter>();
  protected readonly difficulties = DIFFICULTIES;
  protected readonly labels = LABELS;
  filter: BrowseFilter = { trailName: '', date: '', difficulty: '' };

  apply(): void {
    this.filterChanged.emit({ ...this.filter });
  }

  clear(): void {
    this.filter = { trailName: '', date: '', difficulty: '' };
    this.apply();
  }
}
