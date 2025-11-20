import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useAuthentication } from '../../providers/AuthenticationProvider';
import { NavBarBase, AuthenticationNavBar } from '../layout/NavBar';
import { fetchWrapper } from '../../services/api/utils';

interface Player {
    id: number;
    name: string;
}

interface LobbyDetail {
    id: number;
    name: string;
    description: string;
    host: Player;
    rounds: number;
    ante: number;
    expectedPlayers: number;
    state: string;
    players: Player[];
}

export const LobbyDetailPage: React.FC = () => {
    const { lobbyId } = useParams<{ lobbyId: string }>();
    const [user] = useAuthentication();
    const navigate = useNavigate();
    const [lobby, setLobby] = useState<LobbyDetail | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchLobby = async () => {
            try {
                setLoading(true);
                const result = await fetchWrapper<LobbyDetail>(`/api/lobbies/${lobbyId}`);

                if (result.success) {
                    setLobby(result.value);
                } else {
                    setError(result.error);
                }
            } catch (err) {
                setError('Erro ao carregar lobby');
            } finally {
                setLoading(false);
            }
        };

        if (lobbyId) {
            fetchLobby();
        }
    }, [lobbyId]);

    const handleJoinLobby = async () => {
        try {
            const result = await fetchWrapper(`/api/lobbies/${lobbyId}/join`, {
                method: 'POST'
            });

            if (result.success) {
                window.location.reload();
            } else {
                setError(result.error);
            }
        } catch (err) {
            setError('Erro ao entrar no lobby');
        }
    };

    const handleLeaveLobby = async () => {
        const isHost = lobby?.host.name === user;

        const message = isHost
            ? `És o host deste lobby! Se saíres, o lobby será APAGADO permanentemente. Tens a certeza?`
            : `Tens a certeza que queres sair do lobby "${lobby?.name}"?`;

        if (!window.confirm(message)) {
            return;
        }

        try {
            const result = await fetchWrapper(`/api/lobbies/${lobbyId}/leave`, {
                method: 'POST'
            });

            if (result.success) {
                navigate('/lobbies');
            } else {
                setError(result.error);
            }
        } catch (err) {
            setError('Erro ao sair do lobby');
        }
    };

    const handleCancel = () => {
        navigate(-1);
    };

    if (!user) {
        return <div>Redirect to login...</div>;
    }

    if (loading) {
        return (
            <div style={{ textAlign: 'center', color: 'white', marginTop: '50px' }}>
                <h1>A carregar lobby...</h1>
            </div>
        );
    }

    if (error || !lobby) {
        return (
            <div style={{ textAlign: 'center', color: 'white', marginTop: '50px' }}>
                <h1>Erro: {error || 'Lobby não encontrado'}</h1>
                <button onClick={() => navigate('/lobbies')} className="nav-btn btn-register">
                    Voltar aos Lobbies
                </button>
            </div>
        );
    }

    const isUserInLobby = lobby.players.some(player => player.name === user);
    const isLobbyFull = lobby.players.length >= lobby.expectedPlayers;
    const canJoin = !isUserInLobby && !isLobbyFull && lobby.state === 'OPEN';

    return (
        <div className="min-h-screen flex flex-col" style={{ backgroundColor: '#242424' }}>
            <NavBarBase>
                <AuthenticationNavBar name={user} />
            </NavBarBase>

            <div style={{
                padding: '20px',
                maxWidth: '800px',
                margin: '80px auto 0 auto',
                width: '100%',
                color: 'white'
            }}>
                <div style={{ textAlign: 'center', marginBottom: '30px' }}>
                    <h1 style={{ fontSize: '2.5em', marginBottom: '10px' }}>
                        Lobby: {lobby.name}
                    </h1>
                    <p style={{ color: '#ccc', fontSize: '1.1em' }}>
                        {isUserInLobby ? 'Estás neste lobby' : 'Podes entrar neste lobby'}
                    </p>
                </div>

                <div style={{
                    backgroundColor: '#2d2d2d',
                    padding: '25px',
                    borderRadius: '10px',
                    marginBottom: '20px'
                }}>
                    <h2 style={{ color: '#007bff', marginBottom: '20px' }}>Jogadores:</h2>
                    <div style={{ display: 'grid', gap: '10px' }}>
                        {lobby.players.map(player => (
                            <div key={player.id} style={{
                                display: 'flex',
                                alignItems: 'center',
                                padding: '10px',
                                backgroundColor: '#3d3d3d',
                                borderRadius: '5px'
                            }}>
                                <span style={{ marginRight: '10px' }}>👤</span>
                                <span>
                                    {player.name}
                                    {player.id === lobby.host.id && ' (Host)'}
                                    {player.name === user && ' (Tu)'}
                                </span>
                            </div>
                        ))}
                    </div>
                </div>

                <div style={{
                    backgroundColor: '#2d2d2d',
                    padding: '20px',
                    borderRadius: '10px',
                    marginBottom: '20px'
                }}>
                    <h3 style={{ color: '#007bff', marginBottom: '15px' }}>Configurações:</h3>
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px' }}>
                        <div>Rondas: {lobby.rounds}</div>
                        <div>Aposta: {lobby.ante} </div>
                        <div>Jogadores: {lobby.players.length}/{lobby.expectedPlayers}</div>
                        <div>Estado: {lobby.state === 'OPEN' ? 'Aberto' : 'Fechado'}</div>
                    </div>
                </div>

                <div style={{ display: 'flex', gap: '15px', justifyContent: 'center' }}>
                    <button
                        onClick={handleCancel}
                        style={{
                            padding: '10px 20px',
                            backgroundColor: '#6c757d',
                            color: 'white',
                            border: 'none',
                            borderRadius: '5px',
                            cursor: 'pointer'
                        }}
                    >
                        Voltar atrás
                    </button>

                    {isUserInLobby ? (
                        <button
                            onClick={handleLeaveLobby}
                            className="nav-btn btn-logout"
                            style={{
                                padding: '12px 30px',
                                backgroundColor: lobby.host.name === user ? '#dc3545' : '#6c757d'
                            }}
                        >
                            {lobby.host.name === user ? 'Sair do Lobby' : '🚪 Sair do Lobby'}
                        </button>
                    ) : (
                        <button
                            onClick={handleJoinLobby}
                            disabled={!canJoin}
                            className="nav-btn btn-register"
                            style={{
                                padding: '12px 30px',
                                opacity: canJoin ? 1 : 0.5
                            }}
                        >
                            {canJoin ? 'Entrar no Lobby' : 'Lobby Cheio'}
                        </button>
                    )}
                </div>
            </div>
        </div>
    );
};