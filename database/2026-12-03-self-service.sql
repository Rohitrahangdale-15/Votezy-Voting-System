-- ONE-TIME migration from the existing multi-election schema.
-- Run first on votezy-dev, with old local backend stopped.
-- For production, stop all writes, verify a fresh full-data backup, and
-- deploy the matching code before accepting traffic. No votes are deleted.
BEGIN;
LOCK TABLE public.voters, public.elections, public.election_state,
           public.candidates, public.votes IN ACCESS EXCLUSIVE MODE;

DO $$
DECLARE owner_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO owner_count FROM public.voters
    WHERE role = 'ADMIN' AND NULLIF(BTRIM(password_hash), '') IS NOT NULL;
    IF owner_count <> 1 THEN
        RAISE EXCEPTION 'Expected exactly one existing authenticated ADMIN; verify legacy ownership before migrating';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM public.election_state WHERE id = 1) THEN
        RAISE EXCEPTION 'Missing existing election state';
    END IF;
    IF EXISTS (SELECT LOWER(email) FROM public.voters GROUP BY LOWER(email) HAVING COUNT(*) > 1) THEN
        RAISE EXCEPTION 'Duplicate account emails ignoring case; resolve before migration';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'public.votes'::regclass
                   AND conname = 'votezy_unique_election_voter' AND contype = 'u') THEN
        RAISE EXCEPTION 'Missing previous per-election vote uniqueness constraint';
    END IF;
END $$;

ALTER TABLE public.elections ADD COLUMN owner_id BIGINT REFERENCES public.voters(id);
UPDATE public.elections SET owner_id = (
    SELECT id FROM public.voters WHERE role = 'ADMIN'
    AND NULLIF(BTRIM(password_hash), '') IS NOT NULL
);
ALTER TABLE public.elections ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE public.elections ADD CONSTRAINT votezy_election_owner_id_unique UNIQUE (owner_id, id);
CREATE UNIQUE INDEX votezy_voter_email_lower_unique ON public.voters (LOWER(email));

CREATE TABLE public.election_workspaces (
    owner_id BIGINT PRIMARY KEY REFERENCES public.voters(id),
    current_election_id BIGINT NOT NULL UNIQUE,
    CONSTRAINT votezy_workspace_election_owner_fk
        FOREIGN KEY (owner_id, current_election_id)
        REFERENCES public.elections(owner_id, id)
);

-- Retain the old current election and all historical records for its owner.
INSERT INTO public.election_workspaces (owner_id, current_election_id)
SELECT e.owner_id, e.id FROM public.election_state s
JOIN public.elections e ON e.id = s.current_election_id WHERE s.id = 1;

-- Give every other existing account a blank personal draft.
WITH drafts AS (
    INSERT INTO public.elections (owner_id, name, status)
    SELECT v.id, 'My first election', 'DRAFT'
    FROM public.voters v
    WHERE NOT EXISTS (SELECT 1 FROM public.election_workspaces w WHERE w.owner_id = v.id)
    RETURNING owner_id, id
)
INSERT INTO public.election_workspaces (owner_id, current_election_id)
SELECT owner_id, id FROM drafts;

-- election_state is retained as a read-only pointer to the original demo owner.
-- Existing orphan votes remain intact; no voter FK is added to legacy votes.
COMMIT;
