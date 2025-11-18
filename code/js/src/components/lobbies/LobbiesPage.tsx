import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuthentication } from '../../providers/AuthenticationProvider';
import { NavBarBase, AuthenticationNavBar } from '../layout/NavBar';
import { fetchWrapper } from '../../services/api/utils';

interface Lobby {
    id: number;
    name: string;
    hostUsername: string;
    currentPlayerCount: number;
    expectedPlayers: number;
    state: string;
}

interface LobbyDetail {
    id: number;
    players: Array<{
        id: number;
        name: string;
    }>;
}

export const LobbiesPage: React.FC = () => {
    const [user] = useAuthentication();
    const [lobbies, setLobbies] = useState<Lobby[]>([]);
    const [userLobbies, setUserLobbies] = useState<number[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchData = async () => {
            try {
                setLoading(true);

                const lobbiesResult = await fetchWrapper<any>('/api/lobbies');
                if (lobbiesResult.success && lobbiesResult.value && Array.isArray(lobbiesResult.value.lobbies)) {
                    const lobbiesData = lobbiesResult.value.lobbies;
                    setLobbies(lobbiesData);

                    const userLobbyIds: number[] = [];

                    for (const lobby of lobbiesData) {
                        try {
                            const lobbyDetailResult = await fetchWrapper<LobbyDetail>(`/api/lobbies/${lobby.id}`);
                            if (lobbyDetailResult.success) {
                                const userInLobby = lobbyDetailResult.value.players.some(player => player.name === user);
                                if (userInLobby) {
                                    userLobbyIds.push(lobby.id);
                                }
                            }
                        } catch (err) {
                            console.log(`Erro ao verificar lobby ${lobby.id}`);
                        }
                    }

                    setUserLobbies(userLobbyIds);
                } else {
                    setError('Erro ao carregar lobbies');
                }

            } catch (err) {
                setError('Erro ao carregar dados');
            } finally {
                setLoading(false);
            }
        };

        if (user) {
            fetchData();
        }
    }, [user]);

    const handleJoinLobby = async (lobbyId: number) => {
        try {
            const result = await fetchWrapper(`/api/lobbies/${lobbyId}/join`, {
                method: 'POST'
            });

            if (result.success) {
                setUserLobbies(prev => [...prev, lobbyId]);
                window.location.href = `/lobby/${lobbyId}`;
            } else {
                setError(result.error);
            }
        } catch (err) {
            setError('Erro ao entrar no lobby');
        }
    };

    if (!user) {
        return (
            <div style={{ padding: '20px', textAlign: 'center', color: 'white' }}>
                <h1>Precisa de fazer login para ver os lobbies</h1>
                <Link to="/login" className="nav-btn btn-login">
                    Fazer Login
                </Link>
            </div>
        );
    }

    return (
        <div className="min-h-screen flex flex-col" style={{ backgroundColor: '#242424' }}>
            <NavBarBase>
                <AuthenticationNavBar name={user} />
            </NavBarBase>

            <div style={{ padding: '20px', maxWidth: '1200px', margin: '0 auto', width: '100%', marginTop: '80px' }}>
                <div style={{ marginBottom: '30px', textAlign: 'center' }}>
                    <h1 style={{ fontSize: '2.5em', color: 'white', marginBottom: '10px' }}>
                        Lobbies Disponíveis
                    </h1>
                    <p style={{ color: '#ccc', fontSize: '1.1em' }}>
                        Lista de partidas à espera de jogadores. Clique num lobby para entrar.
                    </p>
                </div>

                <div style={{ display: 'flex', justifyContent: 'center', marginBottom: '30px' }}>
                    <Link
                        to="/lobbies/create"
                        className="nav-btn btn-register"
                        style={{ fontSize: '1.1em', padding: '12px 30px' }}
                    >
                        🎮 Criar Novo Lobby
                    </Link>
                </div>

                {loading && (
                    <div style={{ textAlign: 'center', color: '#ccc', fontSize: '1.2em' }}>
                        A carregar lobbies...
                    </div>
                )}

                {error && (
                    <div style={{
                        backgroundColor: '#dc3545',
                        color: 'white',
                        padding: '15px',
                        borderRadius: '5px',
                        marginBottom: '20px',
                        textAlign: 'center'
                    }}>
                        {error}
                    </div>
                )}

                {!loading && lobbies.length === 0 && !error && (
                    <div style={{
                        backgroundColor: '#2d2d2d',
                        color: '#ccc',
                        padding: '40px',
                        borderRadius: '10px',
                        textAlign: 'center'
                    }}>
                        <h3 style={{ color: '#fff', marginBottom: '15px' }}>Nenhum lobby disponível</h3>
                        <p>Seja o primeiro a criar um lobby e convide os seus amigos!</p>
                    </div>
                )}

                <div style={{ display: 'grid', gap: '15px' }}>
                    {lobbies.map(lobby => {
                        const userInLobby = userLobbies.includes(lobby.id);

                        return (
                            <div
                                key={lobby.id}
                                style={{
                                    backgroundColor: '#2d2d2d',
                                    padding: '20px',
                                    borderRadius: '10px',
                                    border: '1px solid #444',
                                    color: 'white'
                                }}
                            >
                                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                    <div>
                                        <h3 style={{ color: '#007bff', margin: '0 0 10px 0' }}>
                                            {lobby.name}
                                        </h3>
                                        <div style={{ display: 'flex', gap: '20px', fontSize: '0.9em' }}>
                                            <span>👤 Host: {lobby.hostUsername}</span>
                                            <span>🎯 Jogadores: {lobby.currentPlayerCount}/{lobby.expectedPlayers}</span>
                                            <span>📊 Estado: {lobby.state === 'OPEN' ? 'Aberto' : lobby.state === 'FULL' ? 'Cheio' : 'Fechado'}</span>
                                        </div>
                                    </div>

                                    <button
                                        onClick={() => handleJoinLobby(lobby.id)}
                                        disabled={lobby.state !== 'OPEN' || lobby.currentPlayerCount >= lobby.expectedPlayers || userInLobby}
                                        className="nav-btn btn-register"
                                        style={{
                                            padding: '10px 20px',
                                            opacity: (lobby.state !== 'OPEN' || lobby.currentPlayerCount >= lobby.expectedPlayers || userInLobby) ? 0.5 : 1
                                        }}
                                    >
                                        {userInLobby ? 'Já se encontra neste lobby' :
                                            lobby.state === 'OPEN' && lobby.currentPlayerCount < lobby.expectedPlayers ? 'Entrar' :
                                                lobby.state === 'OPEN' && lobby.currentPlayerCount >= lobby.expectedPlayers ? 'Cheio, pronto a começar' :
                                                    lobby.state === 'FULL' ? 'Cheio, pronto a começar' :
                                                        'Este lobby encontra-se fechado'}
                                    </button>
                                </div>
                            </div>
                        );
                    })}
                </div>
            </div>
        </div>
    );
};