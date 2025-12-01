import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuthentication } from "../providers/AuthenticationProvider.tsx";
import { AuthenticationNavBar, NavBarBase } from "../components/layout/NavBar.tsx";
import { authService } from "../services/api/authServices.ts";

export function ProfilePage() {
    const [user] = useAuthentication();
    const navigate = useNavigate();

    const [balance, setBalance] = useState<string>(() => localStorage.getItem('userBalance') || '0');
    const userId = localStorage.getItem('userId');

    const [isDepositModalOpen, setIsDepositModalOpen] = useState(false);
    const [depositAmount, setDepositAmount] = useState<number | string>('');
    const [error, setError] = useState<string | null>(null);
    const [isLoading, setIsLoading] = useState(false);

    if (!user) {
        return <div>Redirect to login...</div>;
    }

    const handleCancel = () => navigate(-1);

    const handleOpenDeposit = () => {
        setError(null);
        setDepositAmount('');
        setIsDepositModalOpen(true);
    }

    const handleDepositSubmit = async () => {
        const amount = Number(depositAmount);

        if (!amount || amount <= 0) {
            setError("Insira um valor válido.");
            return;
        }

        setIsLoading(true);
        setError(null);

        const result = await authService.deposit(amount);

        setIsLoading(false);

        if (result.success) {
            const newBalance = result.value.newBalance.toString();
            setBalance(newBalance);
            localStorage.setItem('userBalance', newBalance);
            setIsDepositModalOpen(false);
        } else {
            setError(result.error || "Erro ao efetuar depósito.");
        }
    };

    return (
        <div className="min-h-screen flex flex-col" style={{ backgroundColor: '#242424' }}>
            {/* Navbar fixa no topo */}
            <NavBarBase>
                <AuthenticationNavBar name={user} />
            </NavBarBase>

            <div style={{
                flexGrow: 1,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '20px',
                marginTop: '80px'
            }}>
                <div style={{
                    maxWidth: '600px',
                    width: '100%',
                    backgroundColor: '#2d2d2d',
                    padding: '30px',
                    borderRadius: '10px',
                    color: 'white',
                    position: 'relative'
                }}>
                    <h1 style={{ fontSize: '2.5em', marginBottom: '20px', textAlign: 'center', marginTop: '10px' }}>
                        Perfil do Utilizador
                    </h1>

                    <div style={{ marginBottom: '15px' }}>
                        <h2 style={{ color: '#007bff', marginBottom: '10px', fontSize: '1.5em' }}>
                            Informações Pessoais
                        </h2>
                        <div style={{ display: 'grid', gap: '5px' }}>
                            <p><strong>Nome:</strong> {user}</p>
                            <p><strong>ID:</strong> {userId || 'N/A'}</p>
                            <p><strong>Saldo:</strong> {balance}</p>
                        </div>
                    </div>

                    <div style={{ marginBottom: '15px' }}>
                        <h2 style={{ color: '#007bff', marginBottom: '10px', fontSize: '1.5em' }}>
                            Estatísticas de Jogo
                        </h2>
                        <div style={{ display: 'grid', gap: '5px' }}>
                            <p><strong>Partidas jogadas:</strong> 0</p>
                            <p><strong>Vitórias:</strong> 0</p>
                            <p><strong>Taxa de vitórias:</strong> 0%</p>
                            <p><strong>Melhor mão:</strong> Nenhuma</p>
                        </div>
                    </div>

                    {/* BOTÕES NO FUNDO (Lado a Lado) */}
                    <div style={{ display: 'flex', gap: '15px', justifyContent: 'center', marginTop: '40px' }}>
                        <button
                            onClick={handleOpenDeposit}
                            style={{
                                padding: '10px 20px',
                                backgroundColor: '#007bff',
                                color: 'white',
                                border: 'none',
                                borderRadius: '5px',
                                cursor: 'pointer',
                                fontSize: '1em'
                            }}>
                            Depositar
                        </button>

                        <button
                            onClick={handleCancel}
                            style={{
                                padding: '10px 20px',
                                backgroundColor: '#6c757d', // Cinzento
                                color: 'white',
                                border: 'none',
                                borderRadius: '5px',
                                cursor: 'pointer',
                                fontSize: '1em'
                            }}>
                            Voltar atrás
                        </button>
                    </div>

                    {isDepositModalOpen && (
                        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.7)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000 }}>
                            <div style={{ backgroundColor: '#333', padding: '25px', borderRadius: '10px', width: '300px', textAlign: 'center', border: '1px solid #555' }}>
                                <h3 style={{ marginBottom: '20px', color: 'white' }}>Depositar Créditos</h3>

                                <input
                                    type="number"
                                    value={depositAmount}
                                    onChange={(e) => setDepositAmount(e.target.value)}
                                    placeholder="0"
                                    min="1"
                                    style={{
                                        width: '100%',
                                        padding: '10px',
                                        marginBottom: '20px',
                                        borderRadius: '5px',
                                        border: '1px solid #555',
                                        backgroundColor: '#444',
                                        color: 'white',
                                        fontSize: '1.2em',
                                        textAlign: 'center'
                                    }}
                                />

                                {error && <p style={{ color: '#ff6b6b', fontSize: '0.9em', marginBottom: '15px' }}>{error}</p>}

                                <div style={{ display: 'flex', gap: '10px', justifyContent: 'center' }}>
                                    <button onClick={handleDepositSubmit} disabled={isLoading} style={{ padding: '8px 16px', backgroundColor: isLoading ? '#113d9f' : '#007bff', color: 'white', border: 'none', borderRadius: '5px', cursor: isLoading ? 'not-allowed' : 'pointer', width: '100px' }}>
                                        {isLoading ? '...' : 'OK'}
                                    </button>
                                    <button onClick={() => setIsDepositModalOpen(false)} style={{ padding: '8px 16px', backgroundColor: '#dc3545', color: 'white', border: 'none', borderRadius: '5px', cursor: 'pointer', width: '100px' }}>
                                        Cancelar
                                    </button>
                                </div>
                            </div>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}