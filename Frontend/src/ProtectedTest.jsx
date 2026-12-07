
import React, { useState } from 'react'
import { apiRequest } from './services/api'

function ProtectedTest() {

    const [message, setMessage] = useState("")

    async function testApi() {
        try {
            const data = await apiRequest("/api/test/protected")
            setMessage(data)
        } catch (error) {
            setMessage(error.message)
        }
    }

    return (
        <div className="container mt-4">
            <button
                className="btn btn-primary"
                onClick={testApi}
            >
                Test Protected API
            </button>

            <p className="mt-3">{message}</p>
        </div>
    )
}

export default ProtectedTest
