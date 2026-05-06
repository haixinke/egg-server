package com.aicompanion.infrastructure.handler;

import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.sql.Connection;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 直接测试VectorTypeHandler
 */
public class VectorTypeHandlerTest {

    @Test
    void testVectorTypeHandlerCreation() {
        VectorTypeHandler handler = new VectorTypeHandler();
        assertThat(handler).isNotNull();
    }

    @Test
    void testCreate1024DimVector() {
        float[] vector = new float[1024];
        for (int i = 0; i < 1024; i++) {
            vector[i] = 0.1f;
        }
        assertThat(vector.length).isEqualTo(1024);
    }

    @Test
    void testDirectPostgresArrayInsert() throws Exception {
        String url = "jdbc:postgresql://localhost:5432/ai_companion";
        String user = "postgres";
        String password = "arch_pass";

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            // 测试创建PostgreSQL数组 - PostgreSQL float8返回Double[]
            Float[] floatArray = new Float[1024];
            for (int i = 0; i < 1024; i++) {
                floatArray[i] = 0.1f;
            }

            var array = conn.createArrayOf("float8", floatArray);
            assertThat(array).isNotNull();
            // PostgreSQL返回Double[]而不是Float[]
            assertThat(array.getArray()).isInstanceOf(Double[].class);

            Double[] doubleArray = (Double[]) array.getArray();
            assertThat(doubleArray.length).isEqualTo(1024);
            assertThat(doubleArray[0]).isEqualTo(0.1);
        }
    }
}
