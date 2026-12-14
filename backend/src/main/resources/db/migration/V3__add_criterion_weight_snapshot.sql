ALTER TABLE inspection_result
    ADD COLUMN criterion_weight NUMERIC(6, 2);

UPDATE inspection_result result
SET criterion_weight = criterion.weight
FROM inspection_criterion criterion
WHERE result.criterion_id = criterion.id;

ALTER TABLE inspection_result
    ALTER COLUMN criterion_weight SET NOT NULL;

ALTER TABLE inspection_result
    ADD CONSTRAINT ck_inspection_result_criterion_weight
        CHECK (criterion_weight > 0);
