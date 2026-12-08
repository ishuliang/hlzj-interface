package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.CalendarDepartUpdateTask;
import org.apache.ibatis.annotations.Param;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * 历年分科数据更新任务表 Mapper（SQL 写在 mapper/tr/CalendarDepartUpdateTaskMapper.xml）
 *
 * @author zlp
 */
public interface CalendarDepartUpdateTaskMapper extends Mapper<CalendarDepartUpdateTask> {

    /**
     * 分页取未更新过的体检号：Id 大于上一批最后一条（游标分页），每批 limit 条
     *
     * @param lastId 上一批最后一条的 Id，首次传 0
     * @param limit  每批条数
     */
    List<CalendarDepartUpdateTask> selectUnupdatedList(@Param("lastId") int lastId, @Param("limit") int limit);

    /**
     * 统计未更新数量
     */
    int countUnupdated();

    /**
     * 更新成功：IsUpdated=1，失败次数清零
     */
    int updateSuccess(@Param("id") Integer id, @Param("message") String message);

    /**
     * 更新失败：FailCount+1 并直接标记为已处理（只执行一遍，不重试）
     */
    int updateFail(@Param("id") Integer id, @Param("message") String message);

    /**
     * 跳过（本地不存在、三方无数据等）：直接标记为已处理，避免每轮重复取
     */
    int updateSkip(@Param("id") Integer id, @Param("message") String message);
}
