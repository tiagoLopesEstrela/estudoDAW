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

export type LobbyEvent =
    | PlayerJoinedEvent
    | PlayerLeftEvent
    | LobbyClosedEvent
    | MatchStartedEvent;

export type MatchEvent =
    | TurnEndedEvent
    | RoundEndedEvent
    | MatchEndedEvent
    | MatchStartedEvent;