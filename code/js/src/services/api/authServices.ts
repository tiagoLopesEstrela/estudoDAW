import { fetchWrapper, type Result } from './utils';
import { ApiRoutes } from "./requestUri";
interface LoginCredentials {
    name: string;
    password: string;
}

interface RegisterCredentials {
    name: string;
    password: string;
    inviteCode: string | null;
}

export const authService = {
    login(credentials: LoginCredentials): Promise<Result<any>> {
        return fetchWrapper(ApiRoutes.user.login, {
            method: 'POST',
            body: JSON.stringify(credentials),
        });
    },

    register(credentials: RegisterCredentials): Promise<Result<any>> {
        return fetchWrapper(ApiRoutes.user.register, {
            method: 'POST',
            body: JSON.stringify(credentials),
        });
    },
};