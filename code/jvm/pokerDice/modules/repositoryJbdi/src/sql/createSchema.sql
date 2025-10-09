create schema dbo;

create table dbo.User(
    id int generated always as identity primary key,
    name VARCHAR(100) unique not null,
    password_validation VARCHAR(256) not null,
    balance int not null
);

create table dbo.Tokens(
    token_validation VARCHAR(256) primary key,
    user_id int references dbo.User(id),
    created_at bigint not null,
    last_used_at bigint not null
);

CREATE TABLE dbo.LOBBY (
   id SERIAL PRIMARY KEY,
   name VARCHAR(255) NOT NULL,
   description TEXT,
   hostId INT NOT NULL REFERENCES dbo.User(id),
   rounds INT NOT NULL,
   ante INT NOT NULL DEFAULT 1,
   expectedPlayers INT NOT NULL,
   state VARCHAR(20) NOT NULL CHECK(state IN ('OPEN','FULL','CLOSED')),
   timeout BIGINT
);

CREATE TABLE dbo.LOBBY_PLAYER (
    lobbyId INT REFERENCES dbo.LOBBY(id),
    userId INT REFERENCES dbo.USER(id),
    PRIMARY KEY(lobbyId, userId)
);

CREATE TABLE dbo.MATCH (
    id SERIAL PRIMARY KEY,
    lobbyId INT REFERENCES dbo.LOBBY(id) ON DELETE CASCADE,
    currentRound INT DEFAULT 0,
    ante INT NOT NULL,
    totalRounds INT NOT NULL,
    status VARCHAR(20) NOT NULL CHECK(status IN ('ONGOING','FINISHED'))
);

CREATE TABLE dbo.MATCH_PLAYER (
    match_id INTEGER REFERENCES dbo.MATCH(id) ON DELETE CASCADE,
    user_id INTEGER REFERENCES dbo.USER(id) ON DELETE CASCADE,
    PRIMARY KEY (match_id, user_id)
);

CREATE TABLE dbo.ROUND (
   id SERIAL PRIMARY KEY,
   match_id INTEGER REFERENCES dbo.MATCH(id) ON DELETE CASCADE,
   round_number INT NOT NULL,
   pot INT NOT NULL DEFAULT 0,
   winner_Id INT REFERENCES dbo.USER(id)
);

CREATE TABLE dbo.TURN (
   id SERIAL PRIMARY KEY,
   round_id INTEGER REFERENCES dbo.ROUND(id) ON DELETE CASCADE,
   user_id INTEGER REFERENCES dbo.USER(id),
   rolls_json TEXT,
   final_hand VARCHAR(20),
   hand_rank VARCHAR(50),
   rolls_count INT DEFAULT 0
);

CREATE TABLE dbo.APP_INVITE(
   id SERIAL PRIMARY KEY,
   inviterId INT REFERENCES dbo.USER(id),
   invite_code VARCHAR(255) UNIQUE NOT NULL,
   state VARCHAR(20) NOT NULL CHECK(state IN ('pending', 'used', 'expired')),
   createdAt BIGINT NOT NULL
);
