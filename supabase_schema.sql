-- E-Cest Marketplace Supabase Schema + Row Level Security (RLS) + Seed Data
-- Run in Supabase SQL Editor

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Users (Salted SHA-256 hashes only; never store plaintext passwords)
CREATE TABLE IF NOT EXISTS public.users (
    id TEXT PRIMARY KEY,
    username TEXT UNIQUE NOT NULL,
    display_name TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('ADMIN', 'CUSTOMER', 'STORE', 'LOGISTIC', 'FINANCE', 'PR', 'INFLUENCER')),
    sub_role TEXT NOT NULL DEFAULT 'NONE' CHECK (sub_role IN ('NONE', 'STORE_MANAGER', 'STORE_STAFF', 'HUB_STAFF', 'COURIER')),
    store_id TEXT,
    password_salt TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Stores
CREATE TABLE IF NOT EXISTS public.stores (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    owner_user_id TEXT NOT NULL REFERENCES public.users(id),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('APPROVED', 'PENDING', 'SUSPENDED')),
    rating NUMERIC(3,2) NOT NULL DEFAULT 5.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Products
CREATE TABLE IF NOT EXISTS public.products (
    id TEXT PRIMARY KEY,
    store_id TEXT NOT NULL REFERENCES public.stores(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    price NUMERIC(12,2) NOT NULL CHECK (price > 0),
    stock INT NOT NULL CHECK (stock >= 0),
    rating NUMERIC(3,2) NOT NULL DEFAULT 5.00,
    sold_count INT NOT NULL DEFAULT 0,
    image_url TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Coupons (2-Tier: STORE & PLATFORM)
CREATE TABLE IF NOT EXISTS public.coupons (
    id TEXT PRIMARY KEY,
    code TEXT UNIQUE NOT NULL,
    scope TEXT NOT NULL CHECK (scope IN ('STORE', 'PLATFORM')),
    store_id TEXT REFERENCES public.stores(id) ON DELETE CASCADE,
    discount_type TEXT NOT NULL CHECK (discount_type IN ('FIXED', 'PERCENT')),
    discount_value NUMERIC(10,2) NOT NULL CHECK (discount_value > 0),
    min_spend NUMERIC(12,2) NOT NULL DEFAULT 0,
    max_discount NUMERIC(12,2),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT NOT NULL DEFAULT ''
);

-- 5. Orders
CREATE TABLE IF NOT EXISTS public.orders (
    id TEXT PRIMARY KEY,
    customer_id TEXT NOT NULL REFERENCES public.users(id),
    store_id TEXT NOT NULL REFERENCES public.stores(id),
    subtotal NUMERIC(12,2) NOT NULL,
    store_discount NUMERIC(12,2) NOT NULL DEFAULT 0,
    platform_discount NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    status TEXT NOT NULL CHECK (status IN (
        'PENDING_PAYMENT', 'PAID', 'PACKING', 'PICKED_UP',
        'AT_HUB', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED_DELIVERY'
    )),
    payment_transaction_id TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Order Items
CREATE TABLE IF NOT EXISTS public.order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id TEXT NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
    product_id TEXT NOT NULL REFERENCES public.products(id),
    product_name TEXT NOT NULL,
    store_id TEXT NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0)
);

-- 7. Shipping Events (8-Status Audit Trail)
CREATE TABLE IF NOT EXISTS public.shipping_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id TEXT NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
    status TEXT NOT NULL,
    location TEXT NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    updated_by TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Payment Transactions (Idempotent State Machine, Masked Only)
CREATE TABLE IF NOT EXISTS public.payment_transactions (
    id TEXT PRIMARY KEY,
    idempotency_key TEXT UNIQUE NOT NULL,
    order_id TEXT NOT NULL REFERENCES public.orders(id),
    customer_id TEXT NOT NULL REFERENCES public.users(id),
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    masked_method TEXT NOT NULL,
    token_ref TEXT NOT NULL,
    state TEXT NOT NULL CHECK (state IN ('INITIATED', 'AUTHORIZED', 'CAPTURED', 'FAILED', 'REFUNDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Refund Requests
CREATE TABLE IF NOT EXISTS public.refund_requests (
    id TEXT PRIMARY KEY,
    order_id TEXT NOT NULL REFERENCES public.orders(id),
    transaction_id TEXT NOT NULL REFERENCES public.payment_transactions(id),
    customer_id TEXT NOT NULL REFERENCES public.users(id),
    amount NUMERIC(12,2) NOT NULL,
    reason TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 10. Reviews (Verified Purchase & Verified Influencer)
CREATE TABLE IF NOT EXISTS public.reviews (
    id TEXT PRIMARY KEY,
    product_id TEXT NOT NULL REFERENCES public.products(id) ON DELETE CASCADE,
    author_id TEXT NOT NULL REFERENCES public.users(id),
    author_name TEXT NOT NULL,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT NOT NULL,
    review_type TEXT NOT NULL CHECK (review_type IN ('VERIFIED_PURCHASE', 'VERIFIED_INFLUENCER')),
    category_tag TEXT NOT NULL DEFAULT 'General',
    affiliate_code TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. Campaigns & Affiliate Links & Audit Logs
CREATE TABLE IF NOT EXISTS public.campaigns (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    subtitle TEXT NOT NULL DEFAULT '',
    badge_text TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS public.affiliate_links (
    id TEXT PRIMARY KEY,
    influencer_id TEXT NOT NULL REFERENCES public.users(id),
    code TEXT UNIQUE NOT NULL,
    product_id TEXT NOT NULL REFERENCES public.products(id),
    clicks INT NOT NULL DEFAULT 0,
    conversions INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS public.audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_username TEXT NOT NULL,
    actor_role TEXT NOT NULL,
    action TEXT NOT NULL,
    target TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Enable Row Level Security on all tables
ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.stores ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.products ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coupons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.shipping_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.refund_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.campaigns ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.affiliate_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

-- Public / Guest Read Policies (Marketplace browsing)
CREATE POLICY "Public read approved stores"
    ON public.stores FOR SELECT
    USING (status = 'APPROVED');

CREATE POLICY "Public read products from approved stores"
    ON public.products FOR SELECT
    USING (EXISTS (
        SELECT 1 FROM public.stores s WHERE s.id = store_id AND s.status = 'APPROVED'
    ));

CREATE POLICY "Public read active campaigns"
    ON public.campaigns FOR SELECT
    USING (is_active = TRUE);

CREATE POLICY "Public read active coupons"
    ON public.coupons FOR SELECT
    USING (is_active = TRUE);

CREATE POLICY "Public read product reviews"
    ON public.reviews FOR SELECT
    USING (TRUE);

-- Authenticated RBAC Policies (using JWT claim app_role / sub_role / store_id)
CREATE POLICY "Customers read own orders"
    ON public.orders FOR SELECT
    USING (auth.uid()::text = customer_id OR (auth.jwt() ->> 'app_role') IN ('ADMIN', 'FINANCE', 'LOGISTIC', 'STORE'));

CREATE POLICY "Customers insert verified reviews on delivered orders"
    ON public.reviews FOR INSERT
    WITH CHECK (
        (review_type = 'VERIFIED_PURCHASE' AND auth.uid()::text = author_id AND EXISTS (
            SELECT 1 FROM public.orders o
            JOIN public.order_items oi ON oi.order_id = o.id
            WHERE o.customer_id = auth.uid()::text
              AND o.status = 'DELIVERED'
              AND oi.product_id = product_id
        ))
        OR
        (review_type = 'VERIFIED_INFLUENCER' AND (auth.jwt() ->> 'app_role') = 'INFLUENCER')
    );

CREATE POLICY "Store manager manage own products"
    ON public.products FOR ALL
    USING (
        (auth.jwt() ->> 'app_role') = 'ADMIN'
        OR ((auth.jwt() ->> 'app_role') = 'STORE'
            AND (auth.jwt() ->> 'sub_role') = 'STORE_MANAGER'
            AND (auth.jwt() ->> 'store_id') = store_id)
    );

CREATE POLICY "Finance manage refunds"
    ON public.refund_requests FOR UPDATE
    USING ((auth.jwt() ->> 'app_role') IN ('ADMIN', 'FINANCE'));

CREATE POLICY "Admin read audit logs"
    ON public.audit_logs FOR SELECT
    USING ((auth.jwt() ->> 'app_role') = 'ADMIN');

-- Seed Data: Users (Salted SHA-256 computed via pgcrypto)
INSERT INTO public.users (id, username, display_name, role, sub_role, store_id, password_salt, password_hash)
VALUES
    ('u-admin', 'user-admin', 'System Administrator', 'ADMIN', 'NONE', NULL, 's_admin_01', encode(digest('s_admin_01:password-realadmin', 'sha256'), 'hex')),
    ('u-cust1', 'user-user', 'Napat Customer', 'CUSTOMER', 'NONE', NULL, 's_cust_01', encode(digest('s_cust_01:password-fakeadmin', 'sha256'), 'hex')),
    ('u-ecs1', 'user-ecs1', 'ECS Store Manager', 'STORE', 'STORE_MANAGER', 'user-ecs1', 's_ecs1_01', encode(digest('s_ecs1_01:password-store', 'sha256'), 'hex')),
    ('u-staff1', 'user-staff1', 'ECS Warehouse Staff', 'STORE', 'STORE_STAFF', 'user-ecs1', 's_staff_01', encode(digest('s_staff_01:password-staff1', 'sha256'), 'hex')),
    ('u-hub1', 'user-hub1', 'Bangkok Hub Operator', 'LOGISTIC', 'HUB_STAFF', NULL, 's_hub_01', encode(digest('s_hub_01:password-hub1', 'sha256'), 'hex')),
    ('u-courier1', 'user-courier1', 'Somchai Express Courier', 'LOGISTIC', 'COURIER', NULL, 's_cour_01', encode(digest('s_cour_01:password-courier1', 'sha256'), 'hex')),
    ('u-finance', 'user-finance', 'Finance Controller', 'FINANCE', 'NONE', NULL, 's_fin_01', encode(digest('s_fin_01:password-finance', 'sha256'), 'hex')),
    ('u-pr', 'user-pr', 'Campaign & PR Lead', 'PR', 'NONE', NULL, 's_pr_01', encode(digest('s_pr_01:password-pr', 'sha256'), 'hex')),
    ('u-influencer', 'user-influencer', 'Mina Tech Creator', 'INFLUENCER', 'NONE', NULL, 's_inf_01', encode(digest('s_inf_01:password-influencer', 'sha256'), 'hex'))
ON CONFLICT (id) DO NOTHING;

-- Seed Data: Store user-ecs1
INSERT INTO public.stores (id, name, owner_user_id, status, rating)
VALUES ('user-ecs1', 'ECS Official Store', 'u-ecs1', 'APPROVED', 4.90)
ON CONFLICT (id) DO NOTHING;

-- Seed Data: 10 Products bound to user-ecs1
INSERT INTO public.products (id, store_id, name, category, description, price, stock, rating, sold_count, image_url)
VALUES
    ('prod-01', 'user-ecs1', 'AeroBuds Pro ANC Wireless Earbuds', 'Electronics', 'Active noise cancelling earbuds with 32h battery and USB-C fast charging.', 1890.00, 28, 4.9, 342, 'https://images.unsplash.com/photo-1590658268037-6bf12165a8df?auto=format&fit=crop&w=600&q=80'),
    ('prod-02', 'user-ecs1', 'Nordic Tactile Mechanical Keyboard 75%', 'Electronics', 'Hot-swappable aluminum frame keyboard with PBT keycaps and tri-mode wireless.', 2590.00, 16, 4.8, 189, 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80'),
    ('prod-03', 'user-ecs1', 'Lumen Desk Bar LED Monitor Light', 'Home & Living', 'Asymmetric anti-glare monitor lamp with stepless dimming and warm/cool dial.', 890.00, 42, 4.7, 510, 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=600&q=80'),
    ('prod-04', 'user-ecs1', 'AeroBrew Vacuum Insulated Tumbler 600ml', 'Home & Living', '316 stainless steel thermal mug keeps drinks cold 18h or hot 10h.', 450.00, 75, 4.8, 620, 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=600&q=80'),
    ('prod-05', 'user-ecs1', 'UrbanCommute Water-Repellent Backpack', 'Fashion', '16-inch padded laptop compartment with hidden anti-theft travel pocket.', 1350.00, 22, 4.9, 274, 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80'),
    ('prod-06', 'user-ecs1', 'PureMist Hyaluronic Hydrating Serum 50ml', 'Beauty', 'Fragrance-free barrier repair serum with 5% panthenol and multi-molecular HA.', 690.00, 54, 4.8, 415, 'https://images.unsplash.com/photo-1620916566398-39f1143ab7be?auto=format&fit=crop&w=600&q=80'),
    ('prod-07', 'user-ecs1', 'GaN 65W Dual USB-C Fast Wall Charger', 'Electronics', 'Compact GaN III power adapter supporting PD 3.0 for laptops and phones.', 790.00, 63, 4.9, 812, 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?auto=format&fit=crop&w=600&q=80'),
    ('prod-08', 'user-ecs1', 'FlexMat TPE Non-Slip Yoga Mat 8mm', 'Sports', 'High-density dual-layer cushioning mat with alignment lines and carry strap.', 620.00, 37, 4.7, 198, 'https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=600&q=80'),
    ('prod-09', 'user-ecs1', 'BreezeMesh Ergonomic Lumbar Cushion', 'Office', 'Memory foam lower-back support with breathable washable mesh cover.', 540.00, 48, 4.6, 309, 'https://images.unsplash.com/photo-1580480055273-228ff5388ef8?auto=format&fit=crop&w=600&q=80'),
    ('prod-10', 'user-ecs1', 'SmartScale Body Composition Analyzer', 'Sports', 'ITO conductive glass scale with 13 body metrics and high-precision sensors.', 1190.00, 19, 4.8, 247, 'https://images.unsplash.com/photo-1576678927484-cc907957088c?auto=format&fit=crop&w=600&q=80')
ON CONFLICT (id) DO NOTHING;

-- Seed Data: 2-Tier Coupons & Campaigns
INSERT INTO public.coupons (id, code, scope, store_id, discount_type, discount_value, min_spend, max_discount, is_active, description)
VALUES
    ('cp-store-100', 'ECS100', 'STORE', 'user-ecs1', 'FIXED', 100.00, 500.00, NULL, TRUE, 'Store discount ฿100 off on ECS Official Store (min ฿500)'),
    ('cp-store-15p', 'ECS15OFF', 'STORE', 'user-ecs1', 'PERCENT', 15.00, 1200.00, 350.00, TRUE, '15% off ECS Official Store up to ฿350 (min ฿1,200)'),
    ('cp-plat-10', 'ECEST10', 'PLATFORM', NULL, 'PERCENT', 10.00, 400.00, 250.00, TRUE, 'Platform 10% off up to ฿250 (min ฿400 after store coupon)'),
    ('cp-plat-150', 'WELCOME150', 'PLATFORM', NULL, 'FIXED', 150.00, 1000.00, NULL, TRUE, 'Platform ฿150 instant discount (min ฿1,000)')
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.campaigns (id, title, subtitle, badge_text, is_active)
VALUES
    ('cmp-01', 'Payday Tech & Home Deals', 'Stack Store Coupon + Platform Coupon up to ฿500 off', 'PLATFORM DEAL', TRUE),
    ('cmp-02', 'Verified Store Guarantee', '100% authentic catalog from ECS Official Store', 'OFFICIAL', TRUE)
ON CONFLICT (id) DO NOTHING;
