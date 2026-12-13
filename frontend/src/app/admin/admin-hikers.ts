import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { DIFFICULTIES, Difficulty, HikerDetails, LABELS, MEMBERSHIP_STATUSES, MembershipStatus, errorMessage } from '../core/models';

/** Cas Mettre à jour un randonneur (administrateur) : statut d'adhésion et approbation comme organisateur. */
@Component({
  selector: 'app-admin-hikers',
  imports: [FormsModule],
  template: `
    <h2 class="page-title">Randonneurs</h2>
    @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }
    <table class="table bg-white shadow-sm align-middle">
      <thead><tr><th>Nom</th><th>Courriel</th><th>Niveau</th><th>Adhésion</th><th>Organisateur</th></tr></thead>
      <tbody>
        @for (h of hikers(); track h.id) {
          <tr>
            <td>{{ h.profile.name }}</td>
            <td>{{ h.email }}</td>
            <td>{{ labels[h.profile.skillLevel] }}</td>
            <td>
              <select class="form-select form-select-sm" [ngModel]="h.membershipStatus" (ngModelChange)="membership(h, $event)">
                @for (s of statuses; track s) { <option [value]="s">{{ labels[s] }}</option> }
              </select>
            </td>
            <td>
              @if (h.organizer) {
                {{ h.certificateNumber }} · {{ labels[h.organizerLevel ?? ''] }} · expire {{ h.certificationExpiresOn }}
              }
              <button class="btn btn-link btn-sm" type="button" (click)="select(h)">{{ h.organizer ? 'Modifier' : 'Approuver' }}</button>
            </td>
          </tr>
        }
      </tbody>
    </table>
    @if (selected(); as h) {
      <form #f="ngForm" class="card card-body shadow-sm" (ngSubmit)="approve(h)">
        <h5>Certification de chef de randonnée : {{ h.profile.name }}</h5>
        <div class="row g-2">
          <div class="col-md-3"><label class="form-label" for="num">Numéro</label>
            <input class="form-control" id="num" name="num" required [(ngModel)]="cert.certificateNumber"></div>
          <div class="col-md-3"><label class="form-label" for="issued">Délivrée le</label>
            <input class="form-control" id="issued" name="issued" type="date" required [(ngModel)]="cert.issuedOn"></div>
          <div class="col-md-3"><label class="form-label" for="expires">Expire le</label>
            <input class="form-control" id="expires" name="expires" type="date" required [(ngModel)]="cert.expiresOn"></div>
          <div class="col-md-3"><label class="form-label" for="level">Niveau d'organisateur</label>
            <select class="form-select" id="level" name="level" [(ngModel)]="cert.organizerLevel">
              @for (d of difficulties; track d) { <option [value]="d">{{ labels[d] }}</option> }
            </select></div>
        </div>
        <div class="mt-3 d-flex gap-2">
          <button class="btn btn-success" type="submit" [disabled]="f.invalid">Enregistrer la certification</button>
          <button class="btn btn-outline-secondary" type="button" (click)="selected.set(null)">Fermer</button>
        </div>
      </form>
    }
  `,
})
export class AdminHikers implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly labels = LABELS;
  protected readonly statuses = MEMBERSHIP_STATUSES;
  protected readonly difficulties = DIFFICULTIES;
  protected readonly hikers = signal<HikerDetails[]>([]);
  protected readonly selected = signal<HikerDetails | null>(null);
  protected readonly message = signal('');
  protected readonly error = signal('');
  cert: { certificateNumber: string; issuedOn: string; expiresOn: string; organizerLevel: Difficulty } = {
    certificateNumber: '', issuedOn: '', expiresOn: '', organizerLevel: 'MODERATE',
  };

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.hikers().subscribe({ next: (h) => this.hikers.set(h), error: (e) => this.error.set(errorMessage(e)) });
  }

  membership(h: HikerDetails, status: MembershipStatus): void {
    this.feedback(this.api.updateMembership(h.id, status), `Adhésion de ${h.profile.name} : ${LABELS[status]}.`);
  }

  select(h: HikerDetails): void {
    const today = new Date().toISOString().slice(0, 10);
    this.cert = {
      certificateNumber: h.certificateNumber ?? '',
      issuedOn: h.certificationIssuedOn ?? today,
      expiresOn: h.certificationExpiresOn ?? '',
      organizerLevel: h.organizerLevel ?? 'MODERATE',
    };
    this.selected.set(h);
  }

  approve(h: HikerDetails): void {
    this.feedback(this.api.approveOrganizer(h.id, this.cert), `${h.profile.name} est approuvé comme organisateur.`);
    this.selected.set(null);
  }

  private feedback(action: ReturnType<ApiService['closeHike']>, success: string): void {
    this.message.set('');
    this.error.set('');
    action.subscribe({
      next: () => {
        this.message.set(success);
        this.load();
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.load();
      },
    });
  }
}
