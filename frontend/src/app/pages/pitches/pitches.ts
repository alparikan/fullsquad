import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { DataService } from '../../core/data.service';
import { Facility, Feature, Pitch } from '../../core/models';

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

  /** Search filters. Date + start time + duration define the time slot. */
  filter = this.fb.group({
    facilityId: [null as number | null],
    format: [null as string | null],
    feature: [''],
    date: [''],
    time: ['18:00'],
    duration: [60],
  });

  /** Booking form, shown under the selected pitch. */
  selected: Pitch | null = null;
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

  /** "2026-12-10" + "18:00" + 60 min -> ["2026-12-10T18:00:00", "2026-12-10T19:00:00"] */
  private slot(): { from: string; to: string } | null {
    const { date, time, duration } = this.filter.getRawValue();
    if (!date || !time) return null;
    const [h, m] = time.split(':').map(Number);
    const endMinutes = h * 60 + m + Number(duration);
    const pad = (n: number) => String(n).padStart(2, '0');
    const end = `${pad(Math.floor(endMinutes / 60))}:${pad(endMinutes % 60)}`;
    if (endMinutes >= 24 * 60) return null;
    return { from: `${date}T${time}:00`, to: `${date}T${end}:00` };
  }

  search(): void {
    const f = this.filter.getRawValue();
    const slot = this.slot();
    this.error = '';
    this.data
      .searchPitches({ facilityId: f.facilityId, format: f.format as any, feature: f.feature, from: slot?.from, to: slot?.to })
      .subscribe({
        next: (p) => (this.pitches = p),
        error: (err) => (this.error = errorMessage(err)),
      });
  }

  select(pitch: Pitch): void {
    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    this.selected = this.selected?.id === pitch.id ? null : pitch;
    this.bookingForm.controls.maxPlayers.setValidators([Validators.min(2), Validators.max(pitch.maxPlayers)]);
    this.bookingForm.patchValue({ maxPlayers: pitch.maxPlayers });
    this.success = '';
    this.error = '';
  }

  book(pitch: Pitch): void {
    const slot = this.slot();
    if (!slot) {
      this.error = 'Please choose a date, start time and duration in the search form first.';
      return;
    }
    const b = this.bookingForm.getRawValue();
    this.data
      .createBooking({
        pitchId: pitch.id,
        startTime: slot.from,
        endTime: slot.to,
        openMatch: b.openMatch,
        maxPlayers: b.openMatch ? b.maxPlayers : null,
        note: b.note || null,
      })
      .subscribe({
        next: () => {
          this.success = `Booked ${pitch.name} on ${slot.from.replace('T', ' ').slice(0, 16)}.`;
          this.selected = null;
          this.search();
        },
        error: (err) => (this.error = errorMessage(err)),
      });
  }

  photoUrl(pitch: Pitch): string {
    return this.data.photoUrl(pitch.id);
  }

  formatLabel(format: string): string {
    return { FIVE: '5-a-side', SIX: '6-a-side', SEVEN: '7-a-side' }[format] ?? format;
  }

  today(): string {
    return new Date().toISOString().slice(0, 10);
  }
}
