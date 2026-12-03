document.addEventListener("DOMContentLoaded", async () => {

    const menu = document.querySelector("#votezyNavbar .navbar-nav");

    if (!menu) return;

    menu.replaceChildren();

    function addLink(label, href) {

        const li = document.createElement("li");
        li.className = "nav-item";

        const link = document.createElement("a");
        link.className = "nav-link text-white";
        link.href = href;
        link.textContent = label;

        li.appendChild(link);
        menu.appendChild(li);

        return li;
    }

    addLink("Dashboard", "dashboard.html");

    const candidates = addLink(
        "Candidates",
        "dashboard.html#candidateList"
    );

    const loginLink = addLink("Login", "login.html");
    const registerLink = addLink("Register", "register.html");

    try {

        const user = await getCurrentUser();

        if (!user) return;

        loginLink.remove();
        registerLink.remove();

        if (user.role === "ADMIN") {

            candidates.remove();

            addLink("Voters", "voters.html");
            addLink("Manage Candidates", "candidates.html");
            addLink("Results", "results.html");

        } else if (user.role === "VOTER") {

            addLink("Cast Vote", "voting.html");

        }

        const li = document.createElement("li");
        li.className = "nav-item";

        const button = document.createElement("button");

        button.className = "btn btn-outline-light ms-lg-2";
        button.textContent = "Logout";
        button.type = "button";

        button.addEventListener("click", async () => {

            button.disabled = true;

            try {
                await logout();
            } catch (error) {
                alert(error.message);
                button.disabled = false;
            }
        });

        li.appendChild(button);
        menu.appendChild(li);

    } catch (error) {

        console.error("Session check failed:", error.message);

        // Keep public navigation available
        // even when the backend is unavailable.
    }
});