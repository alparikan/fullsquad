import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="card narrow">
      <h1>Register</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>Full name <input formControlName="fullName" /></label>
        <label>E-mail <input type="email" formControlName="email" /></label>
        <label>Password (min. 6 characters) <input type="password" formControlName="password" /></label>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit" [disabled]="form.invalid || loading">Create account</button>
      </form>
      <p class="muted">Already registered? <a routerLink="/login">Log in</a></p>
    </div>
  `,
})
export class RegisterPage {
  private auth = inject(AuthService);
  private router = inject(Router);

  form = inject(FormBuilder).nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });
  error = '';
  loading = false;

  submit(): void {
    this.loading = true;
    this.error = '';
    const { fullName, email, password } = this.form.getRawValue();
    // register, then log in automatically
    this.auth
      .register(fullName, email, password)
      .pipe(switchMap(() => this.auth.login(email, password)))
      .subscribe({
        next: () => this.router.navigate(['/matches']),
        error: (err) => {
          this.error = errorMessage(err);
          this.loading = false;
        },
      });
  }
}
