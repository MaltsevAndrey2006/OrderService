-- liquibase formatted sql

--changeset Maltsev:create-items_table
CREATE TABLE items
(
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255)   NOT NULL,
    price      DECIMAL(10, 2) NOT NULL,
    created_at TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);
--rollback DROP TABLE items


--changeset Maltsev:add-idx-to-items

CREATE INDEX idx_items_name ON items (name);
-- rollback DROP INDEX idx_items_name;

CREATE INDEX idx_items_price ON items (price);
-- rollback DROP INDEX idx_items_price;
