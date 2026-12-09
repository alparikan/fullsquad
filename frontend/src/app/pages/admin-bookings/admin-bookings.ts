import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { AdminService } from '../../core/admin.service';
import { errorMessage, saveFile } from '../../core/api';
import { Booking } from '../../core/models';

/** Admin page: all bookings, cancel, CSV export. */
@Component({
  selector: 'app-admin-bookings',
  imports: [ReactiveFormsModule, DatePipe, CurrencyPipe],
  template: `
    <h1>Admin – All bookings</h1>
    <form class="card filters" [formGroup]="range" (ngSubmit)="load()">
      <label>From <input type="date" formControlName="from" /></label>
      <label>To <input type="date" formControlName="to" /></label>
      <button type="submit">Filter</button>
      <button type="button" class="secondary" (click)="exportCsv()">⬇ Export CSV</button>
    </form>
    @if (error) { <p class="error">{{ error }}</p> }

    <table class="card">
      <thead><tr><th>#</th><th>When</th><th>Pitch</th><th>Organizer</th><th>Type</th><th>Players</th><th>Price</th><th>Status</th><th></th></tr></thead>
      <tbody>
        @for (b of bookings; track b.id) {
          <tr [class.cancelled]="b.status === 'CANCELLED'">
            <td>{{ b.id }}</td>
            <td>{{ b.startTime | date: 'd MMM y, HH:mm' }}–{{ b.endTime | date: 'HH:mm' }}</td>
            <td>{{ b.facilityName }} – {{ b.pitchName }}</td>
            <td>{{ b.organizerName }}</td>
            <td>{{ b.openMatch ? 'Open' : 'Private' }}</td>
            <td>{{ b.playerCount }}{{ b.maxPlayers ? ' / ' + b.maxPlayers : '' }}</td>
            <td>{{ b.totalPrice | currency: 'HUF' : 'symbol' : '1.0-0' }}</td>
            <td>{{ b.status }}</td>
            <td>@if (b.status === 'CONFIRMED') { <button class="danger" (click)="cancel(b)">Cancel</button> }</td>
          </tr>
        } @empty {
          <tr><td colspan="9" class="muted">No bookings in this period.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class AdminBookingsPage implements OnInit {
  private admin = inject(AdminService);

  range = inject(FormBuilder).nonNullable.group({ from: [''], to: [''] });
  bookings: Booking[] = [];
  error = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    const { from, to } = this.range.getRawValue();
    this.admin.bookings(from, to).subscribe({ next: (b) => (this.bookings = b), error: (e) => (this.error = errorMessage(e)) });
  }

  cancel(b: Booking): void {
    if (!confirm(`Cancel booking #${b.id}?`)) return;
    this.admin.cancelBooking(b.id).subscribe({ next: () => this.load(), error: (e) => (this.error = errorMessage(e)) });
  }

  /** Downloads the text/csv report for the selected period. */
  exportCsv(): void {
    const { from, to } = this.range.getRawValue();
    this.admin.exportCsv(from, to).subscribe({
      next: (blob) => saveFile(blob, 'bookings.csv'),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
