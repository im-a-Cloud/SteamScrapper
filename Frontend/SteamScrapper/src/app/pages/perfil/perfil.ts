import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { UsuarioOfertasService } from '../../core/services/usuario-ofertas.service';
import { AuthService } from '../../core/services/auth.service';
import { Jogo } from '../../models/jogo';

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

  linkSteamUsuario = '';
  jogos = signal<Jogo[]>([]);
  carregando = signal(false);
  erro = signal<string | null>(null);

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
        next: (lista) => this.jogos.set(lista),
        error: () =>
          this.erro.set(
            'Não foi possível carregar as ofertas. Verifique se o backend está rodando e se a wishlist é pública.'
          ),
      });
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/']);
  }
}