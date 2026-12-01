package com.example.SteamScrapper.Model.DTO;

import java.math.BigDecimal;

public record AnalisePrecoSteam(
        String urlOferta,
        BigDecimal precoAtual,
        BigDecimal precoCheioAtual,
        int descontoAtualPct,
        BigDecimal menorPrecoHistorico,
        int descontoHistoricoPct,
        boolean descontoHistoricoEstimado,
        boolean houveReajusteForte,
        String observacao,
        String duracaoPromo
) {}