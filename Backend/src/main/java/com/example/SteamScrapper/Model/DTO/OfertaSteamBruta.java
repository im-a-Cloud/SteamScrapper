package com.example.SteamScrapper.Model.DTO;

public record OfertaSteamBruta(
        String urlOferta,
        String loja,
        String tipoPromocao,
        String menorPrecoHistorico,
        String descontoHistoricoExplicito,
        String diferencaMenorPreco,
        String descontoAtual,
        String tempoRestante,
        String precoAtual,
        String precoCheioExibido
) {}