// code/js/src/pages/RegisterPage.tsx (Já com a lógica)
import React, { useState } from 'react';
import { useNavigate, useParams, Link } from 'react-router-dom';
import axios from 'axios';
import { useAuth } from '../providers/AuthenticationProvider';
// Assumindo que criaste este ficheiro:
import '../styles/LoginPage.css';

export const RegisterPage: React.FC = () => {
    const navigate = useNavigate();
    const { isLoggedIn } = useAuth();
    const { inviteCode: urlInviteCode } = useParams<{ inviteCode?: string }>();

    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [inviteCode, setInviteCode] = useState(urlInviteCode || '');
    const [error, setError] = useState<string | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    if (isLoggedIn) {
        navigate('/lobbies', { replace: true });
        return null;
    }

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setIsLoading(true);

        const REGISTER_URL = '/api/users';

        try {
            await axios.post(REGISTER_URL, {
                username,
                password,
                inviteCode
            });

            alert('Registo efetuado com sucesso! Por favor, inicie sessão.');
            navigate('/login', { replace: true });

        } catch (err: any) {
            console.error("Erro de Registo:", err);
            const message = err.response?.data?.detail || 'Erro no registo. Verifique o código de convite e a palavra-passe.';
            setError(message);
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="login-container">
            <h1 className="login-header">📝 Registo (Por Convite)</h1>

            <form onSubmit={handleSubmit}>

                <div className="form-group">
                    <label htmlFor="username">Nome de Utilizador</label>
                    <input
                        id="username"
                        type="text"
                        value={username}
                        onChange={(e) => setUsername(e.target.value)}
                        disabled={isLoading}
                        required
                        className="form-input"
                    />
                </div>

                <div className="form-group">
                    <label htmlFor="password">Palavra-Passe</label>
                    <input
                        id="password"
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        disabled={isLoading}
                        required
                        className="form-input"
                    />
                </div>

                <div className="form-group">
                    <label htmlFor="inviteCode">Código de Convite</label>
                    <input
                        id="inviteCode"
                        type="text"
                        value={inviteCode}
                        onChange={(e) => setInviteCode(e.target.value)}
                        disabled={isLoading}
                        required
                        className="form-input"
                    />
                </div>

                {error && <p className="error-message">{error}</p>}

                <button type="submit" disabled={isLoading} className="login-button">
                    {isLoading ? 'A registar...' : 'Registar Conta'}
                </button>
            </form>

            <p className="login-footer">
                Já tem conta?
                <Link to="/login" style={{marginLeft: '5px'}}> Inicie sessão aqui</Link>
            </p>
        </div>
    );
};