-- ROYAL CLUB PRO PostgreSQL Schema
-- Covers authentication, sessions, MPIN/OTP security state, admin RBAC/audit,
-- live markets/results, announcements, notifications, FCM tokens, support tickets,
-- and wallet/bid/passbook/deposit/withdrawal screen persistence.

DO $$
BEGIN
    CREATE EXTENSION IF NOT EXISTS pgcrypto;
EXCEPTION
    WHEN OTHERS THEN NULL;
END $$;

-- 1. Members / Users + Payout & MPIN Security State
CREATE TABLE IF NOT EXISTS users (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id               VARCHAR(32) UNIQUE NOT NULL,
    full_name               VARCHAR(120) NOT NULL,
    username                VARCHAR(64) UNIQUE,
    email                   VARCHAR(160) UNIQUE,
    phone                   VARCHAR(32) NOT NULL,
    phone_digits            VARCHAR(20) UNIQUE NOT NULL,
    referral_code           VARCHAR(32),
    password_hash           TEXT NOT NULL,
    tier                    VARCHAR(32) NOT NULL DEFAULT 'ROYAL_GOLD',
    member_since            VARCHAR(32) NOT NULL,
    status                  VARCHAR(24) NOT NULL DEFAULT 'Active',
    status_label            VARCHAR(64) NOT NULL DEFAULT 'Active Membership',
    security_score          INTEGER NOT NULL DEFAULT 85,
    is_email_verified       BOOLEAN NOT NULL DEFAULT FALSE,
    is_phone_verified       BOOLEAN NOT NULL DEFAULT FALSE,
    wallet_balance          NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    -- Payout details used in Wallet & Funds screen
    upi_id_or_phone         VARCHAR(120) NOT NULL DEFAULT '',
    account_holder_name     VARCHAR(120) NOT NULL DEFAULT '',
    bank_account_number     VARCHAR(64) NOT NULL DEFAULT '',
    ifsc_code               VARCHAR(32) NOT NULL DEFAULT '',
    app_language            VARCHAR(40) NOT NULL DEFAULT 'हिन्दी',
    -- MPIN & Login Brute-force Lockout State
    mpin_hash               TEXT,
    mpin_failed_attempts    INTEGER NOT NULL DEFAULT 0,
    mpin_locked_out         BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts   INTEGER NOT NULL DEFAULT 0,
    login_locked_until      TIMESTAMPTZ,
    last_active_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Active Member Sessions (Access + Refresh Token rotation)
CREATE TABLE IF NOT EXISTS user_sessions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    access_token_hash       VARCHAR(64) UNIQUE NOT NULL,
    refresh_token_hash      VARCHAR(64) UNIQUE NOT NULL,
    access_expires_at       TIMESTAMPTZ NOT NULL,
    refresh_expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at              TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_user_sessions_user ON user_sessions(user_id);

-- Idempotent column guards for databases upgraded from earlier schema revisions
ALTER TABLE users ADD COLUMN IF NOT EXISTS member_id VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS full_name VARCHAR(120);
ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(64);
ALTER TABLE users ADD COLUMN IF NOT EXISTS email VARCHAR(160);
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_digits VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS referral_code VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS tier VARCHAR(32) NOT NULL DEFAULT 'ROYAL_GOLD';
ALTER TABLE users ADD COLUMN IF NOT EXISTS member_since VARCHAR(32) NOT NULL DEFAULT '2026';
ALTER TABLE users ADD COLUMN IF NOT EXISTS status VARCHAR(24) NOT NULL DEFAULT 'Active';
ALTER TABLE users ADD COLUMN IF NOT EXISTS status_label VARCHAR(64) NOT NULL DEFAULT 'Active Membership';
ALTER TABLE users ADD COLUMN IF NOT EXISTS security_score INTEGER NOT NULL DEFAULT 85;
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_email_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_phone_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS wallet_balance NUMERIC(14, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE users ADD COLUMN IF NOT EXISTS upi_id_or_phone VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS account_holder_name VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS bank_account_number VARCHAR(64) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS ifsc_code VARCHAR(32) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS app_language VARCHAR(40) NOT NULL DEFAULT 'हिन्दी';
ALTER TABLE users ADD COLUMN IF NOT EXISTS mpin_hash TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS mpin_failed_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS mpin_locked_out BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_login_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_locked_until TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

UPDATE users
SET phone_digits = COALESCE(NULLIF(phone_digits, ''), REGEXP_REPLACE(COALESCE(phone, ''), '\D', '', 'g')),
    tier = COALESCE(NULLIF(tier, ''), 'ROYAL_GOLD'),
    member_since = COALESCE(NULLIF(member_since, ''), '2026'),
    status = COALESCE(NULLIF(status, ''), 'Active'),
    status_label = COALESCE(NULLIF(status_label, ''), 'Active Membership'),
    security_score = COALESCE(security_score, 85),
    is_email_verified = COALESCE(is_email_verified, FALSE),
    is_phone_verified = COALESCE(is_phone_verified, FALSE),
    wallet_balance = COALESCE(wallet_balance, 0.00),
    mpin_failed_attempts = COALESCE(mpin_failed_attempts, 0),
    mpin_locked_out = COALESCE(mpin_locked_out, FALSE),
    failed_login_attempts = COALESCE(failed_login_attempts, 0),
    last_active_at = COALESCE(last_active_at, NOW()),
    updated_at = COALESCE(updated_at, NOW())
WHERE phone_digits IS NULL
   OR tier IS NULL
   OR member_since IS NULL
   OR status IS NULL
   OR status_label IS NULL
   OR security_score IS NULL
   OR is_email_verified IS NULL
   OR is_phone_verified IS NULL
   OR wallet_balance IS NULL
   OR mpin_failed_attempts IS NULL
   OR mpin_locked_out IS NULL
   OR failed_login_attempts IS NULL
   OR last_active_at IS NULL
   OR updated_at IS NULL;

ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS access_token_hash VARCHAR(64);
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS refresh_token_hash VARCHAR(64);
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS access_expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '15 minutes');
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS refresh_expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '30 days');
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS revoked_at TIMESTAMPTZ;
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE user_sessions ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
CREATE UNIQUE INDEX IF NOT EXISTS idx_user_sessions_access_hash ON user_sessions(access_token_hash) WHERE access_token_hash IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS idx_user_sessions_refresh_hash ON user_sessions(refresh_token_hash) WHERE refresh_token_hash IS NOT NULL;

-- 3. Member Account Settings (synced via POST /session.php action=update_settings)
CREATE TABLE IF NOT EXISTS user_settings (
    user_id                         UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    biometric_enabled               BOOLEAN NOT NULL DEFAULT FALSE,
    announcements_push_enabled      BOOLEAN NOT NULL DEFAULT TRUE,
    security_alerts_push_enabled    BOOLEAN NOT NULL DEFAULT TRUE,
    compact_dashboard_mode          BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at                      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Real OTP Verification & Password Reset Codes (salted hash + cooldown + attempt limit)
CREATE TABLE IF NOT EXISTS otp_verifications (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contact_key     VARCHAR(160) NOT NULL,
    flow_type       VARCHAR(32) NOT NULL,
    otp_hash        VARCHAR(64) NOT NULL,
    otp_salt        VARCHAR(32) NOT NULL,
    attempts        INTEGER NOT NULL DEFAULT 0,
    max_attempts    INTEGER NOT NULL DEFAULT 5,
    last_sent_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMPTZ NOT NULL,
    used_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_otp_contact_flow ON otp_verifications(contact_key, flow_type, created_at DESC);

-- 5. Admin Accounts, Sessions, and Audit Logs
CREATE TABLE IF NOT EXISTS admins (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id        VARCHAR(32) UNIQUE NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    email           VARCHAR(160) UNIQUE NOT NULL,
    password_hash   TEXT NOT NULL,
    role_label      VARCHAR(64) NOT NULL DEFAULT 'Super Admin',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS admin_sessions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_pk            UUID NOT NULL REFERENCES admins(id) ON DELETE CASCADE,
    access_token_hash   VARCHAR(64) UNIQUE NOT NULL,
    expires_at          TIMESTAMPTZ NOT NULL,
    revoked_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id              VARCHAR(32) PRIMARY KEY,
    actor           VARCHAR(120) NOT NULL,
    action          VARCHAR(160) NOT NULL,
    target          VARCHAR(160) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Markets & Daily Result History Charts
CREATE TABLE IF NOT EXISTS markets (
    id              VARCHAR(32) PRIMARY KEY,
    market_name     VARCHAR(120) UNIQUE NOT NULL,
    open_time       VARCHAR(32) NOT NULL,
    close_time      VARCHAR(32) NOT NULL,
    result_display  VARCHAR(64) NOT NULL DEFAULT '--- - -- - ---',
    is_open         BOOLEAN NOT NULL DEFAULT TRUE,
    declared_at     VARCHAR(64) NOT NULL DEFAULT '',
    sort_order      INTEGER NOT NULL DEFAULT 0,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS market_chart_rows (
    id              SERIAL PRIMARY KEY,
    market_id       VARCHAR(32) NOT NULL REFERENCES markets(id) ON DELETE CASCADE,
    date_label      VARCHAR(32) NOT NULL,
    result_display  VARCHAR(64) NOT NULL,
    sort_order      INTEGER NOT NULL DEFAULT 0,
    UNIQUE (market_id, date_label)
);

-- 7. Club Announcements & Notice Board
CREATE TABLE IF NOT EXISTS announcements (
    id              VARCHAR(32) PRIMARY KEY,
    title           VARCHAR(180) NOT NULL,
    summary         TEXT NOT NULL,
    full_content    TEXT NOT NULL,
    badge           VARCHAR(32) NOT NULL DEFAULT 'OFFICIAL',
    is_pinned       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Notifications (user_id NULL => broadcast to all members) + Per-user Read State
CREATE TABLE IF NOT EXISTS notifications (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         UUID REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(180) NOT NULL,
    description     TEXT NOT NULL,
    category        VARCHAR(32) NOT NULL DEFAULT 'ANNOUNCEMENT',
    date_label      VARCHAR(32) NOT NULL,
    time_label      VARCHAR(32) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notification_reads (
    notification_id VARCHAR(32) NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    read_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    hidden          BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (notification_id, user_id)
);

-- 8a. Notification system v1.0 (types, priority, deep links, campaigns).
-- ADD COLUMN IF NOT EXISTS keeps old databases working.
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS type VARCHAR(40);
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS body TEXT;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS data_json JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS priority VARCHAR(10) NOT NULL DEFAULT 'normal';
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS image_url TEXT;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS campaign_id VARCHAR(32);
ALTER TABLE notification_reads ADD COLUMN IF NOT EXISTS hidden BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS notification_prefs (
    user_id         UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    money_updates   BOOLEAN NOT NULL DEFAULT TRUE,
    game_results    BOOLEAN NOT NULL DEFAULT TRUE,
    offers          BOOLEAN NOT NULL DEFAULT TRUE,
    sound           BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours     BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notification_templates (
    type            VARCHAR(40) PRIMARY KEY,
    title           VARCHAR(80) NOT NULL,
    body            VARCHAR(200) NOT NULL,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS campaigns (
    id              VARCHAR(32) PRIMARY KEY,
    title           VARCHAR(60) NOT NULL,
    body            VARCHAR(160) NOT NULL,
    type            VARCHAR(20) NOT NULL DEFAULT 'notice',
    image_url       TEXT,
    deep_link       TEXT,
    audience_json   JSONB NOT NULL DEFAULT '{}'::jsonb,
    scheduled_at    TIMESTAMPTZ,
    status          VARCHAR(16) NOT NULL DEFAULT 'draft',
    sent_count      INTEGER NOT NULL DEFAULT 0,
    fail_count      INTEGER NOT NULL DEFAULT 0,
    created_by      VARCHAR(160) NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notification_log (
    id              VARCHAR(32) PRIMARY KEY,
    notification_id VARCHAR(32) NOT NULL,
    user_id         UUID,
    channel         VARCHAR(10) NOT NULL,
    status          VARCHAR(16) NOT NULL,
    error_text      TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_notification_log_status ON notification_log (status, created_at DESC);

-- One row per member who got a campaign row. A retry cannot send it twice.
CREATE TABLE IF NOT EXISTS campaign_deliveries (
    campaign_id     VARCHAR(32) NOT NULL,
    user_id         UUID NOT NULL,
    notification_id VARCHAR(32) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (campaign_id, user_id)
);

-- 9. Push Notification Device Tokens (FCM)
CREATE TABLE IF NOT EXISTS fcm_tokens (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token           TEXT NOT NULL,
    platform        VARCHAR(24) NOT NULL DEFAULT 'android',
    topics          TEXT[] NOT NULL DEFAULT '{}',
    app_version     VARCHAR(32),
    last_seen_at    TIMESTAMPTZ,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, token)
);
ALTER TABLE fcm_tokens ADD COLUMN IF NOT EXISTS app_version VARCHAR(32);
ALTER TABLE fcm_tokens ADD COLUMN IF NOT EXISTS last_seen_at TIMESTAMPTZ;
ALTER TABLE fcm_tokens ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

-- 10. Customer Support Tickets
CREATE TABLE IF NOT EXISTS support_tickets (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject         VARCHAR(160) NOT NULL,
    category        VARCHAR(32) NOT NULL,
    priority        VARCHAR(24) NOT NULL,
    message         TEXT NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    admin_reply     TEXT NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_support_tickets_user ON support_tickets(user_id, created_at DESC);

-- 10a. Support chat: one thread is one conversation with the admin desk.
CREATE TABLE IF NOT EXISTS support_chat_threads (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category        VARCHAR(32) NOT NULL,
    reason          VARCHAR(160) NOT NULL DEFAULT '',
    status          VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    user_unread     INTEGER NOT NULL DEFAULT 0,
    admin_unread    INTEGER NOT NULL DEFAULT 0,
    last_message_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_support_chat_threads_user ON support_chat_threads(user_id, last_message_at DESC);

CREATE TABLE IF NOT EXISTS support_chat_messages (
    id              VARCHAR(32) PRIMARY KEY,
    thread_id       VARCHAR(32) NOT NULL REFERENCES support_chat_threads(id) ON DELETE CASCADE,
    sender          VARCHAR(16) NOT NULL,
    sender_name     VARCHAR(120) NOT NULL DEFAULT '',
    body            TEXT NOT NULL DEFAULT '',
    attachment_id   VARCHAR(32),
    attachment_kind VARCHAR(16),
    attachment_name VARCHAR(200),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_support_chat_messages_thread ON support_chat_messages(thread_id, created_at);

CREATE TABLE IF NOT EXISTS support_chat_attachments (
    id              VARCHAR(32) PRIMARY KEY,
    thread_id       VARCHAR(32) NOT NULL REFERENCES support_chat_threads(id) ON DELETE CASCADE,
    kind            VARCHAR(16) NOT NULL,
    mime            VARCHAR(160) NOT NULL,
    file_name       VARCHAR(200) NOT NULL DEFAULT '',
    size_bytes      INTEGER NOT NULL DEFAULT 0,
    data            TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. Screen Data Tables (Bids, Passbook, Deposits, Withdrawals)
CREATE TABLE IF NOT EXISTS bids (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    market_name     VARCHAR(80) NOT NULL,
    session_label   VARCHAR(32) NOT NULL,
    reference_value VARCHAR(40) NOT NULL,
    date_label      VARCHAR(64) NOT NULL,
    status_label    VARCHAR(32) NOT NULL DEFAULT 'PLACED',
    game_type       VARCHAR(80) NOT NULL,
    number_value    VARCHAR(40) NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    multiplier      INTEGER NOT NULL DEFAULT 95,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS passbook_entries (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(120) NOT NULL,
    reference_code  VARCHAR(64) NOT NULL,
    date_time_label VARCHAR(64) NOT NULL,
    category_label  VARCHAR(24) NOT NULL,
    transaction_type VARCHAR(48) NOT NULL,
    game_type       VARCHAR(80) NOT NULL,
    session         VARCHAR(32) NOT NULL,
    number_value    VARCHAR(40) NOT NULL,
    is_debit        BOOLEAN NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    balance_before  NUMERIC(14, 2) NOT NULL,
    balance_after   NUMERIC(14, 2) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS deposits (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    method          VARCHAR(64) NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'CREDITED',
    timestamp_label VARCHAR(64) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS withdrawals (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    destination     VARCHAR(120) NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    timestamp_label VARCHAR(64) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 12. Performance Indexes for High-Frequency Queries
CREATE INDEX IF NOT EXISTS idx_users_lower_email ON users (LOWER(email)) WHERE email IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_users_lower_username ON users (LOWER(username)) WHERE username IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_users_created_at ON users (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_sessions_active_access ON user_sessions (access_expires_at) WHERE revoked_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_markets_sort_order ON markets (sort_order ASC, id ASC);
CREATE INDEX IF NOT EXISTS idx_market_chart_rows_market_sort ON market_chart_rows (market_id, sort_order ASC, id ASC);
CREATE INDEX IF NOT EXISTS idx_announcements_pinned_created ON announcements (is_pinned DESC, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_created ON admin_audit_logs (created_at DESC);

-- 13. Platform App Config (Marquee, Banner, Support Links, Bid Limits, Maintenance, Referrals)
CREATE TABLE IF NOT EXISTS app_config (
    id                      VARCHAR(32) PRIMARY KEY DEFAULT 'default',
    marquee_text            TEXT NOT NULL DEFAULT 'Minimum Bid ₹10 • Maximum Bid ₹10000 • Welcome to ROYAL CLUB PRO',
    marquee_active          BOOLEAN NOT NULL DEFAULT TRUE,
    home_banner_title       VARCHAR(120) NOT NULL DEFAULT 'ROYAL CLUB Pro',
    home_banner_subtitle    VARCHAR(160) NOT NULL DEFAULT 'Welcome to Success',
    app_version             VARCHAR(40) NOT NULL DEFAULT 'v1.0.0',
    support_phone           VARCHAR(40) NOT NULL DEFAULT '+91 9172264511',
    support_whatsapp        VARCHAR(40) NOT NULL DEFAULT '+91 9172264511',
    support_telegram        VARCHAR(160) NOT NULL DEFAULT 'https://t.me/RoyalClubMatka',
    support_email           VARCHAR(160) NOT NULL DEFAULT 'support@royalclubpro.store',
    support_hours           VARCHAR(120) NOT NULL DEFAULT 'Mon – Sun • 08:00 AM – 11:30 PM IST (24/7 Priority Desk)',
    min_bid                 INTEGER NOT NULL DEFAULT 10,
    max_bid                 INTEGER NOT NULL DEFAULT 10000,
    maintenance_mode        BOOLEAN NOT NULL DEFAULT FALSE,
    maintenance_message     TEXT NOT NULL DEFAULT 'Scheduled maintenance in progress. Please try again shortly.',
    referral_enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    referral_bonus_amount   NUMERIC(14, 2) NOT NULL DEFAULT 50.00,
    referral_banner_text    TEXT NOT NULL DEFAULT 'Invite friends with your member code and earn referral rewards.',
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO app_config (id) VALUES ('default') ON CONFLICT (id) DO NOTHING;

-- 14. Idempotent Upgrade Guards for Admin Operations (Users, Markets, Bids, Deposits, Withdrawals)
ALTER TABLE users ADD COLUMN IF NOT EXISTS bank_name VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN IF NOT EXISTS blocked_reason TEXT NOT NULL DEFAULT '';

ALTER TABLE markets ADD COLUMN IF NOT EXISTS status_mode VARCHAR(32) NOT NULL DEFAULT 'RUNNING_NOW';
ALTER TABLE markets ADD COLUMN IF NOT EXISTS play_enabled BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE support_tickets ADD COLUMN IF NOT EXISTS admin_reply TEXT NOT NULL DEFAULT '';

ALTER TABLE bids ADD COLUMN IF NOT EXISTS market_id VARCHAR(32);
ALTER TABLE bids ADD COLUMN IF NOT EXISTS payout_amount NUMERIC(14, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE bids ADD COLUMN IF NOT EXISTS settled_at TIMESTAMPTZ;
ALTER TABLE bids ADD COLUMN IF NOT EXISTS settled_by VARCHAR(120) NOT NULL DEFAULT '';

ALTER TABLE deposits ADD COLUMN IF NOT EXISTS reference_code VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN IF NOT EXISTS proof_note TEXT NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN IF NOT EXISTS admin_note TEXT NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN IF NOT EXISTS reviewed_by VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMPTZ;
-- Bank reference (UTR). One approved deposit per UTR.
ALTER TABLE deposits ADD COLUMN IF NOT EXISTS utr VARCHAR(80) NOT NULL DEFAULT '';
CREATE UNIQUE INDEX IF NOT EXISTS idx_deposits_utr_unique ON deposits (UPPER(utr)) WHERE utr <> '';

ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS method VARCHAR(32) NOT NULL DEFAULT 'UPI';
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS payout_details TEXT NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS admin_note TEXT NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS reviewed_by VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMPTZ;
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS refunded_at TIMESTAMPTZ;
-- Reference of the outgoing transfer. Required before an approval.
ALTER TABLE withdrawals ADD COLUMN IF NOT EXISTS txn_ref VARCHAR(120) NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS idx_users_referral_code ON users (UPPER(referral_code)) WHERE referral_code IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_bids_user_created ON bids (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_bids_market_status ON bids (market_name, status_label, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_deposits_status_created ON deposits (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_deposits_user_created ON deposits (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_withdrawals_status_created ON withdrawals (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_withdrawals_user_created ON withdrawals (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_passbook_user_created ON passbook_entries (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_passbook_type_created ON passbook_entries (transaction_type, created_at DESC);


-- 15. Idempotency keys for money calls (deposit, withdrawal, bet)
CREATE TABLE IF NOT EXISTS idempotency_keys (
    key             VARCHAR(220) PRIMARY KEY,
    user_id         UUID NOT NULL,
    route           VARCHAR(40) NOT NULL,
    status_code     INTEGER NOT NULL,
    body            JSONB NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 16. UPI Payment Gateway (Merchant accounts connected from the Admin Panel)
CREATE TABLE IF NOT EXISTS payment_gateways (
    id              VARCHAR(40) PRIMARY KEY,
    label           VARCHAR(80) NOT NULL,
    provider        VARCHAR(24) NOT NULL DEFAULT 'UPI_STATIC',
    merchant_name   VARCHAR(120) NOT NULL DEFAULT '',
    upi_id          VARCHAR(160) NOT NULL DEFAULT '',
    key_id          VARCHAR(200) NOT NULL DEFAULT '',
    key_secret      TEXT NOT NULL DEFAULT '',
    webhook_secret  TEXT NOT NULL DEFAULT '',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order      INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS payment_orders (
    id                  VARCHAR(40) PRIMARY KEY,
    user_id             UUID REFERENCES users(id) ON DELETE CASCADE,
    gateway_id          VARCHAR(40) REFERENCES payment_gateways(id) ON DELETE SET NULL,
    gateway_label       VARCHAR(80) NOT NULL DEFAULT '',
    provider            VARCHAR(24) NOT NULL DEFAULT 'UPI_STATIC',
    provider_order_id   VARCHAR(200) NOT NULL DEFAULT '',
    provider_payment_id VARCHAR(200) NOT NULL DEFAULT '',
    amount              NUMERIC(14, 2) NOT NULL,
    currency            VARCHAR(8) NOT NULL DEFAULT 'INR',
    status              VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    upi_intent          TEXT NOT NULL DEFAULT '',
    checkout_url        TEXT NOT NULL DEFAULT '',
    deposit_id          VARCHAR(40) NOT NULL DEFAULT '',
    note                VARCHAR(200) NOT NULL DEFAULT '',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    paid_at             TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_payment_orders_user_created ON payment_orders (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payment_orders_status_created ON payment_orders (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payment_gateways_active ON payment_gateways (is_active, sort_order ASC);

-- 16. Default Paytm merchant account (UPI QR of the business).
-- Money is received on this UPI ID. Keep it active, or replace it from
-- Admin Panel > Payment Gateway > Connect Merchant Account.
INSERT INTO payment_gateways (id, label, provider, merchant_name, upi_id, is_active, sort_order)
VALUES ('PGW-PAYTM-DEFAULT', 'Paytm Merchant', 'UPI_STATIC', 'Paytm', 'paytmqr1lpsrop1kj@paytm', TRUE, 1)
ON CONFLICT (id) DO NOTHING;

-- 17. Admin Console v2 modules (dashboard, sliders, gifts, app data, game types,
--     sub admins, declared-result history)
ALTER TABLE markets ADD COLUMN IF NOT EXISTS market_type VARCHAR(16) NOT NULL DEFAULT 'regular';
ALTER TABLE markets ADD COLUMN IF NOT EXISTS game_status VARCHAR(16) NOT NULL DEFAULT 'OPEN';
ALTER TABLE markets ADD COLUMN IF NOT EXISTS saturday_open BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE markets ADD COLUMN IF NOT EXISTS sunday_open BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE markets ADD COLUMN IF NOT EXISTS open_result VARCHAR(32) NOT NULL DEFAULT '---';
ALTER TABLE markets ADD COLUMN IF NOT EXISTS close_result VARCHAR(32) NOT NULL DEFAULT '---';
ALTER TABLE markets ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE admins ADD COLUMN IF NOT EXISTS username VARCHAR(64);
ALTER TABLE admins ADD COLUMN IF NOT EXISTS phone VARCHAR(32);
ALTER TABLE admins ADD COLUMN IF NOT EXISTS reset_token_hash VARCHAR(64);
ALTER TABLE admins ADD COLUMN IF NOT EXISTS reset_expires_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS app_settings (
    section     VARCHAR(32) PRIMARY KEY,
    data        JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS slider_images (
    id          VARCHAR(40) PRIMARY KEY,
    title       VARCHAR(160) NOT NULL DEFAULT '',
    image_data  TEXT NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS gift_codes (
    id          VARCHAR(40) PRIMARY KEY,
    user_limit  INTEGER NOT NULL DEFAULT 0,
    remaining   INTEGER NOT NULL DEFAULT 0,
    amount      NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status      VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    code        VARCHAR(40) UNIQUE NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS game_types (
    scope       VARCHAR(24) NOT NULL,
    game_key    VARCHAR(40) NOT NULL,
    multiplier  NUMERIC(10, 2) NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (scope, game_key)
);

CREATE TABLE IF NOT EXISTS sub_admins (
    id              VARCHAR(40) PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    phone           VARCHAR(32) UNIQUE NOT NULL,
    password_hash   TEXT NOT NULL,
    is_blocked      BOOLEAN NOT NULL DEFAULT FALSE,
    permissions     JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS market_result_history (
    id              SERIAL PRIMARY KEY,
    market_id       VARCHAR(32) NOT NULL,
    session         VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    pana            VARCHAR(16) NOT NULL DEFAULT '',
    digit           VARCHAR(4) NOT NULL DEFAULT '',
    previous_result VARCHAR(64) NOT NULL DEFAULT '',
    declared_by     VARCHAR(120) NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO game_types (scope, game_key, multiplier) VALUES
  ('general', 'single_digit', 9.5),
  ('general', 'jodi_digit', 95),
  ('general', 'single_pana', 150),
  ('general', 'double_pana', 300),
  ('general', 'triple_pana', 600),
  ('general', 'half_sangam_a', 1000),
  ('general', 'half_sangam_b', 1000),
  ('general', 'full_sangam', 10000),
  ('star_line', 'single_digit', 9.5),
  ('star_line', 'single_pana', 150),
  ('star_line', 'double_pana', 300),
  ('star_line', 'triple_pana', 600),
  ('disawar', 'jodi', 95),
  ('disawar', 'andar', 9.5),
  ('disawar', 'bahar', 9.5)
ON CONFLICT (scope, game_key) DO NOTHING;
