import { Component, inject, OnInit, OnDestroy, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { finalize, Subject } from 'rxjs';
import { UsuarioOfertasService } from '../../core/services/usuario-ofertas.service';
import { AuthService } from '../../core/services/auth.service';
import { Jogo } from '../../models/jogo';
import { EmailService } from '../../core/services/email.service';
import { throttleTime, takeUntil } from 'rxjs/operators';

@Component({
  selector: 'app-perfil',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './perfil.html',
  styleUrl: './perfil.css',
})
export class Perfil implements OnInit, OnDestroy {
  private readonly ofertasService = inject(UsuarioOfertasService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly emailService = inject(EmailService);

  private cliqueSubject = new Subject<void>();
  private destroy$ = new Subject<void>();

  linkSteamUsuario = '';
  jogos = signal<Jogo[]>([]);
  carregando = signal(false);
  erro = signal<string | null>(null);
  listaMenorPrecosHistoricos = signal<Jogo[]>([]);

  constructor() {
    this.cliqueSubject
      .pipe(
        throttleTime(120000),
        takeUntil(this.destroy$)
      )
      .subscribe(() => {
        this.buscarOfertas();
      });
  }

  ngOnInit(): void {
    const usuario = this.authService.getUsuario() as
      | (ReturnType<AuthService['getUsuario']> & { linkSteam?: string; linkPerfilSteam?: string })
      | null;

    this.linkSteamUsuario = (usuario?.linkSteam ?? usuario?.linkPerfilSteam ?? '').trim();

    if (!this.linkSteamUsuario) {
      this.erro.set('Link da Steam não encontrado no perfil do usuário.');
    }
  }

  // ✅ CORRIGIDO: apenas emite no Subject, deixando o throttleTime controlar
  onClique(): void {
    this.cliqueSubject.next();
  }

  buscarOfertas(): void {
    if (!this.linkSteamUsuario) {
      this.erro.set('Cadastre o link da Steam no seu perfil para buscar as ofertas.');
      return;
    }

    this.carregando.set(true);
    this.erro.set(null);

    this.ofertasService
      .buscarOfertasWishlist(this.linkSteamUsuario)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.carregando.set(false))
      )
      .subscribe({
        next: (lista) => {
          this.jogos.set(lista);

          const menores = lista.filter(
            (jogo) => jogo.menorPrecoHistorico === jogo.precoAtual
          );
          this.listaMenorPrecosHistoricos.set(menores);
          this.mandarEmail();
        },
        error: () =>
          this.erro.set(
            'Não foi possível carregar as ofertas. Verifique se a wishlist/perfil são públicos.'
          ),
      });
  }

  mandarEmail(): void {
    const usuario = this.authService.getUsuario();
    if (!usuario) {
      this.erro.set('Usuário não encontrado. Faça login novamente.');
      return;
    }

    this.emailService
      .enviarEmailOfertaJogo(this.listaMenorPrecosHistoricos())
      .pipe(takeUntil(this.destroy$))
      .subscribe();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}