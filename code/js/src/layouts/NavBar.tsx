import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../providers/AuthenticationProvider';

export const Navbar: React.FC = () => {
    const { isLoggedIn, user } = useAuth();

    return (
        <nav style={{ padding: '10px 20px', background: '#333', color: 'white', display: 'flex', justifyContent: 'space-between' }}>

            {/* Links de Navegação */}
            <div>
                <Link to="/" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>Home</Link>
                <Link to="/about" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>About</Link>
                <Link to="/lobbies" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>Lobbies</Link>
            </div>

            {/* Links de Utilizador (Condicionais) */}
            <div>
                {isLoggedIn ? (
                    <>
                        <span style={{ marginRight: '15px' }}>👤 {user?.name} (💰 {user?.balance})</span>
                        <Link to="/profile" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>Perfil</Link>
                        <Link to="/invitations" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>Convites</Link>
                        <Link to="/logout" style={{ color: '#ff8888', textDecoration: 'none' }}>Logout</Link>
                    </>
                ) : (
                    <>
                        <Link to="/login" style={{ color: 'white', marginRight: '15px', textDecoration: 'none' }}>Login</Link>
                        <Link to="/register" style={{ color: 'white', textDecoration: 'none' }}>Registo</Link>
                    </>
                )}
            </div>
        </nav>
    );
};