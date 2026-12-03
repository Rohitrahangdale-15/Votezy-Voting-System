async function startDashboard() {
    const byId = id => document.getElementById(id);
    try {
        const user = await getCurrentUser();
        const data = await (await apiFetch("/api/dashboard/summary")).json();
        byId("workspaceLabel").textContent = (user ? "Your workspace: " : "Public demo workspace: ") + data.election.name + " (" + data.election.status + ")";
        byId("voterCount").textContent = data.registeredAccounts;
        byId("candidateCount").textContent = data.candidateCount;
        byId("voteCount").textContent = data.voteCount;
        byId("winnerName").textContent = data.winner.winnerName || "No votes yet";
        byId("winnerParty").textContent = data.winner.winnerParty || "";
        byId("winnerVotes").textContent = data.winner.votes;
        const list = byId("candidateList");
        list.replaceChildren();
        data.candidates.forEach(c => {
            const row = list.insertRow();
            [c.candidateName, c.party, c.votes].forEach(value => row.insertCell().textContent = value);
        });
        new Chart(byId("voteChart"), {
            type: "bar",
            data: {labels: data.distribution.map(c => c.candidateName), datasets: [{label: "Votes", data: data.distribution.map(c => c.votes), backgroundColor: ["#dc3545", "#0d6efd", "#198754", "#ffc107", "#6f42c1"]}]},
            options: {responsive: true, plugins: {legend: {display: false}}, scales: {y: {beginAtZero: true, ticks: {stepSize: 1}}}}
        });
    } catch (error) {
        byId("workspaceLabel").textContent = "Unable to load dashboard: " + error.message;
        ["voterCount", "candidateCount", "voteCount", "winnerName", "winnerParty", "winnerVotes"].forEach(id => byId(id).textContent = "—");
    }
}
startDashboard();
