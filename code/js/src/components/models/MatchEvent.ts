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

// Events for the Match itself (Turn, Round, Game End)
export interface TurnEndedEvent {
    type: 'TurnEnded';
    matchId: number;
    playerId: number;
    // Add specific fields if needed, e.g., diceFaces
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

// Union type for Lobby-related events
export type LobbyEvent =
    | PlayerJoinedEvent
    | PlayerLeftEvent
    | LobbyClosedEvent
    | MatchStartedEvent;

// Union type for Match-related events
export type MatchEvent =
    | TurnEndedEvent
    | RoundEndedEvent
    | MatchEndedEvent
    | MatchStartedEvent; // Sometimes useful to have here too