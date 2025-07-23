-- Silky Whisper Shop Database Initialization
-- High-SEO, legally compliant e-commerce platform for adult toys/lingerie in Ontario, Canada

-- Create database if it doesn't exist
SELECT 'CREATE DATABASE silkywhispershop'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'silkywhispershop')\gexec

-- Connect to the database
\c silkywhispershop;

-- Create extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";
CREATE EXTENSION IF NOT EXISTS "unaccent";

-- Create schema for better organization
CREATE SCHEMA IF NOT EXISTS public;
CREATE SCHEMA IF NOT EXISTS audit;
CREATE SCHEMA IF NOT EXISTS compliance;

-- Set default schema
SET search_path TO public, audit, compliance;

-- Create user for development if not exists
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_user WHERE usename = 'silkywhisper_dev') THEN
        CREATE USER silkywhisper_dev WITH PASSWORD 'dev_password';
    END IF;
END
$$;

-- Grant permissions
GRANT ALL PRIVILEGES ON DATABASE silkywhispershop TO silkywhisper_dev;
GRANT ALL PRIVILEGES ON SCHEMA public TO silkywhisper_dev;
GRANT ALL PRIVILEGES ON SCHEMA audit TO silkywhisper_dev;
GRANT ALL PRIVILEGES ON SCHEMA compliance TO silkywhisper_dev;

-- Create audit trigger function for compliance tracking
CREATE OR REPLACE FUNCTION audit.audit_trigger_function()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        INSERT INTO audit.audit_log (
            table_name,
            operation,
            old_data,
            changed_by,
            changed_at
        ) VALUES (
            TG_TABLE_NAME,
            TG_OP,
            row_to_json(OLD),
            current_user,
            now()
        );
        RETURN OLD;
    ELSIF TG_OP = 'UPDATE' THEN
        INSERT INTO audit.audit_log (
            table_name,
            operation,
            old_data,
            new_data,
            changed_by,
            changed_at
        ) VALUES (
            TG_TABLE_NAME,
            TG_OP,
            row_to_json(OLD),
            row_to_json(NEW),
            current_user,
            now()
        );
        RETURN NEW;
    ELSIF TG_OP = 'INSERT' THEN
        INSERT INTO audit.audit_log (
            table_name,
            operation,
            new_data,
            changed_by,
            changed_at
        ) VALUES (
            TG_TABLE_NAME,
            TG_OP,
            row_to_json(NEW),
            current_user,
            now()
        );
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

-- Create audit log table
CREATE TABLE IF NOT EXISTS audit.audit_log (
    id BIGSERIAL PRIMARY KEY,
    table_name TEXT NOT NULL,
    operation TEXT NOT NULL,
    old_data JSONB,
    new_data JSONB,
    changed_by TEXT NOT NULL,
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_audit_log_table_name ON audit.audit_log(table_name);
CREATE INDEX IF NOT EXISTS idx_audit_log_changed_at ON audit.audit_log(changed_at);
CREATE INDEX IF NOT EXISTS idx_audit_log_changed_by ON audit.audit_log(changed_by);

-- Compliance tracking table for PIPEDA requirements
CREATE TABLE IF NOT EXISTS compliance.data_retention (
    id BIGSERIAL PRIMARY KEY,
    table_name TEXT NOT NULL,
    record_id TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    retention_until TIMESTAMP WITH TIME ZONE NOT NULL,
    data_type TEXT NOT NULL,
    is_personal_data BOOLEAN NOT NULL DEFAULT true,
    deletion_requested BOOLEAN NOT NULL DEFAULT false,
    deletion_requested_at TIMESTAMP WITH TIME ZONE,
    deleted_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_data_retention_table_record ON compliance.data_retention(table_name, record_id);
CREATE INDEX IF NOT EXISTS idx_data_retention_until ON compliance.data_retention(retention_until);
CREATE INDEX IF NOT EXISTS idx_data_retention_deletion ON compliance.data_retention(deletion_requested, deleted_at);

-- Age verification tracking for Ontario compliance
CREATE TABLE IF NOT EXISTS compliance.age_verification (
    id BIGSERIAL PRIMARY KEY,
    session_id TEXT,
    ip_address INET,
    user_agent TEXT,
    verification_method TEXT NOT NULL,
    verification_result BOOLEAN NOT NULL,
    verified_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    user_id BIGINT
);

CREATE INDEX IF NOT EXISTS idx_age_verification_session ON compliance.age_verification(session_id);
CREATE INDEX IF NOT EXISTS idx_age_verification_ip ON compliance.age_verification(ip_address);
CREATE INDEX IF NOT EXISTS idx_age_verification_verified_at ON compliance.age_verification(verified_at);

COMMENT ON DATABASE silkywhispershop IS 'Silky Whisper Shop - High-SEO, legally compliant e-commerce platform';
COMMENT ON SCHEMA audit IS 'Audit trail for compliance tracking';
COMMENT ON SCHEMA compliance IS 'PIPEDA and Ontario regulatory compliance data';

-- Set timezone to Toronto for Ontario compliance
SET timezone = 'America/Toronto';