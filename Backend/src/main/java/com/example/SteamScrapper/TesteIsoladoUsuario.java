package com.example.SteamScrapper;

import com.example.SteamScrapper.Model.DTO.AnalisePrecoSteam;
import com.example.SteamScrapper.Service.OfertaSteamService;
import com.example.SteamScrapper.Service.OfertaSteamService.ResultadoAnaliseJogo;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

public class TesteIsoladoUsuario {

    public static void main(String[] args) {
        String urlWlSteam = "https://store.steampowered.com/wishlist/id/Nyx_LL/?sort=discount";

        try (ConfigurableApplicationContext context = SpringApplication.run(SteamScrapperApplication.class, args)) {
            OfertaSteamService ofertaSteamService = context.getBean(OfertaSteamService.class);
            List<ResultadoAnaliseJogo> resultados = ofertaSteamService.analisarWishlistSteam(urlWlSteam);

            if (resultados.isEmpty()) {
                System.out.println("Nenhuma oferta da Steam com desconto encontrada na wishlist.");
                return;
            }

            for (ResultadoAnaliseJogo item : resultados) {
                imprimirResultado(item);
            }
        }
    }

    private static void imprimirResultado(ResultadoAnaliseJogo item) {
        AnalisePrecoSteam analise = item.analise();
        System.out.println("==========================================");
        System.out.println("Jogo                           : " + item.nomeJogo());
        System.out.println("URL ITAD                       : " + item.urlIsThereAnyDeal());
        System.out.println("URL Oferta                     : " + analise.urlOferta());
        System.out.println("Preço atual (Steam)            : R$ " + analise.precoAtual());
        System.out.println("Preço cheio atual (Steam)      : R$ " + analise.precoCheioAtual());
        System.out.println("Desconto atual (Steam)         : -" + analise.descontoAtualPct() + "%");
        System.out.println("Menor preço histórico (Steam)  : R$ " + analise.menorPrecoHistorico());
        System.out.println("Desconto máximo histórico      : -" + analise.descontoHistoricoPct() + "%"
                + (analise.descontoHistoricoEstimado() ? " (estimado)" : " (explícito no HTML)"));
        System.out.println("Houve reajuste forte de preço? : " + (analise.houveReajusteForte() ? "SIM" : "NÃO"));
        System.out.println("Diagnóstico                    : " + analise.observacao());
        if (analise.descontoHistoricoPct() > 0
                && analise.descontoAtualPct() >= analise.descontoHistoricoPct()
                && !analise.houveReajusteForte()) {
            System.out.println("COMPRA SAPORRA");
        }
        System.out.println("------------------------------------------");
    }
}