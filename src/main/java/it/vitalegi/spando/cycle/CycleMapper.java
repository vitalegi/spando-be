package it.vitalegi.spando.cycle;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CycleMapper {

    @Select("""
            SELECT day
            FROM cycle_day
            WHERE user_id = #{userId}
            ORDER BY day
            """)
    List<LocalDate> findDays(@Param("userId") long userId);

    @Insert("""
            INSERT INTO cycle_day (user_id, day)
            VALUES (#{userId}, #{day})
            ON CONFLICT (user_id, day) DO NOTHING
            """)
    int addDay(@Param("userId") long userId, @Param("day") LocalDate day);

    @Delete("""
            DELETE FROM cycle_day
            WHERE user_id = #{userId}
              AND day = #{day}
            """)
    int removeDay(@Param("userId") long userId, @Param("day") LocalDate day);
}
