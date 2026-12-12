-- ROYAL CLUB PRO PostgreSQL Schema
-- Covers authentication, sessions, MPIN/OTP security state, admin RBAC/audit,
-- live markets/results, announcements, notifications, FCM tokens, support tickets,
-- and wallet/bid/passbook/deposit/withdrawal screen persistence.



-- 1. Members / Users + Payout & MPIN Security State
CREATE TABLE IF NOT EXISTS users (
    id                      CHAR(36) PRIMARY KEY DEFAULT (UUID()),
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
    is_email_verified       TINYINT(1) NOT NULL DEFAULT 0,
    is_phone_verified       TINYINT(1) NOT NULL DEFAULT 0,
    wallet_balance          DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    -- Payout details used in Wallet & Funds screen
    upi_id_or_phone         VARCHAR(120) NOT NULL DEFAULT '',
    account_holder_name     VARCHAR(120) NOT NULL DEFAULT '',
    bank_account_number     VARCHAR(64) NOT NULL DEFAULT '',
    ifsc_code               VARCHAR(32) NOT NULL DEFAULT '',
    app_language            VARCHAR(40) NOT NULL DEFAULT 'हिन्दी',
    -- MPIN & Login Brute-force Lockout State
    mpin_hash               TEXT,
    mpin_failed_attempts    INTEGER NOT NULL DEFAULT 0,
    mpin_locked_out         TINYINT(1) NOT NULL DEFAULT 0,
    failed_login_attempts   INTEGER NOT NULL DEFAULT 0,
    login_locked_until      DATETIME,
    last_active_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Active Member Sessions (Access + Refresh Token rotation)
CREATE TABLE IF NOT EXISTS user_sessions (
    id                      CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    user_id                 CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    access_token_hash       VARCHAR(64) UNIQUE NOT NULL,
    refresh_token_hash      VARCHAR(64) UNIQUE NOT NULL,
    access_expires_at       DATETIME NOT NULL,
    refresh_expires_at      DATETIME NOT NULL,
    revoked_at              DATETIME,
    created_at              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Idempotent column guards for databases upgraded from earlier schema revisions






























-- 3. Member Account Settings (synced via POST /session.php action=update_settings)
CREATE TABLE IF NOT EXISTS user_settings (
    user_id                         CHAR(36) PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    biometric_enabled               TINYINT(1) NOT NULL DEFAULT 0,
    announcements_push_enabled      TINYINT(1) NOT NULL DEFAULT 1,
    security_alerts_push_enabled    TINYINT(1) NOT NULL DEFAULT 1,
    compact_dashboard_mode          TINYINT(1) NOT NULL DEFAULT 0,
    updated_at                      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Real OTP Verification & Password Reset Codes (salted hash + cooldown + attempt limit)
CREATE TABLE IF NOT EXISTS otp_verifications (
    id              CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    contact_key     VARCHAR(160) NOT NULL,
    flow_type       VARCHAR(32) NOT NULL,
    otp_hash        VARCHAR(64) NOT NULL,
    otp_salt        VARCHAR(32) NOT NULL,
    attempts        INTEGER NOT NULL DEFAULT 0,
    max_attempts    INTEGER NOT NULL DEFAULT 5,
    last_sent_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at      DATETIME NOT NULL,
    used_at         DATETIME,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. Admin Accounts, Sessions, and Audit Logs
CREATE TABLE IF NOT EXISTS admins (
    id              CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    admin_id        VARCHAR(32) UNIQUE NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    email           VARCHAR(160) UNIQUE NOT NULL,
    password_hash   TEXT NOT NULL,
    role_label      VARCHAR(64) NOT NULL DEFAULT 'Super Admin',
    is_active       TINYINT(1) NOT NULL DEFAULT 1,
    last_login_at   DATETIME,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS admin_sessions (
    id                  CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    admin_pk            CHAR(36) NOT NULL REFERENCES admins(id) ON DELETE CASCADE,
    access_token_hash   VARCHAR(64) UNIQUE NOT NULL,
    expires_at          DATETIME NOT NULL,
    revoked_at          DATETIME,
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id              VARCHAR(32) PRIMARY KEY,
    actor           VARCHAR(120) NOT NULL,
    action          VARCHAR(160) NOT NULL,
    target          VARCHAR(160) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Markets & Daily Result History Charts
CREATE TABLE IF NOT EXISTS markets (
    id              VARCHAR(32) PRIMARY KEY,
    market_name     VARCHAR(120) UNIQUE NOT NULL,
    open_time       VARCHAR(32) NOT NULL,
    close_time      VARCHAR(32) NOT NULL,
    result_display  VARCHAR(64) NOT NULL DEFAULT '--- - -- - ---',
    is_open         TINYINT(1) NOT NULL DEFAULT 1,
    declared_at     VARCHAR(64) NOT NULL DEFAULT '',
    sort_order      INTEGER NOT NULL DEFAULT 0,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS market_chart_rows (
    id              INT AUTO_INCREMENT PRIMARY KEY,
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
    is_pinned       TINYINT(1) NOT NULL DEFAULT 0,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. Notifications (user_id NULL => broadcast to all members) + Per-user Read State
CREATE TABLE IF NOT EXISTS notifications (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         CHAR(36) REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(180) NOT NULL,
    description     TEXT NOT NULL,
    body            TEXT NULL,
    type            VARCHAR(40) NULL,
    priority        VARCHAR(10) NOT NULL DEFAULT 'normal',
    data_json       JSON NULL,
    image_url       TEXT NULL,
    campaign_id     VARCHAR(32) NULL,
    category        VARCHAR(32) NOT NULL DEFAULT 'ANNOUNCEMENT',
    date_label      VARCHAR(32) NOT NULL,
    time_label      VARCHAR(32) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_reads (
    notification_id VARCHAR(32) NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    read_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    hidden          TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (notification_id, user_id)
);

-- 8a. Notification system v1.0 (types, priority, deep links, campaigns)
CREATE TABLE IF NOT EXISTS notification_prefs (
    user_id         CHAR(36) PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    money_updates   TINYINT(1) NOT NULL DEFAULT 1,
    game_results    TINYINT(1) NOT NULL DEFAULT 1,
    offers          TINYINT(1) NOT NULL DEFAULT 1,
    sound           TINYINT(1) NOT NULL DEFAULT 1,
    quiet_hours     TINYINT(1) NOT NULL DEFAULT 0,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_templates (
    type            VARCHAR(40) PRIMARY KEY,
    title           VARCHAR(80) NOT NULL,
    body            VARCHAR(200) NOT NULL,
    is_active       TINYINT(1) NOT NULL DEFAULT 1,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS campaigns (
    id              VARCHAR(32) PRIMARY KEY,
    title           VARCHAR(60) NOT NULL,
    body            VARCHAR(160) NOT NULL,
    type            VARCHAR(20) NOT NULL DEFAULT 'notice',
    image_url       TEXT,
    deep_link       TEXT,
    audience_json   JSON NOT NULL,
    scheduled_at    DATETIME NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'draft',
    sent_count      INT NOT NULL DEFAULT 0,
    fail_count      INT NOT NULL DEFAULT 0,
    created_by      VARCHAR(160) NOT NULL DEFAULT '',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification_log (
    id              VARCHAR(32) PRIMARY KEY,
    notification_id VARCHAR(32) NOT NULL,
    user_id         CHAR(36) NULL,
    channel         VARCHAR(10) NOT NULL,
    status          VARCHAR(16) NOT NULL,
    error_text      TEXT,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_notification_log_status ON notification_log (status, created_at);

CREATE TABLE IF NOT EXISTS campaign_deliveries (
    campaign_id     VARCHAR(32) NOT NULL,
    user_id         CHAR(36) NOT NULL,
    notification_id VARCHAR(32) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (campaign_id, user_id)
);

-- 9. Push Notification Device Tokens (FCM)
CREATE TABLE IF NOT EXISTS fcm_tokens (
    id              CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token           VARCHAR(400) NOT NULL,
    platform        VARCHAR(24) NOT NULL DEFAULT 'android',
    topics          JSON NOT NULL DEFAULT ('{}'),
    app_version     VARCHAR(32) NULL,
    last_seen_at    DATETIME NULL,
    is_active       TINYINT(1) NOT NULL DEFAULT 1,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, token)
);

-- 10. Customer Support Tickets
CREATE TABLE IF NOT EXISTS support_tickets (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject         VARCHAR(160) NOT NULL,
    category        VARCHAR(32) NOT NULL,
    priority        VARCHAR(24) NOT NULL,
    message         TEXT NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    admin_reply     VARCHAR(255) NOT NULL DEFAULT '',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10a. Support chat: one thread is one conversation with the admin desk.
CREATE TABLE IF NOT EXISTS support_chat_threads (
    id              VARCHAR(32) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL,
    category        VARCHAR(32) NOT NULL,
    reason          VARCHAR(160) NOT NULL DEFAULT '',
    status          VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    user_unread     INT NOT NULL DEFAULT 0,
    admin_unread    INT NOT NULL DEFAULT 0,
    last_message_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_support_chat_threads_user (user_id, last_message_at)
);

CREATE TABLE IF NOT EXISTS support_chat_messages (
    id              VARCHAR(32) PRIMARY KEY,
    thread_id       VARCHAR(32) NOT NULL,
    sender          VARCHAR(16) NOT NULL,
    sender_name     VARCHAR(120) NOT NULL DEFAULT '',
    body            TEXT NOT NULL,
    attachment_id   VARCHAR(32) NULL,
    attachment_kind VARCHAR(16) NULL,
    attachment_name VARCHAR(200) NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_support_chat_messages_thread (thread_id, created_at)
);

CREATE TABLE IF NOT EXISTS support_chat_attachments (
    id              VARCHAR(32) PRIMARY KEY,
    thread_id       VARCHAR(32) NOT NULL,
    kind            VARCHAR(16) NOT NULL,
    mime            VARCHAR(160) NOT NULL,
    file_name       VARCHAR(200) NOT NULL DEFAULT '',
    size_bytes      INT NOT NULL DEFAULT 0,
    data            LONGTEXT NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 11. Screen Data Tables (Bids, Passbook, Deposits, Withdrawals)
CREATE TABLE IF NOT EXISTS bids (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    market_name     VARCHAR(80) NOT NULL,
    session_label   VARCHAR(32) NOT NULL,
    reference_value VARCHAR(40) NOT NULL,
    date_label      VARCHAR(64) NOT NULL,
    status_label    VARCHAR(32) NOT NULL DEFAULT 'PLACED',
    game_type       VARCHAR(80) NOT NULL,
    number_value    VARCHAR(40) NOT NULL,
    amount          DECIMAL(14, 2) NOT NULL,
    multiplier      INTEGER NOT NULL DEFAULT 95,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS passbook_entries (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(120) NOT NULL,
    reference_code  VARCHAR(64) NOT NULL,
    date_time_label VARCHAR(64) NOT NULL,
    category_label  VARCHAR(24) NOT NULL,
    transaction_type VARCHAR(48) NOT NULL,
    game_type       VARCHAR(80) NOT NULL,
    session         VARCHAR(32) NOT NULL,
    number_value    VARCHAR(40) NOT NULL,
    is_debit        TINYINT(1) NOT NULL,
    amount          DECIMAL(14, 2) NOT NULL,
    balance_before  DECIMAL(14, 2) NOT NULL,
    balance_after   DECIMAL(14, 2) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS deposits (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    method          VARCHAR(64) NOT NULL,
    amount          DECIMAL(14, 2) NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'CREDITED',
    timestamp_label VARCHAR(64) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS withdrawals (
    id              VARCHAR(40) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    destination     VARCHAR(120) NOT NULL,
    amount          DECIMAL(14, 2) NOT NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    timestamp_label VARCHAR(64) NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 12. Performance Indexes for High-Frequency Queries









-- 13. Platform App Config (Marquee, Banner, Support Links, Bid Limits, Maintenance, Referrals)
CREATE TABLE IF NOT EXISTS app_config (
    id                      VARCHAR(32) PRIMARY KEY DEFAULT 'default',
    marquee_text            VARCHAR(255) NOT NULL DEFAULT '',
    marquee_active          TINYINT(1) NOT NULL DEFAULT 1,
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
    maintenance_mode        TINYINT(1) NOT NULL DEFAULT 0,
    maintenance_message     VARCHAR(255) NOT NULL DEFAULT '',
    referral_enabled        TINYINT(1) NOT NULL DEFAULT 1,
    referral_bonus_amount   DECIMAL(14, 2) NOT NULL DEFAULT 50.00,
    referral_banner_text    VARCHAR(255) NOT NULL DEFAULT '',
    updated_at              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT IGNORE INTO app_config (id) VALUES ('default') ;

-- 14. Idempotent Upgrade Guards for Admin Operations (Users, Markets, Bids, Deposits, Withdrawals)





























-- 15. Idempotency keys for money calls (deposit, withdrawal, bet)
CREATE TABLE IF NOT EXISTS idempotency_keys (
    `key`           VARCHAR(220) PRIMARY KEY,
    user_id         CHAR(36) NOT NULL,
    route           VARCHAR(40) NOT NULL,
    status_code     INT NOT NULL,
    body            JSON NOT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 16. UPI Payment Gateway (Merchant accounts connected from the Admin Panel)
CREATE TABLE IF NOT EXISTS payment_gateways (
    id              VARCHAR(40) PRIMARY KEY,
    label           VARCHAR(80) NOT NULL,
    provider        VARCHAR(24) NOT NULL DEFAULT 'UPI_STATIC',
    merchant_name   VARCHAR(120) NOT NULL DEFAULT '',
    upi_id          VARCHAR(160) NOT NULL DEFAULT '',
    key_id          VARCHAR(200) NOT NULL DEFAULT '',
    key_secret      VARCHAR(255) NOT NULL DEFAULT '',
    webhook_secret  VARCHAR(255) NOT NULL DEFAULT '',
    is_active       TINYINT(1) NOT NULL DEFAULT 1,
    sort_order      INTEGER NOT NULL DEFAULT 0,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS payment_orders (
    id                  VARCHAR(40) PRIMARY KEY,
    user_id             CHAR(36) REFERENCES users(id) ON DELETE CASCADE,
    gateway_id          VARCHAR(40) REFERENCES payment_gateways(id) ON DELETE SET NULL,
    gateway_label       VARCHAR(80) NOT NULL DEFAULT '',
    provider            VARCHAR(24) NOT NULL DEFAULT 'UPI_STATIC',
    provider_order_id   VARCHAR(200) NOT NULL DEFAULT '',
    provider_payment_id VARCHAR(200) NOT NULL DEFAULT '',
    amount              DECIMAL(14, 2) NOT NULL,
    currency            VARCHAR(8) NOT NULL DEFAULT 'INR',
    status              VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    upi_intent          VARCHAR(255) NOT NULL DEFAULT '',
    checkout_url        VARCHAR(255) NOT NULL DEFAULT '',
    deposit_id          VARCHAR(40) NOT NULL DEFAULT '',
    note                VARCHAR(200) NOT NULL DEFAULT '',
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at             DATETIME
);




-- 16. Default Paytm merchant account (UPI QR of the business).
-- Money is received on this UPI ID. Keep it active, or replace it from
-- Admin Panel > Payment Gateway > Connect Merchant Account.
INSERT IGNORE INTO payment_gateways (id, label, provider, merchant_name, upi_id, is_active, sort_order)
VALUES ('PGW-PAYTM-DEFAULT', 'Paytm Merchant', 'UPI_STATIC', 'Paytm', 'paytmqr1lpsrop1kj@paytm', 1, 1)
;

-- 17. Admin Console v2 modules (dashboard, sliders, gifts, app data, game types,
--     sub admins, declared-result history)











CREATE TABLE IF NOT EXISTS app_settings (
    section     VARCHAR(32) PRIMARY KEY,
    data        JSON NOT NULL DEFAULT ('{}'),
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS slider_images (
    id          VARCHAR(40) PRIMARY KEY,
    title       VARCHAR(160) NOT NULL DEFAULT '',
    image_data  TEXT NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gift_codes (
    id          VARCHAR(40) PRIMARY KEY,
    user_limit  INTEGER NOT NULL DEFAULT 0,
    remaining   INTEGER NOT NULL DEFAULT 0,
    amount      DECIMAL(14, 2) NOT NULL DEFAULT 0,
    status      VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    code        VARCHAR(40) UNIQUE NOT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_types (
    scope       VARCHAR(24) NOT NULL,
    game_key    VARCHAR(40) NOT NULL,
    multiplier  DECIMAL(10, 2) NOT NULL DEFAULT 0,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (scope, game_key)
);

CREATE TABLE IF NOT EXISTS sub_admins (
    id              VARCHAR(40) PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    phone           VARCHAR(32) UNIQUE NOT NULL,
    password_hash   TEXT NOT NULL,
    is_blocked      TINYINT(1) NOT NULL DEFAULT 0,
    permissions     JSON NOT NULL DEFAULT ('[]'),
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS market_result_history (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    market_id       VARCHAR(32) NOT NULL,
    session         VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    pana            VARCHAR(16) NOT NULL DEFAULT '',
    digit           VARCHAR(4) NOT NULL DEFAULT '',
    previous_result VARCHAR(64) NOT NULL DEFAULT '',
    declared_by     VARCHAR(120) NOT NULL DEFAULT '',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT IGNORE INTO game_types (scope, game_key, multiplier) VALUES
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
;

-- Upgrade columns used by the admin console. initDb ignores duplicates.
ALTER TABLE users ADD COLUMN bank_name VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN blocked_reason VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE markets ADD COLUMN status_mode VARCHAR(32) NOT NULL DEFAULT 'RUNNING_NOW';
ALTER TABLE markets ADD COLUMN play_enabled TINYINT(1) NOT NULL DEFAULT 1;
ALTER TABLE markets ADD COLUMN market_type VARCHAR(16) NOT NULL DEFAULT 'regular';
ALTER TABLE markets ADD COLUMN game_status VARCHAR(16) NOT NULL DEFAULT 'OPEN';
ALTER TABLE markets ADD COLUMN saturday_open TINYINT(1) NOT NULL DEFAULT 1;
ALTER TABLE markets ADD COLUMN sunday_open TINYINT(1) NOT NULL DEFAULT 1;
ALTER TABLE markets ADD COLUMN open_result VARCHAR(32) NOT NULL DEFAULT '---';
ALTER TABLE markets ADD COLUMN close_result VARCHAR(32) NOT NULL DEFAULT '---';
ALTER TABLE markets ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE admins ADD COLUMN username VARCHAR(64) NULL;
ALTER TABLE admins ADD COLUMN phone VARCHAR(32) NULL;
ALTER TABLE admins ADD COLUMN reset_token_hash VARCHAR(64) NULL;
ALTER TABLE admins ADD COLUMN reset_expires_at DATETIME NULL;
ALTER TABLE bids ADD COLUMN market_id VARCHAR(32) NULL;
ALTER TABLE bids ADD COLUMN payout_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00;
ALTER TABLE bids ADD COLUMN settled_at DATETIME NULL;
ALTER TABLE bids ADD COLUMN settled_by VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN reference_code VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN proof_note VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN admin_note VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN reviewed_by VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE deposits ADD COLUMN reviewed_at DATETIME NULL;
-- Bank reference (UTR). One approved deposit per UTR.
ALTER TABLE deposits ADD COLUMN utr VARCHAR(80) NOT NULL DEFAULT '';
CREATE INDEX idx_deposits_utr ON deposits (utr);
ALTER TABLE withdrawals ADD COLUMN method VARCHAR(32) NOT NULL DEFAULT 'UPI';
ALTER TABLE withdrawals ADD COLUMN payout_details VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN admin_note VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN reviewed_by VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE withdrawals ADD COLUMN reviewed_at DATETIME NULL;
ALTER TABLE withdrawals ADD COLUMN refunded_at DATETIME NULL;
-- Reference of the outgoing transfer. Required before an approval.
ALTER TABLE withdrawals ADD COLUMN txn_ref VARCHAR(120) NOT NULL DEFAULT '';

-- Notification system v1.0 (in-app inbox + typed pushes). Added for databases
-- created before these columns existed; initDb ignores duplicate-column errors.
ALTER TABLE notifications ADD COLUMN body TEXT NULL;
ALTER TABLE notifications ADD COLUMN type VARCHAR(40) NULL;
ALTER TABLE notifications ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'normal';
ALTER TABLE notifications ADD COLUMN data_json JSON NULL;
ALTER TABLE notifications ADD COLUMN image_url TEXT NULL;
ALTER TABLE notifications ADD COLUMN campaign_id VARCHAR(32) NULL;
ALTER TABLE notification_reads ADD COLUMN hidden TINYINT(1) NOT NULL DEFAULT 0;
ALTER TABLE fcm_tokens ADD COLUMN app_version VARCHAR(32) NULL;
ALTER TABLE fcm_tokens ADD COLUMN last_seen_at DATETIME NULL;
ALTER TABLE fcm_tokens ADD COLUMN is_active TINYINT(1) NOT NULL DEFAULT 1;
