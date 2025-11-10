import React, { createContext, useContext, useState } from 'react';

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

    const clearName = () => {
        setName(undefined);
        localStorage.removeItem('name');
    };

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

export function useAuthentication(): [string | undefined, (username: string) => void, () => void] {
    const state = useContext(AuthenticationContext);

    return [
        state.name,
        (name: string) => {
            state.setName(name);
        },
        state.clearName,
    ];
}
