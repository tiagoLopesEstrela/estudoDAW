
// 1. Importar o seu fetchWrapper e os tipos
import { fetchWrapper, isOk,} from './utils';

// 2. Definir a "forma" da resposta da API em caso de sucesso
interface LoginResponse {
    token: string;
    name: string;
    balance: number;
}

const LOGIN_URL = '/api/login';

/**
 * Esta função chama a API de login usando o seu fetchWrapper.
 */
export async function loginApi(name: string, password: string): Promise<LoginResponse> {

    // 3. Preparar as opções para o 'fetch' (método POST e o body)
    const options: RequestInit = {
        method: 'POST',
        body: JSON.stringify({
            name: name, // (Verifique se o seu backend espera "name" ou "username")
            password: password
        })
    };

    // 4. Chamar o seu wrapper
    const result = await fetchWrapper<LoginResponse>(LOGIN_URL, options);

    // 5. Verificar o resultado
    if (isOk(result)) {

        return result.value;
    } else {

        throw new Error(result.error);
    }
}