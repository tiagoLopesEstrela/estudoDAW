import React, { useReducer, useEffect } from 'react';
import { useNavigate, useParams, Link } from 'react-router-dom';
import {useAuthentication} from "../../providers/AuthenticationProvider.tsx";
import {authService} from "../../services/api/authServices.ts";
import {NavBarBase, NoAuthenticationNavBar} from "../layout/NavBar.tsx";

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
    hasSpecialChar: boolean;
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
    //type: 'redirect';
    type: 'success';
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
        hasSpecialChar: false,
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
                        type: 'success',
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

        case 'success':
            return state;
    }
}

export const RegisterPage: React.FC = () => {
    const navigate = useNavigate();
    const [user] = useAuthentication();
    const { inviteCode: urlInviteCode } = useParams<{ inviteCode?: string }>();
    const [state, dispatch] = useReducer(reduce, initialState);

    useEffect(() => {
        if (urlInviteCode) {
            dispatch({ type: 'setInviteCode', code: urlInviteCode });
        }
    }, [urlInviteCode]);

    useEffect(() => {
        if (user) {
            navigate('/lobbies', { replace: true });
        }
    }, [user, navigate]);

    function computePasswordCriteria(inputs: RegisterInputs): PasswordCriteria {
        const { password, confirmPassword } = inputs;
        return {
            minLength: password.length >= 8,
            maxLength: password.length <= 256,
            hasNumber: /\d/.test(password),
            hasUppercase: /[A-Z]/.test(password),
            hasLowercase: /[a-z]/.test(password),
            hasSpecialChar: /[^A-Za-z0-9]/.test(password),
            passwordsMatch: password === confirmPassword && password.length > 0,
        };
    }

    const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const field = e.target.name;
        const value = e.target.value;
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
                try {
                    const result = await authService.register({
                        name: name.trim(),
                        password,
                        inviteCode: inviteCode || null
                    });
                    if (result.success) {
                        dispatch({ type: 'submitSuccess' });
                    } else {
                        throw new Error(result.error)
                    }
                } catch (err: any) {
                    console.error('Erro de Registo:', err);
                    const message =
                        //err?.response?.data?.detail ||
                        //err?.response?.data?.title ||
                        //'Erro no registo. Verifique os dados.';
                        err?.message ||
                        'Erro no registo. Verifique os dados.';
                    dispatch({ type: 'setError', error: message });
                }
            };
            runSubmit();
        }
    }, [state.type, state.type === 'submitting' ? state.inputs : null]);

    if (state.type === 'success') {
        return (
            <div className="login-container" style={{ textAlign: 'center' }}>
                <h1 className="login-header">Bem-vindo! 🎉</h1>

                <div style={{ margin: '30px 0', color: '#2e7d32' }}>
                    <p style={{ fontSize: '1.1em', marginBottom: '10px' }}>
                        Registou-se com sucesso.
                    </p>
                    <p>A sua conta está pronta a usar.</p>
                </div>

                <button
                    onClick={() => navigate('/login', { replace: true })}
                    className="login-button"
                >
                    Ir para o Login
                </button>
            </div>
        );
    }

    const isLoading = state.type === 'submitting';

    const inputs = (state.type === 'editing' || state.type === 'submitting')
        ? state.inputs
        : initialState.inputs;

    const criteria = (state.type === 'editing' || state.type === 'submitting')
        ? state.passwordCriteria
        : initialState.passwordCriteria;



    return (
        <div className="login-container">
            <NavBarBase>
                <NoAuthenticationNavBar />  {/* ← SEMPRE guest, mesmo que já autenticado */}
            </NavBarBase>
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

                    {/* Só mostramos a lista se houver algum requisito em falta */}
                    <ul className="criteria-list" style={{ listStyleType: 'none', paddingLeft: 0, fontSize: '0.9em', color: '#d9534f' }}>

                        {!criteria.minLength && (
                            <li>× A password deve ter pelo menos 8 caracteres.</li>
                        )}

                        {!criteria.hasNumber && (
                            <li>× Falta um número.</li>
                        )}

                        {!criteria.hasUppercase && (
                            <li>× Falta uma letra maiúscula.</li>
                        )}

                        {!criteria.hasLowercase && (
                            <li>× Falta uma letra minúscula.</li>
                        )}

                        {!criteria.hasSpecialChar && (
                            <li>× Falta um símbolo (ex: ! @ # $).</li>
                        )}

                        {!criteria.passwordsMatch && state.inputs.confirmPassword.length > 0 && (
                            <li>× As passwords não coincidem.</li>
                        )}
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