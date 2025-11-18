package com.infrasdk.base.sharding.core.sql;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.util.TablesNamesFinder;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;


public class SqlRewriter {

    private static void setSchemaNameCompat(Table table, String schema) {
        try {
            Method m = Table.class.getMethod("setSchemaName", String.class);
            m.invoke(table, schema);
        } catch (NoSuchMethodException e) {
            try {
                Class<?> schemaCls = Class.forName("net.sf.jsqlparser.schema.Schema");
                Object schemaObj = (schema == null ? null : schemaCls.getConstructor(String.class).newInstance(schema));
                Method m2 = Table.class.getMethod("setSchema", schemaCls);
                m2.invoke(table, schemaObj);
            } catch (Exception ignore) { /* no-op */ }
        } catch (Exception ignore) { /* no-op */ }
    }

    public String rewrite(String sql, Map<String, String> mapping) {
        if (sql == null || sql.isBlank() || mapping == null || mapping.isEmpty()) {
            return sql;
        }
        try {
            final Map<String, String> lowerMap = new HashMap<>();
            mapping.forEach((k, v) -> {
                if (k != null && v != null) lowerMap.put(k.toLowerCase(Locale.ROOT), v);
            });

            Statement stmt = CCJSqlParserUtil.parse(sql);

            TablesNamesFinder renamer = new TablesNamesFinder() {
                @Override
                public void visit(Table table) {
                    String name = table.getName();
                    if (name != null) {
                        String repl = lowerMap.get(name.toLowerCase(Locale.ROOT));
                        if (repl != null) {
                            String aliasName = table.getAlias() != null ? table.getAlias().getName() : null;

                            if (repl.contains(".")) {
                                String[] parts = repl.split("\\.", 2);
                                setSchemaNameCompat(table, parts[0]); // ★ 兼容 4.9/5.x
                                table.setName(parts[1]);
                            } else {
                                setSchemaNameCompat(table, null);
                                table.setName(repl);
                            }

                            if (aliasName != null && table.getAlias() == null) {
                                table.setAlias(new Alias(aliasName, false));
                            }
                        }
                    }
                    super.visit(table);
                }
            };

            renamer.getTableList(stmt);
            return stmt.toString();
        } catch (Exception e) {
            return sql; // 解析失败保守不改写
        }
    }
}

