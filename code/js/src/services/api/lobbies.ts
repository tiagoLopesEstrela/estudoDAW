import {fetchWrapper} from "./utils.ts";
import {ApiRoutes} from "./requestUri.ts";

export interface CreateLobbyCredentials {
    name: string;
    isPublic: boolean;
    rounds: number;
    expectedPlayers: number;
    ante: number;
    timeout: number;
}

export const lobbyService = {
    createLobby(credentials: CreateLobbyCredentials): Promise<any> {
        return fetchWrapper(ApiRoutes.lobby.create, {
            method: 'POST',
            body:  JSON.stringify(credentials)
        });
    },

    getAllLobbies(): Promise<any> {
        return fetchWrapper(ApiRoutes.lobby.getAll, {
            method: 'GET'
        });
    },

}