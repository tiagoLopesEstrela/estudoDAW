import React, { createContext, useContext, useState, useEffect } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';

interface UserProfile {
    name: string;
    balance: number;
}

interface AuthContextType {
    isLoggedIn: boolean;
    token: string | null;
    user: UserProfile | null;
    login: (name: string, password: string) => Promise<void>;
    logout: () => void;
}

const TOKEN_STORAGE_KEY = 'auth_token';
const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error('useAuth deve ser usado dentro de um AuthenticationProvider');
    }
    return context;
};

export const AuthenticationProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
    const [isLoggedIn, setIsLoggedIn] = useState<boolean>(false);
    const [token, setToken] = useState<string | null>(null);
    const [user, setUser] = useState<UserProfile | null>(null);
    const navigate = useNavigate();

    useEffect(() => {
        const storedToken = localStorage.getItem(TOKEN_STORAGE_KEY);
        if (storedToken) {
            setToken(storedToken);
            setIsLoggedIn(true);
            axios.defaults.headers.common['Authorization'] = `Bearer ${storedToken}`;

            // TODO: Aqui é onde deves fazer a chamada fetchUserProfile(storedToken)
            setUser({ name: 'Loading...', balance: 0 });
        }
    }, []);

    const login = async (name: string, password: string): Promise<void> => {
        const LOGIN_URL = '/api/users/login';
        try {
            const response = await axios.post(LOGIN_URL, { name, password });

            const newToken = response.data.token;

            localStorage.setItem(TOKEN_STORAGE_KEY, newToken);
            setToken(newToken);
            setIsLoggedIn(true);

            setUser({ name: response.data.name || name, balance: response.data.balance || 100 });

            axios.defaults.headers.common['Authorization'] = `Bearer ${newToken}`;

        } catch (error) {
            console.error('Login falhou:', error);
            throw new Error('Nome de utilizador ou palavra-passe inválidos.');
        }
    };

    const logout = () => {
        localStorage.removeItem(TOKEN_STORAGE_KEY);
        setToken(null);
        setIsLoggedIn(false);
        setUser(null);
        delete axios.defaults.headers.common['Authorization'];
        navigate('/login');
    };

    const value = { isLoggedIn, token, user, login, logout };

    return (
        <AuthContext.Provider value={value}>
            {children}
        </AuthContext.Provider>
    );
};