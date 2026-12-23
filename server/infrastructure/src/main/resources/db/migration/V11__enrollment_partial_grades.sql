-- Assessments and partial average SIGA shows while a subject is in progress. Null until a sync first
-- reads them, so the assessments found then are not announced as new grades.
alter table enrollments
    add column partial_grades jsonb;
