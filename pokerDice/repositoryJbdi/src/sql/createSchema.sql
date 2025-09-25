create schema dbo;

create table dbo.User(
    uid int generated always as identity primary key,
    name VARCHAR(100) unique not null,
    email VARCHAR(100) unique not null,
    password VARCHAR(256) not null,
    token VARCHAR(256) unique not null
)

create table dbo.Round(
