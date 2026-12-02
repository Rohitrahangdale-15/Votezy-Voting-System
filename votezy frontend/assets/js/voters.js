document.addEventListener("DOMContentLoaded", async () => {

    const container = document.getElementById("votersContainer");

    try {
        await requireRole("ADMIN");

        const response = await adminFetch("/api/voters");
        const voters = await response.json();

        container.innerHTML = "";

        voters.forEach(voter => {
            const row = document.createElement("tr");

            [voter.id, voter.name, voter.email].forEach(value => {
                const cell = document.createElement("td");
                cell.textContent = value;
                row.appendChild(cell);
            });

            container.appendChild(row);
        });

        if (voters.length === 0) {
            container.innerHTML =
                '<tr><td colspan="3" class="text-center">No registered voters</td></tr>';
        }

    } catch (error) {
        container.innerHTML = "";

        showAlert(
            "Access Error",
            error.message,
            "error"
        );
    }
});