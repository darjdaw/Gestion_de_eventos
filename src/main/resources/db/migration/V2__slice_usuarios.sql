CREATE SEQUENCE usuario_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE usuario (
    id       BIGINT       NOT NULL,
    username VARCHAR(30)  NOT NULL,
    password VARCHAR(100) NOT NULL,
    nombre   VARCHAR(100) NOT NULL,
    rol      VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_rol CHECK (CASE rol WHEN 'PARTICIPANTE' THEN 1 WHEN 'ORGANIZADOR' THEN 1 ELSE 0 END = 1)
);
