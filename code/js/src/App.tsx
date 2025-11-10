import {createBrowserRouter, RouterProvider} from 'react-router-dom';
import {AuthenticationProvider} from './providers/AuthenticationProvider';
import {RequireAuthentication} from './components/auth/RequireAuthentication';
import {AppLayout} from './layouts/AppLayout';

import {AboutPage} from './pages/AboutPage';
import {HomePage} from './pages/HomePage';
import {InvitationsPage} from './pages/InvitationsPage';
import {LobbiesPage} from './pages/LobbiesPage';
import {LobbyCreationPage} from './pages/LobbyCreationPage';
import {LobbyDetailPage} from './pages/LobbyDetailPage';
import {LoginPage} from './components/auth/LoginPage.tsx';
import {LogoutPage} from './pages/LogoutPage';
import {MatchPage} from './pages/MatchPage';
import {ProfilePage} from './pages/ProfilePage';
import {RegisterPage} from './components/auth/RegisterPage.tsx';
import {ErrorPage} from './pages/ErrorPage';

const router = createBrowserRouter([
    {
        element: <AppLayout/>,
        errorElement: <ErrorPage/>,
        children: [
            {path: '/', element: <HomePage/>},
            {path: '/login', element: <LoginPage/>},
            {path: '/register/:inviteCode?', element: <RegisterPage/>},
            {path: '/about', element: <AboutPage/>},

            {
                element: <RequireAuthentication/>,
                children: [
                    {path: '/profile', element: <ProfilePage/>},
                    {path: '/invitations', element: <InvitationsPage/>},
                    {path: '/logout', element: <LogoutPage/>},

                    {path: '/lobbies', element: <LobbiesPage/>},
                    {path: '/lobbies/create', element: <LobbyCreationPage/>},
                    {path: '/lobby/:lobbyId', element: <LobbyDetailPage/>},
                    {path: '/match/:matchId', element: <MatchPage/>},
                ]
            }
        ]
    }
]);


export function App() {
    return (
        <AuthenticationProvider>
            <RouterProvider router={router}/>
        </AuthenticationProvider>
    )
}