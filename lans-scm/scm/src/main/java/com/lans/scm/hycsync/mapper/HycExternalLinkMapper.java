package com.lans.scm.hycsync.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Tenant-scoped lookups that must see rows MyBatis-Plus hides.
 * <p>
 * The global logic-delete configuration hides {@code deleteStatus = 1} rows from
 * every BaseMapper query, while the unique {@code (enterpriseId, hycCode)} keys
 * still cover them. These native statements are the only way the sync can find
 * and revive such tombstones, or detect a native warehouse business-code
 * collision, without touching any existing LANS mapper.
 */
@Mapper
public interface HycExternalLinkMapper {

    @Select("SELECT id FROM goods WHERE enterpriseId = #{enterpriseId} AND hycCode = #{hycCode} "
            + "AND deleteStatus = 1 ORDER BY id LIMIT 1")
    Long findDeletedGoodsId(@Param("enterpriseId") int enterpriseId, @Param("hycCode") String hycCode);

    @Update("UPDATE goods SET deleteStatus = 0 WHERE id = #{id} AND enterpriseId = #{enterpriseId} "
            + "AND hycCode = #{hycCode} AND deleteStatus = 1")
    int restoreDeletedGoods(@Param("id") long id, @Param("enterpriseId") int enterpriseId,
                            @Param("hycCode") String hycCode);

    @Select("SELECT id FROM supplier WHERE enterpriseId = #{enterpriseId} AND hycCode = #{hycCode} "
            + "AND deleteStatus = 1 ORDER BY id LIMIT 1")
    Long findDeletedSupplierId(@Param("enterpriseId") int enterpriseId, @Param("hycCode") String hycCode);

    @Update("UPDATE supplier SET deleteStatus = 0 WHERE id = #{id} AND enterpriseId = #{enterpriseId} "
            + "AND hycCode = #{hycCode} AND deleteStatus = 1")
    int restoreDeletedSupplier(@Param("id") long id, @Param("enterpriseId") int enterpriseId,
                               @Param("hycCode") String hycCode);

    /**
     * Counts warehouses of the tenant that already occupy a local business code.
     * Rows carrying the same HYC code are excluded: they are the row the sync
     * itself would update, not a collision.
     */
    @Select("SELECT COUNT(*) FROM inventory WHERE enterpriseId = #{enterpriseId} AND code = #{code} "
            + "AND (hycCode IS NULL OR hycCode <> #{hycCode})")
    int countWarehouseCodeConflicts(@Param("enterpriseId") int enterpriseId,
                                    @Param("code") String code,
                                    @Param("hycCode") String hycCode);
}
