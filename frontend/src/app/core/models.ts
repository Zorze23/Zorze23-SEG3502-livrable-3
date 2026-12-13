// Types des réponses de l'API Web du backend (DTO de la couche application).

export type Difficulty = 'EASY' | 'MODERATE' | 'DIFFICULT' | 'VERY_DIFFICULT';
export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type MembershipStatus = 'ACTIVE' | 'EXPIRED' | 'SUSPENDED';

export const DIFFICULTIES: Difficulty[] = ['EASY', 'MODERATE', 'DIFFICULT', 'VERY_DIFFICULT'];
export const SKILL_LEVELS: SkillLevel[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];
export const MEMBERSHIP_STATUSES: MembershipStatus[] = ['ACTIVE', 'EXPIRED', 'SUSPENDED'];

export const LABELS: Record<string, string> = {
  EASY: 'Facile', MODERATE: 'Modéré', DIFFICULT: 'Difficile', VERY_DIFFICULT: 'Très difficile',
  BEGINNER: 'Débutant', INTERMEDIATE: 'Intermédiaire', ADVANCED: 'Avancé', EXPERT: 'Expert',
  ACTIVE: 'Active', EXPIRED: 'Expirée', SUSPENDED: 'Suspendue',
  OPEN: 'Ouverte', FULL: 'Complète', CLOSED: 'Fermée', CANCELLED: 'Annulée',
  CONFIRMED: 'Confirmée', WAITLISTED: "En liste d'attente",
  ALL_YEAR: "Toute l'année", SUMMER: 'Été', WINTER: 'Hiver',
};

export interface CurrentUser {
  authenticated: boolean;
  email?: string;
  name?: string;
  roles: string[];
  hikerId?: string;
  organizer: boolean;
}

export interface HikeSummary {
  id: string;
  title: string;
  description: string;
  trailName: string;
  departurePoint: string;
  startsAt: string;
  durationMinutes: number;
  registrationDeadline: string;
  difficulty: Difficulty;
  organizerName: string;
  remainingPlaces: number;
  matchesSkillLevel: boolean | null;
}

export interface BrowseFilter {
  trailName: string;
  date: string;
  difficulty: Difficulty | '';
}

export interface Trail {
  id: string;
  name: string;
  sector: string;
  difficulty: Difficulty;
  season: string;
  departurePoint: string;
  latitude: number;
  longitude: number;
}

export interface HikerProfile {
  name: string;
  phone: string;
  address: string;
  birthDate: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: SkillLevel;
}

export interface Waiver {
  accepted: boolean;
  guardianAccepted: boolean;
  guardianName: string | null;
}

export interface HikerDetails {
  id: string;
  email: string;
  profile: HikerProfile;
  membershipStatus: MembershipStatus;
  organizer: boolean;
  certificateNumber: string | null;
  certificationIssuedOn: string | null;
  certificationExpiresOn: string | null;
  organizerLevel: Difficulty | null;
}

export interface RegistrationSummary {
  registrationId: string;
  hikeId: string;
  hikeTitle: string;
  trailName: string;
  startsAt: string;
  registrationDeadline: string;
  status: string;
  waitlistPosition: number | null;
  cancellable: boolean;
}

export interface StatusStep {
  status: string;
  by: string;
  at: string;
}

export interface ManagedHike {
  id: string;
  title: string;
  trailName: string;
  organizerName: string;
  startsAt: string;
  registrationDeadline: string;
  status: string;
  capacity: number;
  confirmedCount: number;
  waitlistCount: number;
  cancellationReason: string | null;
  statusHistory: StatusStep[];
}

export interface CreateHikeRequest {
  title: string;
  description: string;
  trailId: string;
  startsAt: string;
  durationMinutes: number;
  registrationDeadline: string;
  capacity: number;
}

export interface TrailUsageReport {
  trailId: string;
  trailName: string;
  from: string;
  to: string;
  hikeCount: number;
  participantCount: number;
  cancelledHikeCount: number;
}

export interface ScheduledTasksReport {
  closedHikes: string[];
  remindedHikes: string[];
}

export interface ClockInfo {
  now: string;
  offsetHours: number;
  enabled: boolean;
}

/** Message d'erreur renvoyé par l'API (ApiExceptionHandler). */
export function errorMessage(error: unknown): string {
  const e = error as { status?: number; error?: { message?: string } };
  if (e?.error?.message) return e.error.message;
  if (e?.status === 0) return 'Serveur injoignable';
  if (e?.status === 401) return 'Connexion requise';
  if (e?.status === 403) return 'Accès refusé';
  return 'Une erreur est survenue';
}
