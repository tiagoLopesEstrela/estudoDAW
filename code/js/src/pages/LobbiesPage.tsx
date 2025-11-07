import React from 'react';

export const LobbiesPage: React.FC = () => {
    return (
        <div style={{ padding: '20px' }}>
            <h1>🎲 Lobbies Disponíveis</h1>
            <p>Lista de partidas à espera de jogadores. Clique num lobby para entrar.</p>
            <a href="/lobbies/create">Criar Novo Lobby</a>

            {/* TODO: Lógica para chamar a API de /api/lobbies e mostrar a lista */}
        </div>
    );
};