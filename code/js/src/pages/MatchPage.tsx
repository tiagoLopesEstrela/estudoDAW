import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Navigate } from 'react-router-dom';
import { useAuthentication } from '../providers/AuthenticationProvider';
import { isOk } from '../services/api/utils';
import '../styles/PageContainer.css';
import {matchService, type MatchState} from "../services/api/matches.ts";
import {useMatchEventSubscription} from "../hooks/useMatchEventSubsciption.tsx";

export const MatchPage: React.FC = () => {
    const { matchId } = useParams<{ matchId: string }>();
    const [user] = useAuthentication();
    const navigate = useNavigate();

    // Estado do Jogo
    const [matchState, setMatchState] = useState<MatchState | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    // Estado dos Dados (Interface)
    // 5 dados. false = lançar, true = manter (hold)
    const [heldDice, setHeldDice] = useState<boolean[]>([false, false, false, false, false]);

    // 1. Carregar o estado inicial
    useEffect(() => {
        if (!matchId) return;

        const loadMatch = async () => {
            setLoading(true);
            const result = await matchService.getMatchState(Number(matchId));

            if (isOk(result)) {
                setMatchState(result.value);
            } else {
                setError(result.error || "Erro ao carregar jogo.");
            }
            setLoading(false);
        };

        loadMatch();
    }, [matchId]);

    useMatchEventSubscription({
        onTurnEnded: (data) => {
            console.log("Turno acabou!", data);
            if (matchId) {
                matchService.getMatchState(Number(matchId))
                    .then(res => isOk(res) && setMatchState(res.value));
            }
        },
        onRoundEnded: (data) => {
            alert(`Ronda acabou! Vencedor: ${data.winnerId}`);
            if (matchId) {
                matchService.getMatchState(Number(matchId))
                    .then(res => isOk(res) && setMatchState(res.value));
            }
        },
        onMatchEnded: (data) => {
            alert(`JOGO ACABOU! Vencedor Final: ${data.winnerId}`);
            navigate('/lobbies'); // Ou página de resultados
        }
    });

    // 3. Ação de Jogar (Lançar Dados)
    const handleRollDice = async () => {
        if (!matchState || !matchId) return;

        // Converte o array de booleanos [true, false...] para índices [0, ...]
        const indicesToHold = heldDice
            .map((held, index) => held ? index : -1)
            .filter(index => index !== -1);

        try {
            const result = await matchService.playTurn(
                Number(matchId),
                matchState.currentRound,
                indicesToHold
            );

            if (isOk(result)) {
                console.log("Jogada feita com sucesso!");
                // O evento 'TurnEnded' ou a resposta da API deve atualizar o estado
                // Se a API retornar o novo estado, faz setMatchState(result.value)
            } else {
                alert("Erro ao jogar: " + result.error);
            }
        } catch (e) {
            console.error(e);
        }
    };

    // --- Lógica de Renderização ---

    if (!user) return <Navigate to="/login" replace />;
    if (loading) return <div className="page-container">A carregar jogo...</div>;
    if (error) return <div className="page-container error-message">{error}</div>;
    if (!matchState) return <div className="page-container">Jogo não encontrado.</div>;

    // Verifica se é a MINHA vez
    // (Isto depende de como o teu 'user' é guardado no AuthProvider.
    // Se 'user' for string, tens de comparar nomes ou ter o ID guardado algures)
    // Vamos assumir que tens user.id ou comparas nomes.
    // const isMyTurn = matchState.currentPlayerId === ...;
    const isMyTurn = true; // Temporário para testares a UI

    return (
        <div className="page-container">
            <div className="match-header">
                <h1>Partida #{matchState.matchId}</h1>
                <p>Ronda: {matchState.currentRound} / {matchState.totalRounds}</p>
                <p>Estado: {matchState.status}</p>
            </div>

            <div className="game-board">
                {/* Área dos Dados */}
                <div className="dice-area" style={{ display: 'flex', gap: '10px', justifyContent: 'center', margin: '2rem 0' }}>
                    {/* Aqui mostras os 5 dados.
                       Podes usar o estado 'heldDice' para mudar a cor se estiver "preso".

                       Exemplo visual simples:
                    */}
                    {heldDice.map((isHeld, index) => (
                        <div
                            key={index}
                            onClick={() => {
                                const newHeld = [...heldDice];
                                newHeld[index] = !newHeld[index];
                                setHeldDice(newHeld);
                            }}
                            style={{
                                width: '60px', height: '60px',
                                border: isHeld ? '3px solid red' : '1px solid black',
                                display: 'flex', alignItems: 'center', justifyContent: 'center',
                                fontSize: '24px', cursor: 'pointer',
                                backgroundColor: 'white'
                            }}
                        >
                            ? {/* Aqui deves por o valor do dado vindo do matchState */}
                        </div>
                    ))}
                </div>

                <div className="actions" style={{ textAlign: 'center' }}>
                    <button
                        className="form-button primary"
                        onClick={handleRollDice}
                        disabled={!isMyTurn}
                        style={{ maxWidth: '200px' }}
                    >
                        {isMyTurn ? "Lançar Dados 🎲" : "À espera do oponente..."}
                    </button>
                </div>

                {/* Lista de Jogadores */}
                <div className="players-list" style={{ marginTop: '3rem' }}>
                    <h3>Jogadores</h3>
                    <ul>
                        {matchState.players.map(player => (
                            <li key={player.id} style={{
                                padding: '10px',
                                border: player.id === matchState.currentPlayerId ? '2px solid blue' : '1px solid #eee'
                            }}>
                                {player.name} - Score: {player.score}
                                {player.id === matchState.currentPlayerId && " (A Jogar...)"}
                            </li>
                        ))}
                    </ul>
                </div>
            </div>
        </div>
    );
};