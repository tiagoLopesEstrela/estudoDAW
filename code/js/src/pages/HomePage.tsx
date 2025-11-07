import React from 'react';

export const HomePage: React.FC = () => {
    return (
        <div style={{ padding: '20px', textAlign: 'center' }}>
            <h1>Bem-vindo(a) ao Poker Dice Online</h1>
            <p>O seu centro para criar e participar em partidas de Poker Dice.</p>

            <div style={{ marginTop: '30px' }}>
                <h2>Comece já!</h2>
                <p>Para jogar, <a href="/login">inicie sessão</a> ou <a href="/register">registe-se</a> com um código de convite.</p>
                <p>Veja os <a href="/lobbies">Lobbies disponíveis</a> (requer autenticação para entrar).</p>
            </div>
        </div>
    );
};