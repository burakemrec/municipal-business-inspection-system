CREATE INDEX idx_inspection_public_history
    ON inspection (business_id, completed_at DESC, id DESC)
    WHERE status = 'COMPLETED'
      AND scoring_status = 'COMPLETED';
