package com.example.SteamScrapper;

import com.example.SteamScrapper.Model.DTO.AnalisePrecoSteam;
import com.example.SteamScrapper.Service.OfertaSteamService;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

public class TesteIsoladoJogos {

    public static void main(String[] args) {
        List<String> urlsTeste = List.of(
                "https://isthereanydeal.com/game/dark-souls-iii/info/"
        );

        try (ConfigurableApplicationContext context = SpringApplication.run(SteamScrapperApplication.class, args)) {
            OfertaSteamService ofertaSteamService = context.getBean(OfertaSteamService.class);
            List<AnalisePrecoSteam> analises = ofertaSteamService.analisarUrlsIsThereAnyDeal(urlsTeste);

            if (analises.isEmpty()) {
                System.out.println("Nenhuma oferta da Steam com desconto encontrada.");
                return;
            }

            for (AnalisePrecoSteam analise : analises) {
                imprimirAnalise(analise);
            }
        }
    }

    private static void imprimirAnalise(AnalisePrecoSteam analise) {
        System.out.println("==========================================");
        System.out.println("URL Oferta                     : " + analise.urlOferta());
        System.out.println("Preço atual (Steam)            : R$ " + analise.precoAtual());
        System.out.println("Preço cheio atual (Steam)      : R$ " + analise.precoCheioAtual());
        System.out.println("Desconto atual (Steam)         : -" + analise.descontoAtualPct() + "%");
        System.out.println("Menor preço histórico (Steam)  : R$ " + analise.menorPrecoHistorico());
        System.out.println("Desconto máximo histórico      : -" + analise.descontoHistoricoPct() + "%"
                + (analise.descontoHistoricoEstimado() ? " (estimado)" : " (explícito no HTML)"));
        System.out.println("Houve reajuste forte de preço? : " + (analise.houveReajusteForte() ? "SIM" : "NÃO"));
        System.out.println("Diagnóstico                    : " + analise.observacao());
        System.out.println("Duração promoção               :"  + analise.duracaoPromo());
        if (analise.descontoHistoricoPct() > 0
                && analise.descontoAtualPct() >= analise.descontoHistoricoPct()
                && !analise.houveReajusteForte()) {
            System.out.println("COMPRA SAPORRA");
        }
        System.out.println("------------------------------------------");
    }
}