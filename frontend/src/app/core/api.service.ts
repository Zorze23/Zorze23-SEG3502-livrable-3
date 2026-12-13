import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  BrowseFilter, ClockInfo, CreateHikeRequest, HikeSummary, HikerDetails, HikerProfile, ManagedHike,
  MembershipStatus, RegistrationSummary, ScheduledTasksReport, Trail, TrailUsageReport, Waiver, Difficulty,
} from './models';

/** Adaptateur HTTP vers l'API REST du backend (/api, même origine grâce au mandataire). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Parcourir les randonnées (public)
  browseHikes(filter: BrowseFilter): Observable<HikeSummary[]> {
    let params = new HttpParams();
    if (filter.trailName.trim()) params = params.set('trailName', filter.trailName.trim());
    if (filter.date) params = params.set('date', filter.date);
    if (filter.difficulty) params = params.set('difficulty', filter.difficulty);
    return this.http.get<HikeSummary[]>('/api/hikes', { params });
  }

  // Enregistrer un randonneur (public, code d'invitation)
  register(body: { invitationCode: string; email: string; password: string; profile: HikerProfile; waiver: Waiver }) {
    return this.http.post<{ id: string }>('/api/hikers/register', body);
  }

  // S'inscrire / Annuler une inscription
  signUp(hikeId: string) {
    return this.http.post<{ id: string }>(`/api/hikes/${hikeId}/registrations`, {});
  }
  myRegistrations(): Observable<RegistrationSummary[]> {
    return this.http.get<RegistrationSummary[]>('/api/me/registrations');
  }
  cancelRegistration(registrationId: string) {
    return this.http.delete<void>(`/api/registrations/${registrationId}`);
  }

  // Mettre à jour un randonneur (son profil)
  myProfile(): Observable<HikerDetails> {
    return this.http.get<HikerDetails>('/api/me/profile');
  }
  updateProfile(profile: HikerProfile, guardianWaiver: Waiver | null): Observable<HikerDetails> {
    return this.http.put<HikerDetails>('/api/me/profile', { profile, guardianWaiver });
  }

  // Créer / Annuler une randonnée
  trails(): Observable<Trail[]> {
    return this.http.get<Trail[]>('/api/trails');
  }
  createHike(body: CreateHikeRequest) {
    return this.http.post<{ id: string }>('/api/hikes', body);
  }
  managedHikes(): Observable<ManagedHike[]> {
    return this.http.get<ManagedHike[]>('/api/hikes/managed');
  }
  cancelHike(hikeId: string, reason: string) {
    return this.http.post<void>(`/api/hikes/${hikeId}/cancel`, { reason });
  }

  // Administration
  hikers(): Observable<HikerDetails[]> {
    return this.http.get<HikerDetails[]>('/api/admin/hikers');
  }
  updateMembership(hikerId: string, status: MembershipStatus) {
    return this.http.put<void>(`/api/admin/hikers/${hikerId}/membership`, { status });
  }
  approveOrganizer(hikerId: string, body: { certificateNumber: string; issuedOn: string; expiresOn: string; organizerLevel: Difficulty }) {
    return this.http.post<void>(`/api/admin/hikers/${hikerId}/certification`, body);
  }
  trailUsage(trailId: string, from: string, to: string): Observable<TrailUsageReport> {
    const params = new HttpParams().set('trailId', trailId).set('from', from).set('to', to);
    return this.http.get<TrailUsageReport>('/api/admin/reports/trail-usage', { params });
  }
  closeHike(hikeId: string) {
    return this.http.post<void>(`/api/admin/hikes/${hikeId}/close`, {});
  }
  sendReminder(hikeId: string) {
    return this.http.post<void>(`/api/admin/hikes/${hikeId}/reminder`, {});
  }
  runScheduler(): Observable<ScheduledTasksReport> {
    return this.http.post<ScheduledTasksReport>('/api/admin/scheduler/run', {});
  }
  clock(): Observable<ClockInfo> {
    return this.http.get<ClockInfo>('/api/admin/clock');
  }
  advanceClock(hours: number): Observable<ScheduledTasksReport> {
    return this.http.post<ScheduledTasksReport>('/api/admin/clock/advance', { hours });
  }
  resetClock(): Observable<ClockInfo> {
    return this.http.post<ClockInfo>('/api/admin/clock/reset', {});
  }
}
