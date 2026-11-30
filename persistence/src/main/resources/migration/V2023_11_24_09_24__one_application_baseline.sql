CREATE TABLE analytics
(
    a_id                         uuid                                                   NOT NULL,
    created_at                   timestamp with time zone                               NOT NULL,
    updated_at                   timestamp with time zone                               NOT NULL,
    a_type                       character varying(255)                                 NOT NULL,
    a_enabled                    boolean                                                NOT NULL,
    a_detector_threshold         numeric(4, 3)          DEFAULT NULL::numeric,
    a_threshold                  numeric(4, 3)          DEFAULT NULL::numeric,
    a_fire_threshold             numeric(4, 3)          DEFAULT NULL::numeric,
    a_smoke_threshold            numeric(4, 3)          DEFAULT NULL::numeric,
    a_vest_threshold             numeric(4, 3)          DEFAULT NULL::numeric,
    a_hat_threshold              numeric(4, 3)          DEFAULT NULL::numeric,
    a_tracked_items              character varying(255) DEFAULT NULL::character varying,
    s_id                         character varying(255)                                 NOT NULL,
    a_inclusion_zones            text,
    a_exclusion_zones            text,
    a_person_threshold           numeric(4, 3)          DEFAULT NULL::numeric,
    a_head_threshold             numeric(4, 3)          DEFAULT NULL::numeric,
    a_bed_threshold              numeric(4, 3)          DEFAULT NULL::numeric,
    a_min_bed_exit_seconds       numeric,
    a_min_bed_enter_seconds      numeric,
    a_person_detection_threshold numeric(4, 3),
    a_monitoring_zones           character varying      DEFAULT '[]'::character varying NOT NULL,
    version                      integer                DEFAULT 0                       NOT NULL
);

CREATE TABLE analytics_eventing_settings
(
    a_type                          character varying(255)   NOT NULL,
    created_at                      timestamp with time zone NOT NULL,
    updated_at                      timestamp with time zone NOT NULL,
    aes_min_event_seconds           numeric                  NOT NULL,
    s_id                            character varying(255)   NOT NULL,
    aes_next_event_cooldown_seconds numeric DEFAULT 5        NOT NULL,
    aes_analysed_time_frame_seconds numeric DEFAULT 5        NOT NULL,
    aes_cumulative_event_occurrence numeric DEFAULT 0.5      NOT NULL,
    aes_analysis_interval_seconds   numeric DEFAULT 5        NOT NULL,
    aes_alarming_enabled            boolean DEFAULT true     NOT NULL,
    aes_reporting_enabled           boolean DEFAULT false    NOT NULL,
    version                         integer DEFAULT 0        NOT NULL
);

CREATE TABLE noctuai_user
(
    u_id                   uuid                     NOT NULL,
    u_email                character varying(255)   NOT NULL,
    u_first_name           character varying(255)   NOT NULL,
    u_last_name            character varying(255)   NOT NULL,
    u_role                 character varying(31)    NOT NULL,
    u_registration_date    timestamp with time zone NOT NULL,
    u_password_hash        text                     NOT NULL,
    u_must_change_password boolean                  NOT NULL,
    created_at             timestamp with time zone NOT NULL,
    updated_at             timestamp with time zone NOT NULL,
    version                integer DEFAULT 0        NOT NULL
);

CREATE TABLE stream
(
    s_id       character varying(255)   NOT NULL,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    s_url      character varying(511),
    s_username character varying(255),
    s_password character varying(255),
    vb_id      uuid,
    s_name     character varying(255)   NOT NULL,
    version    integer DEFAULT 0        NOT NULL
);

CREATE TABLE telemetry
(
    t_id             uuid                     NOT NULL,
    t_stream_id      character varying(40)    NOT NULL,
    created_at       timestamp with time zone NOT NULL,
    updated_at       timestamp with time zone NOT NULL,
    t_timestamp      timestamp with time zone NOT NULL,
    t_telemetry_data text                     NOT NULL,
    version          integer DEFAULT 0        NOT NULL
);

CREATE TABLE vpa_box
(
    vb_id                  uuid                                                   NOT NULL,
    vb_capability          integer                                                NOT NULL,
    created_at             timestamp with time zone                               NOT NULL,
    updated_at             timestamp with time zone                               NOT NULL,
    vb_compute_type        character varying(63)                                  NOT NULL,
    vb_status              character varying(63)                                  NOT NULL,
    version                integer                DEFAULT 0                       NOT NULL,
    vb_available_analytics character varying(255) DEFAULT '[]'::character varying NOT NULL
);

ALTER TABLE ONLY analytics
    ADD CONSTRAINT pk_analytics PRIMARY KEY (a_id);

ALTER TABLE ONLY telemetry
    ADD CONSTRAINT pk_telemetry PRIMARY KEY (t_id);

ALTER TABLE ONLY noctuai_user
    ADD CONSTRAINT pk_user PRIMARY KEY (u_id);

ALTER TABLE ONLY vpa_box
    ADD CONSTRAINT pk_vpa_box PRIMARY KEY (vb_id);

ALTER TABLE ONLY stream
    ADD CONSTRAINT stream_pkey PRIMARY KEY (s_id);

CREATE INDEX telemetry_stream_id_timestamp_index ON telemetry USING btree (t_stream_id, t_timestamp);

ALTER TABLE ONLY analytics
    ADD CONSTRAINT analytics_s_id_fkey FOREIGN KEY (s_id) REFERENCES stream (s_id);

ALTER TABLE ONLY stream
    ADD CONSTRAINT stream_vb_id_fkey FOREIGN KEY (vb_id) REFERENCES vpa_box (vb_id) ON DELETE SET NULL;