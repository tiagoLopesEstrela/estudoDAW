// TypeScript
import React, { useReducer, useEffect } from 'react';
import { useNavigate, useParams, Link, Navigate } from 'react-router-dom';
import axios from 'axios';
import { useAuthentication } from '../../providers/AuthenticationProvider';
import '../styles/LoginPage.css';

type RegisterInputs = {
    name: string;
    password: string;
    confirmPassword: string;
    inviteCode: string;
};

type PasswordCriteria = {
    minLength: boolean;
    maxLength: boolean;
    hasNumber: boolean;
    hasUppercase: boolean;
    hasLowercase: boolean;
    passwordsMatch: boolean;
};

type State =
    | {
    type: 'editing';
    inputs: RegisterInputs;
    passwordCriteria: PasswordCriteria;
    error: string | null;
}
    | {
    type: 'submitting';
    inputs: RegisterInputs;
    passwordCriteria: PasswordCriteria;
}
    | {
    type: 'redirect';
};

type Action =
    | { type: 'edit'; field: string; value: string }
    | { type: 'submit' }
    | { type: 'submitSuccess' }
    | { type: 'setError'; error: string }
    | { type: 'updatePasswordCriteria'; criteria: PasswordCriteria }
    | { type: 'setInviteCode'; code: string };

const initialState: Extract<State, { type: 'editing' }> = {
    type: 'editing',
    inputs: {
        name: '',
        password: '',
        confirmPassword: '',
        inviteCode: '',
    },
    passwordCriteria: {
        minLength: false,
        maxLength: true,
        hasNumber: false,
        hasUppercase: false,
        hasLowercase: false,
        passwordsMatch: false,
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

                case 'updatePasswordCriteria':
                    return {
                        ...state,
                        passwordCriteria: action.criteria,
                    };

                case 'setInviteCode':
                    return {
                        ...state,
                        inputs: { ...state.inputs, inviteCode: action.code },
                    };

                case 'setError':
                    return {
                        ...state,
                        inputs: {
                            ...state.inputs,
                            password: '',
                            confirmPassword: '',
                        },
                        passwordCriteria: initialState.passwordCriteria,
                        error: action.error,
                    };

                case 'submit':
                    return {
                        type: 'submitting',
                        inputs: state.inputs,
                        passwordCriteria: state.passwordCriteria,
                    };

                default:
                    return state;
            }

        case 'submitting':
            switch (action.type) {
                case 'submitSuccess':
                    return {
                        type: 'redirect',
                    };

                case 'setError':
                    return {
                        type: 'editing',
                        inputs: {
                            ...state.inputs,
                            password: '',
                            confirmPassword: '',
                        },
                        passwordCriteria: initialState.passwordCriteria,
                        error: action.error,
                    };
                default:
                    return state;
            }

        case 'redirect':
            return state;
    }
}

export const RegisterPage: React.FC = () => {
    const navigate = useNavigate();
    const { isLoggedIn } = useAuthentication();
    const { inviteCode: urlInviteCode } = useParams<{ inviteCode?: string }>();
    const [state, dispatch] = useReducer(reduce, initialState);

    useEffect(() => {
        if (urlInviteCode) {
            dispatch({ type: 'setInviteCode', code: urlInviteCode });
        }
    }, [urlInviteCode]);

    useEffect(() => {
        if (isLoggedIn) {
            navigate('/lobbies', { replace: true });
        }
    }, [isLoggedIn, navigate]);

    function computePasswordCriteria(inputs: RegisterInputs): PasswordCriteria {
        const { password, confirmPassword } = inputs;
        return {
            minLength: password.length >= 8,
            maxLength: password.length <= 256,
            hasNumber: /\d/.test(password),
            hasUppercase: /[A-Z]/.test(password),
            hasLowercase: /[a-z]/.test(password),
            passwordsMatch: password === confirmPassword && password.length > 0,
        };
    }

    const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const field = e.target.name;
        const value = e.target.value;
        // optimista: atualiza inputs
        dispatch({ type: 'edit', field, value });

        if (state.type === 'editing' && (field === 'password' || field === 'confirmPassword')) {
            const nextInputs = { ...state.inputs, [field]: value };
            const criteria = computePasswordCriteria(nextInputs);
            dispatch({ type: 'updatePasswordCriteria', criteria });
        }
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (state.type !== 'editing') return;

        const { password, confirmPassword } = state.inputs;
        if (password !== confirmPassword) {
            dispatch({ type: 'setError', error: 'As passwords não coincidem.' });
            return;
        }

        const criteria = computePasswordCriteria(state.inputs);
        dispatch({ type: 'updatePasswordCriteria', criteria });

        const allValid = Object.values(criteria).every(Boolean);
        if (!allValid) {
            dispatch({ type: 'setError', error: 'Por favor, cumpra todos os critérios da password.' });
            return;
        }

        dispatch({ type: 'submit' });
    };

    useEffect(() => {
        if (state.type === 'submitting') {
            const { name, password, inviteCode } = state.inputs;

            const runSubmit = async () => {
                const REGISTER_URL = '/api/users/register';
                try {
                    await axios.post(REGISTER_URL, {
                        name,
                        password,
                        inviteCode: inviteCode === '' ? null : inviteCode,
                    });
                    dispatch({ type: 'submitSuccess' });
                } catch (err: any) {
                    console.error('Erro de Registo:', err);
                    const message =
                        err?.response?.data?.detail ||
                        err?.response?.data?.title ||
                        'Erro no registo. Verifique os dados.';
                    dispatch({ type: 'setError', error: message });
                }
            };
            runSubmit();
        }
    }, [state.type, state.type === 'submitting' ? state.inputs : null]);

    if (state.type === 'redirect') {
        alert('Registo efetuado com sucesso! Por favor, inicie sessão.');
        return <Navigate to="/login" replace />;
    }

    const isLoading = state.type === 'submitting';

    const inputs = (state.type === 'editing' || state.type === 'submitting')
        ? state.inputs
        : initialState.inputs;

    const criteria = (state.type === 'editing' || state.type === 'submitting')
        ? state.passwordCriteria
        : initialState.passwordCriteria;

    const criteriaClass = (valid: boolean) =>
        valid ? 'criteria-success' : 'criteria-error';

    return (
        <div className="login-container">
            <h1 className="login-header">Registo</h1>

            <form onSubmit={handleSubmit}>
                <fieldset disabled={isLoading}>
                    <div className="form-group">
                        <label htmlFor="name">Nome de Utilizador</label>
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
                        <label htmlFor="password">Palavra-Passe</label>
                        <input
                            id="password"
                            name="password"
                            type="password"
                            value={inputs.password}
                            onChange={handleChange}
                            required
                            className="form-input"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="confirmPassword">Confirmar Palavra-Passe</label>
                        <input
                            id="confirmPassword"
                            name="confirmPassword"
                            type="password"
                            value={inputs.confirmPassword}
                            onChange={handleChange}
                            required
                            className="form-input"
                        />
                    </div>

                    <ul className="criteria-list" style={{ listStyleType: 'none', paddingLeft: 0, fontSize: '0.9em' }}>
                        <li className={criteriaClass(criteria.minLength)}>
                            {criteria.minLength ? '✓' : '×'} Pelo menos 8 caracteres
                        </li>
                        <li className={criteriaClass(criteria.maxLength)}>
                            {criteria.maxLength ? '✓' : '×'} Menos de 256 caracteres
                        </li>
                        <li className={criteriaClass(criteria.hasNumber)}>
                            {criteria.hasNumber ? '✓' : '×'} Pelo menos 1 número
                        </li>
                        <li className={criteriaClass(criteria.hasUppercase)}>
                            {criteria.hasUppercase ? '✓' : '×'} Pelo menos 1 maiúscula
                        </li>
                        <li className={criteriaClass(criteria.hasLowercase)}>
                            {criteria.hasLowercase ? '✓' : '×'} Pelo menos 1 minúscula
                        </li>
                        <li className={criteriaClass(criteria.passwordsMatch)}>
                            {criteria.passwordsMatch ? '✓' : '×'} As passwords coincidem
                        </li>
                    </ul>

                    <div className="form-group">
                        <label htmlFor="inviteCode">Código de Convite (?)</label>
                        <input
                            id="inviteCode"
                            name="inviteCode"
                            type="text"
                            value={inputs.inviteCode}
                            onChange={handleChange}
                            className="form-input"
                            placeholder="Opcional"
                        />
                    </div>

                    {state.type === 'editing' && state.error && (
                        <p className="error-message">{state.error}</p>
                    )}

                    <button type="submit" disabled={isLoading} className="login-button">
                        {isLoading ? 'A registar...' : 'Registar Conta'}
                    </button>
                </fieldset>
            </form>

            <p className="login-footer">
                Já tem conta?
                <Link to="/login" style={{ marginLeft: '5px' }}>
                    Inicie sessão aqui
                </Link>
            </p>
        </div>
    );
};
