async function apiFetch(url, options = {}) {
    const target = new URL(url, window.location.origin);

    if (
        target.origin !== window.location.origin ||
        !target.pathname.startsWith("/api/")
    ) {
        throw new Error("Invalid backend URL.");
    }

    const headers = new Headers(options.headers || {});
    const method = (options.method || "GET").toUpperCase();

    if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
        const csrfResponse = await fetch("/api/csrf", {
            credentials: "same-origin",
            cache: "no-store",
            redirect: "error"
        });

        if (!csrfResponse.ok) {
            throw new Error("Unable to obtain security token.");
        }

        const csrf = await csrfResponse.json();
        headers.set(csrf.headerName, csrf.token);
    }

    const response = await fetch(
        target.pathname + target.search,
        {
            ...options,
            headers,
            credentials: "same-origin",
            cache: "no-store",
            redirect: "error"
        }
    );

    if (!response.ok) {
        let message = "Request failed: " + response.status;

        try {
            const error = await response.json();
            message = error.message || error.messageString || message;
        } catch {}

        const error = new Error(message);
        error.status = response.status;
        throw error;
    }

    return response;
}

async function getCurrentUser() {
    try {
        const response = await apiFetch("/api/auth/me");
        return await response.json();
    } catch (error) {
        if (error.status === 401) return null;
        throw error;
    }
}

async function requireAccount() {
    const user = await getCurrentUser();
    if (!user) {
        window.location.replace("login.html");
        throw new Error("Login required.");
    }
    return user;
}

async function accountFetch(url, options = {}) {
    await requireAccount();
    return apiFetch(url, options);
}

async function requireRole(role) {
    const user = await getCurrentUser();

    if (!user) {
        window.location.replace(
            role === "ADMIN"
                ? "login.html"
                : "login.html"
        );

        throw new Error("Login required.");
    }

    if (user.role !== role) {
        throw new Error("Access denied.");
    }

    return user;
}

async function adminFetch(url, options = {}) {
    await requireRole("ADMIN");
    return apiFetch(url, options);
}

async function voterFetch(url, options = {}) {
    await requireRole("VOTER");
    return apiFetch(url, options);
}

async function login(username, password) {
    await apiFetch("/api/auth/login", {
        method: "POST",
        headers: {
            "Content-Type": "application/x-www-form-urlencoded"
        },
        body: new URLSearchParams({
            username,
            password
        })
    });

    return getCurrentUser();
}

async function logout() {
    await apiFetch("/api/auth/logout", {
        method: "POST"
    });

    window.location.replace("index.html");
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[char]));
}