import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api';
import { Booking, Facility, Feature, Pitch, PitchRequest } from './models';

/** Admin-only endpoints (/api/admin/**). */
@Injectable({ providedIn: 'root' })
export class AdminService {
  private http = inject(HttpClient);
  private url = `${API_URL}/admin`;

  pitches(): Observable<Pitch[]> {
    return this.http.get<Pitch[]>(`${this.url}/pitches`);
  }

  createPitch(request: PitchRequest): Observable<Pitch> {
    return this.http.post<Pitch>(`${this.url}/pitches`, request);
  }

  updatePitch(id: number, request: PitchRequest): Observable<Pitch> {
    return this.http.put<Pitch>(`${this.url}/pitches/${id}`, request);
  }

  /** Non-JSON: multipart/form-data upload of a JPEG/PNG photo. */
  uploadPhoto(pitchId: number, file: File): Observable<void> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<void>(`${this.url}/pitches/${pitchId}/photo`, form);
  }

  createFacility(facility: Omit<Facility, 'id'>): Observable<Facility> {
    return this.http.post<Facility>(`${this.url}/facilities`, facility);
  }

  deleteFacility(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/facilities/${id}`);
  }

  createFeature(name: string): Observable<Feature> {
    return this.http.post<Feature>(`${this.url}/features`, { name });
  }

  deleteFeature(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/features/${id}`);
  }

  bookings(from?: string, to?: string): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${this.url}/bookings`, { params: this.range(from, to) });
  }

  cancelBooking(id: number): Observable<Booking> {
    return this.http.delete<Booking>(`${this.url}/bookings/${id}`);
  }

  /** Non-JSON: CSV report as a file. */
  exportCsv(from?: string, to?: string): Observable<Blob> {
    return this.http.get(`${this.url}/bookings/export`, { params: this.range(from, to), responseType: 'blob' });
  }

  private range(from?: string, to?: string): HttpParams {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return params;
  }
}
