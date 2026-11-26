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
