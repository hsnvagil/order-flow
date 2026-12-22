CREATE TABLE IF NOT EXISTS orders (
                                      id uuid PRIMARY KEY,
                                      customer_id uuid NOT NULL,
                                      total_amount numeric(18, 2) NOT NULL,
    status varchar(50) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS idempotency_records (
                                                   idempotency_key varchar(100) PRIMARY KEY,
    status integer NOT NULL,
    response_body text,
    created_at timestamptz NOT NULL DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS outbox_messages (
                                               id uuid PRIMARY KEY,
                                               event_type varchar(200) NOT NULL,
    payload_json text NOT NULL,
    occurred_at timestamptz NOT NULL DEFAULT now(),
    processed_at timestamptz,
    retry_count integer NOT NULL DEFAULT 0,
    error text
    );

CREATE TABLE IF NOT EXISTS inbox_messages (
                                              message_id uuid PRIMARY KEY,
                                              processed_at timestamptz NOT NULL
);

