package com.lans.scm.hycsync.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.hycsync.entity.HycAuthState;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface HycAuthStateMapper extends BaseMapper<HycAuthState> {

    @org.apache.ibatis.annotations.Insert("""
            INSERT INTO hyc_auth_state (enterpriseId,appKey,credentialVersion)
            SELECT enterpriseId,appKey,credentialVersion FROM hyc_sync_config
            WHERE enterpriseId=#{enterpriseId} AND BINARY appKey=#{appKey} AND credentialVersion=#{version}
            ON DUPLICATE KEY UPDATE tokenVersion=tokenVersion
            """)
    int ensureCurrent(@Param("enterpriseId") int enterpriseId, @Param("appKey") String appKey, @Param("version") long version);

    /**
     * Atomic token write-back under the lease: only the worker that still owns the lock, with the
     * credential and token version it read, may store the refreshed/exchanged tokens.
     */
    @Update("UPDATE hyc_auth_state SET accessTokenEncrypted = #{accessEncrypted}, accessUntil = #{accessUntil}, "
            + "refreshTokenEncrypted = #{refreshEncrypted}, refreshUntil = #{refreshUntil}, "
            + "orgId = COALESCE(#{orgId},orgId), userId = COALESCE(#{userId},userId), tokenVersion = tokenVersion + 1, "
            + "lockOwner = NULL, lockUntil = NULL, lastErrorCode = NULL, lastErrorAt = NULL, updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND lockOwner = #{lockOwner} "
            + "AND credentialVersion = #{credentialVersion} AND tokenVersion = #{tokenVersion} AND lockUntil > NOW(3)")
    int writeTokens(@Param("enterpriseId") int enterpriseId,
                    @Param("lockOwner") String lockOwner,
                    @Param("credentialVersion") long credentialVersion,
                    @Param("tokenVersion") long tokenVersion,
                    @Param("accessEncrypted") String accessEncrypted,
                    @Param("accessUntil") java.util.Date accessUntil,
                    @Param("refreshEncrypted") String refreshEncrypted,
                    @Param("refreshUntil") java.util.Date refreshUntil,
                    @Param("orgId") String orgId,
                    @Param("userId") String userId);

    /** Ticket columns only; never touches the token columns, so a token refreshed concurrently survives. */
    @Update("UPDATE hyc_auth_state SET appTicketEncrypted = #{ticketEncrypted}, ticketAt = #{ticketAt}, "
            + "ticketMessageId = #{messageId}, updateTime = NOW() WHERE enterpriseId = #{enterpriseId} "
            + "AND appKey = #{appKey} AND credentialVersion = #{credentialVersion} "
            + "AND (ticketAt IS NULL OR ticketAt < #{ticketAt}) "
            + "AND (ticketMessageId IS NULL OR ticketMessageId != #{messageId})")
    int updateTicket(@Param("enterpriseId") int enterpriseId,
                     @Param("ticketEncrypted") String ticketEncrypted,
                     @Param("ticketAt") java.util.Date ticketAt,
                     @Param("messageId") String messageId,
                     @Param("appKey") String appKey,
                     @Param("credentialVersion") long credentialVersion);

    /** 4041: the ticket the exchange used is void; only the lock owner may clear it. */
    @Update("UPDATE hyc_auth_state SET appTicketEncrypted = NULL, "
            + "lastErrorCode = #{errorCode}, lastErrorAt = NOW(), updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND lockOwner = #{lockOwner} AND ticketMessageId = #{usedId}")
    int clearTicketUnderLock(@Param("usedId") String usedId, @Param("enterpriseId") int enterpriseId,
                             @Param("lockOwner") String lockOwner,
                             @Param("errorCode") String errorCode);

    @Update("UPDATE hyc_auth_state SET lastErrorCode = #{errorCode}, lastErrorAt = NOW(), updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND lockOwner = #{lockOwner}")
    int recordErrorUnderLock(@Param("enterpriseId") int enterpriseId,
                             @Param("lockOwner") String lockOwner,
                             @Param("errorCode") String errorCode);

    @Update("UPDATE hyc_auth_state SET lockOwner = NULL, lockUntil = NULL, updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND lockOwner = #{lockOwner}")
    int releaseLock(@Param("enterpriseId") int enterpriseId, @Param("lockOwner") String lockOwner);

    /** The platform explicitly refused the refresh token: stop re-using it. */
    @Update("UPDATE hyc_auth_state SET refreshTokenEncrypted = NULL, refreshUntil = NULL, "
            + "lastErrorCode = #{errorCode}, lastErrorAt = NOW(), updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND lockOwner = #{lockOwner} AND lockUntil > NOW(3)")
    int clearRefreshUnderLock(@Param("enterpriseId") int enterpriseId,
                              @Param("lockOwner") String lockOwner,
                              @Param("errorCode") String errorCode);

    /**
     * Business reply says the token is void: drop only the token that was actually used, so a
     * token refreshed meanwhile by another worker is kept.
     */
    @Update("UPDATE hyc_auth_state SET accessTokenEncrypted = NULL, accessUntil = NULL, updateTime = NOW() "
            + "WHERE enterpriseId = #{enterpriseId} AND accessTokenEncrypted = #{accessEncrypted}")
    int invalidateAccessIfSame(@Param("enterpriseId") int enterpriseId,
                               @Param("accessEncrypted") String accessEncrypted);
}
