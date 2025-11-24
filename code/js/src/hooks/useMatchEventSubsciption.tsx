import { useEffect } from 'react';
import { useSSEEmitter } from '../providers/SSEContext';

// Estes tipos DEVEM corresponder aos eventos que o teu backend envia.
// Baseado nos teus ficheiros 'MatchEvent.ts' e 'LobbyEvent.kt',
// e no que o teu backend envia durante a partida.

// Evento: O jogo começou (vindo do Lobby)
export interface MatchStartedEvent {
    type: 'MatchStarted';
    matchId: string;
}

// Evento: Um jogador jogou o turno (lançou os dados)
// (Este evento deve trazer o novo estado dos dados ou o resultado do turno)
export interface TurnEndedEvent {
    type: 'TurnEnded';
    matchId: number;
    playerId: number;
    // Adiciona aqui os campos que o teu backend envia no TurnResultOutputModel
    // ex: diceFaces: string[], score: number
}

// Evento: Todos os jogadores jogaram, a ronda acabou
export interface RoundEndedEvent {
    type: 'RoundEnded';
    matchId: number;
    winnerId: number;
    // ex: newRoundNumber: number
}

// Evento: O jogo acabou completamente
export interface MatchEndedEvent {
    type: 'MatchEnded';
    matchId: number;
    winnerId: number;
}

// Agrupamento de todos os eventos possíveis durante uma partida
export type MatchEvent =
    | MatchStartedEvent
    | TurnEndedEvent
    | RoundEndedEvent
    | MatchEndedEvent;

// A interface para os callbacks que o componente vai fornecer
type MatchEventHandlers = {
    onMatchStarted?: (data: MatchStartedEvent) => void;
    onTurnEnded?: (data: TurnEndedEvent) => void;
    onRoundEnded?: (data: RoundEndedEvent) => void;
    onMatchEnded?: (data: MatchEndedEvent) => void;
}

export function useMatchEventSubscription(handlers: MatchEventHandlers) {
    const { isSSEConnected, registerHandler, unregisterHandler } = useSSEEmitter();

    // Desestruturar para usar no array de dependências
    const { onMatchStarted, onTurnEnded, onRoundEnded, onMatchEnded } = handlers;

    useEffect(() => {
        if (!isSSEConnected) return;

        // Função router que recebe QUALQUER evento e decide o que fazer
        // O 'data' vem do JSON.parse do SSE
        const eventRouter = (data: any) => {
            console.log("SSE Event received in Match Subscription:", data.type, data);

            switch (data.type) {
                case 'MatchStarted':
                    onMatchStarted?.(data as MatchStartedEvent);
                    break;
                case 'TurnEnded':
                    onTurnEnded?.(data as TurnEndedEvent);
                    break;
                case 'RoundEnded':
                    onRoundEnded?.(data as RoundEndedEvent);
                    break;
                case 'MatchEnded':
                    onMatchEnded?.(data as MatchEndedEvent);
                    break;
                default:
                    // Ignora eventos que não sejam de match (ex: convites)
                    break;
            }
        };

        // Registamos o router para cada tipo de evento que nos interessa.
        // NOTA: O nome da string aqui ('MatchStarted', etc.) tem de ser IGUAL
        // ao campo "type" que vem no JSON do backend.
        if (onMatchStarted) registerHandler('MatchStarted', eventRouter);
        if (onTurnEnded)    registerHandler('TurnEnded', eventRouter);
        if (onRoundEnded)   registerHandler('RoundEnded', eventRouter);
        if (onMatchEnded)   registerHandler('MatchEnded', eventRouter);

        // Função de limpeza (cleanup) quando o componente desmonta
        return () => {
            if (onMatchStarted) unregisterHandler('MatchStarted');
            if (onTurnEnded)    unregisterHandler('TurnEnded');
            if (onRoundEnded)   unregisterHandler('RoundEnded');
            if (onMatchEnded)   unregisterHandler('MatchEnded');
        };

    }, [isSSEConnected, registerHandler, unregisterHandler, onMatchStarted, onTurnEnded, onRoundEnded, onMatchEnded]);
}