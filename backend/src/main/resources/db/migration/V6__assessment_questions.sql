ALTER TABLE test_presets ADD COLUMN IF NOT EXISTS question_codes_json JSONB NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE test_presets DROP CONSTRAINT IF EXISTS test_presets_difficulty_check;
ALTER TABLE test_presets ADD CONSTRAINT test_presets_difficulty_check
    CHECK (difficulty IN ('Easy', 'Medium', 'Hard', 'Mixed'));
