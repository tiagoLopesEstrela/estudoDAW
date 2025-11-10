
const BASE_API_URL = 'http://localhost:8080/api';

export const ApiRoutes = {

    user: {
        profile: `${BASE_API_URL}/user/me`,
        register: `${BASE_API_URL}/register`,
        login: `${BASE_API_URL}/login`,
        logout: `${BASE_API_URL}/user/logout`,
        getById: (userId: number | string) => `${BASE_API_URL}/user/${userId}`,
        getByName: (name: string) => `${BASE_API_URL}/users/${name}`,
        invite: `${BASE_API_URL}/user/invite`,
        tokenRefresh: `${BASE_API_URL}/token/refresh`,
        listen: `${BASE_API_URL}/users/listen`,
    },

    /**
     * Rotas para gerir Lobbies (salas de espera).
     *
     */
    lobby: {
        getAll: `${BASE_API_URL}/lobbies`,
        create: `${BASE_API_URL}/lobbies`,
        getById: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}`,
        join: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}/join`,
        leave: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}/leave`,
        start: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}/start`,
        delete: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}/delete`,
        listen: (lobbyId: number | string) => `${BASE_API_URL}/lobbies/${lobbyId}/listen`,
    },

    /**
     * Rotas para interagir com uma Partida (Match) a decorrer.
     *
     */
    match: {
        startRound: (matchId: number | string) => `${BASE_API_URL}/matches/${matchId}/rounds`,
        play: (matchId: number | string, roundNumber: number | string) => `${BASE_API_URL}/matches/${matchId}/rounds/${roundNumber}/play`,
        endTurn: (matchId: number | string, roundNumber: number | string) => `${BASE_API_URL}/matches/${matchId}/rounds/${roundNumber}/end-turn`,
        endRound: (matchId: number | string, roundNumber: number | string) => `${BASE_API_URL}/matches/${matchId}/rounds/${roundNumber}/end`,
        getState: (matchId: number | string) => `${BASE_API_URL}/matches/${matchId}/state`,
    }
};