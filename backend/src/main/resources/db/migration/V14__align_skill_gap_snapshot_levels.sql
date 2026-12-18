ALTER TABLE skill_gap_snapshot_items
    MODIFY COLUMN required_level INT NOT NULL,
    MODIFY COLUMN current_level INT NOT NULL;
