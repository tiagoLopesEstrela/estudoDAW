import { useEffect } from 'react';
import { useSSEEmitter } from '../providers/SSEContext';
import type { PlayerJoinedEvent, PlayerLeftEvent, MatchStartedEvent } from '../components/models/MatchEvent';

type LobbyEventHandlers = {
    onPlayerJoined?: (data: PlayerJoinedEvent) => void;
    onPlayerLeft?: (data: PlayerLeftEvent) => void;
    onLobbyClosed?: () => void;
    onMatchStarted?: (data: MatchStartedEvent) => void;
}

export function useLobbyEventSubscription(handlers: LobbyEventHandlers) {
    const { isSSEConnected, registerHandler, unregisterHandler } = useSSEEmitter();

    const { onPlayerJoined, onPlayerLeft, onLobbyClosed, onMatchStarted } = handlers;

    useEffect(() => {
        if (!isSSEConnected) return;

        // We define a router function that handles the generic LobbyEvent
        const eventRouter = (data: any) => {
            // We cast data to LobbyEvent inside the switch or assume it based on type
            switch (data.type) {
                case 'PlayerJoined':
                    onPlayerJoined?.(data as PlayerJoinedEvent);
                    break;
                case 'PlayerLeft':
                    onPlayerLeft?.(data as PlayerLeftEvent);
                    break;
                case 'LobbyClosed':
                    onLobbyClosed?.();
                    break;
                case 'MatchStarted':
                    onMatchStarted?.(data as MatchStartedEvent);
                    break;
                default:
                    break;
            }
        };

        // Register the handlers.
        // Ideally, your SSEEmitterProvider should handle the "type" mapping.
        // Assuming registerHandler takes (eventType, callback)
        if (onPlayerJoined) registerHandler('PlayerJoined', eventRouter);
        if (onPlayerLeft)   registerHandler('PlayerLeft', eventRouter);
        if (onLobbyClosed)  registerHandler('LobbyClosed', eventRouter);
        if (onMatchStarted) registerHandler('MatchStarted', eventRouter);

        return () => {
            if (onPlayerJoined) unregisterHandler('PlayerJoined');
            if (onPlayerLeft)   unregisterHandler('PlayerLeft');
            if (onLobbyClosed)  unregisterHandler('LobbyClosed');
            if (onMatchStarted) unregisterHandler('MatchStarted');
        };

    }, [isSSEConnected, registerHandler, unregisterHandler,
        onPlayerJoined, onPlayerLeft,
        onLobbyClosed, onMatchStarted
    ]);
}