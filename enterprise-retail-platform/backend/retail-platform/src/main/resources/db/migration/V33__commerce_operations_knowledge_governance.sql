-- ============================================================================
-- V33: Commercial operations modules
-- Suppliers, Inventory, Procurement, Orders, Notifications, Workflows,
-- GRC, Knowledge documents, Integrations/Webhooks, AI conversations.
-- All tenant-scoped tables use the same RLS pattern as the rest of the platform.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- SUPPLIERS: extend the base table created in V5
-- ----------------------------------------------------------------------------
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS category VARCHAR(100);
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS contact_name VARCHAR(255);
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(50);
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS rating NUMERIC(3,2) DEFAULT 0;
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS min_order_value NUMERIC(15,4) DEFAULT 0;
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS currency_code CHAR(3) DEFAULT 'USD';
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS on_time_rate NUMERIC(5,2) DEFAULT 0;
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS total_orders INT DEFAULT 0;
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS notes TEXT;
CREATE INDEX IF NOT EXISTS idx_suppliers_status ON suppliers(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_suppliers_category ON suppliers(category);

-- ----------------------------------------------------------------------------
-- INVENTORY
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS inventory_stock_items (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity_on_hand INT NOT NULL DEFAULT 0,
    quantity_reserved INT NOT NULL DEFAULT 0,
    reorder_point INT NOT NULL DEFAULT 0,
    unit_cost NUMERIC(15,4) NOT NULL DEFAULT 0,
    currency_code CHAR(3) DEFAULT 'USD',
    status VARCHAR(20) NOT NULL DEFAULT 'HEALTHY',
    updated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, store_id, product_id)
);
CREATE INDEX IF NOT EXISTS idx_inventory_stock_tenant ON inventory_stock_items(tenant_id);
CREATE INDEX IF NOT EXISTS idx_inventory_stock_store ON inventory_stock_items(store_id);
CREATE INDEX IF NOT EXISTS idx_inventory_stock_product ON inventory_stock_items(product_id);
CREATE INDEX IF NOT EXISTS idx_inventory_stock_status ON inventory_stock_items(tenant_id, status);

CREATE TABLE IF NOT EXISTS inventory_movements (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    movement_type VARCHAR(30) NOT NULL,
    quantity INT NOT NULL,
    unit_cost NUMERIC(15,4),
    reference_type VARCHAR(50),
    reference_id UUID,
    notes TEXT,
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_tenant ON inventory_movements(tenant_id);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_store ON inventory_movements(store_id);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_product ON inventory_movements(product_id);
CREATE INDEX IF NOT EXISTS idx_inventory_movements_created ON inventory_movements(created_at DESC);

-- ----------------------------------------------------------------------------
-- PROCUREMENT
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS purchase_orders (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    supplier_id UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    po_number VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    currency_code CHAR(3) DEFAULT 'USD',
    subtotal NUMERIC(15,4) NOT NULL DEFAULT 0,
    tax_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    total NUMERIC(15,4) NOT NULL DEFAULT 0,
    expected_date DATE,
    ordered_at TIMESTAMPTZ,
    notes TEXT,
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, po_number)
);
CREATE INDEX IF NOT EXISTS idx_purchase_orders_tenant ON purchase_orders(tenant_id);
CREATE INDEX IF NOT EXISTS idx_purchase_orders_store ON purchase_orders(store_id);
CREATE INDEX IF NOT EXISTS idx_purchase_orders_supplier ON purchase_orders(supplier_id);
CREATE INDEX IF NOT EXISTS idx_purchase_orders_status ON purchase_orders(tenant_id, status);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    sku VARCHAR(100),
    product_name VARCHAR(255),
    quantity_ordered INT NOT NULL DEFAULT 0,
    quantity_received INT NOT NULL DEFAULT 0,
    unit_cost NUMERIC(15,4) NOT NULL DEFAULT 0,
    line_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_purchase_order_lines_order ON purchase_order_lines(purchase_order_id);

-- ----------------------------------------------------------------------------
-- CUSTOMER ORDERS (commerce + analytics source of truth)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customer_orders (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    order_number VARCHAR(50) NOT NULL,
    customer_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    customer_email VARCHAR(255),
    channel VARCHAR(30) NOT NULL DEFAULT 'WEB',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    currency_code CHAR(3) DEFAULT 'USD',
    subtotal NUMERIC(15,4) NOT NULL DEFAULT 0,
    tax_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    shipping_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    discount_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    total NUMERIC(15,4) NOT NULL DEFAULT 0,
    placed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, order_number)
);
CREATE INDEX IF NOT EXISTS idx_customer_orders_tenant ON customer_orders(tenant_id);
CREATE INDEX IF NOT EXISTS idx_customer_orders_store ON customer_orders(store_id);
CREATE INDEX IF NOT EXISTS idx_customer_orders_status ON customer_orders(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_customer_orders_placed ON customer_orders(placed_at DESC);

CREATE TABLE IF NOT EXISTS customer_order_lines (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    sku VARCHAR(100),
    product_name VARCHAR(255),
    quantity INT NOT NULL DEFAULT 1,
    unit_price NUMERIC(15,4) NOT NULL DEFAULT 0,
    line_total NUMERIC(15,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_customer_order_lines_order ON customer_order_lines(order_id);
CREATE INDEX IF NOT EXISTS idx_customer_order_lines_tenant ON customer_order_lines(tenant_id);

-- ----------------------------------------------------------------------------
-- NOTIFICATIONS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP',
    severity VARCHAR(20) NOT NULL DEFAULT 'INFO',
    title VARCHAR(255) NOT NULL,
    message TEXT,
    resource_type VARCHAR(50),
    resource_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD',
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_notifications_tenant ON notifications(tenant_id);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, status);
CREATE INDEX IF NOT EXISTS idx_notifications_created ON notifications(created_at DESC);

-- ----------------------------------------------------------------------------
-- WORKFLOWS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS workflow_definitions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    description TEXT,
    steps JSONB NOT NULL DEFAULT '[]',
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, code)
);
CREATE INDEX IF NOT EXISTS idx_workflow_definitions_tenant ON workflow_definitions(tenant_id);

CREATE TABLE IF NOT EXISTS workflow_instances (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    definition_id UUID REFERENCES workflow_definitions(id) ON DELETE SET NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    current_step INT NOT NULL DEFAULT 0,
    requested_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_workflow_instances_tenant ON workflow_instances(tenant_id);
CREATE INDEX IF NOT EXISTS idx_workflow_instances_status ON workflow_instances(tenant_id, status);

-- ----------------------------------------------------------------------------
-- GRC (policies & risks)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS grc_policies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL DEFAULT 'GENERAL',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    owner_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    review_due_at DATE,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, code)
);
CREATE INDEX IF NOT EXISTS idx_grc_policies_tenant ON grc_policies(tenant_id);
CREATE INDEX IF NOT EXISTS idx_grc_policies_status ON grc_policies(tenant_id, status);

CREATE TABLE IF NOT EXISTS grc_risks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL DEFAULT 'OPERATIONAL',
    likelihood INT NOT NULL DEFAULT 1,
    impact INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    owner_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, code)
);
CREATE INDEX IF NOT EXISTS idx_grc_risks_tenant ON grc_risks(tenant_id);
CREATE INDEX IF NOT EXISTS idx_grc_risks_status ON grc_risks(tenant_id, status);

-- ----------------------------------------------------------------------------
-- KNOWLEDGE DOCUMENTS (governed enterprise knowledge registry)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    title VARCHAR(500) NOT NULL,
    category VARCHAR(100) NOT NULL DEFAULT 'GENERAL',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    classification VARCHAR(30) NOT NULL DEFAULT 'INTERNAL',
    source_type VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    source_uri VARCHAR(1000),
    content TEXT,
    tags JSONB NOT NULL DEFAULT '[]',
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_tenant ON knowledge_documents(tenant_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_status ON knowledge_documents(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_category ON knowledge_documents(category);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_tags ON knowledge_documents USING GIN (tags);

-- ----------------------------------------------------------------------------
-- INTEGRATIONS & WEBHOOKS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS integration_connectors (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    connector_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DISCONNECTED',
    config JSONB NOT NULL DEFAULT '{}',
    last_sync_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_integration_connectors_tenant ON integration_connectors(tenant_id);
CREATE INDEX IF NOT EXISTS idx_integration_connectors_type ON integration_connectors(tenant_id, connector_type);

CREATE TABLE IF NOT EXISTS webhook_subscriptions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    url VARCHAR(1000) NOT NULL,
    event_types JSONB NOT NULL DEFAULT '[]',
    secret VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_webhook_subscriptions_tenant ON webhook_subscriptions(tenant_id);

-- ----------------------------------------------------------------------------
-- AI CONVERSATIONS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_conversations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    title VARCHAR(255) NOT NULL DEFAULT 'New conversation',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_tenant ON ai_conversations(tenant_id);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_user ON ai_conversations(user_id);

CREATE TABLE IF NOT EXISTS ai_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    conversation_id UUID NOT NULL REFERENCES ai_conversations(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    citations JSONB NOT NULL DEFAULT '[]',
    confidence NUMERIC(5,4),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_ai_messages_conversation ON ai_messages(conversation_id);
CREATE INDEX IF NOT EXISTS idx_ai_messages_tenant ON ai_messages(tenant_id);

-- ----------------------------------------------------------------------------
-- ROW LEVEL SECURITY (tenant isolation, enforced at the database boundary)
-- ----------------------------------------------------------------------------
DO $$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'inventory_stock_items','inventory_movements','purchase_orders',
        'purchase_order_lines','customer_orders','customer_order_lines',
        'notifications','workflow_definitions','workflow_instances',
        'grc_policies','grc_risks','knowledge_documents',
        'integration_connectors','webhook_subscriptions',
        'ai_conversations','ai_messages'
    ]
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', tbl);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', tbl);
        EXECUTE format('DROP POLICY IF EXISTS %I_tenant_isolation ON %I', tbl, tbl);
        IF tbl IN ('purchase_order_lines','customer_order_lines') THEN
            EXECUTE format(
                'CREATE POLICY %I_tenant_isolation ON %I USING (EXISTS (SELECT 1 FROM %I p WHERE p.id = %I.%I AND p.tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid))',
                tbl, tbl,
                CASE WHEN tbl = 'purchase_order_lines' THEN 'purchase_orders' ELSE 'customer_orders' END,
                tbl,
                CASE WHEN tbl = 'purchase_order_lines' THEN 'purchase_order_id' ELSE 'order_id' END
            );
        ELSIF tbl = 'ai_messages' THEN
            EXECUTE format(
                'CREATE POLICY %I_tenant_isolation ON %I USING (tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid)',
                tbl, tbl
            );
        ELSE
            EXECUTE format(
                'CREATE POLICY %I_tenant_isolation ON %I USING (tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid)',
                tbl, tbl
            );
        END IF;
        EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON %I TO retail_app_user', tbl);
        EXECUTE format('GRANT SELECT ON %I TO retail_auditor', tbl);
        EXECUTE format('GRANT ALL PRIVILEGES ON %I TO retail_dba', tbl);
    END LOOP;
END $$;

-- Suppliers already has RLS enabled in V5; ensure it is FORCE and tenant-scoped.
ALTER TABLE suppliers FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS suppliers_tenant_isolation ON suppliers;
CREATE POLICY suppliers_tenant_isolation ON suppliers
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
