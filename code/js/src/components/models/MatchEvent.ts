export interface PlayerJoinedEvent {
    type: 'PlayerJoined';
    userId: number;
    name: string;
}

export interface PlayerLeftEvent {
    type: 'PlayerLeft';
    userId: number;
    name: string;
}

export interface LobbyClosedEvent {
    type: 'LobbyClosed';
}

export interface MatchStartedEvent {
    type: 'MatchStarted';
    matchId: string;
}

export type MatchEvent =
    | PlayerJoinedEvent
    | PlayerLeftEvent
    | LobbyClosedEvent
    | MatchStartedEvent;