create schema dbo;

create table dbo.User(
    id int generated always as identity primary key,
    name VARCHAR(100) unique not null,
    password_validation VARCHAR(256) not null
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
   expectedPlayers INT NOT NULL,
   timeout BIGINT
);

CREATE TABLE dbo.LOBBY_PLAYER (
    lobbyId INT REFERENCES dbo.LOBBY(id),
    userId INT REFERENCES dbo.USER(id),
    PRIMARY KEY(lobbyId, userId)
);

CREATE TABLE dbo.PLAYER (
    id SERIAL PRIMARY KEY,
    userId INT REFERENCES dbo.USER(id),
    balance INT NOT NULL
);

CREATE TABLE dbo.MATCH (
    id SERIAL PRIMARY KEY,
    lobbyId INT REFERENCES dbo.LOBBY(id),
    currentRound INT DEFAULT 0,
    status VARCHAR(20) NOT NULL CHECK(status IN ('WAITING','ONGOING','FINISHED'))
);

CREATE TABLE dbo.MATCH_PLAYER (
    matchId INT REFERENCES dbo.MATCH(id),
    playerId INT REFERENCES dbo.PLAYER(id),
    balance INT NOT NULL,
    PRIMARY KEY(matchId, playerId)
);

CREATE TABLE dbo.ROUND (
   id SERIAL PRIMARY KEY,
   matchId INT REFERENCES dbo.MATCH(id),
   roundNumber INT NOT NULL,
   pot INT NOT NULL DEFAULT 0,
   winnerId INT REFERENCES dbo.PLAYER(id)
);

CREATE TABLE dbo.TURN (
  id SERIAL PRIMARY KEY,
  roundId INT REFERENCES dbo.ROUND(id),
  playerId INT REFERENCES dbo.PLAYER(id),
  finalHand VARCHAR(20)
);

CREATE TABLE dbo.APP_INVITE(
   id SERIAL PRIMARY KEY,
   inviterId INT REFERENCES dbo.USER(id),
   inviteValidationInfo VARCHAR(255) UNIQUE NOT NULL,
   state VARCHAR(20) NOT NULL CHECK(state IN ('pending', 'used', 'expired')),
   createdAt BIGINT NOT NULL
);
