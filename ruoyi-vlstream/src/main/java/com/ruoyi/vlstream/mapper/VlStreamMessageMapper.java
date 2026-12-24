package com.ruoyi.vlstream.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.Date;

@Mapper
public interface VlStreamMessageMapper {
    int insertIgnore(@Param("deviceId") String deviceId, @Param("messageId") String messageId,
                     @Param("reportedAt") Date reportedAt, @Param("receivedAt") Date receivedAt);
    int deleteBefore(Date deadline);
    int deleteModelReceiptsBefore(Date deadline);
    java.util.Map<String, String> modelReceipt(@Param("rowId") Long rowId, @Param("messageId") String messageId);
    void saveModelReceipt(@Param("rowId") Long rowId, @Param("messageId") String messageId,
                          @Param("hash") String hash, @Param("reply") String reply);
    void saveSmartRules(@Param("rowId") Long rowId, @Param("snapshot") String snapshot);
    void saveInventory(@Param("rowId") Long rowId, @Param("revision") String revision,
                       @Param("models") String models);
}
