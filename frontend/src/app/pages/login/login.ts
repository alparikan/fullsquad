import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card narrow">
      <h1>Log in</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>E-mail <input type="email" formControlName="email" /></label>
        <label>Password <input type="password" formControlName="password" /></label>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit" [disabled]="form.invalid || loading">Log in</button>
      </form>
      <p class="muted">No account? <a routerLink="/register">Register</a></p>
      <p class="muted small">Demo: alp&#64;fullsquad.hu / password &nbsp;·&nbsp; admin&#64;fullsquad.hu / password</p>
    </div>
  `,
})
export class LoginPage {
  private auth = inject(AuthService);
  private router = inject(Router);

  form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  error = '';
  loading = false;

  submit(): void {
    this.loading = true;
    this.error = '';
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigate(['/matches']),
      error: (err) => {
        this.error = errorMessage(err);
        this.loading = false;
      },
    });
  }
}
