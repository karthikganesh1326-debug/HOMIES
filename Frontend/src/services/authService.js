
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || "http://localhost:8080").replace(/\/+$/, "");
const API_URL = `${API_BASE_URL}/api/auth`;

async function authRequest(path, userData) {
    let response;
    try {
        response = await fetch(`${API_URL}/${path}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(userData)
        });
    } catch {
        throw new Error("Could not connect to HOMIE. Check that the backend is running on port 8080.");
    }

    const contentType = response.headers.get("content-type");
    const data = contentType?.includes("application/json")
        ? await response.json()
        : await response.text();

    if (!response.ok) {
        const error = new Error(typeof data === "string"
            ? data
            : data.message || data.detail || data.error || "Request failed");
        error.status = response.status;
        error.data = data;
        throw error;
    }

    return data;
}

export async function registerUser(userData) {
    return authRequest("register", userData);
}

export async function verifyRegistrationOtp(data) {
    return authRequest("register/verify-otp", data);
}

export async function loginUser(userData) {
    return authRequest("login", userData);
}

export async function requestPasswordReset(email) {
    return authRequest("password/forgot/request-otp", { email });
}

export async function verifyPasswordResetOtp(email, otp) {
    return authRequest("password/forgot/verify-otp", { email, otp });
}

export async function resetPassword(data) {
    return authRequest("password/forgot/reset", data);
}

export async function googleLogin(idToken) {
    return authRequest("google", { idToken });
}
