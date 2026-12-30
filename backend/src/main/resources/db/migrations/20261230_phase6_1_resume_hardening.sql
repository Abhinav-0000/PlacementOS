-- PlacementOS Phase 6.1 — Reproducible, Idempotent MySQL 8+ Schema Hardening Migration
--
-- Purpose:
--   1. Ensure resume_documents.extracted_text is LONGTEXT NULL (no-op if already matching).
--   2. Ensure resume_analyses.job_description is MEDIUMTEXT NOT NULL so up to 20,000
--      multi-byte UTF-8 characters (e.g., symbols/emojis) never truncate (no-op if already matching).
--   3. Dynamically detect the foreign key on resume_analyses.resume_id -> resume_documents.id:
--        - If already configured with ON DELETE CASCADE -> skip (no-op).
--        - If present with another DELETE_RULE -> drop dynamically and add fk_resume_analyses_resume
--          with ON DELETE CASCADE.
--        - If missing -> add fk_resume_analyses_resume with ON DELETE CASCADE.
--
-- Safety:
--   - Does NOT drop or recreate any table.
--   - Preserves all existing rows and leaves Phase 1–5 tables untouched.
--   - Drops its temporary stored procedure immediately after execution.
--
-- Usage (MySQL 8+ CLI):
--   Back up first, then run:
--     mysql -u <user> -p <database> < 20261230_phase6_1_resume_hardening.sql
--
-- Note: MySQL DDL statements perform implicit commits; test on a staging copy before production.
--       Dynamic FK replacement uses two separate ALTER TABLE statements to avoid MySQL Error 1826
--       when an existing non-CASCADE constraint already shares the target name fk_resume_analyses_resume.

DROP PROCEDURE IF EXISTS migrate_phase6_1_resume_hardening;

DELIMITER $$

CREATE PROCEDURE migrate_phase6_1_resume_hardening()
BEGIN
    DECLARE v_not_found INT DEFAULT 0;
    DECLARE v_doc_type VARCHAR(64) DEFAULT NULL;
    DECLARE v_doc_nullable VARCHAR(3) DEFAULT NULL;
    DECLARE v_jd_type VARCHAR(64) DEFAULT NULL;
    DECLARE v_jd_nullable VARCHAR(3) DEFAULT NULL;
    DECLARE v_fk_name VARCHAR(64) DEFAULT NULL;
    DECLARE v_delete_rule VARCHAR(64) DEFAULT NULL;
    DECLARE v_escaped_fk VARCHAR(130) DEFAULT NULL;
    DECLARE v_target_fk_exists INT DEFAULT 0;

    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_not_found = 1;

    -- -------------------------------------------------------------------------
    -- 1. Ensure resume_documents.extracted_text is LONGTEXT NULL
    -- -------------------------------------------------------------------------
    SET v_not_found = 0;
    SELECT LOWER(DATA_TYPE), IS_NULLABLE
      INTO v_doc_type, v_doc_nullable
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'resume_documents'
      AND COLUMN_NAME = 'extracted_text'
    LIMIT 1;

    IF v_not_found = 0 AND (v_doc_type <> 'longtext' OR v_doc_nullable <> 'YES') THEN
        ALTER TABLE resume_documents
            MODIFY COLUMN extracted_text LONGTEXT NULL;
        SELECT 'OK: Modified resume_documents.extracted_text to LONGTEXT NULL' AS migration_step;
    ELSEIF v_not_found = 0 THEN
        SELECT 'SKIP: resume_documents.extracted_text is already LONGTEXT NULL' AS migration_step;
    ELSE
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Migration aborted: resume_documents.extracted_text column not found';
    END IF;

    -- -------------------------------------------------------------------------
    -- 2. Ensure resume_analyses.job_description is MEDIUMTEXT NOT NULL
    -- -------------------------------------------------------------------------
    SET v_not_found = 0;
    SELECT LOWER(DATA_TYPE), IS_NULLABLE
      INTO v_jd_type, v_jd_nullable
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'resume_analyses'
      AND COLUMN_NAME = 'job_description'
    LIMIT 1;

    IF v_not_found = 0 AND (v_jd_type <> 'mediumtext' OR v_jd_nullable <> 'NO') THEN
        ALTER TABLE resume_analyses
            MODIFY COLUMN job_description MEDIUMTEXT NOT NULL;
        SELECT 'OK: Modified resume_analyses.job_description to MEDIUMTEXT NOT NULL' AS migration_step;
    ELSEIF v_not_found = 0 THEN
        SELECT 'SKIP: resume_analyses.job_description is already MEDIUMTEXT NOT NULL' AS migration_step;
    ELSE
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Migration aborted: resume_analyses.job_description column not found';
    END IF;

    -- -------------------------------------------------------------------------
    -- 3. Ensure FK resume_analyses.resume_id -> resume_documents.id has ON DELETE CASCADE
    -- -------------------------------------------------------------------------
    SET v_not_found = 0;
    SET v_fk_name = NULL;
    SET v_delete_rule = NULL;

    SELECT kcu.CONSTRAINT_NAME, UPPER(rc.DELETE_RULE)
      INTO v_fk_name, v_delete_rule
    FROM information_schema.KEY_COLUMN_USAGE kcu
    INNER JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
      ON rc.CONSTRAINT_SCHEMA = kcu.CONSTRAINT_SCHEMA
     AND rc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME
     AND rc.TABLE_NAME = kcu.TABLE_NAME
    WHERE kcu.TABLE_SCHEMA = DATABASE()
      AND kcu.TABLE_NAME = 'resume_analyses'
      AND kcu.COLUMN_NAME = 'resume_id'
      AND kcu.REFERENCED_TABLE_NAME = 'resume_documents'
      AND kcu.REFERENCED_COLUMN_NAME = 'id'
    LIMIT 1;

    IF v_not_found = 0 AND v_fk_name IS NOT NULL AND v_delete_rule = 'CASCADE' THEN
        SELECT CONCAT('SKIP: Foreign key ', v_fk_name, ' already configured with ON DELETE CASCADE') AS migration_step;
    ELSE
        -- Drop existing non-CASCADE FK dynamically if one exists
        IF v_not_found = 0 AND v_fk_name IS NOT NULL THEN
            SET v_escaped_fk = REPLACE(v_fk_name, '`', '``');
            SET @migration_sql = CONCAT(
                'ALTER TABLE resume_analyses DROP FOREIGN KEY `', v_escaped_fk, '`'
            );
            PREPARE stmt FROM @migration_sql;
            EXECUTE stmt;
            DEALLOCATE PREPARE stmt;
            SELECT CONCAT('OK: Dropped non-CASCADE foreign key ', v_fk_name) AS migration_step;
        END IF;

        -- Guard against an unrelated constraint already using the name fk_resume_analyses_resume
        SELECT COUNT(*)
          INTO v_target_fk_exists
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'resume_analyses'
          AND CONSTRAINT_TYPE = 'FOREIGN KEY'
          AND CONSTRAINT_NAME = 'fk_resume_analyses_resume';

        IF v_target_fk_exists > 0 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Migration aborted: constraint name fk_resume_analyses_resume is already used by another FK';
        END IF;

        ALTER TABLE resume_analyses
            ADD CONSTRAINT fk_resume_analyses_resume
                FOREIGN KEY (resume_id) REFERENCES resume_documents(id)
                ON DELETE CASCADE;

        SELECT 'OK: Added fk_resume_analyses_resume with ON DELETE CASCADE' AS migration_step;
    END IF;
END$$

DELIMITER ;

CALL migrate_phase6_1_resume_hardening();

DROP PROCEDURE IF EXISTS migrate_phase6_1_resume_hardening;
