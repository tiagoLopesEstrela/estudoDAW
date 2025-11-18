export type Result<T> =
    | { success: true; value: T }
    | { success: false; error: string };

export const isOk = <T>(result: Result<T>): result is { success: true; value: T } => result.success;

function extractErrorMessage(err: unknown): string {
    if (err instanceof Error) return err.message;
    if (typeof err === 'string') return err;
    try {
        return JSON.stringify(err);
    } catch {
        return 'Unknown error';
    }
}

export async function fetchWrapper<T>(
    url: string,
    options: RequestInit = {}
): Promise<Result<T>> {
    try {
        const token = localStorage.getItem('authToken');

        const headers: Record<string, string> = {
            'Content-Type': 'application/json',
        };

        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const response = await fetch(url, {
            headers: {
                ...headers,
                ...options.headers,
            },
            credentials: 'include',
            ...options,
        });

        if (!response.ok) {
            console.log('fetchWrapper', response.status);
            let errorData: any = null;
            try {
                errorData = await response.json();
            } catch {
            }
            const msg =
                errorData?.detail ||
                errorData?.title ||
                errorData?.message ||
                (errorData ? JSON.stringify(errorData) : `Request failed with status ${response.status}`);
            return { success: false, error: msg };
        }

        if (response.status === 204) {
            return { success: true, value: undefined as T };
        }

        const data = await response.json();
        return { success: true, value: data as T };
    } catch (error) {
        return { success: false, error: extractErrorMessage(error) };
    }
}