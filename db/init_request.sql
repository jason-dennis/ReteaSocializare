-- Table for the friend requests of the social network.
-- A request goes from one user (from_id) to another (to_id) and has a status.
-- When a user is deleted, all of their requests are deleted too (ON DELETE CASCADE).

CREATE TABLE IF NOT EXISTS friend_requests (
                                               id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                               from_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    to_id   BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status  VARCHAR(10) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    date    TIMESTAMP   NOT NULL,
    CHECK (from_id <> to_id)
    );