import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Jogo, ResultadoAnaliseJogoResponse } from '../../models/jogo'

@Injectable({
  providedIn: 'root',
})
export class UsuarioOfertasService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'http://localhost:8080/api/ofertas';

  buscarOfertasWishlist(urlWishlistSteam: string): Observable<Jogo[]> {
    const params = new HttpParams().set('url', urlWishlistSteam);

    return this.http
      .get<ResultadoAnaliseJogoResponse[]>(`${this.baseUrl}/wishlist`, { params })
      .pipe(map((itens) => itens.map((item) => this.mapearParaJogo(item))));
  }

  private mapearParaJogo(item: ResultadoAnaliseJogoResponse): Jogo {
    const { analise } = item;

    return {
      nome: item.nomeJogo,
      urlOferta: analise.urlOferta,
      urlJogoSteam: '',
      menorPrecoHistorico: analise.menorPrecoHistorico,
      descontoAtual: analise.descontoAtualPct,
      precoAtual: analise.precoAtual,
      precoCheioAtual: analise.precoCheioAtual,
      reajustePreco: analise.houveReajusteForte,
      diagnostico: analise.observacao,
      duracaoPromo: analise.duracaoPromo,
    };
  }
}