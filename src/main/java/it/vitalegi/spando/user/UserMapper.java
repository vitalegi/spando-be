package it.vitalegi.spando.user;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {

    @Select("""
            SELECT id, sub, created_at
            FROM app_user
            WHERE sub = #{sub}
            """)
    AppUser findBySub(@Param("sub") String sub);

    @Insert("""
            INSERT INTO app_user (sub)
            VALUES (#{sub})
            ON CONFLICT (sub) DO NOTHING
            """)
    void insertIfMissing(@Param("sub") String sub);
}
