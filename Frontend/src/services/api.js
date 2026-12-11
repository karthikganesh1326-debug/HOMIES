
const API_URL = (import.meta.env.VITE_API_BASE_URL || "http://localhost:8080").replace(/\/+$/, "");
const pendingGetRequests = new Map();

function logAuthDiagnostic(event, details) {
    try {
        if (localStorage.getItem("homie:auth-debug") === "true") {
            console.info("[HOMIE auth debug]", event, details);
        }
    } catch {
        // Diagnostics must never affect an application request.
    }
}

export function apiRequest(endpoint, options = {}) {
    const method = (options.method || "GET").toUpperCase();
    const token = localStorage.getItem("token");
    if (method === "GET" && !options.signal) {
        const key = `${token || "anonymous"}:${endpoint}:${Boolean(options.preserveSessionOnUnauthorized)}`;
        const existing = pendingGetRequests.get(key);
        if (existing) return existing;
        const request = performApiRequest(endpoint, options, token);
        pendingGetRequests.set(key, request);
        request.finally(() => {
            if (pendingGetRequests.get(key) === request) pendingGetRequests.delete(key);
        }).catch(() => {});
        return request;
    }
    return performApiRequest(endpoint, options, token);
}

async function performApiRequest(endpoint, options, token) {
    const { preserveSessionOnUnauthorized = false, ...requestOptions } = options;

    const response = await fetch(`${API_URL}${endpoint}`, {
        ...requestOptions,
        headers: {
            ...options.headers,
            ...(options.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
            ...(token && { Authorization: `Bearer ${token}` })
        }
    });

    const contentType = response.headers.get("content-type");

    const data = contentType?.includes("application/json")
        ? await response.json()
        : await response.text();

    if (!response.ok) {
        const currentToken = localStorage.getItem("token");
        const rejectedTokenIsCurrent = token && currentToken === token;
        if (response.status === 401 || response.status === 403) {
            logAuthDiagnostic("protected API rejected", {
                method: requestOptions.method || "GET",
                endpoint,
                status: response.status,
                requestHadToken: Boolean(token),
                rejectedTokenIsCurrent: Boolean(rejectedTokenIsCurrent),
                responseCode: typeof data === "object" && data ? data.code || null : null,
            });
        }
        if (response.status === 403 && data?.code === "ACCOUNT_SUSPENDED" && rejectedTokenIsCurrent) {
            localStorage.removeItem("token");
            localStorage.removeItem("username");
            localStorage.removeItem("email");
            sessionStorage.setItem("homie:suspension", JSON.stringify({ reason: data.reason, supportEmail: data.supportEmail }));
            window.dispatchEvent(new Event("homie:auth-changed"));
            window.location.assign("/account-suspended");
        }
        // An older request can finish after a user has signed in again. Only
        // invalidate the session when the rejected token is still current;
        // otherwise a stale 401 (or suspension response) can erase the new JWT.
        const explicitlyRejectedToken = response.status === 401
            && typeof data === "object"
            && data !== null
            && data.message === "Invalid or expired token";
        if (explicitlyRejectedToken && !preserveSessionOnUnauthorized && rejectedTokenIsCurrent) {
            localStorage.removeItem("token");
            localStorage.removeItem("username");
            localStorage.removeItem("email");
            window.dispatchEvent(new Event("homie:auth-changed"));
            window.location.assign("/");
        }
        throw new Error(
            typeof data === "string"
                ? data
                : data.message || data.detail || data.error || "Request failed"
        );
    }

    return data;
}

// Current logged-in user
export async function getCurrentUser() {
    return apiRequest("/api/users/me");
}

export async function getUsers() {
    return apiRequest("/api/users");
}

export async function getUserSuggestions(page = 0, size = 8) {
    return apiRequest(`/api/users/suggestions?page=${page}&size=${size}`);
}

export async function getUserById(userId) {
    return apiRequest(`/api/users/${userId}`);
}

// Find backend user using username
export async function getUserByUsername(username) {
    return apiRequest(
        `/api/users/username/${encodeURIComponent(username)}`
    );
}

// Get followers
export async function getFollowers(userId) {
    return apiRequest(`/api/follows/${userId}/followers`);
}

// Get following
export async function getFollowing(userId) {
    return apiRequest(`/api/follows/${userId}/following`);
}

// Follow
export async function followUser(userId) {
    const result = await apiRequest(`/api/follows/${userId}`, {
        method: "POST"
    });
    window.dispatchEvent(new Event("homie:follow-changed"));
    return result;
}

// Unfollow
export async function unfollowUser(userId) {
    const result = await apiRequest(`/api/follows/${userId}`, {
        method: "DELETE"
    });
    window.dispatchEvent(new Event("homie:follow-changed"));
    return result;
}

export async function getFollowStatus(userId) { return apiRequest(`/api/follows/${userId}/status`); }
export async function getFollowRequests() { return apiRequest("/api/follows/requests"); }
export async function acceptFollowRequest(userId) {
    const result = await apiRequest(`/api/follows/requests/${userId}/accept`, { method: "POST" });
    window.dispatchEvent(new Event("homie:follow-changed"));
    return result;
}
export async function rejectFollowRequest(userId) {
    const result = await apiRequest(`/api/follows/requests/${userId}`, { method: "DELETE" });
    window.dispatchEvent(new Event("homie:follow-changed"));
    return result;
}

// Remove follower
export async function removeFollower(followerId) {
    return apiRequest(`/api/follows/followers/${followerId}`, {
        method: "DELETE"
    });
}

// Update profile in MySQL
export async function updateUserProfile(profileData) {
    return apiRequest("/api/users/profile", {
        method: "PUT",
        body: JSON.stringify(profileData)
    });
}

export async function requestMyAccountDeletionOtp() {
    return apiRequest("/api/users/me/delete/request-otp", { method: "POST" });
}

export async function deleteMyAccount(otp) {
    return apiRequest("/api/users/me", {
        method: "DELETE",
        body: JSON.stringify({ otp })
    });
}
export async function updateAccountPrivacy(privateAccount) {
    const result = await apiRequest("/api/users/privacy", { method: "PUT", body: JSON.stringify({ privateAccount }) });
    window.dispatchEvent(new Event("homie:follow-changed"));
    return result;
}

export async function getPosts() { return apiRequest("/api/posts"); }
export async function createPost(postData) {
    return apiRequest("/api/posts", { method: "POST", body: JSON.stringify(postData) });
}
export async function updatePost(postId, postData) {
    return apiRequest(`/api/posts/${postId}`, { method: "PUT", body: JSON.stringify(postData) });
}
export async function deletePost(postId) {
    return apiRequest(`/api/posts/${postId}`, { method: "DELETE" });
}
export async function togglePostLike(postId) {
    return apiRequest(`/api/posts/${postId}/like`, { method: "POST" });
}
export async function togglePostSave(postId) {
    return apiRequest(`/api/posts/${postId}/save`, { method: "POST" });
}
export async function getPostComments(postId) {
    return apiRequest(`/api/posts/${postId}/comments`);
}
export async function addPostComment(postId, content) {
    return apiRequest(`/api/posts/${postId}/comments`, { method: "POST", body: JSON.stringify({ content }) });
}
export async function deletePostComment(commentId) {
    return apiRequest(`/api/comments/${commentId}`, { method: "DELETE" });
}

export async function getReels() { return apiRequest("/api/reels"); }
export async function createReel(videoFile, caption) {
    const formData = new FormData()
    formData.append("video", videoFile)
    formData.append("caption", caption)
    return apiRequest("/api/reels", { method: "POST", body: formData })
}
export async function toggleReelLike(reelId) {
    return apiRequest(`/api/reels/${reelId}/like`, { method: "POST" });
}
export async function deleteReel(reelId) {
    return apiRequest(`/api/reels/${reelId}`, { method: "DELETE" });
}
export async function recordReelView(reelId) {
    return apiRequest(`/api/reels/${reelId}/view`, { method: "POST" });
}
export async function getStories() { return apiRequest("/api/stories"); }
export async function submitReport(targetType, targetId, reason, details = "") {
    return apiRequest("/api/reports", {
        method: "POST",
        body: JSON.stringify({ targetType, targetId, reason, details })
    });
}
export async function createVerificationOrder() {
    return apiRequest("/api/payment/create-order", { method: "POST" });
}
export async function verifyVerificationPayment(paymentData) {
    return apiRequest("/api/payment/verify", { method: "POST", body: JSON.stringify(paymentData) });
}
export async function getVerificationStatus() {
    return apiRequest("/api/user/verification-status");
}
export async function deleteStory(storyId) {
    return apiRequest(`/api/stories/${storyId}`, {
        method: "DELETE",
        preserveSessionOnUnauthorized: true
    });
}
export async function createStory(image) {
    const result = await apiRequest("/api/stories", { method: "POST", body: JSON.stringify({ image }) });
    window.dispatchEvent(new Event("homie:stories-changed"));
    return result;
}
