CREATE TABLE stream_tag
(
    id             UUID                     NOT NULL,
    version        INTEGER DEFAULT 0        NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    st_name        VARCHAR(255)             NOT NULL,
    st_description VARCHAR(255)             NOT NULL,
    CONSTRAINT pk_stream_tag PRIMARY KEY (id)
);

ALTER TABLE stream_tag
    ADD CONSTRAINT stream_tag_name_unique UNIQUE (st_name);

CREATE TABLE stream_join_stream_tag
(
    stream_id     VARCHAR(255) NOT NULL,
    stream_tag_id UUID         NOT NULL,
    CONSTRAINT pk_stream_join_stream_tag PRIMARY KEY (stream_id, stream_tag_id)
);

ALTER TABLE stream_join_stream_tag
    ADD CONSTRAINT stream_join_stream_tag_stream_id_fkey FOREIGN KEY (stream_id) REFERENCES stream (s_id);

ALTER TABLE stream_join_stream_tag
    ADD CONSTRAINT stream_join_stream_tag_stream_tag_id_fkey FOREIGN KEY (stream_tag_id) REFERENCES stream_tag (id);