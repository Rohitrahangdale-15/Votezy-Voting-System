let adminAuthorization = null;

function getAdminAuthorization() {
    if (!adminAuthorization) {
        const password = window.prompt(
            "Enter Votezy admin password:"
        );

        if (!password) {
            throw new Error("Admin authentication required.");
        }

        adminAuthorization = "Basic " + btoa("admin:" + password);
    }

    return adminAuthorization;
}

async function adminFetch(url, options = {}) {

    const target = new URL(url, window.location.origin);

    if (
        target.origin !== window.location.origin ||
        !target.pathname.startsWith("/api/")
    ) {
        throw new Error("Invalid backend URL.");
    }

    const headers = new Headers(options.headers || {});
    headers.set("Authorization", getAdminAuthorization());

    const method = (options.method || "GET").toUpperCase();

    if (!["GET", "HEAD", "OPTIONS"].includes(method)) {

        const csrfResponse = await fetch("/api/csrf", {
            headers: {
                Authorization: getAdminAuthorization()
            },
            credentials: "same-origin",
            cache: "no-store",
            redirect: "error"
        });

        if (csrfResponse.status === 401) {
            adminAuthorization = null;
            throw new Error("Incorrect admin password.");
        }

        if (!csrfResponse.ok) {
            throw new Error("Failed to obtain security token.");
        }

        const csrf = await csrfResponse.json();

        headers.set(csrf.headerName, csrf.token);
    }

    const response = await fetch(target.pathname + target.search, {
        ...options,
        headers,
        credentials: "same-origin",
        cache: "no-store",
        redirect: "error"
    });

    if (response.status === 401) {
        adminAuthorization = null;
        throw new Error("Incorrect admin credentials.");
    }

    if (!response.ok) {
        throw new Error("Request failed: " + response.status);
    }

    return response;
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