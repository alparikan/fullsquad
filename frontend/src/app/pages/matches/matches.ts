import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { DataService } from '../../core/data.service';
import { Booking } from '../../core/models';

/** Open matches that the logged-in player can join. */
@Component({
  selector: 'app-matches',
  imports: [DatePipe, CurrencyPipe],
  template: `
    <h1>Open matches</h1>
    <p class="muted">Matches that still need players. The price per person is fixed: the pitch price split by the planned number of players.</p>
    @if (error) { <p class="error">{{ error }}</p> }
    @if (success) { <p class="success">{{ success }}</p> }

    <div class="grid">
      @for (m of matches; track m.id) {
        <div class="card match">
          <div class="date">{{ m.startTime | date: 'EEE d MMM, HH:mm' }} – {{ m.endTime | date: 'HH:mm' }}</div>
          <h3>{{ m.facilityName }} – {{ m.pitchName }}</h3>
          <p class="muted">{{ m.address }}</p>
          @if (m.note) { <p>“{{ m.note }}”</p> }
          <div class="progress"><div [style.width.%]="(100 * m.playerCount) / (m.maxPlayers || 1)"></div></div>
          <p><strong>{{ m.playerCount }} / {{ m.maxPlayers }}</strong> players ·
            {{ m.pricePerPerson | currency: 'HUF' : 'symbol' : '1.0-0' }} per person</p>
          <p class="muted small">Organizer: {{ m.organizerName }} · Players: {{ m.players.join(', ') }}</p>
          @if (isMine(m)) {
            <span class="tag">You are in this match</span>
          } @else if (m.playerCount >= (m.maxPlayers ?? 0)) {
            <span class="tag light">Full</span>
          } @else {
            <button (click)="join(m)">Join match</button>
          }
        </div>
      } @empty {
        <p class="muted">There are no open matches right now. Book a pitch and create one!</p>
      }
    </div>
  `,
})
export class MatchesPage implements OnInit {
  private data = inject(DataService);
  private auth = inject(AuthService);

  matches: Booking[] = [];
  error = '';
  success = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.data.openMatches().subscribe({
      next: (m) => (this.matches = m),
      error: (err) => (this.error = errorMessage(err)),
    });
  }

  isMine(m: Booking): boolean {
    return m.players.includes(this.auth.user()?.fullName ?? '');
  }

  join(m: Booking): void {
    this.error = '';
    this.data.join(m.id).subscribe({
      next: (updated) => {
        this.success = `You joined the match at ${updated.facilityName}. Your share: ${Math.round(updated.pricePerPerson)} Ft.`;
        this.load();
      },
      error: (err) => (this.error = errorMessage(err)),
    });
  }
}
