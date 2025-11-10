import React from 'react';
import { useParams } from 'react-router-dom';

export const LobbyDetailPage: React.FC = () => {
    const { lobbyId } = useParams();

    return (
        <div style={{ padding: '20px' }}>
            <h1>Lobby: {lobbyId || 'A Carregar...'}</h1>
            <p>À espera que a partida comece (jogadores à espera).</p>

            {/* TODO: Lógica para fazer poll à API /api/lobbies/{lobbyId} */}
            <h2>Jogadores:</h2>
            <ul>
                <li>Host (Tu)</li>
                <li>Jogador 2</li>
            </ul>

            {/* Botão para iniciar o match (se for o host) */}
            {/* Botão para sair do lobby */}
        </div>
    );
};