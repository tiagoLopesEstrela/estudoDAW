import React, { useEffect } from 'react';
import { useNavigate } from 'react-router-dom'; // Agora SÓ o LogoutPage usa este Hook
import { useAuth } from '../providers/AuthenticationProvider';

export const LogoutPage: React.FC = () => {
    const { logout } = useAuth();
    const navigate = useNavigate();

    useEffect(() => {
        // 1. Chamar a função de logout do Provider (limpa o token)
        logout();

        // 2. O LogoutPage é o ÚNICO responsável por redirecionar após a limpeza
        navigate('/login', { replace: true });

    }, [logout, navigate]);

    return (
        <div style={{ textAlign: 'center', marginTop: '50px' }}>
            <h1>A Terminar Sessão...</h1>
        </div>
    );
};