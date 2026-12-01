import {HttpClient} from '@angular/common/http';
import {Observable, tap} from 'rxjs';
import { environment } from '../../../environments/environment';
import { Injectable, inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';

export interface LoginRequest {
  email: string;
  senha: string;
}

export interface RegisterRequest {
  email: string;
  senha: string;
  nome: string;
  linkSteam: string;
  notificacoesEmail: boolean;
}

export interface TokenResponse {
  token: string;
  usuarioId: number;
  email: string;
  nome: string;
  linkPerfilSteam: string;
  notificacoesEmail?: boolean;
}

@Injectable({ providedIn: 'root' })
export class AuthService{
    private http = inject(HttpClient);
    private apiUrl = `${environment.apiUrl}/auth`;
    private readonly TOKEN_KEY = 'rpg_token';
    private readonly USER_KEY = 'rpg_user';
    private readonly platformId = inject(PLATFORM_ID);
    private readonly isBrowser = isPlatformBrowser(this.platformId);

    login(dados: LoginRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${this.apiUrl}/login`, dados).pipe(
      tap(res => this.salvarSessao(res))
    );
  }
   registrar(dados: RegisterRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${this.apiUrl}/cadastrar`, dados).pipe(
      tap(res => this.salvarSessao(res))
    );
  }

  logout(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
  }

  getToken(): string | null {
    if (!this.isBrowser) return null;
    return localStorage.getItem(this.TOKEN_KEY);
  }

  getUsuario(): { id: number; nome: string; email: string; linkSteam: string, notificacoesEmail: boolean } | null {
    if (!this.isBrowser) return null;
    const raw = localStorage.getItem(this.USER_KEY);
    return raw ? JSON.parse(raw) : null;
  }

  estaLogado(): boolean {
    return !!this.getToken();
  }

  private salvarSessao(res: TokenResponse): void {
    localStorage.setItem(this.TOKEN_KEY, res.token);
    localStorage.setItem(this.USER_KEY, JSON.stringify({
      id: res.usuarioId,
      nome: res.nome,
      email: res.email,
      linkSteam: res.linkPerfilSteam,
      notificacoesEmail: res.notificacoesEmail
    }));
  }
}