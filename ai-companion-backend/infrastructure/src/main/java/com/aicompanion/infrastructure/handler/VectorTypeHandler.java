package com.aicompanion.infrastructure.handler;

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
 * 使用官方pgvector-java库的PGvector类进行类型转换
 *
 * @author AI Companion Team
 */
@MappedTypes(float[].class)
public class VectorTypeHandler extends BaseTypeHandler<float[]> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, float[] parameter, JdbcType jdbcType) throws SQLException {
        if (parameter == null || parameter.length == 0) {
            ps.setNull(i, Types.OTHER);
            return;
        }

        // 确保向量维度正确（1024维）
        if (parameter.length != 1024) {
            throw new SQLException("Vector dimension mismatch: expected 1024, got " + parameter.length);
        }

        // 使用pgvector-java库的PGvector类包装向量
        PGvector vector = new PGvector(parameter);
        ps.setObject(i, vector);
    }

    @Override
    public float[] getNullableResult(ResultSet rs, String columnName) throws SQLException {
        try {
            // 尝试直接获取 PGvector 对象
            Object obj = rs.getObject(columnName);

            if (obj == null) {
                return null;
            }

            // 如果是 PGvector 对象，直接转换为 float[]
            if (obj instanceof PGvector) {
                PGvector pgVector = (PGvector) obj;
                return pgVector.toArray();
            }

            // 如果是 Array 对象，使用现有的 toArray 方法
            if (obj instanceof Array) {
                return toArray((Array) obj);
            }

            // 如果是其他类型，尝试转换
            return toArray(obj);

        } catch (Exception e) {
            throw new SQLException("Failed to read vector from column '" + columnName + "': " + e.getMessage(), e);
        }
    }

    @Override
    public float[] getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        try {
            // 尝试直接获取 PGvector 对象
            Object obj = rs.getObject(columnIndex);

            if (obj == null) {
                return null;
            }

            // 如果是 PGvector 对象，直接转换为 float[]
            if (obj instanceof PGvector) {
                PGvector pgVector = (PGvector) obj;
                return pgVector.toArray();
            }

            // 如果是 Array 对象，使用现有的 toArray 方法
            if (obj instanceof Array) {
                return toArray((Array) obj);
            }

            // 如果是其他类型，尝试转换
            return toArray(obj);

        } catch (Exception e) {
            throw new SQLException("Failed to read vector from column index " + columnIndex + ": " + e.getMessage(), e);
        }
    }

    @Override
    public float[] getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        try {
            // 尝试直接获取 PGvector 对象
            Object obj = cs.getObject(columnIndex);

            if (obj == null) {
                return null;
            }

            // 如果是 PGvector 对象，直接转换为 float[]
            if (obj instanceof PGvector) {
                PGvector pgVector = (PGvector) obj;
                return pgVector.toArray();
            }

            // 如果是 Array 对象，使用现有的 toArray 方法
            if (obj instanceof Array) {
                return toArray((Array) obj);
            }

            // 如果是其他类型，尝试转换
            return toArray(obj);

        } catch (Exception e) {
            throw new SQLException("Failed to read vector from callable statement column index " + columnIndex + ": " + e.getMessage(), e);
        }
    }

    /**
     * 将任意对象转换为float[]
     * 支持PGvector、PGobject、Array、Float[]、Double[]等类型
     */
    private float[] toArray(Object obj) throws SQLException {
        if (obj == null) {
            return null;
        }

        // 处理 PGvector 对象
        if (obj instanceof PGvector) {
            return ((PGvector) obj).toArray();
        }

        // 处理 PGobject 对象（pgvector 扩展返回的类型）
        if (obj instanceof PGobject) {
            PGobject pgObject = (PGobject) obj;
            String value = pgObject.getValue();
            if (value != null) {
                // 解析 pgvector 格式的字符串："[0.1, 0.2, 0.3, ...]"
                return parsePGvectorString(value);
            }
            return null;
        }

        // 处理 java.sql.Array 对象
        if (obj instanceof Array) {
            Array sqlArray = (Array) obj;
            try {
                Object arrayObj = sqlArray.getArray();
                if (arrayObj == null) {
                    return null;
                }
                return toArray(arrayObj);
            } finally {
                // 释放 Array 资源
                try {
                    sqlArray.free();
                } catch (Exception e) {
                    // 忽略释放时的异常
                }
            }
        }

        // 处理 Float[] 数组
        if (obj instanceof Float[]) {
            Float[] floatArray = (Float[]) obj;
            float[] result = new float[floatArray.length];
            for (int i = 0; i < floatArray.length; i++) {
                result[i] = floatArray[i] != null ? floatArray[i] : 0f;
            }
            return result;
        }

        // 处理 Double[] 数组
        if (obj instanceof Double[]) {
            Double[] doubleArray = (Double[]) obj;
            float[] result = new float[doubleArray.length];
            for (int i = 0; i < doubleArray.length; i++) {
                result[i] = doubleArray[i] != null ? doubleArray[i].floatValue() : 0f;
            }
            return result;
        }

        // 使用反射处理其他数组类型
        if (obj.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(obj);
            float[] result = new float[length];
            for (int i = 0; i < length; i++) {
                Object element = java.lang.reflect.Array.get(obj, i);
                if (element instanceof Number) {
                    result[i] = ((Number) element).floatValue();
                }
            }
            return result;
        }

        throw new SQLException("Unsupported object type for vector conversion: " + obj.getClass().getName());
    }

    /**
     * 解析 pgvector 格式的字符串
     * 格式："[0.1, 0.2, 0.3, ...]"
     */
    private float[] parsePGvectorString(String value) throws SQLException {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        // 移除开头的 [ 和结尾的 ]
        String trimmed = value.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw new SQLException("Invalid pgvector format: " + value);
        }

        String content = trimmed.substring(1, trimmed.length() - 1).trim();
        if (content.isEmpty()) {
            return new float[0];
        }

        // 分割并转换
        String[] parts = content.split("\\s*,\\s*");
        float[] result = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                result[i] = Float.parseFloat(parts[i]);
            } catch (NumberFormatException e) {
                throw new SQLException("Failed to parse vector element at index " + i + ": " + parts[i], e);
            }
        }

        return result;
    }

    /**
     * 将Array对象转换为float[]（已废弃，使用toArray(Object obj)代替）
     * @deprecated Use {@link #toArray(Object)} instead
     */
    private float[] toArray(Array array) throws SQLException {
        if (array == null) {
            return null;
        }
        try {
            Object arrayObj = array.getArray();
            if (arrayObj == null) {
                return null;
            }
            if (arrayObj instanceof Float[]) {
                Float[] floatArray = (Float[]) arrayObj;
                float[] result = new float[floatArray.length];
                for (int i = 0; i < floatArray.length; i++) {
                    result[i] = floatArray[i] != null ? floatArray[i] : 0f;
                }
                return result;
            } else if (arrayObj instanceof Double[]) {
                Double[] doubleArray = (Double[]) arrayObj;
                float[] result = new float[doubleArray.length];
                for (int i = 0; i < doubleArray.length; i++) {
                    result[i] = doubleArray[i] != null ? doubleArray[i].floatValue() : 0f;
                }
                return result;
            }
            // 尝试处理基本类型数组
            else if (arrayObj.getClass().isArray()) {
                int length = java.lang.reflect.Array.getLength(arrayObj);
                float[] result = new float[length];
                for (int i = 0; i < length; i++) {
                    Object element = java.lang.reflect.Array.get(arrayObj, i);
                    if (element instanceof Number) {
                        result[i] = ((Number) element).floatValue();
                    }
                }
                return result;
            }
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException("Failed to convert array to float[]: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * 将float[]转换为Object[]（用于PostgreSQL数组）
     */
    private Float[] toObjectArray(float[] primitiveArray) {
        if (primitiveArray == null) {
            return null;
        }
        Float[] objectArray = new Float[primitiveArray.length];
        for (int i = 0; i < primitiveArray.length; i++) {
            objectArray[i] = primitiveArray[i];
        }
        return objectArray;
    }
}
