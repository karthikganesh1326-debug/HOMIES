
import React from 'react'
import { Navigate } from 'react-router-dom'

function ProtectedRoute({ children }) {

    let token = localStorage.getItem('token')

    if (token) {
        try {
            const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
            if (payload.exp && payload.exp * 1000 <= Date.now()) {
                token = null
            }
        } catch {
            token = null
        }

        if (!token) {
            localStorage.removeItem('token')
            localStorage.removeItem('username')
            localStorage.removeItem('email')
        }
    }

    if (!token) {
        return <Navigate to="/" replace />
    }

    return children
}

export default ProtectedRoute
