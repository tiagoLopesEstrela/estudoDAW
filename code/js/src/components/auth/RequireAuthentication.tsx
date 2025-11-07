import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../providers/AuthenticationProvider';

export const RequireAuthentication: React.FC<{ children?: React.ReactNode }> = ({ children }) => {
    const { isLoggedIn } = useAuth();
    const loading = false;

    if (loading) {
        return <div>Loading...</div>;
    }

    if (!isLoggedIn) {
        return <Navigate to="/login" replace />;
    }
    return children ? <>{children}</> : <Outlet />;
};

export default RequireAuthentication;