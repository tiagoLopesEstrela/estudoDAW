import React from 'react';

export const LobbyCreationPage: React.FC = () => {
    return (
        <div style={{ padding: '20px' }}>
            <h1>Criar Novo Lobby</h1>
            <p>Configure a sua partida:</p>

            <form>
                {/* Campos: Nome, Descrição, Nº de Jogadores, Nº de Rounds */}
                <p>Formulário de Configuração do Jogo.</p>
                <button type="submit">Criar</button>
            </form>
        </div>
    );
};