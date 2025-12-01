import { useEffect } from 'react';
import { useSSEEmitter } from '../providers/SSEContext';

export interface MatchStartedEvent {
    type: 'MatchStarted';
    matchId: string;
}

export interface TurnEndedEvent {
    type: 'TurnEnded';
    matchId: number;
    playerId: number;
}

export interface RoundEndedEvent {
    type: 'RoundEnded';
    matchId: number;
    winnerId: number;
}

export interface MatchEndedEvent {
    type: 'MatchEnded';
    matchId: number;
    winnerId: number;
}

export type MatchEvent =
    | MatchStartedEvent
    | TurnEndedEvent
    | RoundEndedEvent
    | MatchEndedEvent;

type MatchEventHandlers = {
    onMatchStarted?: (data: MatchStartedEvent) => void;
    onTurnEnded?: (data: TurnEndedEvent) => void;
    onRoundEnded?: (data: RoundEndedEvent) => void;
    onMatchEnded?: (data: MatchEndedEvent) => void;
}

export function useMatchEventSubscription(handlers: MatchEventHandlers) {
    const { isSSEConnected, registerHandler, unregisterHandler } = useSSEEmitter();

    const { onMatchStarted, onTurnEnded, onRoundEnded, onMatchEnded } = handlers;

    useEffect(() => {
        if (!isSSEConnected) return;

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
                    break;
            }
        };

        if (onMatchStarted) registerHandler('MatchStarted', eventRouter);
        if (onTurnEnded)    registerHandler('TurnEnded', eventRouter);
        if (onRoundEnded)   registerHandler('RoundEnded', eventRouter);
        if (onMatchEnded)   registerHandler('MatchEnded', eventRouter);

        return () => {
            if (onMatchStarted) unregisterHandler('MatchStarted');
            if (onTurnEnded)    unregisterHandler('TurnEnded');
            if (onRoundEnded)   unregisterHandler('RoundEnded');
            if (onMatchEnded)   unregisterHandler('MatchEnded');
        };

    }, [isSSEConnected, registerHandler, unregisterHandler, onMatchStarted, onTurnEnded, onRoundEnded, onMatchEnded]);
}