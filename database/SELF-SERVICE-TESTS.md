# Self-service development verification

Run ONLY against the separate `votezy-dev` database. Use fictional candidates and test-only accounts. Stop the previous local backend, take a development snapshot if you need its records, and apply `2026-12-03-self-service.sql` once before starting the new backend. The migration assumes the previous election-management schema and exactly one existing authenticated ADMIN; do not bypass its checks.

## Read-only post-migration check

```sql
SELECT (SELECT COUNT(*) FROM public.voters) AS accounts,
       (SELECT COUNT(*) FROM public.election_workspaces) AS workspaces,
       (SELECT COUNT(*) FROM public.candidates) AS candidates,
       (SELECT COUNT(*) FROM public.votes) AS votes,
       (SELECT COUNT(*) FROM public.elections WHERE owner_id IS NULL) AS missing_owners;
```

Accounts and workspaces should match, missing_owners should be zero, and candidate/vote counts should match the pre-migration counts. Old elections are owned by the sole pre-existing management account. New registrations receive an empty draft in the same transaction as account creation.

## Browser tests (two independent browser sessions)

1. Register two fictional test accounts (A and B) with unique example.com emails and locally chosen passwords. Use separate browser profiles or a normal window and an Incognito window. Both should see Manage Candidates, Cast Vote and Results after login; neither gets ADMIN or access to the platform-wide voter directory.
2. A: rename the initial draft, add two fictional candidates, edit one party, then delete and re-add a candidate. Before opening, confirm the dashboard shows A's two candidates and zero votes. B: confirm B has a different empty draft; create B's two distinct candidates. A's candidates must remain unchanged.
3. On A's management page, open browser console and record the current election ID and a candidate ID: `console.log(await (await apiFetch('/api/elections/current')).json(), await (await apiFetch('/api/candidates')).json())`. IDs are not secrets. While still in draft, in B's console run the following with actual A IDs (replace 123 and 456). Every request must be rejected; never run these against a real election:

```javascript
await apiFetch('/api/elections/open?expectedElectionId=123', {method:'POST'}).catch(e=>console.log(e.status,e.message));
await apiFetch('/api/candidates/delete/456?expectedElectionId=123', {method:'DELETE'}).catch(e=>console.log(e.status,e.message));
await apiFetch('/api/candidates/456').catch(e=>console.log(e.status,e.message));
await apiFetch('/api/voters').catch(e=>console.log(e.status,e.message));
```

Expected: 409, 409, 404, 403 respectively. Confirm A's draft and candidates are unchanged. Test an unauthenticated management request too (must not succeed).
4. Open A's fictional election. B's Cast Vote page should list A's open election; select it, cast one demonstration vote, reload and confirm Vote Recorded. A's dashboard should show one vote, B's own dashboard still zero. Confirm a repeated API submission returns 409, not another vote. Confirm candidate edit and deletion while OPEN are rejected. Close A and confirm B cannot cast another vote in the closed election.
5. A: create a new draft; archived results for the old election remain available. B must not be able to read A's archived results via `/api/election-results/history/{id}` (404). Open a new fictional election and verify B can vote once in it despite having voted in the previous one.
6. Check the original management account still sees its historical elections. Guest dashboard intentionally shows only the original public demo workspace. The global registered-account count is not a count of eligible voters in one election.

Do not deploy until the Maven build, migration, two-account tests and old-data checks pass. Production requires a fresh full-data backup and stopping traffic from the old backend before running the migration; do not resume an incompatible old backend against the migrated schema. This is a demonstration application, not a certified voting system.
