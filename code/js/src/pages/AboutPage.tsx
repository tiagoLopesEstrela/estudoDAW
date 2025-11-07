import React from 'react';
// Importa o componente Navbar para que o AppLayout funcione

// CRUCIAL: Usar 'export const'
export const AboutPage: React.FC = () => {
    return (
        <div style={{ padding: '20px' }}>
            <h1>Sobre o Jogo e Autores</h1>
            <p>Informação sobre a Regra do Jogo e quem fez o projeto.</p>
        </div>
    );
};