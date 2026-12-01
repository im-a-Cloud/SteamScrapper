export type Jogo = {
  nome: string;
  urlOferta: string;
  urlJogoSteam: string;
  menorPrecoHistorico: number | null;
  descontoAtual: number;
  precoAtual: number | null;
  precoCheioAtual: number | null;
  reajustePreco: boolean;
  diagnostico: string;
  duracaoPromo: string | null;
};

export interface AnalisePrecoSteamResponse {
  urlOferta: string;
  precoAtual: number | null;
  precoCheioAtual: number | null;
  descontoAtualPct: number;
  menorPrecoHistorico: number | null;
  descontoHistoricoPct: number;
  descontoHistoricoEstimado: boolean;
  houveReajusteForte: boolean;
  observacao: string;
  duracaoPromo: string | null;
}

export interface ResultadoAnaliseJogoResponse {
  nomeJogo: string;
  urlIsThereAnyDeal: string;
  analise: AnalisePrecoSteamResponse;
}
