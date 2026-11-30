import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { UsuarioOfertasService } from '../../core/services/usuario-ofertas.service';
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
  private router = inject(Router);

  urlWishlist = 'https://store.steampowered.com/wishlist/id/Nyx_LL/?sort=discount';
  jogos = signal<Jogo[]>([]);
  carregando = signal(false);
  erro = signal<string | null>(null);

  buscarOfertas(): void {
    const url = this.urlWishlist.trim();
    if (!url) {
      this.erro.set('Informe a URL da wishlist da Steam.');
      return;
    }

    this.carregando.set(true);
    this.erro.set(null);

    this.ofertasService
      .buscarOfertasWishlist(url)
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: (lista) => {
          this.jogos.set(lista);
        },
        error: () => {
          this.erro.set('Não foi possível carregar as ofertas. Verifique se o backend está rodando.');
        },
      });
  }

  ngOnInit(): void {
    // check auth, load user data, etc.
  }

  logout(): void {
    localStorage.removeItem('token');
    this.router.navigate(['/']);
  }
}