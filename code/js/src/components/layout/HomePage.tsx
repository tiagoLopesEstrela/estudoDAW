
import { Link } from "react-router-dom";
import { useAuthentication } from "../../providers/AuthenticationProvider.tsx";
import '../../styles/App.css';

export function HomePage() {
    const [user] = useAuthentication();

    return (
        <div className="min-h-screen flex flex-col" style={{ backgroundColor: '#242424' }}>
            <nav className="navbar">
                <div className="logo-text">
                    🎲 PokerDice
                </div>
                <div className="nav-links">
                    {user ? (
                        <>
                            <span style={{color: 'white', alignSelf: 'center', marginRight: '10px'}}>Olá, {user}</span>
                            <Link to="/lobbies" className="nav-btn btn-register">Jogar</Link>
                            <Link to="/profile" className="nav-btn btn-login">Perfil</Link>
                            <Link to="/logout" className="nav-btn btn-logout">Sair</Link>
                        </>
                    ) : (
                        <>
                            <Link to="/login" className="nav-btn btn-login">Login</Link>
                            <Link to="/register" className="nav-btn btn-register">Registar Conta</Link>
                        </>
                    )}
                </div>
            </nav>

            <div style={{
                flexGrow: 1,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                marginTop: '60px',
                width: '100%'
            }}>
                <div style={{
                    maxWidth: '800px',
                    textAlign: 'center',
                    padding: '0 20px'
                }}>
                    <h1 style={{ fontSize: '4em', marginBottom: '20px', color: 'white', lineHeight: '1.1' }}>
                        Bem-vindo ao <br />
                        <span style={{ color: '#007bff' }}>PokerDice</span>
                    </h1>
                    <p style={{ fontSize: '1.3em', color: '#ccc', marginBottom: '40px', lineHeight: '1.6' }}>
                        Um jogo de estratégia, dados e apostas.
                        <br />
                        Junta-te a uma sala e desafia os teus amigos!
                    </p>

                    {!user && (
                        <Link
                            to="/register"
                            className="nav-btn btn-register"
                            style={{ fontSize: '1.1em', padding: '15px 40px' }}
                        >
                            Começar a Jogar Agora
                        </Link>
                    )}

                    {user && (
                        <Link
                            to="/lobbies"
                            className="nav-btn btn-register"
                            style={{ fontSize: '1.1em', padding: '15px 40px', backgroundColor: '#28a745' }}
                        >
                            Ver Salas Disponíveis
                        </Link>
                    )}

                    <Footer />
                </div>
            </div>
        </div>
    );
}

function Footer() {
    return (
        <footer style={{
            marginTop: '80px',
            borderTop: '1px solid #444',
            paddingTop: '20px',
            color: '#666',
            width: '100%',
            textAlign: 'center'
        }}>
            <p style={{ fontSize: '0.9em', marginBottom: '5px' }}>Desenvolvido por:</p>
            <p style={{ color: '#888' }}>Luka Roca • Tiago Estrela • Daniel Pereira</p>
        </footer>
    );
}