import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

/** Adds the HTTP Basic "Authorization" header to every request after login. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const header = inject(AuthService).authHeader;
  if (header && !req.headers.has('Authorization')) {
    req = req.clone({ setHeaders: { Authorization: header } });
  }
  return next(req);
};
