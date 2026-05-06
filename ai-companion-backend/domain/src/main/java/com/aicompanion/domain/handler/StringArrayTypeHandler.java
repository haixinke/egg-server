package com.aicompanion.domain.handler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.*;

/**
 * PostgreSQL text[] TypeHandler
 *
 * 处理String[]与PostgreSQL text[]类型之间的转换
 *
 * @author AI Companion Team
 */
@MappedTypes(String[].class)
public class StringArrayTypeHandler extends BaseTypeHandler<String[]> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String[] parameter, JdbcType jdbcType) throws SQLException {
        Array array = ps.getConnection().createArrayOf("text", parameter);
        ps.setArray(i, array);
    }

    @Override
    public String[] getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toArray(rs.getArray(columnName));
    }

    @Override
    public String[] getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toArray(rs.getArray(columnIndex));
    }

    @Override
    public String[] getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toArray(cs.getArray(columnIndex));
    }

    private String[] toArray(Array array) throws SQLException {
        if (array == null) {
            return null;
        }
        try {
            Object obj = array.getArray();
            if (obj instanceof String[] strings) {
                return strings;
            }
            if (obj instanceof Object[] objects) {
                String[] result = new String[objects.length];
                for (int i = 0; i < objects.length; i++) {
                    result[i] = objects[i] != null ? objects[i].toString() : null;
                }
                return result;
            }
            return (String[]) obj;
        } finally {
            try { array.free(); } catch (Exception ignored) {}
        }
    }
}
