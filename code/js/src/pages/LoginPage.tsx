// code/js/src/pages/LoginPage.tsx

import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../providers/AuthenticationProvider';
import { Link } from 'react-router-dom';
import '../styles/LoginPage.css';

export const LoginPage: React.FC = () => {
    // 1. Obter a função de login do contexto de autenticação
    const { login, isLoggedIn } = useAuth();
    const navigate = useNavigate();

    // 2. Estados para o formulário e feedback
    const [name, setName] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    // Se o utilizador já estiver logado, redireciona-o para a Home ou Lobbies
    if (isLoggedIn) {
        navigate('/lobbies', { replace: true });
        return null;
    }

    // 3. Função para lidar com a submissão do formulário
    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setIsLoading(true);

        try {
            // Chama a função login do AuthenticationProvider, que faz a chamada Axios (via Proxy!)
            await login(name, password);

            // Se o login for bem-sucedido, o Provider atualiza o estado isLoggedIn
            // e o if (isLoggedIn) acima irá redirecionar, mas forçamos a navegação
            navigate('/lobbies', { replace: true });

        } catch (err: any) {
            // Tratar erros, por exemplo: 401 Unauthorized do backend
            console.error("Erro de Login:", err);
            // Aqui usamos o texto do erro lançado pelo Provider
            setError(err.message || 'Credenciais inválidas. Tente novamente.');
        } finally {
            setIsLoading(false);
        }
    };

    // 4. Renderização do formulário
    return (
        <div className="login-container"> {/* Usar a classe do CSS */}
            <h1 className="login-header">🎲 Iniciar Sessão</h1>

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
