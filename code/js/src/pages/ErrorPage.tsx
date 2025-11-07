import React from 'react';

export const ErrorPage: React.FC = () => {
    return (
        <div style={{ textAlign: 'center', marginTop: '100px' }}>
            <h1>🛑 Erro</h1>
            <h2>Ocorreu um erro, ou a página não foi encontrada (404)</h2>
            <p>A rota que tentou aceder não existe.</p>
            <a href="/">Voltar à Home</a>
        </div>
    );
};