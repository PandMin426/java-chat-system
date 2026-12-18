-- JAVA CHAT SYSTEM / create_db.sql: the one database script handed in (Q9).
-- It is schema.sql followed by demo_data.sql, both unchanged. Do not edit it by
-- hand: change those two files, then rebuild it as this header (up to the first
-- blank line) + schema.sql + demo_data.sql.
-- Run in a new EMPTY PostgreSQL 17 database, for example:
--   createdb -U postgres chatdb
--   psql -U postgres -d chatdb -v ON_ERROR_STOP=1 -f script/create_db.sql
-- Demo accounts and passwords are listed where the demo data part starts.

-- JAVA CHAT SYSTEM / database-schema / PostgreSQL target 17.11.
-- Approved fresh-database DDL. This is not a migration or a repeatable upgrade.
-- Executed on PostgreSQL 17.11 in a fresh isolated test DB on 19/11/2026.
-- See script/tests/negative-cases.md for the exact target and A/B/C/D results.
-- See docs/database/design-baseline.md for F01-F33, U01-U06 and I01-I36.
-- Instants use timestamptz; application report boundaries use Asia/Ho_Chi_Minh.
-- Application transactions own current authorization, lock ordering, immutable
-- history, exactly two PRIVATE member rows, group cardinality/admin transfer,
-- block cleanup, epoch activation and no historical key grants to new devices.
-- seed.sql, queries.sql and tests/verify.sql now match this model; fixture
-- passwords/cryptographic bytes are fake and do not prove login or E2EE.
BEGIN;

-- Stage 1: retained account identity. BCrypt is computed by the application.
CREATE TABLE users (
    user_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    username text COLLATE "C" NOT NULL,
    email text NOT NULL,
    password_hash text NOT NULL,
    full_name text NOT NULL,
    address text DEFAULT NULL,
    birth_date date DEFAULT NULL,
    gender text DEFAULT NULL,
    system_role text NOT NULL DEFAULT 'USER',
    account_status text NOT NULL DEFAULT 'ACTIVE',
    registration_source text NOT NULL,
    must_change_password boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at timestamptz DEFAULT NULL,
    CONSTRAINT users_pkey PRIMARY KEY (user_id),
    CONSTRAINT users_username_format_check
        CHECK (username ~ '^[A-Za-z0-9_]{3,30}$'),
    CONSTRAINT users_email_nonblank_check CHECK (btrim(email) <> ''),
    CONSTRAINT users_email_trimmed_check CHECK (email = btrim(email)),
    CONSTRAINT users_password_hash_nonblank_check CHECK (btrim(password_hash) <> ''),
    CONSTRAINT users_full_name_nonblank_check CHECK (btrim(full_name) <> ''),
    CONSTRAINT users_system_role_check CHECK (system_role IN ('USER', 'ADMIN')),
    CONSTRAINT users_account_status_check CHECK (account_status IN ('ACTIVE', 'LOCKED')),
    CONSTRAINT users_registration_source_check
        CHECK (registration_source IN ('SELF_REGISTERED', 'INTERNAL')),
    CONSTRAINT users_admin_source_check
        CHECK (system_role <> 'ADMIN' OR registration_source = 'INTERNAL'),
    CONSTRAINT users_deleted_at_check CHECK (deleted_at IS NULL OR deleted_at >= created_at)
);

-- Stage 2: objects depending only on users.
-- UserApp successes only. Snapshot authenticity and exactly-once recording are
-- application responsibilities; AdminApp login events belong in admin_audit_log.
CREATE TABLE login_history (
    login_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    user_id bigint NOT NULL,
    logged_in_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    username_snapshot text NOT NULL,
    full_name_snapshot text NOT NULL,
    remote_ip inet DEFAULT NULL,
    CONSTRAINT login_history_pkey PRIMARY KEY (login_id),
    CONSTRAINT login_history_username_snapshot_check CHECK (btrim(username_snapshot) <> ''),
    CONSTRAINT login_history_full_name_snapshot_check CHECK (btrim(full_name_snapshot) <> ''),
    -- F01
    CONSTRAINT login_history_user_fk FOREIGN KEY (user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

CREATE TABLE friend_requests (
    request_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    sender_id bigint NOT NULL,
    recipient_id bigint NOT NULL,
    status text NOT NULL DEFAULT 'PENDING',
    requested_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at timestamptz DEFAULT NULL,
    CONSTRAINT friend_requests_pkey PRIMARY KEY (request_id),
    CONSTRAINT friend_requests_distinct_users_check CHECK (sender_id <> recipient_id),
    CONSTRAINT friend_requests_status_check
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT friend_requests_resolution_check CHECK (
        (status = 'PENDING' AND resolved_at IS NULL)
        OR (status <> 'PENDING' AND resolved_at IS NOT NULL AND resolved_at >= requested_at)
    ),
    -- F02
    CONSTRAINT friend_requests_sender_fk FOREIGN KEY (sender_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F03
    CONSTRAINT friend_requests_recipient_fk FOREIGN KEY (recipient_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

CREATE TABLE friendships (
    user_low_id bigint NOT NULL,
    user_high_id bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT friendships_pkey PRIMARY KEY (user_low_id, user_high_id),
    CONSTRAINT friendships_ordered_pair_check CHECK (user_low_id < user_high_id),
    -- F04
    CONSTRAINT friendships_low_user_fk FOREIGN KEY (user_low_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F05
    CONSTRAINT friendships_high_user_fk FOREIGN KEY (user_high_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

CREATE TABLE user_blocks (
    blocker_id bigint NOT NULL,
    blocked_id bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT user_blocks_pkey PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT user_blocks_distinct_users_check CHECK (blocker_id <> blocked_id),
    -- F06
    CONSTRAINT user_blocks_blocker_fk FOREIGN KEY (blocker_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F07
    CONSTRAINT user_blocks_blocked_fk FOREIGN KEY (blocked_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- The canonical PRIVATE pair is stored here (S1). Child membership cardinality
-- and endpoint immutability must be checked by the authenticated application.
CREATE TABLE conversations (
    conversation_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    conversation_type text NOT NULL,
    created_by_user_id bigint NOT NULL,
    private_user_low_id bigint DEFAULT NULL,
    private_user_high_id bigint DEFAULT NULL,
    group_name text DEFAULT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at timestamptz DEFAULT NULL,
    CONSTRAINT conversations_pkey PRIMARY KEY (conversation_id),
    -- U01: discriminator-scoped FK target, not a duplicate plain index.
    CONSTRAINT conversations_id_type_key UNIQUE (conversation_id, conversation_type),
    CONSTRAINT conversations_type_check CHECK (conversation_type IN ('PRIVATE', 'GROUP')),
    CONSTRAINT conversations_shape_check CHECK (
        (
            conversation_type = 'PRIVATE'
            AND private_user_low_id IS NOT NULL AND private_user_high_id IS NOT NULL
            AND private_user_low_id < private_user_high_id
            AND group_name IS NULL AND closed_at IS NULL
            AND created_by_user_id IN (private_user_low_id, private_user_high_id)
        ) OR (
            conversation_type = 'GROUP'
            AND private_user_low_id IS NULL AND private_user_high_id IS NULL
            AND group_name IS NOT NULL AND btrim(group_name) <> ''
            AND (closed_at IS NULL OR closed_at >= created_at)
        )
    ),
    -- F08
    CONSTRAINT conversations_creator_fk FOREIGN KEY (created_by_user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F09: NULL only for GROUP under the shape CHECK.
    CONSTRAINT conversations_private_low_user_fk FOREIGN KEY (private_user_low_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F10
    CONSTRAINT conversations_private_high_user_fk FOREIGN KEY (private_user_high_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Each row is one authorization generation, not a persistent online session.
-- A revoked installation can later receive a new generation; same still-current
-- installation login reuses its generation and preserves locally held keys.
CREATE TABLE e2ee_devices (
    device_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    user_id bigint NOT NULL,
    device_uid uuid NOT NULL,
    public_key bytea NOT NULL,
    key_format_version smallint NOT NULL DEFAULT 1,
    authorized_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at timestamptz DEFAULT NULL,
    CONSTRAINT e2ee_devices_pkey PRIMARY KEY (device_id),
    -- U03
    CONSTRAINT e2ee_devices_id_user_key UNIQUE (device_id, user_id),
    CONSTRAINT e2ee_devices_public_key_check CHECK (octet_length(public_key) > 0),
    CONSTRAINT e2ee_devices_key_format_version_check CHECK (key_format_version > 0),
    CONSTRAINT e2ee_devices_revoked_at_check
        CHECK (revoked_at IS NULL OR revoked_at >= authorized_at),
    -- F15
    CONSTRAINT e2ee_devices_user_fk FOREIGN KEY (user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 3: one stable row per user/conversation, retained after departure.
-- F24/F25 are added after messages exists; pointers start NULL on first join.
CREATE TABLE conversation_members (
    conversation_id bigint NOT NULL,
    user_id bigint NOT NULL,
    member_created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_read_message_id bigint DEFAULT NULL,
    cleared_at timestamptz DEFAULT NULL,
    cleared_through_message_id bigint DEFAULT NULL,
    CONSTRAINT conversation_members_pkey PRIMARY KEY (conversation_id, user_id),
    CONSTRAINT conversation_members_clear_state_check
        CHECK (cleared_at IS NOT NULL OR cleared_through_message_id IS NULL),
    -- F11
    CONSTRAINT conversation_members_conversation_fk FOREIGN KEY (conversation_id)
        REFERENCES conversations (conversation_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F12
    CONSTRAINT conversation_members_user_fk FOREIGN KEY (user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 4: role/participation history and GROUP-only key cutovers.
CREATE TABLE membership_periods (
    period_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    conversation_id bigint NOT NULL,
    user_id bigint NOT NULL,
    conversation_type text NOT NULL,
    group_role text NOT NULL DEFAULT 'MEMBER',
    joined_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    left_at timestamptz DEFAULT NULL,
    CONSTRAINT membership_periods_pkey PRIMARY KEY (period_id),
    -- U02: one target binds conversation, user and exact join interval.
    CONSTRAINT membership_periods_conversation_user_period_key
        UNIQUE (conversation_id, user_id, period_id),
    CONSTRAINT membership_periods_type_check CHECK (conversation_type IN ('PRIVATE', 'GROUP')),
    CONSTRAINT membership_periods_role_check CHECK (group_role IN ('MEMBER', 'ADMIN')),
    CONSTRAINT membership_periods_private_role_check
        CHECK (conversation_type <> 'PRIVATE' OR group_role = 'MEMBER'),
    CONSTRAINT membership_periods_left_at_check CHECK (left_at IS NULL OR left_at >= joined_at),
    -- F13
    CONSTRAINT membership_periods_member_fk FOREIGN KEY (conversation_id, user_id)
        REFERENCES conversation_members (conversation_id, user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F14
    CONSTRAINT membership_periods_conversation_type_fk
        FOREIGN KEY (conversation_id, conversation_type)
        REFERENCES conversations (conversation_id, conversation_type) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- R1=B: row-local state consistency only. The application blocks sends while
-- PENDING and atomically activates a complete client-generated grant batch.
CREATE TABLE group_key_epochs (
    key_epoch_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    conversation_id bigint NOT NULL,
    conversation_type text NOT NULL DEFAULT 'GROUP',
    epoch_status text NOT NULL DEFAULT 'PENDING',
    starts_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activated_at timestamptz DEFAULT NULL,
    ends_at timestamptz DEFAULT NULL,
    CONSTRAINT group_key_epochs_pkey PRIMARY KEY (key_epoch_id),
    -- U04
    CONSTRAINT group_key_epochs_conversation_epoch_key UNIQUE (conversation_id, key_epoch_id),
    CONSTRAINT group_key_epochs_group_type_check CHECK (conversation_type = 'GROUP'),
    CONSTRAINT group_key_epochs_status_check CHECK (epoch_status IN ('PENDING', 'ACTIVE', 'CLOSED')),
    CONSTRAINT group_key_epochs_activated_at_check
        CHECK (activated_at IS NULL OR activated_at >= starts_at),
    CONSTRAINT group_key_epochs_ends_at_check CHECK (ends_at IS NULL OR ends_at >= starts_at),
    CONSTRAINT group_key_epochs_activation_end_check
        CHECK (activated_at IS NULL OR ends_at IS NULL OR ends_at >= activated_at),
    CONSTRAINT group_key_epochs_state_check CHECK (
        (epoch_status = 'PENDING' AND activated_at IS NULL AND ends_at IS NULL)
        OR (epoch_status = 'ACTIVE' AND activated_at IS NOT NULL AND ends_at IS NULL)
        OR (epoch_status = 'CLOSED' AND ends_at IS NOT NULL)
    ),
    -- F16: a PRIVATE conversation cannot acquire a GROUP epoch.
    CONSTRAINT group_key_epochs_conversation_type_fk
        FOREIGN KEY (conversation_id, conversation_type)
        REFERENCES conversations (conversation_id, conversation_type) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 5: opaque wrapped keys only (R2=A). These FKs prove group/period/owner
-- correspondence, not open-state eligibility or cryptographic correctness.
CREATE TABLE group_key_grants (
    key_epoch_id bigint NOT NULL,
    device_id bigint NOT NULL,
    conversation_id bigint NOT NULL,
    user_id bigint NOT NULL,
    period_id bigint NOT NULL,
    wrapped_key bytea NOT NULL,
    envelope_version smallint NOT NULL DEFAULT 1,
    granted_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT group_key_grants_pkey PRIMARY KEY (key_epoch_id, device_id),
    -- U05: messages must use the grant belonging to the exact sending period.
    CONSTRAINT group_key_grants_epoch_device_period_key
        UNIQUE (key_epoch_id, device_id, period_id),
    CONSTRAINT group_key_grants_wrapped_key_check CHECK (octet_length(wrapped_key) > 0),
    CONSTRAINT group_key_grants_envelope_version_check CHECK (envelope_version > 0),
    -- F17
    CONSTRAINT group_key_grants_epoch_fk FOREIGN KEY (conversation_id, key_epoch_id)
        REFERENCES group_key_epochs (conversation_id, key_epoch_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F18: shared conversation_id and user_id bind the recipient interval.
    CONSTRAINT group_key_grants_period_fk FOREIGN KEY (conversation_id, user_id, period_id)
        REFERENCES membership_periods (conversation_id, user_id, period_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F19: the same user must own that device.
    CONSTRAINT group_key_grants_device_owner_fk FOREIGN KEY (device_id, user_id)
        REFERENCES e2ee_devices (device_id, user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 6: shared retained text events. The application checks live state and
-- acquires the conversation lock before allocating/inserting a message ID.
CREATE TABLE messages (
    message_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    conversation_id bigint NOT NULL,
    conversation_type text NOT NULL,
    sender_user_id bigint NOT NULL,
    sender_period_id bigint NOT NULL,
    sent_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    text_content text DEFAULT NULL,
    ciphertext bytea DEFAULT NULL,
    payload_version smallint DEFAULT NULL,
    key_epoch_id bigint DEFAULT NULL,
    sender_device_id bigint DEFAULT NULL,
    CONSTRAINT messages_pkey PRIMARY KEY (message_id),
    -- U06: also serves reverse message-ID history scans; no duplicate index.
    CONSTRAINT messages_conversation_message_key UNIQUE (conversation_id, message_id),
    CONSTRAINT messages_type_check CHECK (conversation_type IN ('PRIVATE', 'GROUP')),
    CONSTRAINT messages_payload_shape_check CHECK (
        (
            conversation_type = 'PRIVATE'
            AND text_content IS NOT NULL AND length(text_content) > 0
            AND ciphertext IS NULL AND payload_version IS NULL
            AND key_epoch_id IS NULL AND sender_device_id IS NULL
        ) OR (
            conversation_type = 'GROUP'
            AND text_content IS NULL
            AND ciphertext IS NOT NULL AND octet_length(ciphertext) > 0
            AND payload_version IS NOT NULL AND payload_version > 0
            AND key_epoch_id IS NOT NULL AND sender_device_id IS NOT NULL
        )
    ),
    -- F20
    CONSTRAINT messages_conversation_type_fk FOREIGN KEY (conversation_id, conversation_type)
        REFERENCES conversations (conversation_id, conversation_type) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F21: current membership is an application check; this proves exact scope.
    CONSTRAINT messages_sender_period_fk
        FOREIGN KEY (conversation_id, sender_user_id, sender_period_id)
        REFERENCES membership_periods (conversation_id, user_id, period_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F22: NULL bypass is intentional only for PRIVATE, enforced by payload CHECK.
    CONSTRAINT messages_epoch_fk FOREIGN KEY (conversation_id, key_epoch_id)
        REFERENCES group_key_epochs (conversation_id, key_epoch_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F23: GROUP requires all three components; the grant owner is bound by F18/F19.
    CONSTRAINT messages_sender_grant_period_fk
        FOREIGN KEY (key_epoch_id, sender_device_id, sender_period_id)
        REFERENCES group_key_grants (key_epoch_id, device_id, period_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 7: solve the member -> message -> period -> member cycle in DDL order.
-- F24/F25: NULL pointers intentionally skip MATCH SIMPLE; non-NULL IDs cannot
-- point into another conversation. Monotonicity/history eligibility is in app.
ALTER TABLE conversation_members
    ADD CONSTRAINT conversation_members_read_message_fk
        FOREIGN KEY (conversation_id, last_read_message_id)
        REFERENCES messages (conversation_id, message_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    ADD CONSTRAINT conversation_members_clear_message_fk
        FOREIGN KEY (conversation_id, cleared_through_message_id)
        REFERENCES messages (conversation_id, message_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE;

CREATE TABLE message_hidden (
    message_id bigint NOT NULL,
    user_id bigint NOT NULL,
    conversation_id bigint NOT NULL,
    hidden_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT message_hidden_pkey PRIMARY KEY (message_id, user_id),
    -- F26
    CONSTRAINT message_hidden_message_fk FOREIGN KEY (conversation_id, message_id)
        REFERENCES messages (conversation_id, message_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F27: the hide owner and hidden message share this conversation_id.
    CONSTRAINT message_hidden_member_fk FOREIGN KEY (conversation_id, user_id)
        REFERENCES conversation_members (conversation_id, user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Incoming PRIVATE evidence, D38 transitions and handler ADMIN role are checked
-- by the application transaction, not by a cross-table CHECK or trigger.
CREATE TABLE spam_reports (
    report_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    reporter_id bigint NOT NULL,
    reported_user_id bigint NOT NULL,
    reason text DEFAULT NULL,
    status text NOT NULL DEFAULT 'PENDING',
    reported_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at timestamptz DEFAULT NULL,
    resolved_by_user_id bigint DEFAULT NULL,
    CONSTRAINT spam_reports_pkey PRIMARY KEY (report_id),
    CONSTRAINT spam_reports_distinct_users_check CHECK (reporter_id <> reported_user_id),
    CONSTRAINT spam_reports_reason_check CHECK (reason IS NULL OR btrim(reason) <> ''),
    CONSTRAINT spam_reports_status_check CHECK (status IN ('PENDING', 'RESOLVED', 'DISMISSED')),
    CONSTRAINT spam_reports_resolution_check CHECK (
        (status = 'PENDING' AND resolved_at IS NULL AND resolved_by_user_id IS NULL)
        OR (
            status <> 'PENDING'
            AND resolved_at IS NOT NULL AND resolved_by_user_id IS NOT NULL
            AND resolved_at >= reported_at
        )
    ),
    -- F28
    CONSTRAINT spam_reports_reporter_fk FOREIGN KEY (reporter_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F29
    CONSTRAINT spam_reports_reported_user_fk FOREIGN KEY (reported_user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F30
    CONSTRAINT spam_reports_handler_fk FOREIGN KEY (resolved_by_user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Stage 8: administration events. Multiple rows share operation_id to preserve
-- request/failure/manual-retry/ACK history. No outbox or automatic worker (Q2=A).
CREATE TABLE admin_audit_log (
    audit_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    actor_user_id bigint NOT NULL,
    actor_username_snapshot text NOT NULL,
    actor_full_name_snapshot text NOT NULL,
    operation_id uuid NOT NULL,
    event_type text NOT NULL,
    outcome text NOT NULL,
    target_user_id bigint DEFAULT NULL,
    target_report_id bigint DEFAULT NULL,
    event_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    detail text DEFAULT NULL,
    CONSTRAINT admin_audit_log_pkey PRIMARY KEY (audit_id),
    CONSTRAINT admin_audit_log_actor_username_check CHECK (btrim(actor_username_snapshot) <> ''),
    CONSTRAINT admin_audit_log_actor_full_name_check CHECK (btrim(actor_full_name_snapshot) <> ''),
    CONSTRAINT admin_audit_log_event_type_check CHECK (event_type IN (
        'LOGIN_SUCCESS', 'USER_CREATED', 'USER_UPDATED', 'PASSWORD_RESET',
        'USER_LOCKED', 'USER_UNLOCKED', 'USER_SOFT_DELETED',
        'SPAM_DISMISSED', 'SPAM_RESOLVED', 'CONTROL_REQUESTED',
        'CONTROL_ACKNOWLEDGED', 'CONTROL_FAILED', 'CONTROL_UNKNOWN'
    )),
    CONSTRAINT admin_audit_log_outcome_check CHECK (outcome IN ('PENDING', 'SUCCESS', 'FAILED', 'UNKNOWN')),
    CONSTRAINT admin_audit_log_control_target_check CHECK (
        event_type NOT IN ('CONTROL_REQUESTED', 'CONTROL_ACKNOWLEDGED', 'CONTROL_FAILED', 'CONTROL_UNKNOWN')
        OR target_user_id IS NOT NULL
    ),
    -- F31
    CONSTRAINT admin_audit_log_actor_fk FOREIGN KEY (actor_user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F32
    CONSTRAINT admin_audit_log_target_user_fk FOREIGN KEY (target_user_id)
        REFERENCES users (user_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE,
    -- F33
    CONSTRAINT admin_audit_log_target_report_fk FOREIGN KEY (target_report_id)
        REFERENCES spam_reports (report_id) MATCH SIMPLE
        ON DELETE RESTRICT ON UPDATE RESTRICT NOT DEFERRABLE
);

-- Explicit indexes I01-I36. Wider U01-U06 keys exist for composite FKs;
-- do not create additional plain indexes for their existing access prefixes.
-- I01/I02: deleted_at is deliberately absent from the uniqueness predicates.
CREATE UNIQUE INDEX users_username_ci_uidx ON users (lower(username COLLATE "C"));
CREATE UNIQUE INDEX users_email_ci_uidx ON users (lower(email));
-- I03/I04
CREATE INDEX users_created_idx ON users (created_at, user_id);
CREATE INDEX users_full_name_idx ON users (lower(full_name), user_id);
-- I05/I06
CREATE INDEX login_history_user_time_idx
    ON login_history (user_id, logged_in_at DESC, login_id DESC);
CREATE INDEX login_history_time_idx
    ON login_history (logged_in_at DESC, login_id DESC) INCLUDE (user_id);
-- I07: reciprocal invitation acceptance is still an application transaction.
CREATE UNIQUE INDEX friend_requests_pending_pair_uidx
    ON friend_requests ((LEAST(sender_id, recipient_id)), (GREATEST(sender_id, recipient_id)))
    WHERE status = 'PENDING';
-- I08/I09
CREATE INDEX friend_requests_inbox_idx
    ON friend_requests (recipient_id, status, requested_at DESC, request_id DESC);
CREATE INDEX friend_requests_outbox_idx
    ON friend_requests (sender_id, status, requested_at DESC, request_id DESC);
-- I10/I11
CREATE INDEX friendships_high_user_idx ON friendships (user_high_id, user_low_id);
CREATE INDEX user_blocks_blocked_user_idx ON user_blocks (blocked_id, blocker_id);
-- I12/I13
CREATE UNIQUE INDEX conversations_private_pair_uidx
    ON conversations (private_user_low_id, private_user_high_id) WHERE conversation_type = 'PRIVATE';
CREATE INDEX conversations_private_high_user_idx
    ON conversations (private_user_high_id, private_user_low_id) WHERE conversation_type = 'PRIVATE';
-- I14/I15/I16
CREATE INDEX conversations_group_name_idx
    ON conversations (lower(group_name), conversation_id) WHERE conversation_type = 'GROUP';
CREATE INDEX conversations_group_created_idx
    ON conversations (created_at, conversation_id) WHERE conversation_type = 'GROUP';
CREATE INDEX conversations_creator_idx ON conversations (created_by_user_id, conversation_id);
-- I17/I18/I19
CREATE INDEX conversation_members_user_idx ON conversation_members (user_id, conversation_id);
CREATE UNIQUE INDEX membership_periods_open_member_uidx
    ON membership_periods (conversation_id, user_id) WHERE left_at IS NULL;
CREATE INDEX membership_periods_open_role_idx
    ON membership_periods (conversation_id, group_role, user_id) WHERE left_at IS NULL;
-- I20/I21
CREATE UNIQUE INDEX e2ee_devices_current_user_uidx ON e2ee_devices (user_id) WHERE revoked_at IS NULL;
CREATE INDEX e2ee_devices_installation_idx
    ON e2ee_devices (user_id, device_uid, authorized_at DESC, device_id);
-- I22/I23
CREATE UNIQUE INDEX group_key_epochs_unended_uidx ON group_key_epochs (conversation_id) WHERE ends_at IS NULL;
CREATE INDEX group_key_epochs_timeline_idx ON group_key_epochs (conversation_id, starts_at, key_epoch_id);
-- I24/I25
CREATE INDEX group_key_grants_device_idx ON group_key_grants (device_id, key_epoch_id);
CREATE INDEX group_key_grants_period_idx
    ON group_key_grants (conversation_id, user_id, period_id, key_epoch_id);
-- I26/I27: U06 already supports conversation history ordered by message_id.
CREATE INDEX messages_sender_time_idx
    ON messages (sender_user_id, sent_at, conversation_type, conversation_id);
CREATE INDEX messages_sender_period_idx ON messages (sender_period_id, message_id);
-- I28/I29/I30/I31
CREATE UNIQUE INDEX spam_reports_pending_pair_uidx
    ON spam_reports (reporter_id, reported_user_id) WHERE status = 'PENDING';
CREATE INDEX spam_reports_target_status_time_idx
    ON spam_reports (reported_user_id, status, reported_at DESC, report_id DESC);
CREATE INDEX spam_reports_time_idx ON spam_reports (reported_at DESC, report_id DESC);
CREATE INDEX spam_reports_reporter_time_idx
    ON spam_reports (reporter_id, reported_at DESC, report_id DESC);
-- I32
CREATE INDEX message_hidden_member_idx ON message_hidden (conversation_id, user_id, message_id);
-- I33/I34/I35/I36
CREATE INDEX admin_audit_log_time_idx ON admin_audit_log (event_at DESC, audit_id DESC);
CREATE INDEX admin_audit_log_operation_idx ON admin_audit_log (operation_id, audit_id);
CREATE INDEX admin_audit_log_actor_time_idx
    ON admin_audit_log (actor_user_id, event_at DESC, audit_id DESC);
CREATE INDEX admin_audit_log_target_time_idx
    ON admin_audit_log (target_user_id, event_at DESC, audit_id DESC) WHERE target_user_id IS NOT NULL;

COMMIT;

-- Demo data for an EMPTY database initialized with script/schema.sql (M11).
-- Run once; to reload, drop and recreate the database, then run schema.sql and
-- this file again (or script/create_db.sql, which holds both).
-- Dates are fixed (latest messages 10-17/12/2026) so screenshots match the report.
-- Every password is real BCrypt for the pair below. The admin is for AdminApp.
-- demo_admin  / DemoAdmin2026   system ADMIN
-- demo_an     / DemoAn2026      main account for the video
-- demo_binh   / DemoBinh2026
-- demo_chi    / DemoChi2026
-- demo_dung   / DemoDung2026
-- demo_giang  / DemoGiang2026
-- demo_hai    / DemoHai2026     LOCKED after two spam reports
-- demo_khanh  / DemoKhanh2026
-- demo_linh   / DemoLinh2026
-- demo_nam    / DemoNam2026     created by the admin (INTERNAL)
-- demo_phuong / DemoPhuong2026
-- demo_quan   / DemoQuan2026    soft-deleted by the admin
-- demo_son    / DemoSon2026
-- demo_tam    / DemoTam2026     sends spam; reported, still PENDING
-- Group chats are seeded with members only: group messages are ciphertext that
-- only the app can make, and key epochs start when members log in.
BEGIN;

DO $guard$
BEGIN
    IF EXISTS (SELECT 1 FROM users) THEN
        RAISE EXCEPTION 'demo_data.sql needs an empty database right after schema.sql; drop and recreate it to reload';
    END IF;
END;
$guard$;

-- Explicit IDs keep the rows below readable. Sequences are aligned at the end.
-- created_at spans 2025-2026 for the S15 registration chart.
INSERT INTO users (user_id, username, email, password_hash, full_name, address, birth_date, gender,
                   system_role, account_status, registration_source, created_at, deleted_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'demo_admin', 'demo_admin@example.test',
 '$2a$10$ox2m2PORaWddZelqZN05EenO53b37wPkdd4.9MqiQGt9wGeaJE2.u',
 'Quản trị Demo', NULL, NULL, NULL,
 'ADMIN', 'ACTIVE', 'INTERNAL', '2025-01-06 08:30+07', NULL),
(2, 'demo_an', 'demo_an@example.test',
 '$2a$10$aVie9tZqfihuFpC6NNlN5u/kaOTXcMIkJ2LJ9F3dgGJAu2yMdbU/W',
 'Nguyễn Văn An', '227 Nguyễn Văn Cừ, Quận 5, TP.HCM', '2004-03-12', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-02-14 19:20+07', NULL),
(3, 'demo_binh', 'demo_binh@example.test',
 '$2a$10$6q4wLgLaszw1ZNCiPxgtMO6a/hdUarCRA4VTkN9OsqrS2avyGySA.',
 'Trần Gia Bình', '12 Lê Lợi, Quận 1, TP.HCM', '2004-07-25', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-03-21 10:05+07', NULL),
(4, 'demo_chi', 'demo_chi@example.test',
 '$2a$10$Tpj6TqaQgUvz7SxjiGdRuON/GqXAczlrcudU3AxDMOWnlOc5jX5rK',
 'Lê Mai Chi', '45 Trần Hưng Đạo, Quận 5, TP.HCM', '2004-11-02', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-05-09 21:40+07', NULL),
(5, 'demo_dung', 'demo_dung@example.test',
 '$2a$10$.06KFZUOopCWUTX9cNEk5ewiA6xdTTqB0dSU1DCKGjUjPL/oxx4gu',
 'Phạm Tiến Dũng', '8 Võ Văn Ngân, TP. Thủ Đức', '2003-09-18', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-07-18 14:15+07', NULL),
(6, 'demo_giang', 'demo_giang@example.test',
 '$2a$10$HPVFskXw8Ap1xpCSS0ii7.7RLScsvviXNk2z0WY.KbwphqwKE1OSi',
 'Võ Hương Giang', '102 Phan Đăng Lưu, Bình Thạnh, TP.HCM', '2004-01-30', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-09-02 09:00+07', NULL),
(7, 'demo_hai', 'demo_hai@example.test',
 '$2a$10$qV5I7WVBv9IX75NqVoo4gOKAzBa6haXHU9cOiVW36.b8FBYRYdqvO',
 'Đặng Minh Hải', 'Biên Hòa, Đồng Nai', '2002-05-06', 'Nam',
 'USER', 'LOCKED', 'SELF_REGISTERED', '2025-11-25 23:10+07', NULL),
(8, 'demo_khanh', 'demo_khanh@example.test',
 '$2a$10$bHQLPXSOyVU81W.4qKLqte0okZO.Gwn5LFflbzNxIgGBoEWHGuBYC',
 'Bùi Ngọc Khánh', '33 Hai Bà Trưng, Quận 3, TP.HCM', '2005-02-14', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-01-12 16:45+07', NULL),
(9, 'demo_linh', 'demo_linh@example.test',
 '$2a$10$VK19Yh20SF1XvhdA/ePJYe7bWSHxqeSmmDtJVzkeBTtr7Gltwhpde',
 'Hoàng Diệu Linh', 'Dĩ An, Bình Dương', '2004-08-08', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-02-27 20:30+07', NULL),
(10, 'demo_nam', 'demo_nam@example.test',
 '$2a$10$qCym.T55pF3hk3JVJ3t4RuiEKSe28BcZDmQ8N1gLKJp7cqqJUhiwG',
 'Đỗ Hoàng Nam', '56 Cách Mạng Tháng 8, Quận 10, TP.HCM', '2003-12-21', 'Nam',
 'USER', 'ACTIVE', 'INTERNAL', '2026-04-08 08:15+07', NULL),
(11, 'demo_phuong', 'demo_phuong@example.test',
 '$2a$10$YXrtCf5y0sDo7K5NterIr./R9Vph6IY8TwApK/Q8OmG2uXjbWZkEW',
 'Mai Thu Phương', 'Thủ Dầu Một, Bình Dương', '2004-06-01', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-06-15 11:20+07', NULL),
(12, 'demo_quan', 'demo_quan@example.test',
 '$2a$10$uhPmj3PbZqypdEOyEKmTB.7yUosbpp49gmhLVXYnC6gh2VPKUc3VC',
 'Lý Minh Quân', 'Gò Vấp, TP.HCM', '2004-10-10', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-08-30 15:00+07', '2026-11-20 09:30+07'),
(13, 'demo_son', 'demo_son@example.test',
 '$2a$10$DHaUYZw8.Qvj3.o4fX19luZTJ7IxENT8/7bsmkgsISNValOZGUT.e',
 'Trịnh Hải Sơn', 'Tân Bình, TP.HCM', '2005-04-22', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-10-05 18:00+07', NULL),
(14, 'demo_tam', 'demo_tam@example.test',
 '$2a$10$CgBG0sUJ9nBH/HJ.jFlmLuyRSSGSddeVOrX292VPCI4HLiO91hDwS',
 'Ngô Thanh Tâm', NULL, NULL, NULL,
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-12-03 22:05+07', NULL);

-- UserApp logins for S12 and the S17 chart: 1-3 a month in about three of four
-- months of each user's lifetime, from created_at until now, the lock or the delete.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT u.user_id, l.at, u.username, u.full_name, ('192.168.1.' || (10 + u.user_id))::inet
FROM users u
CROSS JOIN generate_series(timestamp '2025-01-01', timestamp '2026-12-01', interval '1 month') AS m(month)
CROSS JOIN LATERAL (
    SELECT ((extract(year FROM m.month) - 2025) * 12 + extract(month FROM m.month) - 1)::int AS idx
) i
CROSS JOIN LATERAL generate_series(1, 1 + (u.user_id + i.idx) % 3) AS k(n)
CROSS JOIN LATERAL (
    SELECT (m.month
            + make_interval(days => ((u.user_id * 7 + k.n * 9 + i.idx * 5) % 27)::int)
            + make_interval(mins => (420 + (u.user_id * 37 + k.n * 53) % 900)::int))
           AT TIME ZONE 'Asia/Ho_Chi_Minh' AS at
) l
WHERE u.system_role = 'USER'
  AND (u.user_id * 3 + i.idx) % 4 <> 0
  AND l.at > u.created_at
  AND l.at < COALESCE(u.deleted_at,
                      CASE WHEN u.account_status = 'LOCKED' THEN timestamptz '2025-12-04 09:00+07' END,
                      timestamptz '2026-12-17 06:00+07');

-- Today's logins so S12 and S17 have something for 17/12.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT user_id, at, username, full_name, ('192.168.1.' || (10 + user_id))::inet
FROM users JOIN (VALUES
    (2, timestamptz '2026-12-17 07:10+07'), (3, '2026-12-17 08:20+07'),
    (4, '2026-12-17 09:05+07'), (5, '2026-12-17 06:55+07'), (13, '2026-12-17 10:30+07')
) AS t(user_id, at) USING (user_id);

-- demo_an's friends (binh, chi, dung, giang, deleted quan) have friends of their
-- own, so S16 shows friends of friends. demo_hai is binh's friend.
INSERT INTO friendships (user_low_id, user_high_id, created_at) VALUES
(2, 3, '2025-03-25 21:00+07'),
(2, 4, '2025-05-12 19:50+07'),
(2, 5, '2025-07-20 17:30+07'),
(2, 6, '2025-09-05 12:00+07'),
(2, 12, '2026-09-02 20:00+07'),
(3, 4, '2025-05-15 08:00+07'),
(3, 7, '2025-12-01 10:00+07'),
(3, 8, '2026-01-20 13:00+07'),
(4, 9, '2026-03-01 21:15+07'),
(5, 10, '2026-04-10 08:30+07'),
(6, 9, '2026-03-10 18:00+07'),
(6, 11, '2026-06-20 09:45+07'),
(8, 9, '2026-03-05 16:20+07'),
(9, 13, '2026-10-07 19:00+07'),
(11, 13, '2026-10-09 22:10+07');

-- Two invitations waiting for demo_an and one sent by demo_an.
INSERT INTO friend_requests (sender_id, recipient_id, status, requested_at) VALUES
(14, 2, 'PENDING', '2026-12-04 22:00+07'),
(13, 2, 'PENDING', '2026-12-12 18:40+07'),
(2, 8, 'PENDING', '2026-12-15 20:15+07');

-- PRIVATE conversations 1-10, GROUP conversations 11-12.
INSERT INTO conversations (conversation_id, conversation_type, created_by_user_id,
                           private_user_low_id, private_user_high_id, group_name, created_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'PRIVATE', 3, 2, 3, NULL, '2025-03-25 21:05+07'),
(2, 'PRIVATE', 4, 2, 4, NULL, '2025-05-12 20:00+07'),
(3, 'PRIVATE', 5, 2, 5, NULL, '2025-07-21 09:00+07'),
(4, 'PRIVATE', 14, 2, 14, NULL, '2026-12-04 22:10+07'),
(5, 'PRIVATE', 14, 3, 14, NULL, '2026-12-04 22:11+07'),
(6, 'PRIVATE', 14, 8, 14, NULL, '2026-12-05 08:02+07'),
(7, 'PRIVATE', 7, 4, 7, NULL, '2025-12-02 21:00+07'),
(8, 'PRIVATE', 7, 6, 7, NULL, '2025-12-03 21:05+07'),
(9, 'PRIVATE', 10, 9, 10, NULL, '2026-11-28 20:00+07'),
(10, 'PRIVATE', 10, 5, 10, NULL, '2026-04-10 09:00+07'),
(11, 'GROUP', 2, NULL, NULL, 'Nhóm đồ án Java', '2026-11-20 20:00+07'),
(12, 'GROUP', 6, NULL, NULL, 'CLB Guitar cuối tuần', '2026-10-10 19:00+07');

INSERT INTO conversation_members (conversation_id, user_id, member_created_at)
SELECT conversation_id, user_id, joined_at FROM (VALUES
    (1, 2, timestamptz '2025-03-25 21:05+07'), (1, 3, '2025-03-25 21:05+07'),
    (2, 2, '2025-05-12 20:00+07'), (2, 4, '2025-05-12 20:00+07'),
    (3, 2, '2025-07-21 09:00+07'), (3, 5, '2025-07-21 09:00+07'),
    (4, 2, '2026-12-04 22:10+07'), (4, 14, '2026-12-04 22:10+07'),
    (5, 3, '2026-12-04 22:11+07'), (5, 14, '2026-12-04 22:11+07'),
    (6, 8, '2026-12-05 08:02+07'), (6, 14, '2026-12-05 08:02+07'),
    (7, 4, '2025-12-02 21:00+07'), (7, 7, '2025-12-02 21:00+07'),
    (8, 6, '2025-12-03 21:05+07'), (8, 7, '2025-12-03 21:05+07'),
    (9, 9, '2026-11-28 20:00+07'), (9, 10, '2026-11-28 20:00+07'),
    (10, 5, '2026-04-10 09:00+07'), (10, 10, '2026-04-10 09:00+07'),
    (11, 2, '2026-11-20 20:00+07'), (11, 3, '2026-11-20 20:00+07'),
    (11, 4, '2026-11-20 20:00+07'), (11, 5, '2026-11-20 20:00+07'),
    (12, 6, '2026-10-10 19:00+07'), (12, 9, '2026-10-10 19:00+07'),
    (12, 11, '2026-10-10 19:00+07'), (12, 13, '2026-10-10 19:00+07'),
    (12, 8, '2026-11-02 18:30+07')
) AS m(conversation_id, user_id, joined_at);

-- One period per member. PRIVATE: 2k-1 = low user, 2k = high user of conversation k.
-- demo_khanh joined group 12 later; demo_linh was made its second admin.
INSERT INTO membership_periods (period_id, conversation_id, user_id, conversation_type, group_role, joined_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 1, 2, 'PRIVATE', 'MEMBER', '2025-03-25 21:05+07'),
(2, 1, 3, 'PRIVATE', 'MEMBER', '2025-03-25 21:05+07'),
(3, 2, 2, 'PRIVATE', 'MEMBER', '2025-05-12 20:00+07'),
(4, 2, 4, 'PRIVATE', 'MEMBER', '2025-05-12 20:00+07'),
(5, 3, 2, 'PRIVATE', 'MEMBER', '2025-07-21 09:00+07'),
(6, 3, 5, 'PRIVATE', 'MEMBER', '2025-07-21 09:00+07'),
(7, 4, 2, 'PRIVATE', 'MEMBER', '2026-12-04 22:10+07'),
(8, 4, 14, 'PRIVATE', 'MEMBER', '2026-12-04 22:10+07'),
(9, 5, 3, 'PRIVATE', 'MEMBER', '2026-12-04 22:11+07'),
(10, 5, 14, 'PRIVATE', 'MEMBER', '2026-12-04 22:11+07'),
(11, 6, 8, 'PRIVATE', 'MEMBER', '2026-12-05 08:02+07'),
(12, 6, 14, 'PRIVATE', 'MEMBER', '2026-12-05 08:02+07'),
(13, 7, 4, 'PRIVATE', 'MEMBER', '2025-12-02 21:00+07'),
(14, 7, 7, 'PRIVATE', 'MEMBER', '2025-12-02 21:00+07'),
(15, 8, 6, 'PRIVATE', 'MEMBER', '2025-12-03 21:05+07'),
(16, 8, 7, 'PRIVATE', 'MEMBER', '2025-12-03 21:05+07'),
(17, 9, 9, 'PRIVATE', 'MEMBER', '2026-11-28 20:00+07'),
(18, 9, 10, 'PRIVATE', 'MEMBER', '2026-11-28 20:00+07'),
(19, 10, 5, 'PRIVATE', 'MEMBER', '2026-04-10 09:00+07'),
(20, 10, 10, 'PRIVATE', 'MEMBER', '2026-04-10 09:00+07'),
(21, 11, 2, 'GROUP', 'ADMIN', '2026-11-20 20:00+07'),
(22, 11, 3, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(23, 11, 4, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(24, 11, 5, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(25, 12, 6, 'GROUP', 'ADMIN', '2026-10-10 19:00+07'),
(26, 12, 9, 'GROUP', 'ADMIN', '2026-10-10 19:00+07'),
(27, 12, 11, 'GROUP', 'MEMBER', '2026-10-10 19:00+07'),
(28, 12, 13, 'GROUP', 'MEMBER', '2026-10-10 19:00+07'),
(29, 12, 8, 'GROUP', 'MEMBER', '2026-11-02 18:30+07');

-- "báo cáo" appears in four chats for the search across conversations.
INSERT INTO messages (message_id, conversation_id, conversation_type, sender_user_id, sender_period_id,
                      sent_at, text_content)
OVERRIDING SYSTEM VALUE VALUES
-- 1: demo_an - demo_binh
(1, 1, 'PRIVATE', 3, 2, '2025-03-25 21:05+07', 'Chào An, mình là Bình lớp 24KTPM2 nè.'),
(2, 1, 'PRIVATE', 2, 1, '2025-03-25 21:07+07', 'Chào Bình! Kết bạn rồi nha.'),
(3, 1, 'PRIVATE', 3, 2, '2026-12-10 19:30+07', 'An ơi, tối nay họp nhóm đồ án Java lúc 9h nha.'),
(4, 1, 'PRIVATE', 2, 1, '2026-12-10 19:32+07', 'Ok, mình sẽ chuẩn bị phần chat 1-1.'),
(5, 1, 'PRIVATE', 3, 2, '2026-12-12 22:10+07', 'Bạn gửi mình file báo cáo tuần trước được không?'),
(6, 1, 'PRIVATE', 2, 1, '2026-12-12 22:12+07', 'Đây, mình gửi qua email rồi đó.'),
(7, 1, 'PRIVATE', 3, 2, '2026-12-15 08:45+07', 'Nhớ push code lên GitHub trước 12h trưa nha.'),
(8, 1, 'PRIVATE', 2, 1, '2026-12-15 08:47+07', 'Ừ, mình push xong rồi.'),
(9, 1, 'PRIVATE', 3, 2, '2026-12-16 21:00+07', 'Mai thuyết trình rồi, ngủ sớm nha!'),
-- 2: demo_an - demo_chi
(10, 2, 'PRIVATE', 4, 4, '2025-05-12 20:00+07', 'Hi An, cho mình xin slide môn Mạng máy tính với.'),
(11, 2, 'PRIVATE', 2, 3, '2025-05-12 20:03+07', 'Có liền nè.'),
(12, 2, 'PRIVATE', 4, 4, '2026-12-11 14:20+07', 'Phần báo cáo CSDL bạn viết tới đâu rồi?'),
(13, 2, 'PRIVATE', 2, 3, '2026-12-11 14:25+07', 'Còn mục sơ đồ ERD, tối nay xong.'),
(14, 2, 'PRIVATE', 4, 4, '2026-12-14 10:00+07', 'Mình sửa lỗi chính tả trong báo cáo rồi nha.'),
(15, 2, 'PRIVATE', 2, 3, '2026-12-14 10:02+07', 'Cảm ơn Chi nhiều!'),
-- 3: demo_an - demo_dung; 18-20 arrived while demo_an was offline
(16, 3, 'PRIVATE', 5, 6, '2025-07-21 09:00+07', 'An ơi, chiều nay đá banh không?'),
(17, 3, 'PRIVATE', 2, 5, '2025-07-21 09:10+07', 'Có, 5h sân trường nha.'),
(18, 3, 'PRIVATE', 5, 6, '2026-12-16 23:15+07', 'Ê An, mai đi ăn sáng trước giờ thi không?'),
(19, 3, 'PRIVATE', 5, 6, '2026-12-16 23:16+07', 'Mình đợi ở căn tin lúc 6h30 nhé.'),
(20, 3, 'PRIVATE', 5, 6, '2026-12-17 07:05+07', 'Nhớ đem theo báo cáo in sẵn nha.'),
-- 4-6: demo_tam spams demo_an, demo_binh, demo_khanh
(21, 4, 'PRIVATE', 14, 8, '2026-12-04 22:10+07', 'Chào bạn! Nhận ngay voucher 500K, bấm link: bit.ly/qua-tang-free'),
(22, 4, 'PRIVATE', 14, 8, '2026-12-05 08:00+07', 'Cơ hội cuối cùng, chỉ còn hôm nay!!!'),
(23, 5, 'PRIVATE', 14, 10, '2026-12-04 22:11+07', 'Chào bạn! Nhận ngay voucher 500K, bấm link: bit.ly/qua-tang-free'),
(24, 5, 'PRIVATE', 14, 10, '2026-12-05 08:01+07', 'Cơ hội cuối cùng, chỉ còn hôm nay!!!'),
(25, 6, 'PRIVATE', 14, 12, '2026-12-05 08:02+07', 'Bạn ơi đầu tư 1 lời 10, inbox mình nhé.'),
-- 7-8: demo_hai spams demo_chi and demo_giang (locked on 04/12/2025)
(26, 7, 'PRIVATE', 7, 14, '2025-12-02 21:00+07', 'Cần tiền gấp? Vay nhanh không cần giấy tờ, gọi ngay!'),
(27, 7, 'PRIVATE', 7, 14, '2025-12-03 21:00+07', 'Vay nhanh lãi thấp, liên hệ ngay!'),
(28, 8, 'PRIVATE', 7, 16, '2025-12-03 21:05+07', 'Vay nhanh lãi thấp, liên hệ ngay!'),
-- 9: demo_linh - demo_nam
(29, 9, 'PRIVATE', 10, 18, '2026-11-28 20:00+07', 'Linh ơi mua khóa học IELTS giảm 70% không?'),
(30, 9, 'PRIVATE', 10, 18, '2026-11-28 20:01+07', 'Mua 1 tặng 1 nè, chốt đơn liền!'),
(31, 9, 'PRIVATE', 9, 17, '2026-11-28 20:30+07', 'Mình không có nhu cầu, đừng nhắn nữa nha.'),
(32, 9, 'PRIVATE', 10, 18, '2026-11-29 07:00+07', 'Khóa học còn 3 suất cuối nè Linh ơi.'),
-- 10: demo_dung - demo_nam
(33, 10, 'PRIVATE', 10, 20, '2026-04-10 09:00+07', 'Dũng ơi, cuối tuần qua nhà mình học nhóm nha.'),
(34, 10, 'PRIVATE', 5, 19, '2026-04-10 09:05+07', 'Ok Nam.'),
(35, 10, 'PRIVATE', 10, 20, '2026-12-01 21:00+07', 'Ê cho mình mượn 50k, mai trả nha.'),
(36, 10, 'PRIVATE', 5, 19, '2026-12-01 21:02+07', 'Lại nữa hả, mình báo cáo bạn với admin bây giờ :))');

-- Read pointers: demo_an still has 3 unread from demo_dung and 2 from demo_tam.
UPDATE conversation_members m SET last_read_message_id = r.message_id
FROM (VALUES
    (1, 2, 9), (1, 3, 9), (2, 2, 15), (2, 4, 15), (3, 2, 17), (3, 5, 20),
    (5, 3, 24), (6, 8, 25), (7, 4, 27), (8, 6, 28), (9, 9, 32), (9, 10, 31),
    (10, 5, 36), (10, 10, 36)
) AS r(conversation_id, user_id, message_id)
WHERE m.conversation_id = r.conversation_id AND m.user_id = r.user_id;

-- Each report follows an incoming message from the reported user. demo_an has
-- not reported demo_tam yet, so the video can do it live.
INSERT INTO spam_reports (report_id, reporter_id, reported_user_id, reason, status,
                          reported_at, resolved_at, resolved_by_user_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 3, 14, 'Gửi link quảng cáo lạ', 'PENDING', '2026-12-05 09:00+07', NULL, NULL),
(2, 8, 14, 'Rủ đầu tư, có dấu hiệu lừa đảo', 'PENDING', '2026-12-05 12:30+07', NULL, NULL),
(3, 9, 10, 'Nhắn quảng cáo khóa học liên tục', 'PENDING', '2026-11-29 07:30+07', NULL, NULL),
(4, 5, 10, 'Hỏi mượn tiền', 'DISMISSED', '2026-12-01 21:05+07', '2026-12-02 08:30+07', 1),
(5, 4, 7, 'Quảng cáo cho vay', 'RESOLVED', '2025-12-03 21:30+07', '2025-12-04 09:00+07', 1),
(6, 6, 7, NULL, 'RESOLVED', '2025-12-03 22:00+07', '2025-12-04 09:00+07', 1);

-- AdminApp history behind the rows above (event types AdminApp writes).
INSERT INTO admin_audit_log (actor_user_id, actor_username_snapshot, actor_full_name_snapshot,
                             operation_id, event_type, outcome, target_user_id, target_report_id, event_at)
VALUES
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000001', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2025-12-04 08:55+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'USER_LOCKED', 'SUCCESS', 7, NULL, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'SPAM_RESOLVED', 'SUCCESS', 7, 5, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'SPAM_RESOLVED', 'SUCCESS', 7, 6, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000003', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-04-08 08:10+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000004', 'USER_CREATED', 'SUCCESS', 10, NULL, '2026-04-08 08:15+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000005', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-11-20 09:25+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000006', 'USER_SOFT_DELETED', 'SUCCESS', 12, NULL, '2026-11-20 09:30+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000007', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-12-02 08:25+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000008', 'SPAM_DISMISSED', 'SUCCESS', 10, 4, '2026-12-02 08:30+07');

-- A sender was logged in on every day they sent a message.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT u.user_id, d.first_sent - interval '5 minutes', u.username, u.full_name,
       ('192.168.1.' || (10 + u.user_id))::inet
FROM (
    SELECT sender_user_id, min(sent_at) AS first_sent FROM messages
    GROUP BY sender_user_id, (sent_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
) d
JOIN users u ON u.user_id = d.sender_user_id
WHERE NOT EXISTS (SELECT 1 FROM login_history l WHERE l.user_id = u.user_id
                  AND (l.logged_in_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                      = (d.first_sent AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                  AND l.logged_in_at <= d.first_sent);

DO $align$
BEGIN
    PERFORM setval(pg_get_serial_sequence('users', 'user_id'), (SELECT max(user_id) FROM users), true);
    PERFORM setval(pg_get_serial_sequence('conversations', 'conversation_id'), (SELECT max(conversation_id) FROM conversations), true);
    PERFORM setval(pg_get_serial_sequence('membership_periods', 'period_id'), (SELECT max(period_id) FROM membership_periods), true);
    PERFORM setval(pg_get_serial_sequence('messages', 'message_id'), (SELECT max(message_id) FROM messages), true);
    PERFORM setval(pg_get_serial_sequence('spam_reports', 'report_id'), (SELECT max(report_id) FROM spam_reports), true);
END;
$align$;

-- Rules the application normally enforces; fail loudly if an edit above breaks one.
DO $demo_check$
BEGIN
    IF EXISTS (SELECT 1 FROM conversations c WHERE conversation_type = 'GROUP' AND (
        (SELECT count(*) FROM membership_periods p WHERE p.conversation_id = c.conversation_id AND p.left_at IS NULL) < 3
        OR NOT EXISTS (SELECT 1 FROM membership_periods p WHERE p.conversation_id = c.conversation_id
                       AND p.left_at IS NULL AND p.group_role = 'ADMIN'))) THEN
        RAISE EXCEPTION 'Every demo group needs at least three members and one admin';
    END IF;
    IF EXISTS (SELECT 1 FROM conversations c WHERE conversation_type = 'PRIVATE'
        AND (SELECT count(*) FROM membership_periods p WHERE p.conversation_id = c.conversation_id) <> 2) THEN
        RAISE EXCEPTION 'Every PRIVATE conversation needs exactly two member periods';
    END IF;
    IF EXISTS (SELECT 1 FROM spam_reports r WHERE NOT EXISTS (
        SELECT 1 FROM messages m JOIN conversations c USING (conversation_id)
        WHERE c.conversation_type = 'PRIVATE' AND m.sender_user_id = r.reported_user_id
          AND c.private_user_low_id = LEAST(r.reporter_id, r.reported_user_id)
          AND c.private_user_high_id = GREATEST(r.reporter_id, r.reported_user_id)
          AND m.sent_at <= r.reported_at)) THEN
        RAISE EXCEPTION 'A demo report lacks an earlier incoming PRIVATE message';
    END IF;
    IF EXISTS (SELECT 1 FROM messages m JOIN conversations c USING (conversation_id)
               JOIN users u ON u.user_id = m.sender_user_id
               WHERE m.sent_at < c.created_at OR m.sent_at < u.created_at
                  OR m.sent_at > COALESCE(u.deleted_at, 'infinity')) THEN
        RAISE EXCEPTION 'A demo message is outside its conversation or sender lifetime';
    END IF;
    IF EXISTS (SELECT 1 FROM messages m WHERE NOT EXISTS (
        SELECT 1 FROM login_history l WHERE l.user_id = m.sender_user_id AND l.logged_in_at <= m.sent_at)) THEN
        RAISE EXCEPTION 'A demo message was sent before its sender ever logged in';
    END IF;
    IF EXISTS (SELECT 1 FROM login_history l JOIN users u USING (user_id)
               WHERE l.logged_in_at < u.created_at OR l.logged_in_at > COALESCE(u.deleted_at, 'infinity')) THEN
        RAISE EXCEPTION 'A demo login is outside its user lifetime';
    END IF;
    IF EXISTS (SELECT 1 FROM friendships f JOIN users a ON a.user_id = f.user_low_id
               JOIN users b ON b.user_id = f.user_high_id
               WHERE f.created_at < GREATEST(a.created_at, b.created_at)) THEN
        RAISE EXCEPTION 'A demo friendship is older than one of its users';
    END IF;
END;
$demo_check$;

COMMIT;
