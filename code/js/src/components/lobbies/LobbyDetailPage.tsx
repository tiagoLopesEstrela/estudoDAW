import React, { useEffect, useState } from 'react';
import {useParams, useNavigate, Navigate} from 'react-router-dom';
import { useAuthentication } from '../../providers/AuthenticationProvider';
import { NavBarBase, AuthenticationNavBar } from '../layout/NavBar';
import { fetchWrapper, isOk } from '../../services/api/utils';
import { lobbyService } from "../../services/api/lobbies.ts";
import { useLobbyEventSubscription } from '../../hooks/useLobbyEvent.tsx';

// ... (interfaces Player e LobbyDetail mantêm-se iguais) ...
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

    // Função para recarregar o lobby (útil para os eventos SSE)
    const fetchLobby = async () => {
        if (!lobbyId) return;
        try {
            const result = await fetchWrapper<LobbyDetail>(`/api/lobbies/${lobbyId}`);
            if (result.success) {
                setLobby(result.value);
            } else {
                // Se o erro for 404 e tínhamos lobby, pode ter sido apagado ou começado
                if (!lobby) setError(result.error);
            }
        } catch (err) {
            if (!lobby) setError('Erro ao carregar lobby');
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchLobby();
    }, [lobbyId]);

    // Subscrever eventos para atualizar a lista de jogadores em tempo real
    useLobbyEventSubscription({
        onPlayerJoined: (data) => {
            console.log("Alguém entrou:", data);
            fetchLobby(); // Recarrega para mostrar o novo jogador
        },
        onPlayerLeft: (data) => {
            console.log("Alguém saiu:", data);
            fetchLobby(); // Recarrega a lista
        },
        onMatchStarted: (data) => {
            console.log("A partida começou! Redirecionando...", data);
            navigate(`/match/${data.matchId}`);
        },
        onLobbyClosed: () => {
            alert("O lobby foi fechado pelo host.");
            navigate('/lobbies');
        }
    });

    const handleJoinLobby = async () => {
        try {
            const result = await fetchWrapper(`/api/lobbies/${lobbyId}/join`, {
                method: 'POST'
            });
            if (result.success) {
                fetchLobby(); // Recarrega em vez de reload da página
            } else {
                alert(result.error); // Mostra alerta em vez de setar erro geral
            }
        } catch (err) {
            alert('Erro ao entrar no lobby');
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
                alert(result.error);
            }
        } catch (err) {
            alert('Erro ao sair do lobby');
        }
    };

    const handleCancel = () => {
        navigate('/lobbies');
    };

    // Lógica atualizada para o botão de início
    const handleStartMatch = async () => {
        if (!lobbyId || !lobby) return;

        // Validação de frontend (UX)
        if (lobby.players.length < 2) {
            alert("O lobby ainda não se encontra cheio (mínimo 2 jogadores para começar).");
            return;
        }

        const result = await lobbyService.startMatch(Number(lobbyId));

        if (!isOk(result)) {
            alert("Erro ao iniciar partida: " + result.error);
        }
    };


    if (!user) {
        return <Navigate to="/login" replace />;
    }

    if (loading) {
        return (
            <div className="lobby-page-container" style={{ textAlign: 'center', marginTop: '50px', color: 'white' }}>
                <h1>A carregar lobby...</h1>
            </div>
        );
    }

    if (error || !lobby) {
        return (
            <div className="lobby-page-container" style={{ textAlign: 'center', marginTop: '50px', color: 'white' }}>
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
    const isHost = user === lobby.host.name;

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
                    <h2 style={{ color: '#007bff', marginBottom: '20px' }}>Jogadores ({lobby.players.length}/{lobby.expectedPlayers}):</h2>
                    <div style={{ display: 'grid', gap: '10px' }}>
                        {lobby.players.map(player => (
                            <div key={player.id} style={{
                                display: 'flex',
                                alignItems: 'center',
                                padding: '10px',
                                backgroundColor: '#3d3d3d',
                                borderRadius: '5px',
                                border: player.id === lobby.host.id ? '1px solid #fde68a' : 'none'
                            }}>
                                <span style={{ marginRight: '10px' }}>👤</span>
                                <span>
                                    {player.name}
                                    {player.id === lobby.host.id && ' (Host)'}
                                    {player.name === user && ' (Tu)'}
                                </span>
                            </div>
                        ))}
                        {/* Placeholder para vagas vazias */}
                        {[...Array(Math.max(0, lobby.expectedPlayers - lobby.players.length))].map((_, i) => (
                            <div key={`empty-${i}`} style={{
                                padding: '10px',
                                backgroundColor: '#333',
                                borderRadius: '5px',
                                color: '#666',
                                borderStyle: 'dashed',
                                borderWidth: '1px'
                            }}>
                                Vaga disponível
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
                        <div>Máx. Jogadores: {lobby.expectedPlayers}</div>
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
                        <>
                            {isHost && (
                                <button
                                    onClick={handleStartMatch}
                                    className="nav-btn btn-register"
                                    style={{
                                        padding: '12px 30px',
                                        backgroundColor: '#28a745', // Verde
                                        cursor: 'pointer'
                                        // Removi o 'disabled' e a 'opacity' reduzida
                                    }}
                                >
                                    Começar Partida! 🎲
                                </button>
                            )}

                            <button
                                onClick={handleLeaveLobby}
                                className="nav-btn btn-logout"
                                style={{
                                    padding: '12px 30px',
                                    backgroundColor: isHost ? '#dc3545' : '#6c757d'
                                }}
                            >
                                {isHost ? 'Sair do Lobby' : '🚪 Sair do Lobby'}
                            </button>
                        </>
                    ) : (
                        <button
                            onClick={handleJoinLobby}
                            disabled={!canJoin}
                            className="nav-btn btn-register"
                            style={{
                                padding: '12px 30px',
                                opacity: canJoin ? 1 : 0.5,
                                cursor: canJoin ? 'pointer' : 'not-allowed'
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