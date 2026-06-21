-- liquibase formatted sql

--changeset Maltsev:create-orders_table
CREATE TABLE orders
(
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT         NOT NULL,
    status      VARCHAR(100)   NOT NULL,
    total_price DECIMAL(10, 2) NOT NULL,
    deleted     BOOLEAN        NOT NULL,
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);
--rollback DROP TABLE orders


--changeset Maltsev:add-idx-to-orders
CREATE INDEX idx_orders_user_deleted ON orders (user_id, deleted);
-- rollback DROP INDEX idx_orders_user_deleted;
