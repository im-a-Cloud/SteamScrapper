import {HttpClient} from '@angular/common/http';
import {Observable, tap} from 'rxjs';
import { environment } from '../../../environments/environment';
import { Injectable, inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';

@Injectable({
  providedIn: 'root',
})

export class EmailService {
  private http = inject(HttpClient);
  private baseUrl = 'http://localhost:8080/api/ofertas';

  enviarEmailOfertaJogo(jogo: any[]): Observable<any[]> {
    return this.http.post<any[]>(`${this.baseUrl}/enviar-email`, jogo);
  }
}