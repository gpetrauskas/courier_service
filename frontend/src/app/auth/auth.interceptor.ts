import { HttpInterceptorFn, HttpStatusCode } from '@angular/common/http';
import { catchError } from "rxjs/operators";
import { mergeMap, throwError } from "rxjs";
import { inject } from "@angular/core";
import { AuthService} from "./auth.service";

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  const token = document.cookie.split("; ").find(c => c.startsWith('XSRF-TOKEN'))?.split('=')[1];

  console.log("yra csrf tokenas? " + token);

  const allowCalls = ['POST', "PUT", "DELETE", 'PATCH'].includes(req.method);

  console.log("allowed calls? " + allowCalls);

  const authReq = req.clone({
    withCredentials: true,
    setHeaders: allowCalls && token ? {'X-XSRF-TOKEN': token} : {}
  });

  return next(authReq).pipe(
    catchError(err => {
      if (req.url.includes("/api/auth/refresh") || req.url.includes("/api/auth/logout")) {
        return throwError(() => err);
      }
      if (err.status !== HttpStatusCode.Unauthorized) {
        return throwError(() => err);
      }

      return authService.refresh().pipe(
        catchError(refreshErr => {
          if (refreshErr.status !== HttpStatusCode.Unauthorized) {
            return throwError(() => refreshErr);
          }

          authService.endSession();
          return throwError(() => err);
        }),
        mergeMap(() => next(authReq))
      )
    })
  )
}
