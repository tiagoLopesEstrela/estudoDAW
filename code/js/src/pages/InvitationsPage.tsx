import React, { useState } from 'react';
import axios from 'axios';
import { useAuth } from '../providers/AuthenticationProvider';
import '../styles/LoginPage.css';

interface InviteResponse {
    inviteCode: string;
    expiresAt: string;
}

export const InvitationsPage: React.FC = () => {
    const {token} = useAuth();
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [newInvite, setNewInvite] = useState<InviteResponse | null>(null);

    const handleCreateInvite = async () => {
        setIsLoading(true);
        setError(null);
        setNewInvite(null);

        // O endpoint 'Routes.User.INVITE' no UserController.kt
        const INVITE_URL = '/api/users/invite';

        try {
            const response = await axios.post<InviteResponse>(
                INVITE_URL,
                {},
                {
                    headers: {
                        Authorization: `Bearer ${token}`
                    }
                }
            );

            setNewInvite(response.data);

        } catch (err: any) {
            console.error("Erro ao criar convite:", err);
            const message = err.response?.data?.detail || 'Não foi possível gerar o convite.';
            setError(message);
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="login-container">
            <h1 className="login-header">Gerar Convite</h1>
            <p style={{ textAlign: 'center', marginBottom: '20px' }}>
            </p>
            {newInvite && (
                <div className="invite-result-box">
                    <p>Código gerado com sucesso!</p>
                    <strong className="invite-code">{newInvite.inviteCode}</strong>
                    <span>Expira em: {newInvite.expiresAt}</span>
                </div>
            )}

            {error && <p className="error-message">{error}</p>}

            <button
                onClick={handleCreateInvite}
                disabled={isLoading}
                className="login-button"
                style={{ marginTop: '20px' }}
            >
                {isLoading ? 'A gerar...' : 'Gerar Novo Código'}
            </button>
        </div>
    );
};