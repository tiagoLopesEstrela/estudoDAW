import React, { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
// Importa o useAuth para aceder à função logout()
import { useAuth } from '../providers/AuthenticationProvider';

export const LogoutPage: React.FC = () => {
    const { logout } = useAuth();
    const navigate = useNavigate();

    // O useEffect garante que esta lógica corre APENAS uma vez, quando o componente é montado.
    useEffect(() => {
        // 1. Chamar a função de logout do Provider
        logout();

        // 2. Redirecionar para a página de Login (o logout() no Provider já faz isto, mas reforçamos)
        // Usamos setTimeout para dar tempo ao React de limpar o estado antes de navegar.
        const timer = setTimeout(() => {
            navigate('/login', { replace: true });
        }, 50);

        // Cleanup: Limpa o timer se o componente for desmontado antes do tempo
        return () => clearTimeout(timer);

    }, [logout, navigate]);

    return (
        <div style={{ textAlign: 'center', marginTop: '50px' }}>
            <h1>A Terminar Sessão...</h1>
            <p>A limpar o seu token de autenticação.</p>
        </div>
    );
};