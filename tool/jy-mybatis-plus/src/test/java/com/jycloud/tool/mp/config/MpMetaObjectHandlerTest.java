package com.jycloud.tool.mp.config;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.jycloud.tool.common.base.BaseEntity;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MpMetaObjectHandlerTest {

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldFillNotDeletedTimeOnInsert() {
        LoginVal login = new LoginVal();
        login.setUserId("1");
        login.setTenantId("000001");
        UserContext.set(login);
        TestEntity entity = new TestEntity();

        new MpMetaObjectHandler().insertFill(SystemMetaObject.forObject(entity));

        assertEquals(BaseEntity.NOT_DELETED_TIME, entity.getDeleteTime());
        assertNotNull(entity.getCreateTime());
        assertNotNull(entity.getUpdateTime());
        assertEquals("000001", entity.getTenantId());
    }

    @Test
    void shouldNotUpdateDeleteTimeInNormalUpdate() throws NoSuchFieldException {
        TableField field = BaseEntity.class.getDeclaredField("deleteTime")
                .getAnnotation(TableField.class);

        assertEquals(FieldFill.INSERT, field.fill());
        assertEquals(FieldStrategy.NEVER, field.updateStrategy());
    }

    static class TestEntity extends BaseEntity {
        private String tenantId;

        public String getTenantId() {
            return tenantId;
        }

        public void setTenantId(String tenantId) {
            this.tenantId = tenantId;
        }
    }
}
