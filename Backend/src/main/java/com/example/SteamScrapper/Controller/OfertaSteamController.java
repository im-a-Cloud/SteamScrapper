package com.example.SteamScrapper.Controller;

import com.example.SteamScrapper.Model.DTO.AnalisePrecoSteam;
import com.example.SteamScrapper.Model.Entities.Jogo;
import com.example.SteamScrapper.Model.Entities.Usuario;
import com.example.SteamScrapper.Service.EmailService;
import com.example.SteamScrapper.Service.OfertaSteamService;
import com.example.SteamScrapper.Service.OfertaSteamService.ResultadoAnaliseJogo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ofertas")
@CrossOrigin(origins = "http://localhost:4200")
public class OfertaSteamController {


    private final OfertaSteamService ofertaSteamService;

    private final EmailService emailService;

    public OfertaSteamController(OfertaSteamService ofertaSteamService, EmailService emailService) {
        this.ofertaSteamService = ofertaSteamService;
        this.emailService = emailService;
    }

    @GetMapping("/wishlist")
    public ResponseEntity<List<ResultadoAnaliseJogo>> analisarWishlist(
            @RequestParam String url
    ) {
        List<ResultadoAnaliseJogo> resultados = ofertaSteamService.analisarWishlistSteam(url);
        return ResponseEntity.ok(resultados);
    }

    @PostMapping("/analisar-urls")
    public ResponseEntity<List<AnalisePrecoSteam>> analisarUrls(
            @RequestBody List<String> urls
    ) {
        List<AnalisePrecoSteam> resultados = ofertaSteamService.analisarUrlsIsThereAnyDeal(urls);
        return ResponseEntity.ok(resultados);
    }
    @PostMapping("/enviar-email")
    public ResponseEntity<?> enviarEmailOfertas(@RequestBody List<Jogo> jogos) {
        if (jogos == null || jogos.isEmpty()) {
            return ResponseEntity.badRequest().body("Lista de jogos vazia");
        }

        // Usuário fake só para teste — em produção, busque do banco
        Usuario usuario = new Usuario();
        usuario.setEmailUsuario("destinatario@exemplo.com");
        usuario.setNotificacoesEmail(true);

        // 👇 AQUI entra o StringBuilder — no lugar do loop de envio
        StringBuilder corpo = new StringBuilder("<h1>Ofertas</h1><ul>");
        for (Jogo jogo : jogos) {
            corpo.append("<li>")
                    .append(jogo.getNome())
                    .append(" — R$ ").append(jogo.getPrecoAtual())
                        .append(" (Tempo restante ").append(jogo.getDuracaoPromo()).append(")")
                    .append(" — <a href=\"").append(jogo.getUrlJogoSteam()).append("\">Link na loja</a>")
                    .append("</li>");
        }
        corpo.append("</ul>");
        boolean ok = emailService.enviarNotificacaoEmail(
                usuario, "Ofertas do dia", corpo.toString());
        corpo.append("</ul>");

        return ResponseEntity.ok(Map.of(
                "total", jogos.size(),
                "enviado", ok
        ));
    }
}