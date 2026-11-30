package com.example.SteamScrapper.Controller;

import com.example.SteamScrapper.Model.DTO.AnalisePrecoSteam;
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

@RestController
@RequestMapping("/api/ofertas")
@CrossOrigin(origins = "http://localhost:4200")
public class OfertaSteamController {

    private final OfertaSteamService ofertaSteamService;

    public OfertaSteamController(OfertaSteamService ofertaSteamService) {
        this.ofertaSteamService = ofertaSteamService;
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
}