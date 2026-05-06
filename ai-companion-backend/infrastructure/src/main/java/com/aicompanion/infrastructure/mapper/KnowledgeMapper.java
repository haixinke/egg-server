package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.Knowledge;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 知识库Mapper接口
 *
 * 提供知识库数据的CRUD操作和自定义查询
 * 支持向量相似度搜索（使用pgvector的<=>操作符）
 * 支持分类过滤和标签搜索
 *
 * @author AI Companion Team
 */
@Mapper
public interface KnowledgeMapper extends BaseMapper<Knowledge> {

    /**
     * 向量相似度搜索（使用pgvector的余弦距离）
     *
     * 注意：此查询需要向量嵌入作为输入，返回按相似度排序的结果
     * 相似度计算公式：1 - (vector1 <=> vector2)
     *
     * @param embedding 向量嵌入（数组格式，例如：'{0.1,0.2,0.3,...}'）
     * @param limit 返回数量限制
     * @return 按相似度降序排列的知识列表
     */
    @Select("WITH query_vector AS (SELECT CAST(#{embedding} AS vector(1024)) AS vec) " +
            "SELECT k.*, " +
            "1 - (k.vector_embedding <=> qv.vec) AS similarity " +
            "FROM t_knowledge k, query_vector qv " +
            "WHERE k.vector_embedding IS NOT NULL " +
            "ORDER BY k.vector_embedding <=> qv.vec ASC " +
            "LIMIT #{limit}")
    List<Knowledge> searchByVector(@Param("embedding") String embedding,
                                    @Param("limit") int limit);

    /**
     * 根据分类查询知识
     *
     * @param category 知识分类（psychology/philosophy/bazi）
     * @param limit 返回数量限制
     * @return 指定分类的知识列表
     */
    @Select("SELECT * FROM t_knowledge " +
            "WHERE category = #{category} " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}")
    List<Knowledge> searchByCategory(@Param("category") String category,
                                      @Param("limit") int limit);

    /**
     * 根据标签搜索知识（匹配任意标签）
     *
     * 使用PostgreSQL的数组操作符 &&（重叠）
     * 例如：tags && ARRAY['empathy', 'communication'] 返回包含任意一个标签的知识
     *
     * 注意：使用 <script> 标签动态构建SQL，支持数组参数
     *
     * @param tags 标签数组
     * @param limit 返回数量限制
     * @return 匹配任意标签的知识列表
     */
    @Select("<script>" +
            "SELECT * FROM t_knowledge " +
            "WHERE tags &amp;&amp; ARRAY[" +
            "<foreach item='tag' collection='tags' separator=','>" +
            "#{tag}" +
            "</foreach>" +
            "]::TEXT[] " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}" +
            "</script>")
    List<Knowledge> searchByTags(@Param("tags") String[] tags,
                                  @Param("limit") int limit);

    /**
     * 向量相似度搜索 + 分类过滤（混合搜索）
     *
     * 先通过向量搜索找到语义相关的知识，再按分类过滤
     *
     * @param embedding 向量嵌入
     * @param category 知识分类
     * @param limit 返回数量限制
     * @return 按相似度降序排列的知识列表
     */
    @Select("WITH query_vector AS (SELECT CAST(#{embedding} AS vector(1024)) AS vec) " +
            "SELECT k.*, " +
            "1 - (k.vector_embedding <=> qv.vec) AS similarity " +
            "FROM t_knowledge k, query_vector qv " +
            "WHERE k.category = #{category} " +
            "  AND k.vector_embedding IS NOT NULL " +
            "ORDER BY k.vector_embedding <=> qv.vec ASC " +
            "LIMIT #{limit}")
    List<Knowledge> searchByVectorAndCategory(@Param("embedding") String embedding,
                                               @Param("category") String category,
                                               @Param("limit") int limit);

    /**
     * 关键词搜索（匹配title和content字段）
     *
     * @param keyword 关键词
     * @param limit 返回数量限制
     * @return 匹配的知识列表
     */
    @Select("SELECT * FROM t_knowledge " +
            "WHERE title ILIKE CONCAT('%', #{keyword}, '%') " +
            "   OR content ILIKE CONCAT('%', #{keyword}, '%') " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}")
    List<Knowledge> searchByKeyword(@Param("keyword") String keyword,
                                     @Param("limit") int limit);

    /**
     * 统计指定分类的知识数量
     *
     * @param category 知识分类
     * @return 知识数量
     */
    @Select("SELECT COUNT(*) FROM t_knowledge WHERE category = #{category}")
    int countByCategory(@Param("category") String category);

    /**
     * 统计知识总数
     *
     * @return 知识总数
     */
    @Select("SELECT COUNT(*) FROM t_knowledge")
    int countAll();

    /**
     * 查询指定分类的Top-N知识（按创建时间倒序）
     *
     * @param category 知识分类
     * @param limit 返回数量限制
     * @return 最新的知识列表
     */
    @Select("SELECT * FROM t_knowledge " +
            "WHERE category = #{category} " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}")
    List<Knowledge> selectTopNByCategory(@Param("category") String category,
                                          @Param("limit") int limit);

    /**
     * 查询所有分类
     *
     * @return 分类列表
     */
    @Select("SELECT DISTINCT category FROM t_knowledge ORDER BY category")
    List<String> selectAllCategories();
}
