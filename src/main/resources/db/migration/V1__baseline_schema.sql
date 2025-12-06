CREATE TABLE IF NOT EXISTS dataset (
  id           BIGSERIAL PRIMARY KEY,
  namespace    VARCHAR(255) NOT NULL,
  name         VARCHAR(255) NOT NULL,
  physical_urn VARCHAR(512) NOT NULL,
  system       VARCHAR(64)  NOT NULL,
  type         VARCHAR(64)  NOT NULL,
  UNIQUE (namespace, name)
);

CREATE TABLE IF NOT EXISTS column_metadata (
  id         BIGSERIAL PRIMARY KEY,
  dataset_id BIGINT       NOT NULL REFERENCES dataset(id) ON DELETE CASCADE,
  name       VARCHAR(255) NOT NULL,
  data_type  VARCHAR(128),
  is_sensitive BOOLEAN    DEFAULT FALSE,
  sample_value TEXT,
  last_seen    TIMESTAMP WITH TIME ZONE DEFAULT now(),
  UNIQUE (dataset_id, name)
);

CREATE TABLE IF NOT EXISTS lineage_edge (
  id              BIGSERIAL PRIMARY KEY,
  namespace       VARCHAR(255) NOT NULL,
  job_name        VARCHAR(255) NOT NULL,
  source_dataset  VARCHAR(512) NOT NULL,
  source_column   VARCHAR(255),
  target_dataset  VARCHAR(512) NOT NULL,
  target_column   VARCHAR(255),
  transformation  VARCHAR(1024),
  event_time      TIMESTAMP WITH TIME ZONE DEFAULT now()
);

CREATE TABLE IF NOT EXISTS access_log (
  id           BIGSERIAL PRIMARY KEY,
  user_id      VARCHAR(128) NOT NULL,
  purpose      VARCHAR(128),
  legal_basis  VARCHAR(128),
  resource_urn VARCHAR(512) NOT NULL,
  action       VARCHAR(64)  NOT NULL,
  decision     VARCHAR(64)  NOT NULL,
  created_at   TIMESTAMP WITH TIME ZONE DEFAULT now()
);


CREATE TABLE IF NOT EXISTS access_log_columns (
  access_log_id BIGINT       NOT NULL REFERENCES access_log(id) ON DELETE CASCADE,
  column_name   VARCHAR(255) NOT NULL,
  CONSTRAINT pk_access_log_columns PRIMARY KEY (access_log_id, column_name)
);

CREATE INDEX IF NOT EXISTS idx_access_log_columns_logid
  ON access_log_columns(access_log_id);

CREATE TABLE IF NOT EXISTS column_metadata_tags (
  column_metadata_id BIGINT      NOT NULL REFERENCES column_metadata(id) ON DELETE CASCADE,
  tag                VARCHAR(255) NOT NULL,
  CONSTRAINT pk_column_metadata_tags PRIMARY KEY (column_metadata_id, tag)
);

CREATE INDEX IF NOT EXISTS idx_column_metadata_tags_cmid
  ON column_metadata_tags(column_metadata_id);


CREATE SEQUENCE IF NOT EXISTS batch_job_seq
  START WITH 1
  INCREMENT BY 1
  NO MINVALUE
  NO MAXVALUE
  CACHE 50;

CREATE SEQUENCE IF NOT EXISTS batch_job_execution_seq
  START WITH 1
  INCREMENT BY 1
  NO MINVALUE
  NO MAXVALUE
  CACHE 50;

CREATE SEQUENCE IF NOT EXISTS batch_step_execution_seq
  START WITH 1
  INCREMENT BY 1
  NO MINVALUE
  NO MAXVALUE
  CACHE 50;


CREATE TABLE IF NOT EXISTS batch_job_instance (
  job_instance_id BIGINT       NOT NULL PRIMARY KEY,
  version         BIGINT,
  job_name        VARCHAR(100) NOT NULL,
  job_key         VARCHAR(32)  NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS batch_job_inst_un
  ON batch_job_instance(job_name, job_key);

CREATE TABLE IF NOT EXISTS batch_job_execution (
  job_execution_id           BIGINT NOT NULL PRIMARY KEY,
  version                    BIGINT,
  job_instance_id            BIGINT NOT NULL REFERENCES batch_job_instance(job_instance_id),
  create_time                TIMESTAMP,
  start_time                 TIMESTAMP,
  end_time                   TIMESTAMP,
  status                     VARCHAR(10),
  exit_code                  VARCHAR(2500),
  exit_message               VARCHAR(2500),
  last_updated               TIMESTAMP,
  job_configuration_location VARCHAR(2500)
);

CREATE INDEX IF NOT EXISTS job_inst_exec_idx
  ON batch_job_execution(job_instance_id);

CREATE TABLE IF NOT EXISTS batch_job_execution_params (
  job_execution_id BIGINT       NOT NULL REFERENCES batch_job_execution(job_execution_id),
  parameter_name   VARCHAR(100) NOT NULL,
  parameter_type   VARCHAR(100) NOT NULL,
  parameter_value  VARCHAR(2500),
  identifying      CHAR(1)      NOT NULL,
  CONSTRAINT batch_job_execution_params_pk
    PRIMARY KEY (job_execution_id, parameter_name)
);

CREATE TABLE IF NOT EXISTS batch_step_execution (
  step_execution_id  BIGINT       NOT NULL PRIMARY KEY,
  version            BIGINT       NOT NULL,
  step_name          VARCHAR(100) NOT NULL,
  job_execution_id   BIGINT       NOT NULL REFERENCES batch_job_execution(job_execution_id),
  start_time         TIMESTAMP,
  end_time           TIMESTAMP,
  status             VARCHAR(10),
  commit_count       BIGINT,
  read_count         BIGINT,
  filter_count       BIGINT,
  write_count        BIGINT,
  read_skip_count    BIGINT,
  write_skip_count   BIGINT,
  process_skip_count BIGINT,
  rollback_count     BIGINT,
  exit_code          VARCHAR(2500),
  exit_message       VARCHAR(2500),
  last_updated       TIMESTAMP,
  create_time        TIMESTAMP
);

CREATE INDEX IF NOT EXISTS job_exec_step_idx
  ON batch_step_execution(job_execution_id);

CREATE TABLE IF NOT EXISTS batch_step_execution_context (
  step_execution_id  BIGINT NOT NULL PRIMARY KEY REFERENCES batch_step_execution(step_execution_id),
  short_context      TEXT   NOT NULL,
  serialized_context TEXT
);

CREATE TABLE IF NOT EXISTS batch_job_execution_context (
  job_execution_id   BIGINT NOT NULL PRIMARY KEY REFERENCES batch_job_execution(job_execution_id),
  short_context      TEXT   NOT NULL,
  serialized_context TEXT
);
