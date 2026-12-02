document.addEventListener("DOMContentLoaded", async () => {
    const menu = document.querySelector("#votezyNavbar .navbar-nav");

    if (!menu) return;

    menu.innerHTML = "";

    function addLink(label, href) {
        const li = document.createElement("li");
        li.className = "nav-item";

        const link = document.createElement("a");
        link.className = "nav-link text-white";
        link.href = href;
        link.textContent = label;

        li.appendChild(link);
        menu.appendChild(li);
    }

    addLink("Dashboard", "dashboard.html");

    try {
        const user = await getCurrentUser();

        if (!user) {
            addLink("Voter Login", "login.html");
            addLink("Register", "register.html");
            addLink("Admin Login", "admin-login.html");
            return;
        }

        if (user.role === "ADMIN") {
            addLink("Voters", "voters.html");
            addLink("Candidates", "candidates.html");
            addLink("Results", "results.html");
        }

        if (user.role === "VOTER") {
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
        console.error("Navigation error:", error.message);
        addLink("Home", "index.html");
    }
});