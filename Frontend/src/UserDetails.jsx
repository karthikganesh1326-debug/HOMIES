
import React, { useEffect, useState } from 'react'
import { getCurrentUser } from './services/api'

function UserDetails() {

    const [user, setUser] = useState(null)
    const [error, setError] = useState("")

    useEffect(() => {

        async function fetchUser() {

            try {
                const data = await getCurrentUser()
                setUser(data)
            }
            catch (error) {
                setError(error.message)
            }

        }

        fetchUser()

    }, [])

    if (error) {
        return <p>{error}</p>
    }

    if (!user) {
        return <p>Loading user...</p>
    }

    return (
        <div className="container mt-4">

            <h3>My Account</h3>

            <p>ID: {user.id}</p>

            <p>Username: {user.username}</p>

            <p>Email: {user.email}</p>

        </div>
    )
}

export default UserDetails
