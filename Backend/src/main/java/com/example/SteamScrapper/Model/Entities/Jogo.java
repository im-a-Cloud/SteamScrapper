package com.example.SteamScrapper.Model.Entities;

import jakarta.persistence.Entity;
import lombok.*;

@Entity
@ToString
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class Jogo extends AbstractModel{
    private String nome;
    private String precoAtual;
    private String duracaoPromo;
    private String urlJogoSteam;
}
