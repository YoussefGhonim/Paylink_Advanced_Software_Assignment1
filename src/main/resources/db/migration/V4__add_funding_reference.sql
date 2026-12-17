ALTER TABLE ledger_entries
ADD COLUMN funding_reference VARCHAR(100);

ALTER TABLE ledger_entries
ADD CONSTRAINT uq_ledger_funding_reference
UNIQUE (funding_reference);