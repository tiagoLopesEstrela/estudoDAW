import React from 'react';
import { Outlet } from 'react-router-dom';
// O componente Navbar ainda precisa de ser criado no passo 2
import { Navbar } from './NavBar.tsx';

export const AppLayout: React.FC = () => {
    return (
        <div>
            {/* O Menu de Navegação é visível em todas as páginas */}
            <Navbar />

            {/* O Outlet renderiza a página correspondente à rota ativa (/login, /lobbies, etc.) */}
            <main style={{ padding: '20px' }}>
                <Outlet />
            </main>
        </div>
    );
};