// TypeScript interfaces that mirror the backend DTOs.

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: 'PLAYER' | 'ADMIN';
}

export interface Facility {
  id: number;
  name: string;
  address: string;
  opensAt: string;   // "08:00:00"
  closesAt: string;
}

export interface Feature {
  id: number;
  name: string;
}

export type PitchFormat = 'FIVE' | 'SIX' | 'SEVEN';

export interface Pitch {
  id: number;
  name: string;
  format: PitchFormat;
  maxPlayers: number;
  pricePerHour: number;
  active: boolean;
  hasPhoto: boolean;
  facilityId: number;
  facilityName: string;
  address: string;
  features: string[];
}

export interface Booking {
  id: number;
  pitchId: number;
  pitchName: string;
  pitchFormat: PitchFormat;
  facilityName: string;
  address: string;
  startTime: string;  // ISO date-time
  endTime: string;
  organizerName: string;
  openMatch: boolean;
  maxPlayers: number | null;
  playerCount: number;
  players: string[];
  totalPrice: number;
  pricePerPerson: number;
  note: string | null;
  status: 'CONFIRMED' | 'CANCELLED';
}

export interface TimeSlot {
  startTime: string;
  endTime: string;
}

export interface BookingRequest {
  pitchId: number;
  startTime: string;
  endTime: string;
  openMatch: boolean;
  maxPlayers: number | null;
  note: string | null;
}

export interface PitchRequest {
  facilityId: number;
  name: string;
  format: PitchFormat;
  pricePerHour: number;
  active: boolean;
  featureIds: number[];
}

export interface ErrorResponse {
  status: number;
  error: string;
  message: string;
}
