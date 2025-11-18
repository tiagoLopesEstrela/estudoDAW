import React, { createContext, useContext, useState, useEffect } from 'react';
import { useSSEEmitter } from './SSEContext'; // Importe o hook do SSE

interface AuthContextType {
    name: string | undefined;
    setName: (newName: string) => void;
    clearName: () => void;
}

const AuthenticationContext = createContext<AuthContextType>({
    name: undefined,
    setName: () => {},
    clearName: () => {},
});

export function AuthenticationProvider({ children }: { children: React.ReactNode }) {
    const [name, setName] = useState<string | undefined>(() =>
        localStorage.getItem('name') || undefined
    );

    // ⬇️ PEGUE O HOOK DO SSE AQUI
    const { connectSSE, disconnectSSE} = useSSEEmitter();

    const clearName = () => {
        setName(undefined);
        localStorage.removeItem('name');
    };

    // ⬇️ EFFECT PARA GERENCIAR CONEXÃO SSE BASEADO NA AUTENTICAÇÃO
    useEffect(() => {
        if (name) {
            // User fez login - conectar SSE
            console.log('🔐 User authenticated, connecting SSE...');
            connectSSE().catch(error => {
                console.warn('⚠️ SSE connection failed:', error);
                // Não bloqueia o login se SSE falhar
            });
        } else {
            // User fez logout - desconectar SSE
            console.log('🚪 User logged out, disconnecting SSE...');
            disconnectSSE();
        }
    }, [name, connectSSE, disconnectSSE]);

    const value: AuthContextType = {
        name: name,
        setName: (newName: string) => {
            localStorage.setItem('name', newName);
            setName(newName);
        },
        clearName,
    };

    return (
        <AuthenticationContext.Provider value={value}>
            {children}
        </AuthenticationContext.Provider>
    );
}

export function useAuthentication() {
    const state = useContext(AuthenticationContext);

    return [
        state.name,
        (name: string) => {
            state.setName(name);
        },
        state.clearName,
    ] as const;
}