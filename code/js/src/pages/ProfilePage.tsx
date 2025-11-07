import React from 'react';

export const ProfilePage: React.FC = () => {
    return (
        <div style={{ padding: '20px' }}>
            <h1>👤 Perfil do Jogador</h1>

            {/* TODO: Usar o 'user' do useAuth() para mostrar as informações */}
            <p>Nome de Utilizador: [Nome]</p>
            <p>Saldo Atual: [X moedas]</p>

            <h2>Estatísticas</h2>
            <ul>
                <li>Partidas Ganhas: N</li>
                <li>Melhor Mão: Five of a Kind</li>
            </ul>
        </div>
    );
};