import React, { useReducer, useEffect } from 'react';
import { useNavigate, Link, Navigate } from 'react-router-dom';
import {useAuthentication} from "../../providers/AuthenticationProvider.tsx";
import {lobbyService, type CreateLobbyCredentials} from "../../services/api/lobbies.ts";

type State =
    | {
    type: 'editing';
    inputs: CreateLobbyCredentials;
    error: string | null;
}
    | {
    type: 'submitting';
    inputs: CreateLobbyCredentials;
}
    | {
    type: 'success';
    lobbyId: number;
};

type Action =
    | { type: 'edit'; field: string; value: string | number | boolean }
    | { type: 'submit' }
    | { type: 'submitSuccess'; lobbyId: number }
    | { type: 'setError'; error: string };

const initialState: Extract<State, { type: 'editing' }> = {
    type: 'editing',
    inputs: {
        name: '',
        isPublic: true,
        rounds: 3,
        expectedPlayers: 2,
        ante: 1,
        timeout: 300
    },
    error: null,
};

function reduce(state: State, action: Action): State {
    switch (state.type) {
        case 'editing':
            switch (action.type) {
                case 'edit':
                    return {
                        ...state,
                        inputs: {
                            ...state.inputs,
                            [action.field]: action.value,
                        },
                        error: null,
                    };
                case 'submit':
                    return {
                        type: 'submitting',
                        inputs: state.inputs,
                    };
                case 'setError':
                    return {
                        ...state,
                        error: action.error,
                    };
                default:
                    return state;
            }

        case 'submitting':
            switch (action.type) {
                case 'submitSuccess':
                    return {
                        type: 'success',
                        lobbyId: action.lobbyId,
                    };
                case 'setError':
                    return {
                        type: 'editing',
                        inputs: state.inputs,
                        error: action.error,
                    };
                default:
                    return state;
            }

        case 'success':
            return state;
    }
}

export const LobbyCreationPage: React.FC = () => {
    useNavigate();
    const [user] = useAuthentication();
    const [state, dispatch] = useReducer(reduce, initialState);

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value, type } = e.target;

        let parsedValue: string | number | boolean = value;

        if (type === 'number') {
            parsedValue = parseInt(value, 10);
        }
        if (type === 'checkbox') {
            parsedValue = (e.target as HTMLInputElement).checked;
        }

        dispatch({ type: 'edit', field: name, value: parsedValue });
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (state.type !== 'editing') return;

        // TODO: Adicionar validação de frontend (ex: nome não pode ser vazio)

        dispatch({ type: 'submit' });
    };

    useEffect(() => {
        if (state.type === 'submitting') {
            const runSubmit = async () => {
                try {
                    const result = await lobbyService.createLobby(state.inputs);
                    dispatch({ type: 'submitSuccess', lobbyId: result.data.id });
                } catch (err: any) {
                    console.error('Erro ao criar Lobby:', err);
                    const message =
                        err?.response?.data?.detail ||
                        err?.response?.data?.title ||
                        'Erro ao criar lobby.';
                    dispatch({ type: 'setError', error: message });
                }
            };
            runSubmit();
        }
    }, [state.type, state.type === 'submitting' ? state.inputs : null]);

    if (!user) {
        return <Navigate to="/login" replace />;
    }

    if (state.type === 'success') {
        return <Navigate to={`/lobby/${state.lobbyId}`} replace />;
    }

    const isLoading = state.type === 'submitting';
    const inputs = state.type === 'editing' || state.type === 'submitting'
        ? state.inputs
        : initialState.inputs;

    return (
        <div className="login-container">
            <h1 className="login-header">Criar Novo Lobby</h1>

            <form onSubmit={handleSubmit}>
                <fieldset disabled={isLoading}>
                    <div className="form-group">
                        <label htmlFor="name">Nome do Lobby</label>
                        <input
                            id="name"
                            name="name"
                            type="text"
                            value={inputs.name}
                            onChange={handleChange}
                            required
                            className="form-input"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="isPublic">Lobby Público?</label>
                        <input
                            id="isPublic"
                            name="isPublic"
                            type="checkbox"
                            checked={inputs.isPublic}
                            onChange={handleChange}
                            className="form-checkbox"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="rounds">Número de Rondas</label>
                        <input
                            id="rounds"
                            name="rounds"
                            type="number"
                            value={inputs.rounds}
                            onChange={handleChange}
                            required
                            min="1"
                            max="10"
                            className="form-input"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="expectedPlayers">Máximo de Jogadores</label>
                        <input
                            id="expectedPlayers"
                            name="expectedPlayers"
                            type="number"
                            value={inputs.expectedPlayers}
                            onChange={handleChange}
                            required
                            min="2"
                            max="8"
                            className="form-input"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="ante">Aposta Inicial (Ante)</label>
                        <input
                            id="ante"
                            name="ante"
                            type="number"
                            value={inputs.ante}
                            onChange={handleChange}
                            required
                            min="1"
                            className="form-input"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="timeout">Timeout de Início (segundos)</label>
                        <input
                            id="timeout"
                            name="timeout"
                            type="number"
                            value={inputs.timeout}
                            onChange={handleChange}
                            required
                            min="30"
                            className="form-input"
                        />
                    </div>

                    {state.type === 'editing' && state.error && (
                        <p className="error-message">{state.error}</p>
                    )}

                    <button type="submit" disabled={isLoading} className="login-button">
                        {isLoading ? 'A criar...' : 'Criar Lobby'}
                    </button>
                </fieldset>
            </form>

            <p className="login-footer">
                <Link to="/lobbies" style={{ marginLeft: '5px' }}>
                    Cancelar e voltar
                </Link>
            </p>
        </div>
    );
};