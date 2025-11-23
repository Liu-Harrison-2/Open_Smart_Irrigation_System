package com.strawberry.irrigation.module_user.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.BaseTestContainersTest;
import com.strawberry.irrigation.module_user.dto.UserCreateRequest;
import com.strawberry.irrigation.module_user.dto.UserResponse;
import com.strawberry.irrigation.module_user.dto.UserUpdateRequest;
import com.strawberry.irrigation.module_user.entity.User;
import com.strawberry.irrigation.module_user.service.UserService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 用户管理模块TestContainers集成测试
 * 
 * 使用真实PostgreSQL数据库测试：
 * 1. PostgreSQL触发器自动更新updated_at字段
 * 2. TIMESTAMPTZ字段的正确处理
 * 3. 完整的用户管理业务流程
 * 4. 数据库约束和触发器的正确执行
 */
@AutoConfigureMockMvc
@DisplayName("用户管理模块TestContainers集成测试")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserManagementTestContainersTest extends BaseTestContainersTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    private static UserCreateRequest testUserCreateRequest;
    private static Long createdUserId;

    @BeforeAll
    static void setUpClass() {
        testUserCreateRequest = new UserCreateRequest();
        testUserCreateRequest.setUsername("testuser_tc");
        testUserCreateRequest.setPassword("Test123456!");
        testUserCreateRequest.setRealName("TestContainers测试用户");
        testUserCreateRequest.setPhoneNumber("13900139000");
        testUserCreateRequest.setEmail("testuser_tc@irrigation.com");
        testUserCreateRequest.setUserType("FARMER");
        testUserCreateRequest.setRemark("TestContainers集成测试用户");
    }

    @Test
    @Order(1)
    @DisplayName("TestContainers环境 - 创建用户并验证时间戳")
    void testContainers_01_createUserWithTimestamps() throws Exception {
        OffsetDateTime beforeCreate = OffsetDateTime.now();
        
        String response = mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(testUserCreateRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.username", is("testuser_tc")))
                .andExpect(jsonPath("$.data.realName", is("TestContainers测试用户")))
                .andExpect(jsonPath("$.data.createdAt", notNullValue()))
                .andExpect(jsonPath("$.data.updatedAt", notNullValue()))
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取用户ID
        UserResponse userResponse = objectMapper.readTree(response).get("data").traverse(objectMapper).readValueAs(UserResponse.class);
        createdUserId = userResponse.getId();
        
        OffsetDateTime afterCreate = OffsetDateTime.now();

        // 验证时间戳是否在合理范围内（PostgreSQL触发器自动设置）
        assertThat(userResponse.getCreatedAt()).isBetween(beforeCreate.minusSeconds(5), afterCreate.plusSeconds(5));
        assertThat(userResponse.getUpdatedAt()).isBetween(beforeCreate.minusSeconds(5), afterCreate.plusSeconds(5));
        
        // 验证created_at和updated_at初始时相等
        assertThat(userResponse.getCreatedAt()).isEqualTo(userResponse.getUpdatedAt());
    }

    @Test
    @Order(2)
    @DisplayName("TestContainers环境 - 更新用户并验证updated_at自动更新")
    void testContainers_02_updateUserAndVerifyTimestamp() throws Exception {
        // 获取更新前的用户信息
        User userBeforeUpdate = userService.getUserEntityById(createdUserId);
        OffsetDateTime originalUpdatedAt = userBeforeUpdate.getUpdatedAt();
        
        // 等待1秒确保时间戳有差异
        Thread.sleep(1000);
        
        UserUpdateRequest updateRequest = new UserUpdateRequest();
        updateRequest.setRealName("TestContainers更新后用户");
        updateRequest.setRemark("TestContainers集成测试 - 已更新");

        OffsetDateTime beforeUpdate = OffsetDateTime.now();
        
        mockMvc.perform(put("/api/users/{id}", createdUserId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.realName", is("TestContainers更新后用户")))
                .andExpect(jsonPath("$.data.remark", is("TestContainers集成测试 - 已更新")))
                .andExpect(jsonPath("$.data.updatedAt", notNullValue()));

        OffsetDateTime afterUpdate = OffsetDateTime.now();

        // 验证updated_at被PostgreSQL触发器自动更新
        User userAfterUpdate = userService.getUserEntityById(createdUserId);
        
        // created_at应该保持不变
        assertThat(userAfterUpdate.getCreatedAt()).isEqualTo(userBeforeUpdate.getCreatedAt());
        
        // updated_at应该被触发器自动更新
        assertThat(userAfterUpdate.getUpdatedAt()).isAfter(originalUpdatedAt);
        assertThat(userAfterUpdate.getUpdatedAt()).isBetween(beforeUpdate.minusSeconds(5), afterUpdate.plusSeconds(5));
    }

    @Test
    @Order(3)
    @DisplayName("TestContainers环境 - 验证PostgreSQL TIMESTAMPTZ字段")
    void testContainers_03_verifyTimestamptzFields() throws Exception {
        User user = userService.getUserEntityById(createdUserId);
        
        // 验证时间戳字段不为空
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isNotNull();
        
        // 验证时间戳包含时区信息（OffsetDateTime）
        assertThat(user.getCreatedAt()).isInstanceOf(OffsetDateTime.class);
        assertThat(user.getUpdatedAt()).isInstanceOf(OffsetDateTime.class);
        
        // 验证时间戳的时区信息
        assertThat(user.getCreatedAt().getOffset()).isNotNull();
        assertThat(user.getUpdatedAt().getOffset()).isNotNull();
    }

    @Test
    @Order(4)
    @DisplayName("TestContainers环境 - 删除用户")
    void testContainers_04_deleteUser() throws Exception {
        mockMvc.perform(delete("/api/users/{id}", createdUserId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // 验证用户已删除
        mockMvc.perform(get("/api/users/{id}", createdUserId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("TestContainers环境 - 验证数据库连接和基础数据")
    void testContainers_verifyDatabaseConnection() throws Exception {
        // 验证测试数据已正确加载
        mockMvc.perform(get("/api/users"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))));
        
        // 验证预置的测试用户存在
        mockMvc.perform(get("/api/users/username/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.username", is("admin")));
    }
}