
import {useNavigate} from 'react-router-dom';
import {useAuthentication} from "../providers/AuthenticationProvider.tsx";
import {AuthenticationNavBar, NavBarBase} from "../components/layout/NavBar.tsx";

export function ProfilePage() {
    const [user] = useAuthentication();
    const userId = localStorage.getItem('userId');
    const navigate = useNavigate();
    const userBalance = localStorage.getItem('userBalance');
    if (!user) {
        return <div>Redirect to login...</div>;

    }

    const handleCancel = () => {
        navigate(-1);
    };

    return (
        <div className="min-h-screen flex flex-col" style={{ backgroundColor: '#242424' }}>
            <NavBarBase>
                <AuthenticationNavBar name={user} />
            </NavBarBase>

            <div style={{
                flexGrow: 1,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '20px'
            }}>
                <div style={{
                    maxWidth: '600px',
                    width: '100%',
                    backgroundColor: '#2d2d2d',
                    padding: '30px',
                    borderRadius: '10px',
                    color: 'white'
                }}>
                    <h1 style={{ fontSize: '2.5em', marginBottom: '20px', textAlign: 'center',  marginTop: '30px' }}>
                        Perfil do Utilizador
                    </h1>

                    <div style={{ marginBottom: '15px' }}>
                        <h2 style={{ color: '#007bff', marginBottom: '10px', fontSize: '1.5em' }}>
                            Informações Pessoais
                        </h2>
                        <div style={{ display: 'grid', gap: '5px' }}>
                            <p><strong>Nome:</strong> {user}</p>
                            <p><strong>ID:</strong> {userId || 'N/A'}</p>
                            <p><strong>Saldo:</strong> {userBalance || '0'} </p>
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
                            <p><strong>Melhor mão:</strong> N/A</p>
                        </div>
                    </div>

                    <div style={{ display: 'flex', gap: '5px', justifyContent: 'center', marginTop: '30px' }}>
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
                    </div>
                </div>
            </div>
        </div>
    );
}