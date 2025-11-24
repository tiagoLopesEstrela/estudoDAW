import { fetchWrapper, type Result } from './utils';
import { ApiRoutes } from './requestUri';

export interface MatchState {
    matchId: number;
    lobbyId: number;
    currentRound: number; // 1 a totalRounds
    totalRounds: number;
    status: 'NOT_STARTED' | 'ON_GOING' | 'FINISHED';
    currentPlayerId: number;
    players: MatchPlayer[];
}

export interface MatchPlayer {
    id: number;
    name: string;
    score: number;
}

export const matchService = {
    getMatchState(matchId: number): Promise<Result<MatchState>> {
        return fetchWrapper(ApiRoutes.match.getState(matchId), {
            method: 'GET',
        });
    },

    playTurn(matchId: number, roundNumber: number, heldDiceIndices: number[]): Promise<Result<any>> {
        return fetchWrapper(ApiRoutes.match.play(matchId, roundNumber), {
            method: 'PUT',
            body: JSON.stringify({ heldDiceIndices }),
        });
    },

    startRound(matchId: number): Promise<Result<any>> {
        return fetchWrapper(ApiRoutes.match.startRound(matchId), {
            method: 'POST'
        });
    }
};