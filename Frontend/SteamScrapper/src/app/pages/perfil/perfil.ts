import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { UsuarioOfertasService } from '../../core/services/usuario-ofertas.service';
import { AuthService } from '../../core/services/auth.service';
import { Jogo } from '../../models/jogo';
import { EmailService } from '../../core/services/email.service';

@Component({
  selector: 'app-perfil',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './perfil.html',
  styleUrl: './perfil.css',
})
export class Perfil implements OnInit {
  private readonly ofertasService = inject(UsuarioOfertasService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly emailService = inject(EmailService);
  
  linkSteamUsuario = '';
  jogos = signal<Jogo[]>([]);
  carregando = signal(false);
  erro = signal<string | null>(null);
  listaMenorPrecosHistoricos = signal<Jogo[]>([]);

  ngOnInit(): void {
    const usuario = this.authService.getUsuario() as
      | (ReturnType<AuthService['getUsuario']> & { linkSteam?: string; linkPerfilSteam?: string })
      | null;

    this.linkSteamUsuario = (usuario?.linkSteam ?? usuario?.linkPerfilSteam ?? '').trim();

    if (!this.linkSteamUsuario) {
      this.erro.set('Link da Steam não encontrado no perfil do usuário.');
    }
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
    .pipe(finalize(() => this.carregando.set(false)))
    .subscribe({
      next: (lista) => {
        this.jogos.set(lista);

        // filtra a partir da lista recebida, não do signal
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
    const email = usuario.email;
    const linkSteam = this.linkSteamUsuario;
    this.emailService.enviarEmailOfertaJogo(this.listaMenorPrecosHistoricos()).subscribe();
  }
  logout(): void {
    this.authService.logout();
    this.router.navigate(['/']);
  }
}