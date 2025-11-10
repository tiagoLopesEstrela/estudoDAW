import { useEffect } from 'react';
import {useSSEEmitter} from "../providers/SSEContext.tsx";
import type {
    MatchEvent,
    MatchStartedEvent,
    PlayerJoinedEvent,
    PlayerLeftEvent
} from "../components/models/MatchEvent.ts";

type LobbyEventHandlers = {
    onPlayerJoined?: (data: PlayerJoinedEvent) => void;
    onPlayerLeft?: (data: PlayerLeftEvent) => void;
    onLobbyClosed?: () => void;
    onMatchStarted?: (data: MatchStartedEvent) => void;
}

export function useLobbyEvent(handlers: LobbyEventHandlers) {
    const { isSSEConnected, registerHandler, unregisterHandler } = useSSEEmitter();

    const { onPlayerJoined, onPlayerLeft, onLobbyClosed, onMatchStarted } = handlers;

    useEffect(() => {
        if (!isSSEConnected) return;

        const eventRouter = (data: MatchEvent) => {
            switch (data.type) {
                case 'PlayerJoined':
                    onPlayerJoined?.(data);
                    break;
                case 'PlayerLeft':
                    onPlayerLeft?.(data);
                    break;
                case 'LobbyClosed':
                    onLobbyClosed?.();
                    break;
                case 'MatchStarted':
                    onMatchStarted?.(data);
                    break;
                default:
                    break;
            }
        };

        registerHandler('PlayerJoined', eventRouter);
        registerHandler('PlayerLeft', eventRouter);
        registerHandler('LobbyClosed', eventRouter);
        registerHandler('MatchStarted', eventRouter);

        return () => {
            unregisterHandler('PlayerJoined');
            unregisterHandler('PlayerLeft');
            unregisterHandler('LobbyClosed');
            unregisterHandler('MatchStarted');
        };

    }, [isSSEConnected, registerHandler, unregisterHandler,
        onPlayerJoined, onPlayerLeft,
        onLobbyClosed, onMatchStarted
    ]);
}