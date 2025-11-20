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

interface LoginResponse {
    token: string;
    user: {
        id: number;
        name: string;
        balance: number;
    };
}

export const authService = {
    login(credentials: LoginCredentials): Promise<Result<LoginResponse>> {
        return fetchWrapper<LoginResponse>(ApiRoutes.user.login, {
            method: 'POST',
            body: JSON.stringify(credentials),
        }).then(result => {
            if (result.success && result.value.token) {
                localStorage.setItem('authToken', result.value.token);
                localStorage.setItem('userId', result.value.user.id.toString());
                localStorage.setItem('userBalance', result.value.user.balance.toString());
                //localStorage.setItem('userName', result.value.user.name);
            }
            return result;
        });
    },

    register(credentials: RegisterCredentials): Promise<Result<any>> {
        return fetchWrapper(ApiRoutes.user.register, {
            method: 'POST',
            body: JSON.stringify(credentials),
        });
    },
};