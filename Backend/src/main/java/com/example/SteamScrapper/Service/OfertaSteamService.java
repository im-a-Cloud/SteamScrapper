package com.example.SteamScrapper.Service;

import com.example.SteamScrapper.Model.DTO.AnalisePrecoSteam;
import com.example.SteamScrapper.Model.DTO.OfertaSteamBruta;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OfertaSteamService {

    private static final Pattern PADRAO_PRECO = Pattern.compile("R\\$\\s*[\\d.,]+");
    private static final Pattern PADRAO_DESCONTO = Pattern.compile("-\\d+%");
    private static final Pattern PADRAO_PORCENTAGEM = Pattern.compile("-?\\d+\\s*%");
    private static final Pattern PADRAO_DIGITOS = Pattern.compile("\\d+");
    private static final int LIMIAR_DESCONTO_ANOMALO_PCT = 85;

    public record JogoWishlistExtraido(String chave, String nome, int descontoWishlistPct) {}

    public record ResultadoAnaliseJogo(
            String nomeJogo,
            String urlIsThereAnyDeal,
            AnalisePrecoSteam analise
    ) {}

    /**
     * Cenário 1: Analisa uma ou mais URLs do IsThereAnyDeal (ex.: uso avulso / TesteIsoladoJogos).
     */
    public List<AnalisePrecoSteam> analisarUrlsIsThereAnyDeal(List<String> urlsIsThereAnyDeal) {
        List<AnalisePrecoSteam> resultados = new ArrayList<>();
        if (urlsIsThereAnyDeal == null || urlsIsThereAnyDeal.isEmpty()) {
            return resultados;
        }

        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(
                     new BrowserType.LaunchOptions().setHeadless(true)
             )) {

            Page page = browser.newPage();

            for (String urlAlvo : urlsIsThereAnyDeal) {
                if (urlAlvo == null || urlAlvo.isBlank()) {
                    continue;
                }

                page.navigate(urlAlvo, new Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE));
                page.waitForTimeout(1000);

                Document doc = Jsoup.parse(page.content());
                Elements linhas = doc.select("a.row");

                for (Element linha : linhas) {
                    OfertaSteamBruta bruta = extrairOfertaSteam(linha);
                    if (bruta == null) {
                        continue;
                    }

                    AnalisePrecoSteam analise = analisarPrecosSteam(bruta);
                    if (analise.descontoAtualPct() <= 0) {
                        continue;
                    }
                    resultados.add(analise);
                }
            }
        }
        return resultados;
    }

    /**
     * Cenário 2: Lê a wishlist do Usuário da Steam
     */
    public List<ResultadoAnaliseJogo> analisarWishlistSteam(String urlWishlistSteam) {
        String urlAlvo = normalizarUrlWishlistSteam(urlWishlistSteam);
        if (urlAlvo.isBlank()) {
            return List.of();
        }
        Map<String, JogoWishlistExtraido> jogos = new LinkedHashMap<>();

        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(
                     new BrowserType.LaunchOptions().setHeadless(true)
             )) {

            Page page = browser.newPage();
            page.navigate(urlAlvo, new Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE));
            page.waitForSelector(
                    "[data-rfd-draggable-id^=WishlistItem-], [data-rfd-drag-handle-draggable-id^=WishlistItem-], .PE-3oq-yIvg-",
                    new Page.WaitForSelectorOptions().setTimeout(15000)
            );

            int semAvanco = 0;
            for (int i = 0; i < 40; i++) {
                int antes = jogos.size();
                coletarDoDom(page.content(), jogos);

                if (jogos.size() > antes) {
                    semAvanco = 0;
                } else {
                    semAvanco++;
                }

                if (semAvanco >= 5) {
                    break;
                }

                page.evaluate("""
                        () => {
                            window.scrollBy(0, 1200);
                            document.querySelectorAll('*').forEach(el => {
                                if (el.scrollHeight > el.clientHeight + 50) {
                                    el.scrollTop += 1200;
                                }
                            });
                        }
                        """);
                page.waitForTimeout(1000);
            }
        }

        List<ResultadoAnaliseJogo> resultados = new ArrayList<>();

        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(
                     new BrowserType.LaunchOptions().setHeadless(true)
             )) {

            Page page = browser.newPage();

            for (JogoWishlistExtraido jogo : jogos.values()) {
                if (jogo.descontoWishlistPct() <= 0) {
                    continue;
                }

                String slugDoJogo = transformarNomeEmLink(jogo.nome());
                if (slugDoJogo.isBlank()) {
                    continue;
                }

                String urlIsThereAnyDeal = "https://isthereanydeal.com/game/" + slugDoJogo + "/info/";
                page.navigate(urlIsThereAnyDeal, new Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE));
                page.waitForTimeout(1000);

                Document doc = Jsoup.parse(page.content());
                Elements linhas = doc.select("a.row");

                for (Element linha : linhas) {
                    OfertaSteamBruta bruta = extrairOfertaSteam(linha);
                    if (bruta == null) {
                        continue;
                    }

                    AnalisePrecoSteam analise = analisarPrecosSteam(bruta);
                    if (analise.descontoAtualPct() <= 0) {
                        continue;
                    }

                    resultados.add(new ResultadoAnaliseJogo(jogo.nome(), urlIsThereAnyDeal, analise));
                }
            }
        }

        return resultados;
    }

    public AnalisePrecoSteam analisarPrecosSteam(OfertaSteamBruta bruta) {
        BigDecimal precoAtual = parsePrecoBrl(bruta.precoAtual());
        BigDecimal precoCheio = parsePrecoBrl(bruta.precoCheioExibido());
        BigDecimal menorHistorico = parsePrecoBrl(bruta.menorPrecoHistorico());

        String promocaoDuracao = bruta.tempoRestante();

        int descontoAtualPct = descontoEmNumero(bruta.descontoAtual());
        int descontoHistoricoExplicitoPct = descontoEmNumero(bruta.descontoHistoricoExplicito());

        if (precoCheio == null && precoAtual != null) {
            if (descontoAtualPct > 0 && descontoAtualPct < 100) {
                BigDecimal fator = BigDecimal.valueOf(100 - descontoAtualPct)
                        .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
                precoCheio = precoAtual.divide(fator, 2, RoundingMode.HALF_UP);
            } else {
                precoCheio = precoAtual;
            }
        }

        int descontoHistoricoFinal = descontoHistoricoExplicitoPct;
        boolean estimado = false;
        boolean houveReajusteForte = false;
        String observacao = "Histórico compatível com o preço base atual.";

        int descontoEquivalenteVsPrecoNovo = 0;
        if (menorHistorico != null && precoCheio != null && precoCheio.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal proporcao = menorHistorico.divide(precoCheio, 4, RoundingMode.HALF_UP);
            descontoEquivalenteVsPrecoNovo = BigDecimal.ONE.subtract(proporcao)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();
        }

        if (descontoHistoricoFinal == 0 && descontoEquivalenteVsPrecoNovo > 0) {
            descontoHistoricoFinal = descontoEquivalenteVsPrecoNovo;
            estimado = true;
        }

        if (descontoEquivalenteVsPrecoNovo >= LIMIAR_DESCONTO_ANOMALO_PCT
                || (descontoHistoricoExplicitoPct > 0
                && Math.abs(descontoEquivalenteVsPrecoNovo - descontoHistoricoExplicitoPct) >= 15)) {
            houveReajusteForte = true;
            observacao = "ALERTA DE REAJUSTE: O menor histórico (R$ " + menorHistorico
                    + ") ocorreu sob um preço base antigo. Sobre o preço cheio atual (R$ "
                    + precoCheio + "), equivaleria a -" + descontoEquivalenteVsPrecoNovo + "%.";
        }

        return new AnalisePrecoSteam(
                bruta.urlOferta(),
                precoAtual,
                precoCheio,
                descontoAtualPct,
                menorHistorico,
                descontoHistoricoFinal,
                estimado,
                houveReajusteForte,
                observacao,
                promocaoDuracao
        );
    }

    public OfertaSteamBruta extrairOfertaSteam(Element row) {
        if (row == null) {
            return null;
        }

        Element spanLoja = row.selectFirst(".cell--shop span");
        String loja = spanLoja != null ? normalizarEspacos(spanLoja.ownText()) : "";
        if (!"Steam".equalsIgnoreCase(loja)) {
            return null;
        }

        String urlOferta = normalizarEspacos(row.attr("href"));

        Element promoEl = row.selectFirst(".cell--shop .promo");
        String tipoPromocao = promoEl != null ? normalizarEspacos(promoEl.text()) : "";

        String menorPrecoHistorico = "";
        String descontoHistoricoExplicito = "";
        String diferencaMenorPreco = "";

        Element cellLow = row.selectFirst(".cell--low");
        if (cellLow != null) {
            String textoLow = normalizarEspacos(cellLow.text());

            Matcher mLow = PADRAO_PRECO.matcher(textoLow);
            List<String> precosLow = new ArrayList<>();
            while (mLow.find()) {
                precosLow.add(mLow.group().replaceAll("\\s+", " "));
            }
            if (!precosLow.isEmpty()) {
                menorPrecoHistorico = precosLow.get(0);
            }
            if (precosLow.size() >= 2) {
                diferencaMenorPreco = "lower by " + precosLow.get(1);
            } else if (textoLow.toLowerCase(Locale.ROOT).contains("same")) {
                diferencaMenorPreco = "same";
            }

            Matcher mPctLow = PADRAO_PORCENTAGEM.matcher(textoLow);
            if (mPctLow.find()) {
                descontoHistoricoExplicito = mPctLow.group().replaceAll("\\s+", "");
            }
        }

        String descontoAtual = "";
        Element cutCell = row.selectFirst(".cell--cut");
        if (cutCell != null) {
            Matcher mCut = PADRAO_DESCONTO.matcher(normalizarEspacos(cutCell.text()));
            if (mCut.find()) {
                descontoAtual = mCut.group();
            }
        }

        Element expiryEl = row.selectFirst(".cell--cut .expiry");
        String tempoRestante = expiryEl != null ? normalizarEspacos(expiryEl.text()) : "";

        String precoAtual = "";
        String precoCheioExibido = "";
        Element cellPrice = row.selectFirst(".cell--price");
        if (cellPrice != null) {
            Element oldEl = cellPrice.selectFirst(".old");
            if (oldEl != null) {
                Matcher mOld = PADRAO_PRECO.matcher(normalizarEspacos(oldEl.text()));
                if (mOld.find()) {
                    precoCheioExibido = mOld.group().replaceAll("\\s+", " ");
                }
            }

            Element copiaPreco = cellPrice.clone();
            Element oldNaCopia = copiaPreco.selectFirst(".old");
            if (oldNaCopia != null) {
                oldNaCopia.remove();
            }
            Matcher mAtual = PADRAO_PRECO.matcher(normalizarEspacos(copiaPreco.text()));
            if (mAtual.find()) {
                precoAtual = mAtual.group().replaceAll("\\s+", " ");
            }
        }

        return new OfertaSteamBruta(
                urlOferta,
                loja,
                tipoPromocao,
                menorPrecoHistorico,
                descontoHistoricoExplicito,
                diferencaMenorPreco,
                descontoAtual,
                tempoRestante,
                precoAtual,
                precoCheioExibido
        );
    }

    private String normalizarEspacos(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    public BigDecimal parsePrecoBrl(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        String textoLimpo = valor.replace('\u00A0', ' ');
        Matcher matcher = PADRAO_PRECO.matcher(textoLimpo);
        if (!matcher.find()) {
            return null;
        }

        String numeroBruto = matcher.group()
                .replace("R$", "")
                .replaceAll("\\s+", "")
                .replace(".", "")
                .replace(",", ".")
                .trim();

        if (!numeroBruto.matches("\\d+(\\.\\d+)?")) {
            return null;
        }
        return new BigDecimal(numeroBruto);
    }

    public int descontoEmNumero(String valor) {
        if (valor == null || valor.isBlank()) {
            return 0;
        }
        Matcher matcher = PADRAO_DIGITOS.matcher(valor);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }
        return 0;
    }

    public String transformarNomeEmLink(String nomeJogo) {
        if (nomeJogo == null || nomeJogo.isBlank()) {
            return "";
        }

        String semAcento = Normalizer.normalize(nomeJogo, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

        return semAcento
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    private void coletarDoDom(String html, Map<String, JogoWishlistExtraido> destino) {
        Document doc = Jsoup.parse(html);
        Elements itens = doc.select("[data-rfd-draggable-id^=WishlistItem-], .PE-3oq-yIvg-");

        for (Element item : itens) {
            String dragId = item.attr("data-rfd-draggable-id");
            if (dragId.isBlank()) {
                Element handle = item.selectFirst("[data-rfd-drag-handle-draggable-id]");
                if (handle != null) {
                    dragId = handle.attr("data-rfd-drag-handle-draggable-id");
                }
            }

            Element linkNome = item.select("a[href*=/app/]")
                    .stream()
                    .filter(el -> !el.text().isBlank())
                    .findFirst()
                    .orElse(null);

            String nome = (linkNome != null) ? linkNome.text().trim() : "Nome não encontrado";
            String chave = !dragId.isBlank() ? dragId : (linkNome != null ? linkNome.attr("href") : nome);

            int descontoWishlistPct = 0;
            Matcher mDesconto = PADRAO_DESCONTO.matcher(normalizarEspacos(item.text()));
            if (mDesconto.find()) {
                descontoWishlistPct = descontoEmNumero(mDesconto.group());
            }

            destino.putIfAbsent(chave, new JogoWishlistExtraido(chave, nome, descontoWishlistPct));
        }
    }
    public String normalizarUrlWishlistSteam(String urlOuPerfilSteam) {
        if (urlOuPerfilSteam == null || urlOuPerfilSteam.isBlank()) {
            return "";
        }

        String limpo = urlOuPerfilSteam.trim();

        if (limpo.contains("store.steampowered.com/wishlist/")) {
            return limpo.contains("?")
                    ? limpo
                    : limpo.replaceAll("/+$", "") + "/?sort=discount";
        }

        Matcher perfilMatcher = Pattern
                .compile("steamcommunity\\.com/profiles/(\\d+)", Pattern.CASE_INSENSITIVE)
                .matcher(limpo);
        if (perfilMatcher.find()) {
            return "https://store.steampowered.com/wishlist/profiles/" + perfilMatcher.group(1) + "/?sort=discount";
        }

        Matcher idMatcher = Pattern
                .compile("steamcommunity\\.com/id/([^/?#]+)", Pattern.CASE_INSENSITIVE)
                .matcher(limpo);
        if (idMatcher.find()) {
            return "https://store.steampowered.com/wishlist/id/" + idMatcher.group(1) + "/?sort=discount";
        }

        return limpo;
    }
}