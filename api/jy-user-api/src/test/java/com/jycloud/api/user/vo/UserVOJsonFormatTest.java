package com.jycloud.api.user.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UserVOJsonFormatTest {

    @Test
    void shouldDeclareCompatibleDateTimeFormat() throws NoSuchFieldException {
        JsonFormat createTimeFormat = UserVO.class.getDeclaredField("createTime")
                .getAnnotation(JsonFormat.class);
        JsonFormat updateTimeFormat = UserVO.class.getDeclaredField("updateTime")
                .getAnnotation(JsonFormat.class);

        assertNotNull(createTimeFormat);
        assertNotNull(updateTimeFormat);
        assertEquals("yyyy-MM-dd HH:mm:ss", createTimeFormat.pattern());
        assertEquals("yyyy-MM-dd HH:mm:ss", updateTimeFormat.pattern());
    }
}
