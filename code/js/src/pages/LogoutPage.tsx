import React, {useEffect} from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuthentication } from '../providers/AuthenticationProvider';

export const LogoutPage: React.FC = () => {
    const [logout] = useAuthentication();
    const navigate = useNavigate();

    useEffect(() => {
        // @ts-ignore
        logout();

        navigate('/login', { replace: true });

    }, [logout, navigate]);

    return (
        <div style={{ textAlign: 'center', marginTop: '50px' }}>
            <h1>A Terminar Sessão...</h1>
        </div>
    );
};