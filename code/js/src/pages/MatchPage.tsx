import React from 'react';
import { useParams } from 'react-router-dom';

export const MatchPage: React.FC = () => {
    const { matchId } = useParams();

    return (
        <div style={{ padding: '20px' }}>
            <h1>Partida em Curso: {matchId || 'A Carregar...'}</h1>

            <h2>Ronda Atual: 1</h2>
            <h3>É a tua vez!</h3>

            {/* TODO: Lógica para rolar dados, selecionar dados a manter e re-rolar */}
            <p>Interface do Jogo (Dados, Botões de Rolar/Manter, Tabela de Pontuação).</p>
        </div>
    );
};