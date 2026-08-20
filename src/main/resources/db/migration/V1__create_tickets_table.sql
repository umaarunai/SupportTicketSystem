CREATE TABLE tickets (
    id              BIGSERIAL PRIMARY KEY,
    title           VARCHAR(200)  NOT NULL,
    description     TEXT,
    status          VARCHAR(20)   NOT NULL,
    priority        VARCHAR(20)   NOT NULL,
    customer_name   VARCHAR(120)  NOT NULL,
    customer_email  VARCHAR(150)  NOT NULL,
    created_at      TIMESTAMP     NOT NULL,
    updated_at      TIMESTAMP     NOT NULL,
    closed_at       TIMESTAMP
);

CREATE INDEX idx_tickets_status ON tickets (status);
CREATE INDEX idx_tickets_customer_email ON tickets (customer_email);
