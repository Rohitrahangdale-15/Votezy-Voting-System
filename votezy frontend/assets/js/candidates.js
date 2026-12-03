document.addEventListener("DOMContentLoaded", async () => {

    const byId = id => document.getElementById(id);

    let election = null;
    let busy = true;

    const form = byId("candidateForm");
    const container = byId("candidatesContainer");

    function notify(message, success = true) {

        const box = byId("electionMessage");

        box.className = success
            ? "alert alert-success"
            : "alert alert-danger";

        box.textContent = message;
    }

    function updateControls() {

        const draft = election?.status === "DRAFT";
        const open = election?.status === "OPEN";
        const closed = election?.status === "CLOSED";

        byId("openElectionBtn").disabled = busy || !draft;
        byId("closeElectionBtn").disabled = busy || !open;
        byId("createElectionBtn").disabled = busy || !(closed || draft);
        byId("newElectionName").disabled = busy || !(closed || draft);

        byId("createElectionBtn").textContent = draft ? "Rename Draft" : "Create Election";

        form.querySelectorAll("input, button")
            .forEach(element => {
                element.disabled = busy || !draft;
            });

        container.querySelectorAll("button")
            .forEach(button => {
                button.disabled = busy || !draft;
            });
    }

    function renderCandidates(candidates) {

        container.replaceChildren();

        candidates.forEach(candidate => {

            const row = document.createElement("tr");

            [candidate.id, candidate.name, candidate.party]
                .forEach(value => {

                    const cell = document.createElement("td");
                    cell.textContent = value;
                    row.appendChild(cell);
                });

            const actions = document.createElement("td");

            const edit = document.createElement("button");

            edit.className = "btn btn-primary btn-sm me-2";
            edit.textContent = "Edit";
            edit.disabled = true;

            edit.addEventListener("click", () => {

                const name = prompt(
                    "Candidate name:", candidate.name
                );

                if (name === null || !name.trim()) return;

                const party = prompt(
                    "Party name:", candidate.party
                );

                if (party === null || !party.trim()) return;

                perform(async () => {

                    await accountFetch(
                        `/api/candidates/update/${candidate.id}?expectedElectionId=${candidate.electionId}`,
                        {
                            method: "PUT",
                            headers: {
                                "Content-Type": "application/json"
                            },
                            body: JSON.stringify({
                                name: name.trim(),
                                party: party.trim()
                            })
                        }
                    );

                }, "Candidate updated successfully.");
            });

            const remove = document.createElement("button");

            remove.className = "btn btn-danger btn-sm";
            remove.textContent = "Delete";
            remove.disabled = true;

            remove.addEventListener("click", () => {

                if (!confirm("Remove this draft candidate?")) return;

                perform(async () => {

                    await accountFetch(
                        `/api/candidates/delete/${candidate.id}?expectedElectionId=${candidate.electionId}`,
                        { method: "DELETE" }
                    );

                }, "Candidate removed successfully.");
            });

            actions.append(edit, remove);
            row.appendChild(actions);

            container.appendChild(row);
        });
    }

    async function refresh() {

        election = await (
            await accountFetch("/api/elections/current")
        ).json();

        byId("currentElectionName").textContent = election.name;
        byId("electionStatus").textContent = election.status;

        const candidates = await (
            await accountFetch("/api/candidates")
        ).json();

        renderCandidates(candidates);

        const history = await (
            await accountFetch("/api/elections/history")
        ).json();

        const select = byId("electionHistory");

        select.replaceChildren(
            new Option("Select previous election", "")
        );

        history.forEach(item => {
            select.add(new Option(item.name, item.id));
        });

        updateControls();
    }

    async function perform(action, message) {

        if (busy) return;

        busy = true;
        updateControls();

        try {

            await action();

            await refresh();

            notify(message);

        } catch (error) {

            notify(error.message, false);

        } finally {

            busy = false;
            updateControls();
        }
    }

    byId("closeElectionBtn").addEventListener("click", () => {

        if (!confirm(
            "Close this election? Previous votes will be preserved."
        )) return;

        perform(async () => {

            await accountFetch(`/api/elections/close?expectedElectionId=${election.id}`, {
                method: "POST"
            });

        }, "Election closed successfully.");
    });

    byId("createElectionBtn").addEventListener("click", () => {

        const name = byId("newElectionName").value.trim();

        if (!name) {
            notify("Enter an election name.", false);
            return;
        }

        perform(async () => {

            await accountFetch(`/api/elections/create?expectedElectionId=${election.id}`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ name })
            });

            byId("newElectionName").value = "";

        }, "Draft election saved.");
    });

    byId("openElectionBtn").addEventListener("click", () => {

        if (!confirm(
            "Open voting? Candidate details will be locked."
        )) return;

        perform(async () => {

            await accountFetch(`/api/elections/open?expectedElectionId=${election.id}`, {
                method: "POST"
            });

        }, "Voting is now open.");
    });

    form.addEventListener("submit", event => {

        event.preventDefault();

        const name = byId("candidateName").value.trim();
        const party = byId("party").value.trim();

        if (!name || !party) return;

        perform(async () => {

            await accountFetch(`/api/candidates/add?expectedElectionId=${election.id}`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ name, party })
            });

            form.reset();

        }, "Candidate added successfully.");
    });

    byId("viewHistoryBtn").addEventListener("click", async () => {

        const id = byId("electionHistory").value;

        if (!id) {
            notify("Select a previous election.", false);
            return;
        }

        try {

            const result = await (
                await accountFetch(
                    `/api/election-results/history/${id}`
                )
            ).json();

            const output = byId("historyResult");

            output.replaceChildren();

            const heading = document.createElement("h5");
            heading.textContent = result.election.name;

            const total = document.createElement("p");
            total.textContent = "Total Votes: " + result.totalVotes;

            const table = document.createElement("table");
            table.className = "table table-bordered";

            const header = table.insertRow();

            ["Candidate", "Party", "Votes"].forEach(label => {

                const cell = document.createElement("th");
                cell.textContent = label;
                header.appendChild(cell);
            });

            result.candidates.forEach(candidate => {

                const row = table.insertRow();

                [
                    candidate.candidateName ?? candidate.name,
                    candidate.partyName ?? candidate.party,
                    candidate.votes ?? candidate.voteCount ??
                    candidate.votesObtained ?? candidate.totalVotes
                ].forEach(value => {

                    row.insertCell().textContent =
                        value ?? "Unavailable";
                });
            });

            output.append(heading, total, table);

        } catch (error) {

            notify(error.message, false);
        }
    });

    updateControls();

    try {

        await requireAccount();

        await refresh();

        busy = false;

    } catch (error) {

        notify(error.message, false);
    }

    updateControls();
});