-- Dominios que los usuarios reportaron como estafa.
-- Privacidad: se guarda SOLO el dominio (ej. tgrcl.cc).
-- Nunca la URL completa, el mensaje, la IP ni el teléfono de quien reporta.
CREATE TABLE dominio_reportado (
                                   id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                   dominio     VARCHAR(253) NOT NULL UNIQUE,
                                   veces       INTEGER      NOT NULL DEFAULT 1 CHECK (veces > 0),
                                   estado      VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE'
                                       CHECK (estado IN ('PENDIENTE', 'CONFIRMADO', 'DESCARTADO')),
                                   primera_vez TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                   ultima_vez  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Para revisar primero los más reportados
CREATE INDEX idx_dominio_reportado_estado_veces ON dominio_reportado (estado, veces DESC);