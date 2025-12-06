package com.data_privacy_lineage.kaiquef30.batch.jdbc;

import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.catalog.service.CatalogService;
import com.data_privacy_lineage.kaiquef30.common.util.SamplingUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JdbcDiscoveryTasklet implements Tasklet {

    private static final int SAMPLE_MAX = 1024;

    private final CatalogService catalog;

    @Value("${connectors.jdbc.url}")
    private String url;
    @Value("${connectors.jdbc.username}")
    private String username;
    @Value("${connectors.jdbc.password}")
    private String password;
    @Value("#{'${connectors.jdbc.schemas:public}'.split(',')}")
    private List<String> schemas;

    private static final Set<String> INTERNAL_TABLES = Set.of(
            "dataset", "column_metadata", "column_metadata_tags",
            "lineage_edge", "access_log", "flyway_schema_history"
    );

    private DataSource ds() {
        var ds = new DriverManagerDataSource(url, username, password);
        ds.setDriverClassName("org.postgresql.Driver");
        return ds;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        JdbcTemplate jdbc = new JdbcTemplate(ds());

        for (String schema : schemas) {
            try {
                List<Map<String, Object>> tables = jdbc.queryForList("""
                    select table_name
                    from information_schema.tables
                    where table_schema = ?
                      and table_type = 'BASE TABLE'
                      and table_name not like 'batch\\_%' escape '\\'
                      and table_name not like 'flyway\\_%' escape '\\'
                """, schema);

                List<String> tableNames = tables.stream()
                        .map(m -> String.valueOf(m.get("table_name")))
                        .filter(t -> !INTERNAL_TABLES.contains(t))
                        .collect(Collectors.toList());

                for (String table : tableNames) {
                    try {
                        Dataset ds = catalog.upsertDataset(
                                "jdbc",
                                schema + "." + table,
                                url + "/" + schema + "." + table,
                                "postgres",
                                "table"
                        );

                        List<Map<String, Object>> cols = jdbc.queryForList("""
                            select column_name, data_type, udt_name
                            from information_schema.columns
                            where table_schema = ? and table_name = ?
                            order by ordinal_position
                        """, schema, table);

                        Map<String, Object> sample = new HashMap<>();
                        try {
                            sample = jdbc.queryForMap("select * from " + schema + "." + table + " limit 1");
                        } catch (Exception e) {
                            log.debug("[DISCOVERY/JDBC] Sem amostra para {}.{} ({}). Seguindo.",
                                    schema, table, e.getMessage());
                        }

                        for (var c : cols) {
                            String name = String.valueOf(c.get("column_name"));
                            String dt   = String.valueOf(c.get("data_type"));
                            String udt  = c.get("udt_name") == null ? "" : String.valueOf(c.get("udt_name"));

                            String sv = renderSample(sample.get(name), dt, udt);
                            String svShort = truncate(sv, SAMPLE_MAX);

                            try {
                                Set<String> tags = SamplingUtil.classify(svShort);
                                boolean sensitive = tags != null && !tags.isEmpty();
                                catalog.upsertColumn(
                                        ds, name, typeLabel(dt, udt), sensitive,
                                        (tags == null ? new String[0] : tags.toArray(String[]::new)),
                                        svShort
                                );
                            } catch (Exception colErr) {
                                log.warn("[DISCOVERY/JDBC] Falha ao catalogar coluna {}.{} ({}). Upsert como não sensível.",
                                        table, name, rootMessage(colErr));
                                try {
                                    catalog.upsertColumn(ds, name, typeLabel(dt, udt), false, new String[0], svShort);
                                } catch (Exception ignore) {
                                    log.error("[DISCOVERY/JDBC] Upsert de fallback também falhou para {}.{}: {}",
                                            table, name, rootMessage(ignore));
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.warn("[DISCOVERY/JDBC] Discovery falhou para {}.{}: {}", schema, table, rootMessage(e));
                    }
                }
            } catch (Exception schemaErr) {
                log.error("[DISCOVERY/JDBC] Falha listando tabelas do schema {}: {}", schema, rootMessage(schemaErr));
            }
        }
        return RepeatStatus.FINISHED;
    }

    private String typeLabel(String dataType, String udtName) {
        if (dataType == null) return udtName == null ? "unknown" : udtName;
        String dt = dataType.toUpperCase(Locale.ROOT);
        String udt = (udtName == null ? "" : udtName.toUpperCase(Locale.ROOT));
        if ("ARRAY".equals(dt) && !udt.isEmpty()) return "ARRAY<" + udt + ">";
        if ("USER-DEFINED".equals(dt) && !udt.isEmpty()) return udt;
        return dt;
    }

    private String renderSample(Object raw, String dataType, String udtName) {
        if (raw == null) return "";
        String dt = (dataType == null ? "" : dataType.toUpperCase(Locale.ROOT));
        String udt = (udtName == null ? "" : udtName.toLowerCase(Locale.ROOT));

        if ("bytea".equals(udt) || "VARBINARY".equals(dt)) return "(binary)";

        if ("ARRAY".equals(dt)) {
            try {
                if (raw instanceof java.sql.Array arr) {
                    Object o = arr.getArray();
                    return arrayPreview(o);
                }
                return arrayPreview(raw);
            } catch (Exception e) {
                return "(array)";
            }
        }

        return String.valueOf(raw);
    }

    private String arrayPreview(Object o) {
        if (o == null) return "[]";
        if (o.getClass().isArray()) {
            int n = java.lang.reflect.Array.getLength(o);
            List<String> parts = new ArrayList<>(Math.min(n, 5));
            for (int i = 0; i < Math.min(n, 5); i++) {
                Object el = java.lang.reflect.Array.get(o, i);
                parts.add(String.valueOf(el));
            }
            String suffix = n > 5 ? ", ..." : "";
            return "[" + String.join(", ", parts) + suffix + "]";
        }
        if (o instanceof Collection<?> c) {
            List<String> parts = c.stream().limit(5).map(String::valueOf).collect(Collectors.toList());
            String suffix = c.size() > 5 ? ", ..." : "";
            return "[" + String.join(", ", parts) + suffix + "]";
        }
        return "[" + String.valueOf(o) + "]";
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }

    private String rootMessage(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null) cur = cur.getCause();
        return cur.getClass().getSimpleName() + ": " + (cur.getMessage() == null ? "" : cur.getMessage());
    }
}
