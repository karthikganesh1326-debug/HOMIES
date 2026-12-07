
import React, { useState, useEffect } from 'react'
import ProtectedTest from './ProtectedTest'
import AppShell from './AppShell'
import Layout from './Layout'
import Search from './Search'
import { createBrowserRouter, RouterProvider } from 'react-router-dom'
import Profile from './Profile'
import Reels from './Reels'
import Postnewtemplate from './Postnewtemplate'
import Reelnewtemplate from './Reelnewtemplate'
import Premium from './Premium'
import Messages from './Messages'
import Join from './Join'
import Register from './Register'
import Login from './Login'
import ForgotPassword from './ForgotPassword'
import UserDetails from './UserDetails'
import { getCurrentUser, getFollowing } from './services/api'

import ProtectedRoute from './components/ProtectedRoute'
import Admin from './Admin'
import SuspendedAccount from './SuspendedAccount'

function App() {

    const [following, setfollowing] = useState([])

    useEffect(() => {
        async function loadFollowing() {
            if (!localStorage.getItem('token')) {
                setfollowing([])
                return
            }
            try {
                const currentUser = await getCurrentUser()
                const relationships = await getFollowing(currentUser.id)
                setfollowing(relationships.map(item => Number(item.followingId)))
            } catch (error) {
                console.error('Unable to load following list:', error)
            }
        }

        loadFollowing()
        window.addEventListener('homie:auth-changed', loadFollowing)
        return () => window.removeEventListener('homie:auth-changed', loadFollowing)
    }, [])


    let router = createBrowserRouter([
        { path: '/admin/*', element: <Admin /> },
        { path: '/account-suspended', element: <SuspendedAccount /> },
        { path: '/register', element: <Register /> },
        { path: '/', element: <Login /> },
        { path: '/forgot-password', element: <ForgotPassword /> },
        {
            element: <ProtectedRoute><AppShell following={following} setfollowing={setfollowing} /></ProtectedRoute>,
            children: [
                { path: '/home', element: <Layout following={following} setfollowing={setfollowing} /> },
                { path: '/search', element: <Search following={following} setfollowing={setfollowing} /> },
                { path: '/userprofile', element: <Profile following={following} setfollowing={setfollowing} /> },
                { path: '/userprofile/:id', element: <Profile following={following} setfollowing={setfollowing} /> },
                { path: '/reels', element: <Reels /> },
                { path: '/create/post', element: <Postnewtemplate /> },
                { path: '/create/reel', element: <Reelnewtemplate /> },
                { path: '/premium', element: <Premium /> },
                { path: '/messages', element: <Messages /> },
                { path: '/join', element: <Join /> },
                { path: '/test-api', element: <ProtectedTest /> },
                { path: '/my-account', element: <UserDetails /> }
            ]
        }
    ])


    return (
        <>
            <RouterProvider router={router} />
        </>
    )
}

export default App
