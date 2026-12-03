document.addEventListener("DOMContentLoaded", async () => {
    const byId = id => document.getElementById(id);
    const form = byId("voteForm"), button = byId("castVoteButton");
    const elections = byId("electionSelect"), select = byId("candidateSelect");
    const message = byId("ballotMessage");
    let ballot = null, version = 0, submitting = false;

    async function loadBallot() {
        const attempt = ++version;
        ballot = null;
        button.disabled = true;
        button.textContent = "Cast Vote";
        select.disabled = true;
        select.replaceChildren(new Option("Select a Candidate", ""));
        message.textContent = "";
        if (!elections.value) return;
        try {
            const result = await (await apiFetch(`/api/votes/ballot/${encodeURIComponent(elections.value)}`)).json();
            if (attempt !== version) return;
            ballot = result;
            for (const c of result.candidates) select.add(new Option(`${c.name} (${c.party})`, c.id));
            if (result.hasVoted) {
                message.textContent = "You have already voted in this election.";
                button.textContent = "Vote Recorded";
                return;
            }
            select.disabled = false;
            button.disabled = !result.candidates.length;
        } catch (error) {
            if (attempt === version) message.textContent = error.message;
        }
    }
    elections.addEventListener("change", loadBallot);
    form.addEventListener("submit", async event => {
        event.preventDefault();
        if (!ballot || submitting || ballot.hasVoted) return;
        const electionId = Number(ballot.election.id), candidateId = Number(select.value);
        if (!Number.isSafeInteger(candidateId) || candidateId <= 0) return;
        if (!confirm("Record your demonstration vote in this election?")) return;
        submitting = true;
        elections.disabled = select.disabled = button.disabled = true;
        button.textContent = "Submitting...";
        let success = false, errorMessage = "";
        try {
            await apiFetch("/api/votes/cast", {method: "POST", headers: {"Content-Type":"application/json"},
                body: JSON.stringify({electionId, candidateId})});
            success = true;
        } catch (error) { errorMessage = error.message; }
        finally {
            submitting = false;
            elections.disabled = false;
            await loadBallot();
            if (success) {
                button.disabled = true;
                select.disabled = true;
                button.textContent = "Vote Recorded";
                message.textContent = "Demonstration vote recorded.";
            } else if (errorMessage) message.textContent = errorMessage;
        }
    });
    try {
        const user = await requireAccount();
        byId("voterIdentity").textContent = "Signed in as: " + user.username;
        const open = await (await apiFetch("/api/elections/open-list")).json();
        elections.replaceChildren(new Option("Select an open election", ""));
        open.forEach(e => elections.add(new Option(`${e.name} (#${e.id})`, e.id)));
        elections.disabled = false;
        if (!open.length) message.textContent = "No open elections. Create and open one in Manage Candidates.";
        const own = await (await apiFetch("/api/elections/current")).json();
        if (open.some(e => e.id === own.id)) {
            elections.value = String(own.id);
            await loadBallot();
        }
    } catch (error) { message.textContent = error.message; }
});
