package com.aicompanion.domain.handler;

import com.pgvector.PGvector;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;
import org.postgresql.util.PGobject;

import java.sql.*;

/**
 * PostgreSQL pgvector TypeHandler
 *
 * 处理float[]与pgvector类型之间的转换
 * 使用pgvector-java库的PGvector类进行类型转换
 *
 * @author AI Companion Team
 */
@MappedTypes(float[].class)
public class VectorTypeHandler extends BaseTypeHandler<float[]> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, float[] parameter, JdbcType jdbcType) throws SQLException {
        PGvector vector = new PGvector(parameter);
        ps.setObject(i, vector);
    }

    @Override
    public float[] getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toArray(rs.getObject(columnName));
    }

    @Override
    public float[] getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toArray(rs.getObject(columnIndex));
    }

    @Override
    public float[] getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toArray(cs.getObject(columnIndex));
    }

    private float[] toArray(Object obj) throws SQLException {
        if (obj == null) {
            return null;
        }
        if (obj instanceof PGvector pg) {
            return pg.toArray();
        }
        if (obj instanceof PGobject pgObject) {
            String value = pgObject.getValue();
            if (value == null) return null;
            return parseVectorString(value);
        }
        if (obj instanceof Array sqlArray) {
            try {
                return toArray(sqlArray.getArray());
            } finally {
                try { sqlArray.free(); } catch (Exception ignored) {}
            }
        }
        if (obj.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(obj);
            float[] result = new float[length];
            for (int i = 0; i < length; i++) {
                Object element = java.lang.reflect.Array.get(obj, i);
                if (element instanceof Number n) {
                    result[i] = n.floatValue();
                }
            }
            return result;
        }
        throw new SQLException("Unsupported type for vector conversion: " + obj.getClass().getName());
    }

    private float[] parseVectorString(String value) throws SQLException {
        String trimmed = value.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw new SQLException("Invalid vector format: " + value);
        }
        String content = trimmed.substring(1, trimmed.length() - 1).trim();
        if (content.isEmpty()) return new float[0];
        String[] parts = content.split("\\s*,\\s*");
        float[] result = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            result[i] = Float.parseFloat(parts[i]);
        }
        return result;
    }
}
