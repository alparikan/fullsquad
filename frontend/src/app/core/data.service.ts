import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api';
import { Booking, BookingRequest, Facility, Feature, Pitch, PitchFormat, TimeSlot } from './models';

export interface PitchFilter {
  facilityId?: number | null;
  format?: PitchFormat | null;
  feature?: string | null;
}

/** Pitches, bookings and matches: wraps the player-facing REST endpoints. */
@Injectable({ providedIn: 'root' })
export class DataService {
  private http = inject(HttpClient);

  facilities(): Observable<Facility[]> {
    return this.http.get<Facility[]>(`${API_URL}/facilities`);
  }

  features(): Observable<Feature[]> {
    return this.http.get<Feature[]>(`${API_URL}/features`);
  }

  searchPitches(filter: PitchFilter): Observable<Pitch[]> {
    let params = new HttpParams();
    Object.entries(filter).forEach(([key, value]) => {
      if (value !== null && value !== undefined && value !== '') {
        params = params.set(key, String(value));
      }
    });
    return this.http.get<Pitch[]>(`${API_URL}/pitches`, { params });
  }

  /** Already booked time slots of a pitch on a day (date = "2026-12-10"). */
  bookedSlots(pitchId: number, date: string): Observable<TimeSlot[]> {
    return this.http.get<TimeSlot[]>(`${API_URL}/pitches/${pitchId}/booked-slots`, { params: { date } });
  }

  photoUrl(pitchId: number): string {
    return `${API_URL}/pitches/${pitchId}/photo`;
  }

  createBooking(request: BookingRequest): Observable<Booking> {
    return this.http.post<Booking>(`${API_URL}/bookings`, request);
  }

  myBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${API_URL}/bookings/me`);
  }

  cancelBooking(id: number): Observable<Booking> {
    return this.http.delete<Booking>(`${API_URL}/bookings/${id}`);
  }

  openMatches(): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${API_URL}/matches/open`);
  }

  joinedMatches(): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${API_URL}/matches/joined`);
  }

  join(id: number): Observable<Booking> {
    return this.http.post<Booking>(`${API_URL}/matches/${id}/join`, {});
  }

  leave(id: number): Observable<Booking> {
    return this.http.delete<Booking>(`${API_URL}/matches/${id}/leave`);
  }

  /** Non-JSON: downloads the match as an iCalendar (.ics) file. */
  calendarFile(id: number): Observable<Blob> {
    return this.http.get(`${API_URL}/matches/${id}/calendar.ics`, { responseType: 'blob' });
  }
}
