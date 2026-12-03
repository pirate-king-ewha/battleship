CREATE DATABASE IF NOT EXISTS battleship_dev DEFAULT CHARACTER SET utf8mb4;
USE battleship_dev;

CREATE TABLE IF NOT EXISTS game_results (
    game_id CHAR(36) NOT NULL PRIMARY KEY,
    winner_id VARCHAR(64) NOT NULL,
    loser_id VARCHAR(64) NOT NULL,
    duration_seconds BIGINT NOT NULL,
    total_turns INT NOT NULL,
    finished_at DATETIME(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    salt BINARY(16) NOT NULL,
    password_hash BINARY(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS game_accounts (
    game_id CHAR(36) NOT NULL,
    user_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    PRIMARY KEY (game_id, user_id),
    FOREIGN KEY (game_id) REFERENCES game_results(game_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS lan_login_tickets (
    user_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    token_hash BINARY(32) NOT NULL UNIQUE,
    expires_at DATETIME NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);
