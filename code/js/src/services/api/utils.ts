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
        console.log('fetchWrapper', document.cookie);
        const response = await fetch(url, {
            headers: {
                'Content-Type': 'application/json',
                ...options.headers,
            },
            ...options,
        });

        if (!response.ok) {
            console.log('fetchWrapper', response.status);
            console.log('Response headers:', response.headers);
            let errorData: any = null;
            try {
                errorData = await response.json();
            } catch {
                // fallback se o corpo não for JSON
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
