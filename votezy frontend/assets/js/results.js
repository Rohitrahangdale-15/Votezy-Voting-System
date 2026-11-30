document
	.getElementById("searchResultForm")
	.addEventListener("submit", function (event) {
		event.preventDefault();

		const electionName = document.getElementById("electionName").value;
		const requestData = { electionName: electionName };
		adminFetch(`/api/election-results/declare`, {
			method: "POST",
			headers: { "Content-Type": "application/json" },
			body: JSON.stringify(requestData),
		})
			.then((res) => res.json())
			.then((data) => {
				console.log(data);

				let resultHTML = `
                <div class="card text-center shadow-lg p-4" style="width: 400px;">
                    <h4 class="text-danger">${escapeHTML(data.electionName)}</h4>
                    <p><strong>Total Votes:</strong> ${escapeHTML(data.totalVotes)}</p>
                    <p><strong>Winner:</strong> ${escapeHTML(data.winnerName)}</p>
                    <p><strong>Party:</strong> ${escapeHTML(data.winnerParty)}</p>
                    <p><strong>Votes Obtained:</strong> ${escapeHTML(data.winnerVotes)}</p>
                </div>
            `;
				document.getElementById("resultsContainer").innerHTML = resultHTML;
			})
			.catch((error) => {
				console.log(error);

				showAlert("Error", "Election result not found.", "error");
			});
	});



