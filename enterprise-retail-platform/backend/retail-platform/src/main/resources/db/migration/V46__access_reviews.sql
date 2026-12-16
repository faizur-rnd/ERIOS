-- Access Reviews for periodic access validation
-- Version: 46.0.0

CREATE TABLE IF NOT EXISTS access_reviews (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    scope_type VARCHAR(30) NOT NULL,
    scope_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    due_date TIMESTAMPTZ NOT NULL,
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT chk_access_review_status CHECK (status IN ('DRAFT', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_access_reviews_tenant ON access_reviews(tenant_id);
CREATE INDEX idx_access_reviews_status ON access_reviews(status);
CREATE INDEX idx_access_reviews_due_date ON access_reviews(due_date);
CREATE INDEX idx_access_reviews_scope ON access_reviews(scope_type, scope_id);

CREATE TABLE IF NOT EXISTS access_review_reviewers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    review_id UUID NOT NULL REFERENCES access_reviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assigned_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (review_id, user_id)
);

CREATE INDEX idx_access_review_reviewers_review ON access_review_reviewers(review_id);
CREATE INDEX idx_access_review_reviewers_user ON access_review_reviewers(user_id);

CREATE TABLE IF NOT EXISTS access_review_decisions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    review_id UUID NOT NULL REFERENCES access_reviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL,
    scope_id UUID,
    decision VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    comment TEXT,
    decided_at TIMESTAMPTZ,
    decided_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    CONSTRAINT chk_access_review_decision CHECK (decision IN ('PENDING', 'APPROVE', 'REVOKE'))
);

CREATE INDEX idx_access_review_decisions_review ON access_review_decisions(review_id);
CREATE INDEX idx_access_review_decisions_user ON access_review_decisions(user_id);
CREATE INDEX idx_access_review_decisions_role ON access_review_decisions(role_id);
CREATE INDEX idx_access_review_decisions_decision ON access_review_decisions(decision);

ALTER TABLE access_reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE access_review_reviewers ENABLE ROW LEVEL SECURITY;
ALTER TABLE access_review_decisions ENABLE ROW LEVEL SECURITY;

CREATE POLICY access_reviews_tenant_isolation ON access_reviews
    USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

CREATE POLICY access_review_reviewers_tenant_isolation ON access_review_reviewers
    USING (review_id IN (SELECT id FROM access_reviews WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid));

CREATE POLICY access_review_decisions_tenant_isolation ON access_review_decisions
    USING (review_id IN (SELECT id FROM access_reviews WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid));

ALTER TABLE access_reviews FORCE ROW LEVEL SECURITY;
ALTER TABLE access_review_reviewers FORCE ROW LEVEL SECURITY;
ALTER TABLE access_review_decisions FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON access_reviews TO retail_app_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON access_review_reviewers TO retail_app_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON access_review_decisions TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON access_reviews TO retail_auditor;
        GRANT SELECT ON access_review_reviewers TO retail_auditor;
        GRANT SELECT ON access_review_decisions TO retail_auditor;
    END IF;
END $$;

-- Updated at trigger
DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename IN ('access_reviews', 'access_review_reviewers', 'access_review_decisions')
    LOOP
        BEGIN
            EXECUTE format('
                CREATE TRIGGER update_%I_updated_at
                BEFORE UPDATE ON %I
                FOR EACH ROW
                EXECUTE FUNCTION update_updated_at_column()
            ', tbl, tbl);
        EXCEPTION WHEN OTHERS THEN
            -- Ignore if column doesn't exist
        END;
    END LOOP;
END $$;