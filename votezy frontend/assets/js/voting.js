document.addEventListener("DOMContentLoaded", async () => {

    const form = document.getElementById("voteForm");
    const button = document.getElementById("castVoteButton");
    const select = document.getElementById("candidateSelect");
    const identity = document.getElementById("voterIdentity");

    try {
        const user = await requireRole("VOTER");

        identity.textContent = "Signed in as: " + user.username;

        const electionResponse = await apiFetch("/api/elections/current");
        const election = await electionResponse.json();

        if (election.status !== "OPEN") {
            identity.textContent = "Voting is currently closed.";
            button.disabled = true;
            return;
        }

        const response = await apiFetch("/api/candidates");
        const candidates = await response.json();

        select.innerHTML =
            '<option value="">Select a Candidate</option>';

        candidates.forEach(candidate => {
            const option = document.createElement("option");

            option.value = candidate.id;
            option.textContent =
                `${candidate.name} (${candidate.party})`;

            select.appendChild(option);
        });

        button.disabled = candidates.length === 0;

    } catch (error) {
        identity.textContent = error.message;
        button.disabled = true;
        return;
    }

    form.addEventListener("submit", async event => {

        event.preventDefault();

        const candidateId = Number(select.value);

        if (!Number.isSafeInteger(candidateId) || candidateId <= 0) {
            showAlert("Warning", "Please select a candidate.", "warning");
            return;
        }

        if (!window.confirm("Confirm your vote? You cannot vote again.")) {
            return;
        }

        button.disabled = true;
        button.textContent = "Submitting...";

        let completed = false;

        try {
            const response = await voterFetch("/api/votes/cast", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({candidateId})
            });

            const result = await response.json();

            completed = true;

            showAlert("Success", result.message, "success");

        } catch (error) {

            if (error.status === 409) {
                completed = true;

                showAlert(
                    "Already Voted",
                    "Your vote has already been recorded.",
                    "warning"
                );
            } else {
                showAlert("Error", error.message, "error");
            }

        } finally {
            button.disabled = completed;

            button.textContent = completed
                ? "Vote Recorded"
                : "Cast Vote";
        }
    });
});