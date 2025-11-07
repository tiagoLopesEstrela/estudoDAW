import React, { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../providers/AuthenticationProvider';
import '../styles/LoginPage.css';

export const LoginPage: React.FC = () => {
    const navigate = useNavigate();
    const { login, isLoggedIn } = useAuth();
    const [name, setName] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    useEffect(() => {
        if (isLoggedIn) {
            navigate('/lobbies', { replace: true });
        }
    }, [isLoggedIn, navigate]);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setIsLoading(true);

        try {
            await login(name, password);
        } catch (err: any) {
            console.error("Erro de Login:", err);
            const message = err.response?.data?.detail || 'Erro no login.';
            setError(message);
        } finally {
            setIsLoading(false);
        }
    };
    if (isLoggedIn) {
        return null;
    }

    return (
        <div className="login-container"> {/* Usar a classe do CSS */}
            <h1 className="login-header">Iniciar Sessão</h1>

            <form onSubmit={handleSubmit}>

                <div className="form-group">
                    <label htmlFor="name">Nome de Utilizador</label>
                    <input
                        id="name"
                        type="text"
                        value={name}
                        onChange={(e) => setName(e.target.value)}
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

                {/* Mensagem de Erro */}
                {error && <p className="error-message">{error}</p>}

                <button type="submit" disabled={isLoading} className="login-button">
                    {isLoading ? 'A ligar...' : 'Entrar'}
                </button>
            </form>

            <p className="login-footer">
                Novo por aqui?
                <Link to="/register" style={{marginLeft: '5px'}}>Pedir Registo (Cód. Convite)</Link>
            </p>
        </div>
    );
};
