import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { DataService } from '../../core/data.service';
import { Facility, Feature, Pitch, TimeSlot } from '../../core/models';

/**
 * Pitch list with filters. Clicking "Book this pitch" opens a panel where the user picks a
 * date and duration, sees the free start times of that pitch on that day and books one.
 */
@Component({
  selector: 'app-pitches',
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './pitches.html',
})
export class PitchesPage implements OnInit {
  private data = inject(DataService);
  private router = inject(Router);
  auth = inject(AuthService);
  private fb = inject(FormBuilder);

  facilities: Facility[] = [];
  features: Feature[] = [];
  pitches: Pitch[] = [];
  error = '';
  success = '';

  /** Filters of the pitch list. */
  filter = this.fb.group({
    facilityId: [null as number | null],
    format: [null as string | null],
    feature: [''],
  });

  /** Booking panel of the selected pitch. */
  selected: Pitch | null = null;
  date = '';
  duration = 60;
  bookedSlots: TimeSlot[] = [];
  selectedTime: string | null = null;
  bookingForm = this.fb.nonNullable.group({
    openMatch: [true],
    maxPlayers: [10, [Validators.min(2), Validators.max(14)]],
    note: ['', Validators.maxLength(255)],
  });

  ngOnInit(): void {
    this.data.facilities().subscribe((f) => (this.facilities = f));
    this.data.features().subscribe((f) => (this.features = f));
    this.search();
  }

  search(): void {
    const f = this.filter.getRawValue();
    this.error = '';
    this.data.searchPitches({ facilityId: f.facilityId, format: f.format as any, feature: f.feature }).subscribe({
      next: (p) => (this.pitches = p),
      error: (err) => (this.error = errorMessage(err)),
    });
  }

  /** Opens / closes the booking panel of a pitch. */
  select(pitch: Pitch): void {
    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    this.success = '';
    this.error = '';
    if (this.selected?.id === pitch.id) {
      this.selected = null;
      return;
    }
    this.selected = pitch;
    this.bookingForm.controls.maxPlayers.setValidators([Validators.min(2), Validators.max(pitch.maxPlayers)]);
    this.bookingForm.patchValue({ maxPlayers: pitch.maxPlayers, note: '' });
    this.date = this.tomorrow();
    this.duration = 60;
    this.loadSchedule();
  }

  setDate(value: string): void {
    this.date = value;
    this.loadSchedule();
  }

  setDuration(value: string): void {
    this.duration = Number(value);
    this.selectedTime = null;
  }

  /** Loads the already booked slots of the selected pitch on the selected day. */
  private loadSchedule(): void {
    this.selectedTime = null;
    this.bookedSlots = [];
    if (!this.selected || !this.date) return;
    this.data.bookedSlots(this.selected.id, this.date).subscribe({
      next: (slots) => (this.bookedSlots = slots),
      error: (err) => (this.error = errorMessage(err)),
    });
  }

  /**
   * Free start times of the selected pitch on the selected day: every full hour within the
   * facility's opening hours where the booking does not overlap an existing one and is not in the past.
   */
  freeTimes(): string[] {
    const pitch = this.selected;
    const facility = this.facilities.find((f) => f.id === pitch?.facilityId);
    if (!pitch || !facility || !this.date) return [];

    const opens = this.toMinutes(facility.opensAt);
    const closes = this.toMinutes(facility.closesAt);
    const isToday = this.date === this.today();
    const now = new Date();
    const nowMinutes = now.getHours() * 60 + now.getMinutes();
    const booked = this.bookedSlots.map((s) => ({
      start: this.toMinutes(s.startTime.slice(11, 16)),
      end: this.toMinutes(s.endTime.slice(11, 16)) || 24 * 60,
    }));

    const times: string[] = [];
    for (let t = Math.ceil(opens / 60) * 60; t + this.duration <= closes; t += 60) {
      if (isToday && t <= nowMinutes) continue;
      const end = t + this.duration;
      // same overlap rule as in the backend: existing.start < new.end AND existing.end > new.start
      if (booked.some((b) => b.start < end && b.end > t)) continue;
      times.push(this.toTime(t));
    }
    return times;
  }

  book(pitch: Pitch): void {
    if (!this.selectedTime) {
      this.error = 'Please choose a start time.';
      return;
    }
    const start = this.toMinutes(this.selectedTime);
    const startTime = `${this.date}T${this.selectedTime}:00`;
    const endTime = `${this.date}T${this.toTime(start + this.duration)}:00`;
    const b = this.bookingForm.getRawValue();
    this.error = '';
    this.data
      .createBooking({
        pitchId: pitch.id,
        startTime,
        endTime,
        openMatch: b.openMatch,
        maxPlayers: b.openMatch ? b.maxPlayers : null,
        note: b.note || null,
      })
      .subscribe({
        next: () => {
          this.success = `Booked ${pitch.facilityName} – ${pitch.name} on ${this.date} at ${this.selectedTime}.`;
          this.selected = null;
        },
        error: (err) => {
          this.error = errorMessage(err);
          this.loadSchedule();   // somebody may have booked the slot in the meantime
        },
      });
  }

  photoUrl(pitch: Pitch): string {
    return this.data.photoUrl(pitch.id);
  }

  formatLabel(format: string): string {
    return { FIVE: '5-a-side', SIX: '6-a-side', SEVEN: '7-a-side' }[format] ?? format;
  }

  private toMinutes(time: string): number {
    const [h, m] = time.split(':').map(Number);
    return h * 60 + m;
  }

  private toTime(minutes: number): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${pad(Math.floor(minutes / 60))}:${pad(minutes % 60)}`;
  }

  /** Local dates, e.g. "2026-12-09". */
  today(): string {
    return this.localDate(new Date());
  }

  private tomorrow(): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return this.localDate(d);
  }

  private localDate(d: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  }
}
