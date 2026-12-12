CREATE SEQUENCE organizador_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE evento_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE sequence_participante START WITH 1 INCREMENT BY 1;

CREATE TABLE organizador (
    id     BIGINT       NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    CONSTRAINT pk_organizador PRIMARY KEY (id),
    CONSTRAINT uk_organizador_nombre UNIQUE (nombre)
);

CREATE TABLE evento (
    id             BIGINT       NOT NULL,
    nombre         VARCHAR(255) NOT NULL,
    descripcion    VARCHAR(255) NOT NULL,
    tipo           VARCHAR(20)  NOT NULL,
    fecha_inicio   TIMESTAMP(6),
    fecha_fin      TIMESTAMP(6),
    organizador_id BIGINT,
    CONSTRAINT pk_evento PRIMARY KEY (id),
    CONSTRAINT uk_evento_nombre UNIQUE (nombre),
    CONSTRAINT ck_evento_tipo CHECK (CASE tipo WHEN 'CONGRESO' THEN 1 WHEN 'FERIA_MUESTRAS' THEN 1
        WHEN 'EXPOSICION' THEN 1 WHEN 'SEMINARIO' THEN 1 WHEN 'SIMPOSIO' THEN 1 ELSE 0 END = 1),
    CONSTRAINT fk_evento_organizador FOREIGN KEY (organizador_id) REFERENCES organizador (id)
);

CREATE TABLE participante (
    id          BIGINT       NOT NULL,
    nombre      VARCHAR(255) NOT NULL,
    usuario     VARCHAR(15)  NOT NULL,
    contrasenia VARCHAR(255) NOT NULL,
    evento_id   BIGINT       NOT NULL,
    CONSTRAINT pk_participante PRIMARY KEY (id),
    CONSTRAINT uk_participante_usuario UNIQUE (usuario),
    CONSTRAINT fk_participante_evento FOREIGN KEY (evento_id) REFERENCES evento (id)
);

CREATE INDEX ix_evento_organizador ON evento (organizador_id);
CREATE INDEX ix_participante_evento ON participante (evento_id);
