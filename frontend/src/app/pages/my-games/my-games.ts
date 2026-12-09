import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { errorMessage, saveFile } from '../../core/api';
import { DataService } from '../../core/data.service';
import { Booking } from '../../core/models';

/** Bookings organized by the user and matches the user joined. */
@Component({
  selector: 'app-my-games',
  imports: [DatePipe, CurrencyPipe],
  template: `
    <h1>My games</h1>
    @if (error) { <p class="error">{{ error }}</p> }

    <h2>My bookings</h2>
    <table class="card">
      <thead><tr><th>When</th><th>Pitch</th><th>Type</th><th>Players</th><th>Price</th><th>Status</th><th></th></tr></thead>
      <tbody>
        @for (b of bookings; track b.id) {
          <tr [class.cancelled]="b.status === 'CANCELLED'">
            <td>{{ b.startTime | date: 'd MMM y, HH:mm' }}–{{ b.endTime | date: 'HH:mm' }}</td>
            <td>{{ b.facilityName }} – {{ b.pitchName }}</td>
            <td>{{ b.openMatch ? 'Open match' : 'Private' }}</td>
            <td>{{ b.playerCount }}{{ b.maxPlayers ? ' / ' + b.maxPlayers : '' }}</td>
            <td>{{ b.totalPrice | currency: 'HUF' : 'symbol' : '1.0-0' }}
              @if (b.openMatch) { <span class="muted small">({{ b.pricePerPerson | currency: 'HUF' : 'symbol' : '1.0-0' }} p.p.)</span> }
            </td>
            <td>{{ b.status }}</td>
            <td class="actions">
              @if (b.status === 'CONFIRMED' && isUpcoming(b)) {
                <button class="secondary" (click)="calendar(b)">📅 Calendar</button>
                <button class="danger" (click)="cancel(b)">Cancel</button>
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">You have no bookings yet.</td></tr>
        }
      </tbody>
    </table>

    <h2>Matches I joined</h2>
    <table class="card">
      <thead><tr><th>When</th><th>Pitch</th><th>Organizer</th><th>Players</th><th>My share</th><th>Status</th><th></th></tr></thead>
      <tbody>
        @for (m of joined; track m.id) {
          <tr [class.cancelled]="m.status === 'CANCELLED'">
            <td>{{ m.startTime | date: 'd MMM y, HH:mm' }}–{{ m.endTime | date: 'HH:mm' }}</td>
            <td>{{ m.facilityName }} – {{ m.pitchName }}</td>
            <td>{{ m.organizerName }}</td>
            <td>{{ m.playerCount }} / {{ m.maxPlayers }}</td>
            <td>{{ m.pricePerPerson | currency: 'HUF' : 'symbol' : '1.0-0' }}</td>
            <td>{{ m.status }}</td>
            <td class="actions">
              @if (m.status === 'CONFIRMED' && isUpcoming(m)) {
                <button class="secondary" (click)="calendar(m)">📅 Calendar</button>
                <button class="danger" (click)="leave(m)">Leave</button>
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">You have not joined any match yet.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class MyGamesPage implements OnInit {
  private data = inject(DataService);

  bookings: Booking[] = [];
  joined: Booking[] = [];
  error = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.data.myBookings().subscribe({ next: (b) => (this.bookings = b), error: (e) => (this.error = errorMessage(e)) });
    this.data.joinedMatches().subscribe({ next: (m) => (this.joined = m), error: (e) => (this.error = errorMessage(e)) });
  }

  isUpcoming(b: Booking): boolean {
    return new Date(b.startTime) > new Date();
  }

  cancel(b: Booking): void {
    if (!confirm('Cancel this booking? Players who joined will see it as cancelled.')) return;
    this.data.cancelBooking(b.id).subscribe({ next: () => this.load(), error: (e) => (this.error = errorMessage(e)) });
  }

  leave(m: Booking): void {
    this.data.leave(m.id).subscribe({ next: () => this.load(), error: (e) => (this.error = errorMessage(e)) });
  }

  /** Downloads the .ics file (text/calendar) for the match. */
  calendar(b: Booking): void {
    this.data.calendarFile(b.id).subscribe({
      next: (blob) => saveFile(blob, `match-${b.id}.ics`),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
